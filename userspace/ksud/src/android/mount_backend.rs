//! Built-in mount backend selection and virtual metamodule management.
//!
//! Supports two modes requested for UranXSU Settings:
//!   1. `nomount`    - Built-in kernel VFS module mounting via embedded NoMount LKM
//!   2. `metamodule` - External metamodule (or none when no metamodule is installed)
//!
//! When Built-in NoMount is active, UranXSU maintains an invisible virtual metamodule
//! directory under `/data/adb/ksu/nomount_meta` and links `/data/adb/metamodule` to it
//! so modules detect an active metamodule while NoMount stays absent from `/data/adb/modules`.

use std::fs;
use std::io::Write;
use std::os::fd::AsRawFd;
use std::path::Path;

use anyhow::{Context, Result, bail};
use log::{info, warn};
use rustix::fs::{FlockOperation, flock};
use serde::{Deserialize, Serialize};
use serde_json::json;

use crate::android::{
    module::metamodule, mount_capture, mount_guard, mount_ui, nomount, startup_epoch, utils,
};
use crate::{assets, defs};

const NOMOUNT_RUNTIME_PATH: &str = "/data/adb/ksu/mount_runtime";
const MOUNT_LOCK_PATH: &str = "/data/adb/ksu/mount.lock";

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum MountMode {
    Nomount,
    Metamodule,
}

impl MountMode {
    #[must_use]
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::Nomount => "nomount",
            Self::Metamodule => "metamodule",
        }
    }

    #[must_use]
    pub fn parse(value: &str) -> Option<Self> {
        match value.trim().to_ascii_lowercase().as_str() {
            "nomount" | "builtin_nomount" => Some(Self::Nomount),
            "metamodule" | "none" | "auto" | "off" => Some(Self::Metamodule),
            _ => None,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Provider {
    Nomount,
    Metamodule,
    None,
}

impl Provider {
    #[must_use]
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::Nomount => "nomount",
            Self::Metamodule => "metamodule",
            Self::None => "none",
        }
    }
}

#[derive(Debug, Clone, Default, Deserialize, Serialize)]
struct RuntimeRecord {
    boot_id: String,
    generation: u64,
    provider: Option<String>,
    result: String,
    target_count: Option<usize>,
    error: Option<String>,
    warning: Option<String>,
    warning_code: Option<String>,
}

struct MountLock {
    file: fs::File,
}

impl MountLock {
    fn acquire() -> Result<Self> {
        let lock_path = Path::new(MOUNT_LOCK_PATH);
        if let Some(parent) = lock_path.parent() {
            fs::create_dir_all(parent)?;
        }
        let file = fs::OpenOptions::new()
            .read(true)
            .write(true)
            .create(true)
            .truncate(false)
            .open(lock_path)
            .context("open mount lock")?;
        flock(&file, FlockOperation::LockExclusive).context("acquire mount lock")?;
        Ok(Self { file })
    }
}

fn write_atomic(path: &Path, contents: &[u8]) -> Result<()> {
    let dir = path
        .parent()
        .context("atomic write target has no parent directory")?;
    fs::create_dir_all(dir).with_context(|| format!("failed to create {}", dir.display()))?;
    let mut tmp = tempfile::Builder::new()
        .prefix(".uranx_mount.")
        .tempfile_in(dir)
        .with_context(|| format!("failed to create temp file in {}", dir.display()))?;
    tmp.write_all(contents)?;
    tmp.as_file().sync_all()?;
    tmp.persist(path)
        .with_context(|| format!("failed to persist {}", path.display()))?;
    fs::File::open(dir)
        .and_then(|handle| handle.sync_all())
        .with_context(|| format!("failed to sync {}", dir.display()))?;
    Ok(())
}

pub fn write_mount_mode(mode: MountMode) -> Result<()> {
    write_atomic(
        Path::new(defs::NOMOUNT_MODE_CONFIG),
        format!("{}\n", mode.as_str()).as_bytes(),
    )
}

pub fn read_mount_mode() -> Result<MountMode> {
    let path = Path::new(defs::NOMOUNT_MODE_CONFIG);
    match fs::read_to_string(path) {
        Ok(content) => Ok(MountMode::parse(&content).unwrap_or(MountMode::Nomount)),
        Err(e) if e.kind() == std::io::ErrorKind::NotFound => {
            // Default to Metamodule if user already has an external metamodule installed,
            // otherwise default to Built-in NoMount.
            let default_mode = if metamodule::find_external_metamodule_path().is_some() {
                MountMode::Metamodule
            } else {
                MountMode::Nomount
            };
            if let Err(err) = write_mount_mode(default_mode) {
                warn!("mount_backend: failed to persist initial mode: {err:#}");
            }
            Ok(default_mode)
        }
        Err(e) => Err(e).with_context(|| format!("failed to read {}", path.display())),
    }
}

