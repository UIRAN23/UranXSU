#include <linux/version.h>
#include <linux/compiler.h>
#include <linux/cred.h>
#include <linux/dcache.h>
#include <linux/err.h>
#include <linux/fs.h>
#include <linux/gfp.h>
#include <linux/init.h>
#include <linux/kernel.h>
#include <linux/list.h>
#include <linux/mm.h>
#include <linux/mount.h>
#include <linux/mutex.h>
#include <linux/path.h>
#include <linux/printk.h>
#include <linux/rcupdate.h>
#include <linux/rwsem.h>
#include <linux/seq_file.h>
#include <linux/string.h>
#include <linux/types.h>

#include "feature/mount_hide.h"
#include "feature/kernel_umount.h"
#include "infra/symbol_resolver.h"
#include "hook/patch_memory.h"
#include "policy/allowlist.h"
#include "policy/feature.h"
#include "compat/kernel_compat.h"
#include "klog.h" // IWYU pragma: keep

struct ksu_proc_mounts {
    struct mnt_namespace *ns;
    struct path root;
    int (*show)(struct seq_file *, struct vfsmount *);
};

typedef int (*ksu_proc_open_fn)(struct inode *, struct file *);
typedef int (*ksu_show_fn)(struct seq_file *, struct vfsmount *);

static DEFINE_MUTEX(ksu_mount_hide_mutex);
static bool ksu_mount_hide_enabled __read_mostly = true;
static bool ksu_mount_hide_running __read_mostly = false;

static ksu_proc_open_fn *ksu_mounts_open_slot;
static ksu_proc_open_fn *ksu_mountinfo_open_slot;
static ksu_proc_open_fn *ksu_mountstats_open_slot;

static ksu_proc_open_fn ksu_orig_mounts_open;
static ksu_proc_open_fn ksu_orig_mountinfo_open;
static ksu_proc_open_fn ksu_orig_mountstats_open;
static ksu_show_fn ksu_orig_show_vfsmnt;
static ksu_show_fn ksu_orig_show_mountinfo;
static ksu_show_fn ksu_orig_show_vfsstat;

static const char *const ksu_mount_markers[] = {
    "/adb/", "/data/adb", "kernelsu", "magisk", "zygisk", "/debug_ramdisk",
};

static const char *const ksu_stock_ancestors[] = {
    "/",    "/system", "/system_ext", "/vendor", "/product",  "/odm",   "/data",        "/mnt",         "/storage",
    "/dev", "/proc",   "/sys",        "/apex",   "/metadata", "/cache", "/system_dlkm", "/vendor_dlkm", "/odm_dlkm",
};

static bool ksu_region_contains(const char *hay, size_t hlen, const char *needle, size_t nlen)
{
    size_t i, j;

    if (!nlen)
        return true;
    if (!hay || nlen > hlen)
        return false;
    for (i = 0; i + nlen <= hlen; i++) {
        for (j = 0; j < nlen; j++) {
            char a = hay[i + j];
            char b = needle[j];

            if (a >= 'A' && a <= 'Z')
                a += 'a' - 'A';
            if (b >= 'A' && b <= 'Z')
                b += 'a' - 'A';
            if (a != b)
                break;
        }
        if (j == nlen)
            return true;
    }
    return false;
}

static bool ksu_region_has_marker(const char *buf, size_t len)
{
    size_t i;

    for (i = 0; i < ARRAY_SIZE(ksu_mount_markers); i++) {
        if (ksu_region_contains(buf, len, ksu_mount_markers[i], strlen(ksu_mount_markers[i])))
            return true;
    }
    return false;
}

static bool ksu_path_is_stock_ancestor(const char *s)
{
    size_t i;

    for (i = 0; i < ARRAY_SIZE(ksu_stock_ancestors); i++) {
        if (!strcmp(s, ksu_stock_ancestors[i]))
            return true;
    }
    return false;
}

static int ksu_path_depth(const char *s)
{
    int d = 0;

    if (!s)
        return 0;
    while (*s) {
        while (*s == '/')
            s++;
        if (!*s)
            break;
        d++;
        while (*s && *s != '/')
            s++;
    }
    return d;
}

static bool ksu_region_has_mount_list(const char *buf, size_t len)
{
    struct mount_entry *entry;
    bool hidden = false;

    if (!down_read_trylock(&mount_list_lock))
        return false;

    list_for_each_entry (entry, &mount_list, list) {
        const char *e = entry->umountable;
        size_t elen;

        if (!e)
            continue;
        if (ksu_path_is_stock_ancestor(e))
            continue;
        if (ksu_path_depth(e) < 2)
            continue;
        elen = strlen(e);
        if (elen && ksu_region_contains(buf, len, e, elen)) {
            hidden = true;
            break;
        }
    }
    up_read(&mount_list_lock);
    return hidden;
}

