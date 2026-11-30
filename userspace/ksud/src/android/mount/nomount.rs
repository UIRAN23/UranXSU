use std::{
    collections::HashMap,
    fs::{self, Permissions, create_dir_all, set_permissions},
    os::unix::fs::PermissionsExt,
    path::{Path, PathBuf},
    process::Command,
};

use anyhow::{Context, Result, bail};
use log::{info, warn};
use serde::{Deserialize, Serialize};

use crate::{
    android::{
        debug,
        module::{self, metamodule},
        mount::{
            self,
            config::{MountConfig, MountMode, NoMountConfig},
        },
        utils,
    },
    assets, defs,
};

const NOMOUNT_MODULE_PROP: &str = "\
id=nomount
metamodule=true
name=NoMount
version=v2.3.1
versionCode=231
author=maxsteeel
description=A metamodule that replaces OverlayFS/MagicMount with VFS path redirection.
";

const NOMOUNT_METAINSTALL_SH: &str = r#"ui_print "- Using NoMount metainstall"
install_module
ui_print "- Installation complete"

metamodule_hot_install() {
	if [ ! "$KSU" = true ]; then
		return
	fi
	if [ -z "$MODID" ]; then
		return
	fi
	MODDIR_INTERNAL="/data/adb/modules/$MODID"
	MODPATH_INTERNAL="/data/adb/modules_update/$MODID"
	if [ ! -d "$MODDIR_INTERNAL" ] || [ ! -d "$MODPATH_INTERNAL" ]; then
		return
	fi
	busybox rm -rf "$MODDIR_INTERNAL"
	busybox mv "$MODPATH_INTERNAL" "$MODDIR_INTERNAL"
	if [ -n "$MODULE_HOT_RUN_SCRIPT" ]; then
		[ -f "$MODDIR_INTERNAL/$MODULE_HOT_RUN_SCRIPT" ] && sh "$MODDIR_INTERNAL/$MODULE_HOT_RUN_SCRIPT"
	fi
	mkdir -p "$MODPATH_INTERNAL"
	cat "$MODDIR_INTERNAL/module.prop" > "$MODPATH_INTERNAL/module.prop"
	( sleep 3 ; rm -rf "$MODDIR_INTERNAL/update" "$MODPATH_INTERNAL" ) &
	ui_print "- Module hot install requested!"
	ui_print "- Refresh module page after installation!"
	ui_print "- No need to reboot!"
}

if [ "$KSU_HAS_HOT_INSTALL" != true ] && [ "$MODULE_HOT_INSTALL_REQUEST" = true ]; then
	metamodule_hot_install
fi
"#;