pub fn read_opaque(path: &Path) -> Result<bool> {
    const REPLACE_DIR_XATTR: &str = "trusted.overlay.opaque";
    match extattr::lgetxattr(path, REPLACE_DIR_XATTR) {
        Ok(value) => Ok(String::from_utf8_lossy(&value) == "y"),
        Err(e) if e.0 == libc::ENODATA => Ok(false),
        Err(e) => Err(e).with_context(|| format!("read {REPLACE_DIR_XATTR} of {}", path.display())),
    }
}

/// Synchronize `/data/adb/metamodule` symlink with the active mount mode.
///
/// In `Nomount` mode, `/data/adb/ksu/nomount_meta` holds `module.prop` (`metamodule=1`)
/// and `/data/adb/metamodule` points to it unless an external NoMount module owns injection.
/// In `Metamodule` mode, any symlink pointing to `nomount_meta` is removed and restored
/// to an external metamodule in `/data/adb/modules/*` if one exists.
pub fn sync_metamodule_symlink() -> Result<()> {
    let mode = read_mount_mode()?;
    let meta_link = Path::new(defs::METAMODULE_DIR.trim_end_matches('/'));
    let nomount_meta = Path::new(defs::NOMOUNT_META_DIR);

    match mode {
        MountMode::Nomount => {
            if nomount::installed_driver_module().is_some() {
                if let Ok(target) = fs::read_link(meta_link)
                    && metamodule::is_builtin_nomount_path(&target)
                {
                    metamodule::remove_symlink()?;
                }
                if !meta_link.exists()
                    && !meta_link.is_symlink()
                    && let Some(ext) = metamodule::find_external_metamodule_path()
                {
                    metamodule::ensure_symlink(&ext)?;
                }
                return Ok(());
            }
            fs::create_dir_all(nomount_meta).context("create nomount_meta dir")?;
            let prop_content = format!(
                "id={}\nname=UranXSU Built-in NoMount\nversion=v2.3.1\nversionCode=23100\nauthor=UranXSU / maxsteeel\ndescription=Built-in kernel VFS module mounting via NoMount\nmetamodule=1\n",
                defs::NOMOUNT_META_ID
            );
            write_atomic(&nomount_meta.join("module.prop"), prop_content.as_bytes())?;

            let metainstall_content =
                "#!/system/bin/sh\nexport KSU_HAS_METAMODULE=true\ninstall_module\n";
            let metainstall_path = nomount_meta.join(defs::METAMODULE_METAINSTALL_SCRIPT);
            write_atomic(&metainstall_path, metainstall_content.as_bytes())?;
            #[cfg(unix)]
            {
                use std::os::unix::fs::PermissionsExt;
                let _ = fs::set_permissions(&metainstall_path, fs::Permissions::from_mode(0o755));
            }

            let points_to_nomount_meta = fs::read_link(meta_link)
                .ok()
                .is_some_and(|target| target == nomount_meta);
            if !points_to_nomount_meta {
                metamodule::ensure_symlink(nomount_meta)?;
            }
        }
        MountMode::Metamodule => {
            if let Ok(target) = fs::read_link(meta_link)
                && metamodule::is_builtin_nomount_path(&target)
            {
                metamodule::remove_symlink()?;
            }
            if !meta_link.exists()
                && !meta_link.is_symlink()
                && let Some(ext) = metamodule::find_external_metamodule_path()
            {
                metamodule::ensure_symlink(&ext)?;
            }
        }
    }

    Ok(())
}

fn external_metamodule_state() -> (Option<String>, bool) {
    let Some(path) = metamodule::find_external_metamodule_path() else {
        return (None, false);
    };
    let enabled =
        !path.join(defs::DISABLE_FILE_NAME).exists() && !path.join(defs::REMOVE_FILE_NAME).exists();
    let id = path
        .file_name()
        .and_then(|name| name.to_str())
        .map(ToString::to_string);
    (id, enabled)
}

fn nomount_meta_emulated() -> bool {
    let meta_link = Path::new(defs::METAMODULE_DIR.trim_end_matches('/'));
    fs::read_link(meta_link)
        .ok()
        .is_some_and(|target| metamodule::is_builtin_nomount_path(&target))
}

fn read_runtime() -> Option<RuntimeRecord> {
    let bytes = fs::read(NOMOUNT_RUNTIME_PATH).ok()?;
    serde_json::from_slice(&bytes).ok()
}

fn write_runtime(record: &RuntimeRecord) -> Result<()> {
    let json = serde_json::to_vec_pretty(record)?;
    write_atomic(Path::new(NOMOUNT_RUNTIME_PATH), &json)
}