static bool ksu_mnt_root_hidden(struct vfsmount *mnt)
{
    char *buf, *p;
    bool hit = false;

    if (!mnt || !mnt->mnt_root || IS_ROOT(mnt->mnt_root))
        return false;

    buf = (char *)__get_free_page(GFP_KERNEL);
    if (!buf)
        return false;

    p = dentry_path_raw(mnt->mnt_root, buf, PAGE_SIZE);
    if (!IS_ERR(p))
        hit = ksu_region_has_marker(p, strlen(p));

    free_page((unsigned long)buf);
    return hit;
}

static bool ksu_should_hide_mount_for_current(void)
{
    uid_t uid;
    bool isolated;

    if (!READ_ONCE(ksu_mount_hide_enabled))
        return false;

    uid = ksu_get_uid_t(current_uid());
    isolated = is_isolated_process(uid);
    if (!is_appuid(uid) && !isolated)
        return false;
    if (!isolated && !ksu_uid_should_umount(uid))
        return false;

    return true;
}

static int __nocfi ksu_filter_show(struct seq_file *m, struct vfsmount *mnt, ksu_show_fn orig)
{
    size_t start;
    int ret;

    if (!m)
        return orig(m, mnt);

    start = m->count;
    ret = orig(m, mnt);
    if (ret)
        return ret;
    if (seq_has_overflowed(m))
        return 0;
    if (m->count <= start)
        return 0;

    if (ksu_region_has_marker(m->buf + start, m->count - start) ||
        ksu_region_has_mount_list(m->buf + start, m->count - start) || ksu_mnt_root_hidden(mnt))
        m->count = start;

    return 0;
}

static int __nocfi ksu_show_vfsmnt(struct seq_file *m, struct vfsmount *mnt)
{
    return ksu_filter_show(m, mnt, ksu_orig_show_vfsmnt);
}

static int __nocfi ksu_show_mountinfo(struct seq_file *m, struct vfsmount *mnt)
{
    return ksu_filter_show(m, mnt, ksu_orig_show_mountinfo);
}

static int __nocfi ksu_show_vfsstat(struct seq_file *m, struct vfsmount *mnt)
{
    return ksu_filter_show(m, mnt, ksu_orig_show_vfsstat);
}

static int __nocfi ksu_install_filter(struct file *file, ksu_show_fn expected, ksu_show_fn filter)
{
    struct seq_file *m = file->private_data;
    struct ksu_proc_mounts *p;

    if (!m || !m->private)
        return 0;
    p = (struct ksu_proc_mounts *)m->private;
    if (p->show != expected) {
        pr_warn_once("mount_hide: proc_mounts layout mismatch, not filtering\n");
        return 0;
    }
    p->show = filter;
    return 0;
}

static int __nocfi ksu_mounts_open(struct inode *inode, struct file *file)
{
    int ret = ksu_orig_mounts_open(inode, file);
    if (!ret && ksu_should_hide_mount_for_current())
        ksu_install_filter(file, ksu_orig_show_vfsmnt, ksu_show_vfsmnt);
    return ret;
}

static int __nocfi ksu_mountinfo_open(struct inode *inode, struct file *file)
{
    int ret = ksu_orig_mountinfo_open(inode, file);
    if (!ret && ksu_should_hide_mount_for_current())
        ksu_install_filter(file, ksu_orig_show_mountinfo, ksu_show_mountinfo);
    return ret;
}

static int __nocfi ksu_mountstats_open(struct inode *inode, struct file *file)
{
    int ret = ksu_orig_mountstats_open(inode, file);
    if (!ret && ksu_should_hide_mount_for_current())
        ksu_install_filter(file, ksu_orig_show_vfsstat, ksu_show_vfsstat);
    return ret;
}

static int ksu_patch_open(struct file_operations *ops, ksu_proc_open_fn newfn, ksu_proc_open_fn **slot_out,
                          ksu_proc_open_fn *orig_out, const char *name)
{
    ksu_proc_open_fn *slot = &ops->open;
    ksu_proc_open_fn nf = newfn;
    int ret;

    *orig_out = *slot;
    pr_info("mount_hide: %s.open: 0x%lx [%pSb]\n", name, (unsigned long)*slot, *slot);
    ret = ksu_patch_text(slot, &nf, sizeof(nf), KSU_PATCH_TEXT_FLUSH_DCACHE);
    if (ret) {
        pr_err("mount_hide: patch_text %s.open err: %d\n", name, ret);
        *orig_out = NULL;
        return ret;
    }
    *slot_out = slot;
    return 0;
}

static void ksu_unhook_one(ksu_proc_open_fn **slot, ksu_proc_open_fn *orig, const char *name)
{
    int ret;

    if (!*slot || !*orig)
        return;
    ret = ksu_patch_text(*slot, orig, sizeof(*orig), KSU_PATCH_TEXT_FLUSH_DCACHE);
    if (ret)
        pr_err("mount_hide: exit: patch_text %s err: %d\n", name, ret);
    *slot = NULL;
}