const NOMOUNT_METAMOUNT_SH: &str = "\
#!/system/bin/sh
exec /data/adb/ksud mount nomount mount-all
";

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct NoMountExclusionEntry {
    pub uid: String,
    #[serde(default)]
    pub pkg: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct NoMountModuleInfo {
    pub id: String,
    pub name: String,
    pub enabled: bool,
    pub skipped: bool,
    pub injected_files: usize,
    #[serde(default)]
    pub partitions: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct NoMountStatus {
    pub driver_ready: bool,
    pub driver_version: String,
    pub active_kmi: String,
    pub detected_kmi: String,
    pub available_kmis: Vec<String>,
    pub rule_count: usize,
    pub uid_count: usize,
    pub block_isolated: bool,
    pub bootloop_disabled: bool,
    pub config: NoMountConfig,
    pub exclusions: Vec<NoMountExclusionEntry>,
    pub modules: Vec<NoMountModuleInfo>,
}

fn nm_bin_path() -> PathBuf {
    Path::new(defs::NOMOUNT_RUNTIME_DIR).join("bin/nm")
}

fn boot_semaphore_path() -> PathBuf {
    Path::new(defs::NOMOUNT_DATA_DIR).join(".booting")
}

fn disable_flag_path() -> PathBuf {
    Path::new(defs::NOMOUNT_DATA_DIR).join("disable")
}

fn dump_rules_flag_path() -> PathBuf {
    Path::new(defs::NOMOUNT_DATA_DIR).join("dump_rules")
}

fn exclusion_list_path() -> PathBuf {
    Path::new(defs::NOMOUNT_DATA_DIR).join(".exclusion_list.json")
}

fn block_isolated_flag_path() -> PathBuf {
    Path::new(defs::NOMOUNT_DATA_DIR).join(".block_isolated_uids")
}

fn active_kmi_marker_path() -> PathBuf {
    Path::new(defs::NOMOUNT_RUNTIME_DIR).join(".active_kmi")
}

pub fn is_runtime_symlink_target(path: &Path) -> bool {
    let runtime = defs::NOMOUNT_RUNTIME_DIR.trim_end_matches('/');
    path.to_string_lossy().trim_end_matches('/') == runtime
}

pub fn ensure_runtime_staged() -> Result<()> {
    let runtime_dir = Path::new(defs::NOMOUNT_RUNTIME_DIR);
    let bin_dir = runtime_dir.join("bin");
    create_dir_all(&bin_dir).context("create NoMount runtime dir")?;
    create_dir_all(defs::NOMOUNT_DATA_DIR).context("create NoMount data dir")?;
    let _ = set_permissions(runtime_dir, Permissions::from_mode(0o755));
    let _ = set_permissions(&bin_dir, Permissions::from_mode(0o755));

    let prop_path = runtime_dir.join("module.prop");
    fs::write(&prop_path, NOMOUNT_MODULE_PROP).context("write NoMount module.prop")?;
    let _ = set_permissions(&prop_path, Permissions::from_mode(0o644));

    let metainstall_path = runtime_dir.join(defs::METAMODULE_METAINSTALL_SCRIPT);
    fs::write(&metainstall_path, NOMOUNT_METAINSTALL_SH).context("write NoMount metainstall.sh")?;
    let _ = set_permissions(&metainstall_path, Permissions::from_mode(0o755));

    let metamount_path = runtime_dir.join(defs::METAMODULE_MOUNT_SCRIPT);
    fs::write(&metamount_path, NOMOUNT_METAMOUNT_SH).context("write NoMount metamount.sh")?;
    let _ = set_permissions(&metamount_path, Permissions::from_mode(0o755));

    if let Ok(nm_bytes) = assets::get_asset("nm") {
        let nm_path = nm_bin_path();
        let needs_write =
            fs::metadata(&nm_path).map_or(true, |m| m.len() as usize != nm_bytes.len());
        if needs_write {
            let _ = fs::remove_file(&nm_path);
            fs::write(&nm_path, &nm_bytes).context("extract embedded nm binary")?;
        }
        set_permissions(&nm_path, Permissions::from_mode(0o755))?;

        let bin_link = Path::new(defs::BINARY_DIR).join("nm");
        let _ = create_dir_all(defs::BINARY_DIR);
        let _ = fs::remove_file(&bin_link);
        let _ = std::os::unix::fs::symlink(&nm_path, &bin_link);
    }

    Ok(())
}

pub fn reconcile_metamodule_symlink(mode: MountMode) -> Result<()> {
    let symlink_path = Path::new(defs::METAMODULE_DIR.trim_end_matches('/'));
    let runtime_dir = Path::new(defs::NOMOUNT_RUNTIME_DIR.trim_end_matches('/'));
    let current_target = fs::read_link(symlink_path).ok();
    let points_to_uranxsu_nomount = current_target
        .as_deref()
        .is_some_and(is_runtime_symlink_target);

    match mode {
        MountMode::NoMount => {
            ensure_runtime_staged()?;
            // Point /data/adb/metamodule -> /data/adb/ksu/nomount when no symlink exists,
            // when it is broken, or when switching explicitly to built-in NoMount.
            if !points_to_uranxsu_nomount {
                if symlink_path.is_symlink() {
                    let _ = fs::remove_file(symlink_path);
                } else if symlink_path.exists() {
                    // Never delete a real user directory; only replace symlinks.
                    warn!(
                        "{} is not a symlink; refusing to replace",
                        symlink_path.display()
                    );
                    return Ok(());
                }
                std::os::unix::fs::symlink(runtime_dir, symlink_path).with_context(|| {
                    format!(
                        "symlink {} -> {}",
                        symlink_path.display(),
                        runtime_dir.display()
                    )
                })?;
            }
        }
        MountMode::Metamodule => {
            if points_to_uranxsu_nomount {
                let _ = fs::remove_file(symlink_path);
            }
            if !symlink_path.is_symlink()
                && !symlink_path.exists()
                && let Some(ext) = metamodule::find_external_metamodule()
            {
                let _ = std::os::unix::fs::symlink(&ext.path, symlink_path);
            }
        }
        MountMode::Disabled => {
            if points_to_uranxsu_nomount {
                let _ = fs::remove_file(symlink_path);
            }
        }
    }

    Ok(())
}

fn run_nm(args: &[&str]) -> Result<String> {
    let nm = nm_bin_path();
    if !nm.exists() {
        ensure_runtime_staged()?;
    }
    let output = Command::new(&nm)
        .args(args)
        .output()
        .with_context(|| format!("execute {} {}", nm.display(), args.join(" ")))?;
    let stdout = String::from_utf8_lossy(&output.stdout).trim().to_string();
    let stderr = String::from_utf8_lossy(&output.stderr).trim().to_string();
    if !output.status.success() {
        bail!(
            "nm {} failed (code {:?}): {} {}",
            args.join(" "),
            output.status.code(),
            stdout,
            stderr
        );
    }
    Ok(stdout)
}

const NOMOUNT_MAGIC_SIG: u64 = 0x004E_4F4D_4F55_4E54;
const NM_CMD_GET_VERSION: u32 = 1;
const NM_CMD_ADD_UID: u32 = 4;
const NM_CMD_DEL_UID: u32 = 5;
const NM_CMD_CLEAR_ALL: u32 = 6;
const NM_CMD_CLEAR_RULES: u32 = 7;
const NM_CMD_CLEAR_UIDS: u32 = 8;
const NM_CMD_GET_LIST: u32 = 9;
const NM_CMD_GET_UIDS: u32 = 10;
const NM_CMD_BLOCK_ISOLATED_UIDS: u32 = 11;
const NM_CMD_GET_ISOLATED_STATE: u32 = 12;

const NM_FLAG_IS_DIR: u32 = 1 << 0;
const NM_FLAG_VIRTUAL_DIR: u32 = 1 << 1;
const NM_FLAG_WHITEOUT: u32 = 1 << 2;
const NM_FLAG_OPAQUE: u32 = 1 << 3;

#[repr(C, align(4096))]
struct AlignedNmPayload(NmPayload);

#[repr(C, packed)]
struct NmPayload {
    magic: u64,
    cmd: u32,
    target_uid: u32,
    status: i32,
    arg1: u32,
    data_size: u32,
    buffer: [u8; 4068],
}

#[repr(C, packed)]
#[derive(Clone, Copy)]
struct NmRuleHdr {
    flags: u32,
    uid: u32,
    uid_end: u32,
    deny_start: u32,
    deny_end: u32,
    v_len: u16,
    r_len: u16,
}

const _: () = assert!(std::mem::size_of::<NmPayload>() == 4096);
const _: () = assert!(std::mem::size_of::<NmRuleHdr>() == 24);

#[derive(Debug, Clone)]
pub struct NoMountRuleEntry {
    pub vpath: String,
    pub real_path: String,
    pub flags: u32,
    pub uid: u32,
    pub uid_end: u32,
    pub deny_start: u32,
    pub deny_end: u32,
}

fn alloc_nm_payload(cmd: u32) -> Box<AlignedNmPayload> {
    Box::new(AlignedNmPayload(NmPayload {
        magic: NOMOUNT_MAGIC_SIG,
        cmd,
        target_uid: 0,
        status: i32::MIN,
        arg1: 0,
        data_size: 0,
        buffer: [0u8; 4068],
    }))
}

fn nm_send_payload(payload: &mut AlignedNmPayload) -> std::result::Result<(), i32> {
    payload.0.magic = NOMOUNT_MAGIC_SIG;
    payload.0.status = i32::MIN;
    let ptr: libc::c_ulong = std::ptr::addr_of_mut!(payload.0) as usize as libc::c_ulong;
    let ret = unsafe {
        libc::syscall(
            libc::SYS_add_key,
            c"nomount".as_ptr(),
            c"trigger".as_ptr(),
            std::ptr::addr_of!(ptr),
            std::mem::size_of::<libc::c_ulong>(),
            -1isize,
        )
    };
    let status = payload.0.status;
    if status == i32::MIN {
        if ret < 0 {
            let err = std::io::Error::last_os_error()
                .raw_os_error()
                .unwrap_or(libc::EIO);
            return Err(err);
        }
        return Err(libc::EIO);
    }
    if status < 0 {
        return Err(-status);
    }
    Ok(())
}

fn nm_simple_cmd(cmd: u32, target_uid: u32, arg1: u32) -> Result<()> {
    let mut payload = alloc_nm_payload(cmd);
    payload.0.target_uid = target_uid;
    payload.0.arg1 = arg1;
    nm_send_payload(&mut payload)
        .map_err(|errno| anyhow::anyhow!("nomount cmd {cmd} failed: errno {errno}"))
}

fn nm_list_rules() -> Result<Vec<NoMountRuleEntry>> {
    let mut payload = alloc_nm_payload(NM_CMD_GET_LIST);
    let mut rules = Vec::new();
    let hdr_size = std::mem::size_of::<NmRuleHdr>();

    loop {
        nm_send_payload(&mut payload)
            .map_err(|errno| anyhow::anyhow!("nomount rule list failed: errno {errno}"))?;
        let data_len = (payload.0.data_size as usize).min(payload.0.buffer.len());
        if data_len == 0 {
            break;
        }

        let mut pos = 0usize;
        while pos + hdr_size <= data_len {
            let hdr = unsafe {
                std::ptr::read_unaligned(payload.0.buffer[pos..].as_ptr().cast::<NmRuleHdr>())
            };
            pos += hdr_size;
            let v_len = usize::from(hdr.v_len);
            let r_len = usize::from(hdr.r_len);
            if pos + v_len + r_len > data_len {
                break;
            }
            let vpath = String::from_utf8_lossy(&payload.0.buffer[pos..pos + v_len])
                .trim_end_matches('\0')
                .to_string();
            pos += v_len;
            let real_path = String::from_utf8_lossy(&payload.0.buffer[pos..pos + r_len])
                .trim_end_matches('\0')
                .to_string();
            pos += r_len;

            rules.push(NoMountRuleEntry {
                vpath,
                real_path,
                flags: hdr.flags,
                uid: hdr.uid,
                uid_end: hdr.uid_end,
                deny_start: hdr.deny_start,
                deny_end: hdr.deny_end,
            });
        }

        if payload.0.arg1 == u32::MAX {
            break;
        }
    }

    Ok(rules)
}

fn nm_count_rules() -> Result<usize> {
    let mut payload = alloc_nm_payload(NM_CMD_GET_LIST);
    let mut count = 0usize;
    let hdr_size = std::mem::size_of::<NmRuleHdr>();

    loop {
        nm_send_payload(&mut payload)
            .map_err(|errno| anyhow::anyhow!("nomount rule count failed: errno {errno}"))?;
        let data_len = (payload.0.data_size as usize).min(payload.0.buffer.len());
        if data_len == 0 {
            break;
        }

        let mut pos = 0usize;
        while pos + hdr_size <= data_len {
            let hdr = unsafe {
                std::ptr::read_unaligned(payload.0.buffer[pos..].as_ptr().cast::<NmRuleHdr>())
            };
            pos += hdr_size;
            let v_len = usize::from(hdr.v_len);
            let r_len = usize::from(hdr.r_len);
            if pos + v_len + r_len > data_len {
                break;
            }
            pos += v_len + r_len;
            count += 1;
        }

        if payload.0.arg1 == u32::MAX {
            break;
        }
    }

    Ok(count)
}

fn nm_get_uids() -> Result<Vec<u32>> {
    let mut payload = alloc_nm_payload(NM_CMD_GET_UIDS);
    let mut uids = Vec::new();
    let u32_size = std::mem::size_of::<u32>();

    loop {
        nm_send_payload(&mut payload)
            .map_err(|errno| anyhow::anyhow!("nomount uid list failed: errno {errno}"))?;
        let data_len = (payload.0.data_size as usize).min(payload.0.buffer.len());
        if data_len == 0 {
            break;
        }

        let mut pos = 0usize;
        while pos + u32_size <= data_len {
            let uid = u32::from_ne_bytes(
                payload.0.buffer[pos..pos + u32_size]
                    .try_into()
                    .unwrap_or([0u8; 4]),
            );
            uids.push(uid);
            pos += u32_size;
        }

        if payload.0.arg1 == u32::MAX {
            break;
        }
    }

    Ok(uids)
}

fn nm_get_isolated_state() -> Result<bool> {
    let mut payload = alloc_nm_payload(NM_CMD_GET_ISOLATED_STATE);
    nm_send_payload(&mut payload)
        .map_err(|errno| anyhow::anyhow!("nomount isolated state failed: errno {errno}"))?;
    let data_len = (payload.0.data_size as usize).min(payload.0.buffer.len());
    Ok(data_len > 0 && payload.0.buffer[0] == b'1')
}

pub fn query_driver_version() -> Option<String> {
    let mut payload = alloc_nm_payload(NM_CMD_GET_VERSION);
    if nm_send_payload(&mut payload).is_err() {
        return None;
    }
    let data_len = (payload.0.data_size as usize).min(payload.0.buffer.len());
    if data_len == 0 {
        return None;
    }
    let version = String::from_utf8_lossy(&payload.0.buffer[..data_len])
        .trim_end_matches('\0')
        .trim()
        .to_string();
    (!version.is_empty()).then_some(version)
}

pub fn query_health_summary() -> (bool, String, usize) {
    let Some(driver_version) = query_driver_version() else {
        return (false, String::new(), 0);
    };
    let rule_count = nm_count_rules().unwrap_or(0);
    (true, driver_version, rule_count)
}

fn match_release_to_kmi(rel: &str, available: &[String]) -> Option<String> {
    for kmi in available {
        if let Some((os, kver)) = kmi.split_once('-') {
            let prefix = format!("{kver}.");
            let needle = format!("-{os}-");
            if rel.starts_with(&prefix) && rel.contains(&needle) {
                return Some(kmi.clone());
            }
        }
    }
    if rel.contains("android") {
        return None;
    }
    let mut matched: Option<String> = None;
    let mut count = 0usize;
    for kmi in available {
        if let Some((_, kver)) = kmi.split_once('-') {
            let prefix = format!("{kver}.");
            if let Some(rest) = rel.strip_prefix(&prefix) {
                let patch = rest.split('-').next().unwrap_or("");
                if !patch.is_empty() && patch.bytes().all(|b| b.is_ascii_digit()) {
                    matched = Some(kmi.clone());
                    count += 1;
                }
            }
        }
    }
    if count == 1 { matched } else { None }
}

fn resolve_nomount_kmi(override_kmi: &str, available: &[String]) -> Result<String> {
    let trimmed = override_kmi.trim();
    if !trimmed.is_empty() && available.iter().any(|k| k == trimmed) {
        return Ok(trimmed.to_string());
    }
    let uname = rustix::system::uname();
    let rel = uname.release().to_string_lossy();
    if let Some(kmi) = match_release_to_kmi(&rel, available) {
        return Ok(kmi);
    }
    if let Ok(kmi) = crate::boot_patch::get_current_kmi()
        && available.iter().any(|k| k == &kmi)
    {
        return Ok(kmi);
    }
    bail!("No matching embedded nomount.ko for kernel '{rel}'")
}

fn load_ko_via_susfs_insmod(ko_path: &Path) -> Result<()> {
    let insmod_bytes = assets::get_asset("susfs_insmod")?;
    let insmod_path = Path::new(defs::NOMOUNT_RUNTIME_DIR).join("susfs_insmod");
    let _ = fs::remove_file(&insmod_path);
    fs::write(&insmod_path, &insmod_bytes)?;
    set_permissions(&insmod_path, Permissions::from_mode(0o700))?;

    let prev_kptr = fs::read_to_string("/proc/sys/kernel/kptr_restrict")
        .ok()
        .map(|s| s.trim().to_string());
    if prev_kptr.as_deref() != Some("0") {
        let _ = fs::write("/proc/sys/kernel/kptr_restrict", "0\n");
    }

    let status = Command::new(&insmod_path).arg(ko_path).status();

    if let Some(prev) = prev_kptr
        && prev != "0"
    {
        let _ = fs::write("/proc/sys/kernel/kptr_restrict", format!("{prev}\n"));
    }
    let _ = fs::remove_file(&insmod_path);

    let status = status.context("run susfs_insmod for nomount.ko")?;
    if !status.success() {
        bail!("susfs_insmod exited with status {:?}", status.code());
    }
    Ok(())
}

pub fn ensure_driver_loaded(kmi_override: Option<&str>) -> Result<()> {
    ensure_runtime_staged()?;
    if query_driver_version().is_some() {
        return Ok(());
    }

    let config = MountConfig::load_or_default();
    let available = assets::list_supported_nomount_kmi();
    if available.is_empty() {
        bail!("No embedded nomount.ko available for this architecture");
    }

    let effective_override = kmi_override.unwrap_or(&config.nomount.kmi_override);
    let kmi = resolve_nomount_kmi(effective_override, &available)?;
    let ko_asset = format!("{kmi}_nomount.ko");
    let ko_bytes = assets::get_asset(&ko_asset)
        .with_context(|| format!("missing embedded asset {ko_asset}"))?;

    let ko_path = Path::new(defs::NOMOUNT_RUNTIME_DIR).join("nomount.ko");
    let _ = fs::remove_file(&ko_path);
    fs::write(&ko_path, &ko_bytes).context("extract nomount.ko")?;
    set_permissions(&ko_path, Permissions::from_mode(0o600))?;

    let insmod_res = debug::insmod(&ko_path, &[]);
    if let Err(e) = insmod_res {
        warn!("ksud insmod for nomount.ko failed ({e:#}); trying fallback loader");
        let _ = Command::new("rmmod").arg("nomount").status();
        load_ko_via_susfs_insmod(&ko_path)?;
    }

    let _ = fs::remove_file(&ko_path);

    let Some(driver_version) = query_driver_version() else {
        bail!("nomount.ko loaded but NoMount driver API did not respond");
    };

    let _ = fs::write(active_kmi_marker_path(), format!("{kmi}\n"));
    crate::android::init_event::write_component_marker(
        defs::NOMOUNT_LOADED_HASH_PATH,
        defs::NOMOUNT_HASH,
        &driver_version.to_string(),
    );
    info!("Built-in NoMount driver loaded ({kmi})");
    Ok(())
}

fn bootloop_check() -> bool {
    let config = MountConfig::load_or_default();
    if !config.nomount.bootloop_guard {
        return true;
    }

    let _ = create_dir_all(defs::NOMOUNT_DATA_DIR);
    let sem_path = boot_semaphore_path();
    let current = fs::read_to_string("/proc/sys/kernel/random/boot_id")
        .ok()
        .map(|s| s.trim().to_string())
        .filter(|s| !s.is_empty())
        .unwrap_or_else(|| "fallback".to_string());

    if let Ok(prev) = fs::read_to_string(&sem_path) {
        let prev = prev.trim();
        if !prev.is_empty() && prev != current {
            warn!("NoMount bootloop detected (prev={prev}, current={current}); disabling NoMount");
            let _ = fs::write(disable_flag_path(), "");
            let _ = fs::remove_file(&sem_path);
            return false;
        }
    } else {
        let _ = fs::write(&sem_path, format!("{current}\n"));
    }

    true
}

pub fn on_post_fs_data_early() {
    if utils::is_safe_mode() {
        return;
    }
    let config = MountConfig::load_or_default();
    if let Err(e) = reconcile_metamodule_symlink(config.mode) {
        warn!("reconcile metamodule symlink failed: {e:#}");
    }
    if config.mode != MountMode::NoMount {
        return;
    }
    if disable_flag_path().exists() {
        warn!("NoMount disabled via /data/adb/nomount/disable");
        return;
    }
    if !bootloop_check() {
        return;
    }
    if config.nomount.auto_load_lkm
        && let Err(e) = ensure_driver_loaded(None)
    {
        warn!("NoMount early driver load failed: {e:#}");
    }
}

pub fn mount_all_modules() -> Result<()> {
    if utils::is_safe_mode() {
        return Ok(());
    }
    let config = MountConfig::load_or_default();
    ensure_runtime_staged()?;
    if disable_flag_path().exists() {
        warn!("NoMount is disabled by bootloop guard; skipping mount");
        return Ok(());
    }
    if !bootloop_check() {
        return Ok(());
    }
    if config.nomount.auto_load_lkm {
        ensure_driver_loaded(None)?;
    } else if query_driver_version().is_none() {
        bail!("NoMount driver is not loaded and auto_load_lkm is disabled");
    }

    let modules_dir = Path::new(defs::MODULE_DIR);
    if !modules_dir.is_dir() {
        return Ok(());
    }

    let mut entries: Vec<PathBuf> = fs::read_dir(modules_dir)?
        .flatten()
        .map(|e| e.path())
        .filter(|p| p.is_dir())
        .collect();
    entries.sort();

    let mut injected = 0usize;
    for mod_path in entries {
        let Some(mod_id) = mod_path.file_name().and_then(|s| s.to_str()) else {
            continue;
        };
        if mod_id == "nomount" || mod_id.contains("tricky") || mod_id.contains("playintegrity") {
            continue;
        }
        if mod_path.join(defs::DISABLE_FILE_NAME).exists()
            || mod_path.join(defs::REMOVE_FILE_NAME).exists()
            || mod_path.join("skip_mount").exists()
            || config.nomount.skipped_modules.iter().any(|s| s == mod_id)
        {
            continue;
        }
        let props = module::read_module_prop(&mod_path).unwrap_or_default();
        if metamodule::is_metamodule(&props) {
            continue;
        }
        if !mount::has_mountable_partitions(&mod_path) {
            continue;
        }
        let path_str = mod_path.to_string_lossy();
        match run_nm(&["module", "load", &path_str]) {
            Ok(_) => {
                injected += 1;
            }
            Err(e) => {
                warn!("NoMount failed loading module {mod_id}: {e:#}");
            }
        }
    }

    // Do NOT call ksucalls::report_module_mounted() here: matching upstream maxsteeel/nomount,
    // NoMount creates zero kernel mounts and must not arm unnecessary mount-cleanup paths.
    info!("NoMount injected {injected} mountable modules");
    Ok(())
}

pub fn read_exclusions() -> Vec<NoMountExclusionEntry> {
    let Ok(raw) = fs::read_to_string(exclusion_list_path()) else {
        return Vec::new();
    };
    serde_json::from_str::<Vec<NoMountExclusionEntry>>(&raw).unwrap_or_default()
}

fn write_exclusions(entries: &[NoMountExclusionEntry]) -> Result<()> {
    create_dir_all(defs::NOMOUNT_DATA_DIR)?;
    let json = serde_json::to_string_pretty(entries)?;
    fs::write(exclusion_list_path(), json)?;
    Ok(())
}

pub fn apply_uid_settings() {
    if query_driver_version().is_none() {
        return;
    }
    let exclusions = read_exclusions();
    for entry in &exclusions {
        if let Ok(uid) = entry.uid.trim().parse::<u32>() {
            let _ = nm_simple_cmd(NM_CMD_ADD_UID, uid, 0);
        }
    }

    let config = MountConfig::load_or_default();
    let block = config.nomount.block_isolated_uids || block_isolated_flag_path().exists();
    if block {
        let _ = nm_simple_cmd(NM_CMD_BLOCK_ISOLATED_UIDS, 0, 1);
    }
}

pub fn on_services() {
    let config = MountConfig::load_or_default();
    if config.mode != MountMode::NoMount || disable_flag_path().exists() {
        return;
    }
    apply_uid_settings();
}

pub fn on_boot_completed() {
    let sem_path = boot_semaphore_path();
    if sem_path.exists() {
        let _ = fs::remove_file(&sem_path);
        info!("NoMount boot completed safely");
    }
    let config = MountConfig::load_or_default();
    if config.mode == MountMode::NoMount
        && (config.nomount.dump_rules_on_boot || dump_rules_flag_path().exists())
        && let Ok(count) = nm_count_rules()
    {
        info!("NoMount rules dump on boot ({count} rules)");
    }
}

pub fn reload_all() -> Result<()> {
    ensure_driver_loaded(None)?;
    let _ = nm_simple_cmd(NM_CMD_CLEAR_RULES, 0, 0);
    mount_all_modules()?;
    apply_uid_settings();
    Ok(())
}

pub fn clear_rules() -> Result<()> {
    nm_simple_cmd(NM_CMD_CLEAR_RULES, 0, 0)
}

pub fn clear_all() -> Result<()> {
    nm_simple_cmd(NM_CMD_CLEAR_ALL, 0, 0)?;
    let _ = write_exclusions(&[]);
    Ok(())
}

pub fn module_load(id: &str) -> Result<()> {
    module::validate_module_id(id)?;
    ensure_driver_loaded(None)?;
    let mod_path = Path::new(defs::MODULE_DIR).join(id);
    if !mod_path.is_dir() {
        bail!("Module {id} not found");
    }
    let path_str = mod_path.to_string_lossy();
    run_nm(&["module", "load", &path_str])?;
    let mut cfg = MountConfig::load_or_default();
    cfg.nomount.skipped_modules.retain(|m| m != id);
    cfg.save()?;
    Ok(())
}

pub fn module_unload(id: &str) -> Result<()> {
    module::validate_module_id(id)?;
    let mod_path = Path::new(defs::MODULE_DIR).join(id);
    let path_str = mod_path.to_string_lossy();
    if query_driver_version().is_some() {
        let _ = run_nm(&["module", "unload", &path_str]);
    }
    let mut cfg = MountConfig::load_or_default();
    if !cfg.nomount.skipped_modules.iter().any(|m| m == id) {
        cfg.nomount.skipped_modules.push(id.to_string());
    }
    cfg.save()?;
    Ok(())
}

pub fn uid_add(uid: u32, pkg: Option<&str>) -> Result<()> {
    let uid_str = uid.to_string();
    if query_driver_version().is_some() {
        nm_simple_cmd(NM_CMD_ADD_UID, uid, 0)?;
    }
    let mut entries = read_exclusions();
    if let Some(existing) = entries.iter_mut().find(|e| e.uid == uid_str) {
        if let Some(p) = pkg
            && !p.is_empty()
        {
            existing.pkg = p.to_string();
        }
    } else {
        entries.push(NoMountExclusionEntry {
            uid: uid_str,
            pkg: pkg.unwrap_or_default().to_string(),
        });
    }
    write_exclusions(&entries)?;
    Ok(())
}

pub fn uid_del(uid: u32) -> Result<()> {
    let uid_str = uid.to_string();
    if query_driver_version().is_some() {
        let _ = nm_simple_cmd(NM_CMD_DEL_UID, uid, 0);
    }
    let mut entries = read_exclusions();
    entries.retain(|e| e.uid != uid_str);
    write_exclusions(&entries)?;
    Ok(())
}

pub fn uid_clear() -> Result<()> {
    if query_driver_version().is_some() {
        nm_simple_cmd(NM_CMD_CLEAR_UIDS, 0, 0)?;
    }
    write_exclusions(&[])?;
    Ok(())
}

pub fn rules_json() -> Result<String> {
    if query_driver_version().is_none() {
        return Ok("[]".to_string());
    }
    let rules = nm_list_rules()?;
    let items: Vec<serde_json::Value> = rules
        .into_iter()
        .map(|rule| {
            let mut obj = serde_json::Map::new();
            obj.insert("virtual".to_string(), serde_json::Value::String(rule.vpath));
            if (rule.flags & NM_FLAG_WHITEOUT) != 0 {
                obj.insert("whiteout".to_string(), serde_json::Value::Bool(true));
            } else if (rule.flags & NM_FLAG_VIRTUAL_DIR) != 0 {
                obj.insert("virtual_dir".to_string(), serde_json::Value::Bool(true));
            } else {
                obj.insert(
                    "real".to_string(),
                    serde_json::Value::String(rule.real_path),
                );
                if (rule.flags & NM_FLAG_OPAQUE) != 0 {
                    obj.insert("opaque".to_string(), serde_json::Value::Bool(true));
                }
            }
            if (rule.flags & NM_FLAG_IS_DIR) != 0 {
                obj.insert("is_dir".to_string(), serde_json::Value::Bool(true));
            }
            if rule.uid != 0 || rule.uid_end != 0 || rule.deny_start != 0 || rule.deny_end != 0 {
                if rule.uid == 0 && rule.uid_end == 0 {
                    obj.insert("default".to_string(), serde_json::Value::Bool(true));
                } else {
                    obj.insert("uid".to_string(), serde_json::json!(rule.uid));
                    obj.insert("uid_end".to_string(), serde_json::json!(rule.uid_end));
                }
                if rule.deny_start != 0 {
                    obj.insert("deny_start".to_string(), serde_json::json!(rule.deny_start));
                    obj.insert("deny_end".to_string(), serde_json::json!(rule.deny_end));
                }
            }
            serde_json::Value::Object(obj)
        })
        .collect();
    Ok(serde_json::to_string_pretty(&items)?)
}

pub fn set_config(
    auto_load_lkm: Option<bool>,
    kmi_override: Option<String>,
    block_isolated_uids: Option<bool>,
    dump_rules_on_boot: Option<bool>,
    bootloop_guard: Option<bool>,
    clear_bootloop_disable: bool,
) -> Result<NoMountConfig> {
    let mut cfg = MountConfig::load_or_default();
    if let Some(v) = auto_load_lkm {
        cfg.nomount.auto_load_lkm = v;
    }
    if let Some(v) = kmi_override {
        cfg.nomount.kmi_override = v.trim().to_string();
    }
    if let Some(v) = block_isolated_uids {
        cfg.nomount.block_isolated_uids = v;
        let _ = create_dir_all(defs::NOMOUNT_DATA_DIR);
        if v {
            let _ = fs::write(block_isolated_flag_path(), "1\n");
        } else {
            let _ = fs::remove_file(block_isolated_flag_path());
        }
        if query_driver_version().is_some() {
            let _ = nm_simple_cmd(NM_CMD_BLOCK_ISOLATED_UIDS, 0, u32::from(v));
        }
    }
    if let Some(v) = dump_rules_on_boot {
        cfg.nomount.dump_rules_on_boot = v;
        let _ = create_dir_all(defs::NOMOUNT_DATA_DIR);
        if v {
            let _ = fs::write(dump_rules_flag_path(), "1\n");
        } else {
            let _ = fs::remove_file(dump_rules_flag_path());
        }
    }
    if let Some(v) = bootloop_guard {
        cfg.nomount.bootloop_guard = v;
    }
    if clear_bootloop_disable {
        let _ = fs::remove_file(disable_flag_path());
        let _ = fs::remove_file(boot_semaphore_path());
    }
    cfg.save()?;
    Ok(cfg.nomount)
}

fn module_id_from_real_path(
    real_path: &str,
    canonical_prefixes: &[(String, String)],
) -> Option<String> {
    for (prefix, id) in canonical_prefixes {
        if real_path.starts_with(prefix) {
            return Some(id.clone());
        }
    }
    let module_root = format!("{}/", defs::MODULE_DIR.trim_end_matches('/'));
    real_path
        .strip_prefix(&module_root)
        .and_then(|rest| rest.split('/').next())
        .filter(|id| !id.is_empty())
        .map(str::to_string)
}

pub fn get_status() -> NoMountStatus {
    let _ = ensure_runtime_staged();
    let cfg = MountConfig::load_or_default();
    let available_kmis = assets::list_supported_nomount_kmi();
    let detected_kmi = resolve_nomount_kmi("", &available_kmis).unwrap_or_default();
    let driver_version = query_driver_version().unwrap_or_default();
    let driver_ready = !driver_version.is_empty();

    let active_kmi = if driver_ready {
        fs::read_to_string(active_kmi_marker_path())
            .ok()
            .map(|s| s.trim().to_string())
            .unwrap_or_default()
    } else {
        String::new()
    };

    let rules = if driver_ready {
        nm_list_rules().unwrap_or_default()
    } else {
        Vec::new()
    };
    let rule_count = rules.len();

    let live_uids: Vec<u32> = if driver_ready {
        nm_get_uids().unwrap_or_default()
    } else {
        Vec::new()
    };

    let block_isolated = if driver_ready {
        nm_get_isolated_state().unwrap_or(false)
    } else {
        cfg.nomount.block_isolated_uids || block_isolated_flag_path().exists()
    };

    let mut module_dirs = Vec::new();
    let mut canonical_prefixes = Vec::new();
    if let Ok(read_dir) = fs::read_dir(defs::MODULE_DIR) {
        let mut dirs: Vec<PathBuf> = read_dir
            .flatten()
            .map(|e| e.path())
            .filter(|p| p.is_dir())
            .collect();
        dirs.sort();
        for dir in dirs {
            let Some(id) = dir.file_name().and_then(|s| s.to_str()) else {
                continue;
            };
            if id == "nomount" {
                continue;
            }
            let props = module::read_module_prop(&dir).unwrap_or_default();
            if metamodule::is_metamodule(&props) {
                continue;
            }
            let mut parts: Vec<String> = mount::detect_module_partitions(&dir)
                .into_iter()
                .map(|(p, _)| p)
                .collect();
            parts.sort();
            parts.dedup();
            if parts.is_empty() {
                continue;
            }
            if let Ok(canon) = fs::canonicalize(&dir) {
                canonical_prefixes.push((format!("{}/", canon.to_string_lossy()), id.to_string()));
            }
            module_dirs.push((id.to_string(), dir, props, parts));
        }
    }

    let mut injected_counts: HashMap<String, usize> = HashMap::new();
    for rule in &rules {
        if let Some(mod_id) = module_id_from_real_path(&rule.real_path, &canonical_prefixes) {
            *injected_counts.entry(mod_id).or_default() += 1;
        }
    }

    let mut modules = Vec::with_capacity(module_dirs.len());
    for (id, dir, props, parts) in module_dirs {
        let name = props.get("name").cloned().unwrap_or_else(|| id.clone());
        let enabled = !dir.join(defs::DISABLE_FILE_NAME).exists()
            && !dir.join(defs::REMOVE_FILE_NAME).exists()
            && !dir.join("skip_mount").exists();
        let skipped = cfg.nomount.skipped_modules.iter().any(|s| s == &id);
        let injected_files = injected_counts.get(&id).copied().unwrap_or(0);
        modules.push(NoMountModuleInfo {
            id,
            name,
            enabled,
            skipped,
            injected_files,
            partitions: parts,
        });
    }

    let exclusions = read_exclusions();
    let uid_count = if !live_uids.is_empty() {
        live_uids.len()
    } else {
        exclusions.len()
    };

    NoMountStatus {
        driver_ready,
        driver_version,
        active_kmi,
        detected_kmi,
        available_kmis,
        rule_count,
        uid_count,
        block_isolated,
        bootloop_disabled: disable_flag_path().exists(),
        config: cfg.nomount,
        exclusions,
        modules,
    }
}