pub fn record_ui_warning(boot_id: &str, generation: u64, message: &str) {
    if let Some(mut record) = read_runtime()
        && record.boot_id == boot_id
        && record.generation == generation
        && record.provider.as_deref() == Some("nomount")
    {
        record.warning = Some(message.to_string());
        record.warning_code = Some("nomount_ui_unconfirmed".to_string());
        let _ = write_runtime(&record);
    }
}

fn run_metamodule() -> Result<(Provider, usize)> {
    let (ext_id, ext_enabled) = external_metamodule_state();
    if ext_id.is_none() || !ext_enabled {
        return Ok((Provider::None, 0));
    }
    metamodule::exec_mount_script(defs::MODULE_DIR)?;
    Ok((Provider::Metamodule, 0))
}

pub fn mount_selected_provider() -> Result<()> {
    if utils::has_magisk() || utils::is_safe_mode() {
        return Ok(());
    }
    if let Err(e) = utils::switch_mnt_ns(1) {
        warn!("mount_backend: switch_mnt_ns(1) failed: {e:#}");
    }
    crate::android::ksucalls::ensure_uapi_version_matched()?;
    nomount::preserve_legacy_load_guard()
        .context("mount_backend: unfinished NoMount load guard check failed")?;
    let _ = sync_metamodule_symlink();

    let mode = read_mount_mode()?;
    let epoch = startup_epoch::current_or_create()?;
    let boot_id = epoch.boot_id.clone();

    if mode == MountMode::Metamodule {
        let (provider, count) = run_metamodule()?;
        let _ = write_runtime(&RuntimeRecord {
            boot_id,
            generation: epoch.generation,
            provider: Some(provider.as_str().to_string()),
            result: if provider == Provider::Metamodule {
                "mounted".to_string()
            } else {
                "noop".to_string()
            },
            target_count: Some(count),
            error: None,
            warning: None,
            warning_code: None,
        });
        return Ok(());
    }

    // Mode == Nomount
    if let Some(owner) = nomount::installed_driver_module() {
        warn!("nomount: external module {owner} owns NoMount injection; deferring");
        metamodule::exec_mount_script(defs::MODULE_DIR)?;
        return Ok(());
    }

    let mut warning = None;
    let mut warning_code = None;
    let mut fallback_to_metamodule = false;

    if let Err(error) = nomount::ensure_driver() {
        let note = format!("NoMount driver could not be prepared ({error:#})");
        warn!("mount_backend: {note}");
        warning = Some(note);
        warning_code = Some("nomount_driver_unavailable".to_string());
        fallback_to_metamodule = true;
    }

    if !fallback_to_metamodule {
        match mount_ui::previous(&boot_id) {
            mount_ui::Previous::Failed(note) => {
                warning = Some(note);
                warning_code = Some("nomount_ui_fallback".to_string());
                fallback_to_metamodule = true;
            }
            mount_ui::Previous::Inconclusive(note) => {
                mount_ui::clear();
                mount_ui::note(&note);
            }
            mount_ui::Previous::None => {}
        }
    }

    let inflight = Path::new(defs::MOUNT_INFLIGHT);
    if !fallback_to_metamodule
        && let Some(record) = mount_guard::read(inflight)
        && mount_guard::died(inflight)
        && record.provider == "nomount"
    {
        let note = format!(
            "the {} never finished, so this boot skips NoMount",
            record.describe()
        );
        warn!("mount_backend: {note}");
        warning = Some(note);
        warning_code = Some("mount_step_interrupted".to_string());
        fallback_to_metamodule = true;
    }

    if fallback_to_metamodule {
        let (provider, count) = run_metamodule().unwrap_or((Provider::None, 0));
        let _ = write_runtime(&RuntimeRecord {
            boot_id,
            generation: epoch.generation,
            provider: Some(provider.as_str().to_string()),
            result: "fallback".to_string(),
            target_count: Some(count),
            error: None,
            warning,
            warning_code,
        });
        return Ok(());
    }

    let lock = MountLock::acquire()?;
    let _ = write_runtime(&RuntimeRecord {
        boot_id: boot_id.clone(),
        generation: epoch.generation,
        provider: Some("nomount".to_string()),
        result: "mounting".to_string(),
        target_count: None,
        error: None,
        warning: None,
        warning_code: None,
    });

    if let Err(e) = mount_guard::begin(
        inflight,
        mount_guard::Stage::Inject,
        "nomount",
        "mode=nomount",
        &boot_id,
        epoch.generation,
    ) {
        warn!("mount_backend: failed to write inflight record: {e:#}");
    }

    if mount_capture::enabled().is_some() {
        mount_capture::spawn(lock.file.as_raw_fd());
    }
    mount_ui::arm(&boot_id, epoch.generation, lock.file.as_raw_fd());

    match nomount::apply_current_plan() {
        Ok(res) => {
            for w in &res.warnings {
                warn!("nomount: {w}");
            }
            let _ = write_runtime(&RuntimeRecord {
                boot_id,
                generation: epoch.generation,
                provider: Some("nomount".to_string()),
                result: if res.applied == 0 {
                    "noop".to_string()
                } else {
                    "mounted".to_string()
                },
                target_count: Some(res.applied),
                error: None,
                warning: res.warnings.first().cloned(),
                warning_code: res
                    .warnings
                    .first()
                    .map(|_| "nomount_plan_warning".to_string()),
            });
            info!(
                "nomount: applied {} rules ({} skipped)",
                res.applied, res.skipped
            );
            Ok(())
        }
        Err(error) => {
            mount_ui::clear();
            let err_str = format!("{error:#}");
            warn!("nomount: rule application failed: {err_str}");
            let (provider, count) = run_metamodule().unwrap_or((Provider::None, 0));
            let _ = write_runtime(&RuntimeRecord {
                boot_id,
                generation: epoch.generation,
                provider: Some(provider.as_str().to_string()),
                result: "failed".to_string(),
                target_count: Some(count),
                error: Some(err_str),
                warning: Some("NoMount failed during boot".to_string()),
                warning_code: Some("nomount_inject_failed".to_string()),
            });
            Err(error)
        }
    }
}