static void ksu_mount_hide_unhook(void)
{
    ksu_unhook_one(&ksu_mounts_open_slot, &ksu_orig_mounts_open, "proc_mounts_operations");
    ksu_unhook_one(&ksu_mountinfo_open_slot, &ksu_orig_mountinfo_open, "proc_mountinfo_operations");
    ksu_unhook_one(&ksu_mountstats_open_slot, &ksu_orig_mountstats_open, "proc_mountstats_operations");
    synchronize_rcu_tasks();
}

static int ksu_mount_hide_enable(void)
{
    static const char *const names[] = {
        "show_vfsmnt",
        "show_mountinfo",
        "show_vfsstat",
        "proc_mounts_operations",
        "proc_mountinfo_operations",
        "proc_mountstats_operations",
    };
    unsigned long addrs[ARRAY_SIZE(names)] = {};
    struct file_operations *ops_mounts, *ops_mountinfo, *ops_mountstats;
    int ret;

    pr_info("mount_hide: init mount hide\n");

    ret = ksu_lookup_kernel_symbols(names, addrs, ARRAY_SIZE(names));
    if (ret < 0) {
        pr_err("mount_hide: symbol lookup failed: %d\n", ret);
        return ret;
    }

    ksu_orig_show_vfsmnt = (ksu_show_fn)addrs[0];
    ksu_orig_show_mountinfo = (ksu_show_fn)addrs[1];
    ksu_orig_show_vfsstat = (ksu_show_fn)addrs[2];
    if (!ksu_orig_show_vfsmnt || !ksu_orig_show_mountinfo || !ksu_orig_show_vfsstat) {
        pr_err("mount_hide: show fns unresolved, refusing partial hook\n");
        return -ENOSYS;
    }

    ops_mounts = (struct file_operations *)addrs[3];
    ops_mountinfo = (struct file_operations *)addrs[4];
    ops_mountstats = (struct file_operations *)addrs[5];
    if (!ops_mounts || !ops_mountinfo || !ops_mountstats) {
        pr_err("mount_hide: ops unresolved, refusing partial hook\n");
        return -ENOSYS;
    }

    ret = ksu_patch_open(ops_mounts, ksu_mounts_open, &ksu_mounts_open_slot, &ksu_orig_mounts_open,
                         "proc_mounts_operations");
    if (ret)
        goto fail;
    ret = ksu_patch_open(ops_mountinfo, ksu_mountinfo_open, &ksu_mountinfo_open_slot, &ksu_orig_mountinfo_open,
                         "proc_mountinfo_operations");
    if (ret)
        goto fail;
    ret = ksu_patch_open(ops_mountstats, ksu_mountstats_open, &ksu_mountstats_open_slot, &ksu_orig_mountstats_open,
                         "proc_mountstats_operations");
    if (ret)
        goto fail;

    pr_info("mount_hide: enabled (3/3 files hooked)\n");
    return 0;

fail:
    ksu_mount_hide_unhook();
    return ret;
}

static void ksu_mount_hide_disable(void)
{
    pr_info("mount_hide: exit mount hide\n");
    ksu_mount_hide_unhook();
}

static int mount_hide_feature_get(u64 *value)
{
    *value = READ_ONCE(ksu_mount_hide_enabled) ? 1 : 0;
    return 0;
}

static int mount_hide_feature_set(u64 value)
{
    bool enable = value != 0;
    int ret = 0;

    pr_info("mount_hide: set to %d\n", enable);
    mutex_lock(&ksu_mount_hide_mutex);
    WRITE_ONCE(ksu_mount_hide_enabled, enable);
    if (enable && !ksu_mount_hide_running) {
        ret = ksu_mount_hide_enable();
        if (!ret)
            ksu_mount_hide_running = true;
    }
    mutex_unlock(&ksu_mount_hide_mutex);
    return ret;
}

static const struct ksu_feature_handler mount_hide_handler = {
    .feature_id = KSU_FEATURE_MOUNT_HIDE,
    .name = "mount_hide",
    .get_handler = mount_hide_feature_get,
    .set_handler = mount_hide_feature_set,
};

void __init ksu_mount_hide_init(void)
{
    if (ksu_register_feature_handler(&mount_hide_handler))
        pr_err("Failed to register mount_hide feature handler\n");

    mutex_lock(&ksu_mount_hide_mutex);
    if (ksu_mount_hide_enabled && !ksu_mount_hide_running) {
        if (!ksu_mount_hide_enable())
            ksu_mount_hide_running = true;
    }
    mutex_unlock(&ksu_mount_hide_mutex);
}

void __exit ksu_mount_hide_exit(void)
{
    mutex_lock(&ksu_mount_hide_mutex);
    if (ksu_mount_hide_running) {
        ksu_mount_hide_disable();
        ksu_mount_hide_running = false;
    }
    mutex_unlock(&ksu_mount_hide_mutex);
    ksu_unregister_feature_handler(KSU_FEATURE_MOUNT_HIDE);
}