pub fn print_status(json: bool) -> Result<()> {
    let (metamodule_id, metamodule_enabled) = external_metamodule_state();
    let mode = read_mount_mode().ok();
    let emulated_meta = nomount_meta_emulated();
    let nomount_assets_available = !assets::list_supported_nomount_kmi().is_empty();
    let next_provider = mode.map(|m| match m {
        MountMode::Nomount => Provider::Nomount,
        MountMode::Metamodule => {
            if metamodule_id.is_some() && metamodule_enabled {
                Provider::Metamodule
            } else {
                Provider::None
            }
        }
    });

    let boot_id = Some(mount_guard::current_boot_id()).filter(|s| !s.is_empty());
    let runtime = read_runtime();
    let (boot_provider, boot_result, target_count, error, boot_warning, boot_warning_code) =
        match (&runtime, &boot_id) {
            (Some(r), Some(cur)) if &r.boot_id == cur => (
                r.provider.clone(),
                r.result.clone(),
                r.target_count,
                r.error.clone(),
                r.warning.clone(),
                r.warning_code.clone(),
            ),
            _ => (None, "unknown".to_string(), None, None, None, None),
        };

    let stdout = std::io::stdout();
    let mut out = stdout.lock();
    if json {
        writeln!(
            out,
            "{}",
            json!({
                "schema_version": 2,
                "configured_mode": mode.map(MountMode::as_str),
                "next_provider": next_provider.map(Provider::as_str),
                "metamodule_id": metamodule_id,
                "metamodule_enabled": metamodule_enabled,
                "nomount_meta_emulated": emulated_meta,
                "nomount_assets_available": nomount_assets_available,
                "boot_id": boot_id,
                "boot_provider": boot_provider,
                "boot_result": boot_result,
                "target_count": target_count,
                "boot_warning": boot_warning,
                "boot_warning_code": boot_warning_code,
                "error": error,
            })
        )?;
    } else {
        writeln!(out, "schema_version=2")?;
        writeln!(
            out,
            "configured_mode={}",
            mode.map_or("", MountMode::as_str)
        )?;
        writeln!(
            out,
            "next_provider={}",
            next_provider.map_or("", Provider::as_str)
        )?;
        writeln!(
            out,
            "metamodule_id={}",
            metamodule_id.as_deref().unwrap_or("")
        )?;
        writeln!(out, "metamodule_enabled={metamodule_enabled}")?;
        writeln!(out, "nomount_meta_emulated={emulated_meta}")?;
        writeln!(out, "nomount_assets_available={nomount_assets_available}")?;
        writeln!(
            out,
            "boot_provider={}",
            boot_provider.as_deref().unwrap_or("")
        )?;
        writeln!(out, "boot_result={boot_result}")?;
        writeln!(
            out,
            "target_count={}",
            target_count.map_or_else(String::new, |c| c.to_string())
        )?;
        writeln!(
            out,
            "boot_warning={}",
            boot_warning.as_deref().unwrap_or("")
        )?;
        writeln!(out, "error={}", error.as_deref().unwrap_or(""))?;
    }
    out.flush()?;
    Ok(())
}

pub fn set_mode(mode: &str) -> Result<()> {
    let Some(parsed) = MountMode::parse(mode) else {
        bail!("invalid mount mode {mode:?}; expected nomount or metamodule");
    };
    if parsed == MountMode::Nomount {
        utils::ensure_dir_exists(defs::MODULE_DIR)?;
    }
    write_mount_mode(parsed)?;
    sync_metamodule_symlink()?;
    if parsed == MountMode::Nomount {
        nomount::forget_inflight()?;
    }
    Ok(())
}
