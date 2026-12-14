/* SPDX-License-Identifier: GPL-2.0-only */
/*
 * susfs_create_vfs.c - VFS primitives for the create gate
 */

#include <linux/kernel.h>
#include <linux/module.h>
#include <linux/fs.h>
#include <linux/namei.h>
#include <linux/dcache.h>
#include <linux/path.h>
#include <linux/mount.h>
#include <linux/sched.h>
#include <linux/slab.h>
#include <linux/err.h>
#include <linux/uaccess.h>
#include <linux/version.h>
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 3, 0)
#include <linux/mnt_idmapping.h>
#elif LINUX_VERSION_CODE >= KERNEL_VERSION(5, 12, 0)
#include <linux/user_namespace.h>
#endif

#include "susfs_hooks.h"	/* SUSFS_HOOK_OK/FALLBACK/INSTALL_FAILED + bypass */
#include "symbol_resolver.h"
#include "susfs_log.h"
#include "susfs_create_vfs.h"
#include "susfs_create_op.h"
#include "susfs_create_view.h"

#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 10, 0)
static int (*create_user_path_at_fn)(int dfd, const char __user *name,
				     unsigned int flags, struct path *path);
#else
static int (*create_user_path_at_empty_fn)(int dfd, const char __user *name,
					   unsigned int flags,
					   struct path *path, int *empty);
#endif
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 11, 0)
static struct filename *(*create_getname_fn)(const char __user *name, int flags);
#else
static struct filename *(*create_getname_fn)(const char __user *name, int flags,
					     int *empty);
#endif
static int (*create_filename_lookup_fn)(int dfd, struct filename *name,
					unsigned int flags, struct path *path,
					struct path *root);
static void (*create_putname_fn)(struct filename *name);
static char *(*create_d_path_fn)(const struct path *path, char *buf, int buflen);

/* A kernel pointer on arm64 has its top 16 bits set.  Alongside IS_ERR_OR_NULL() this catches
 * a resolver that landed on a symbol returning int: a 32-bit -ENOENT (0xFFFFFFFE) is neither
 * ERR_PTR nor NULL on 64-bit, so it used to travel as a struct filename * into putname(). */
static bool create_is_kernel_ptr(const void *p)
{
	return (unsigned long)p >= 0xffff000000000000UL;
}

int susfs_create_vfs_init(void)
{
	bool primary_ready;
	bool fallback_ready;

#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 10, 0)
	create_user_path_at_fn =
		(void *)find_kernel_symbol_exact("user_path_at");
	primary_ready = create_user_path_at_fn != NULL;
#else
	create_user_path_at_empty_fn =
		(void *)find_kernel_symbol_exact("user_path_at_empty");
	primary_ready = create_user_path_at_empty_fn != NULL;
#endif
	create_getname_fn = (void *)find_kernel_symbol_exact("getname_flags");
	create_filename_lookup_fn =
		(void *)find_kernel_symbol_exact("filename_lookup");
	create_putname_fn = (void *)find_kernel_symbol_exact("putname");
	create_d_path_fn = (void *)find_kernel_symbol_exact("d_path");

	fallback_ready = create_getname_fn && create_filename_lookup_fn &&
			 create_putname_fn;

	if (primary_ready) {
		SUSFS_LOGI("create_gate: safe user_path resolver armed\n");
		return SUSFS_HOOK_OK;
	}
	if (fallback_ready) {
		SUSFS_LOGI("create_gate: user_path absent - filename_lookup fallback armed\n");
		return SUSFS_HOOK_FALLBACK;
	}
	pr_warn("create_gate: no safe path resolver found - the create family keeps answering the kernel's own way\n");
	return SUSFS_HOOK_INSTALL_FAILED;
}

static __nocfi noinline int create_resolve_user_path(int dfd,
						     const char __user *upath,
						     struct path *out)
{
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 10, 0)
	if (create_user_path_at_fn)
		return create_user_path_at_fn(dfd, upath, 0, out);
#else
	if (create_user_path_at_empty_fn)
		return create_user_path_at_empty_fn(dfd, upath, 0, out, NULL);
#endif
	if (create_getname_fn && create_filename_lookup_fn &&
	    create_putname_fn) {
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 11, 0)
		struct filename *name = create_getname_fn(upath, 0);
#else
		struct filename *name = create_getname_fn(upath, 0, NULL);
#endif
		int rc;

		if (IS_ERR_OR_NULL(name) || !create_is_kernel_ptr(name))
			return IS_ERR(name) ? PTR_ERR(name) : -EINVAL;
		rc = create_filename_lookup_fn(dfd, name, 0, out, NULL);
#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 15, 0)
		/* filename_lookup() consumed `name` before 5.15. */
		create_putname_fn(name);
#endif
		return rc;
	}
	return -EOPNOTSUPP;
}

static __nocfi noinline char *create_d_path(const struct path *path, char *buf,
					   int buflen)
{
	return create_d_path_fn(path, buf, buflen);
}

static void create_parent_permission(struct inode *dir)
{
	if (!dir)
		return;
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 3, 0)
	(void)inode_permission(&nop_mnt_idmap, dir, MAY_WRITE | MAY_EXEC);
#elif LINUX_VERSION_CODE >= KERNEL_VERSION(5, 12, 0)
	(void)inode_permission(&init_user_ns, dir, MAY_WRITE | MAY_EXEC);
#else
	(void)inode_permission(dir, MAY_WRITE | MAY_EXEC);
#endif
}

enum susfs_create_op_state {
	CREATE_OP_NEW,
	CREATE_OP_EXISTS,
	CREATE_OP_ABSENT,
	CREATE_OP_NOT_NAME,
	CREATE_OP_ERROR,
};

struct susfs_create_op {
	struct path target;
	bool target_held;
	char pending_path[SUSFS_CREATE_PATH_MAX];
	enum susfs_create_op_state state;
	int err;
};

struct susfs_create_op *susfs_create_vfs_begin(int dfd, const char __user *path,
					       int *err)
{
	struct susfs_create_op *op;
	int slot, rc;

	if (err)
		*err = 0;
	op = kzalloc(sizeof(*op), GFP_KERNEL);
	if (!op) {
		if (err)
			*err = -ENOMEM;
		return NULL;
	}
	op->state = CREATE_OP_NEW;

	slot = susfs_lookup_bypass_enter();
	rc = create_resolve_user_path(dfd, path, &op->target);
	susfs_lookup_bypass_exit(slot);

	if (rc == 0) {
		if (!op->target.mnt || !op->target.dentry) {
			op->err = -EINVAL;
			op->state = CREATE_OP_ERROR;
		} else {
			op->target_held = true;
			if (d_is_positive(op->target.dentry) &&
			    d_inode(op->target.dentry)) {
				op->state = CREATE_OP_EXISTS;
				op->err = 0;
			} else {
				op->state = CREATE_OP_NOT_NAME;
				op->err = 0;
			}
		}
	} else if (rc == -ENOENT) {
		long n = strncpy_from_user(op->pending_path, path,
					   sizeof(op->pending_path));

		if (n > 0 && n < (long)sizeof(op->pending_path) &&
		    op->pending_path[0] == '/') {
			op->pending_path[n] = '\0';
			while (n > 1 && op->pending_path[n - 1] == '/')
				op->pending_path[--n] = '\0';
			op->state = CREATE_OP_ABSENT;
			op->err = 0;
		} else {
			op->pending_path[0] = '\0';
			op->state = CREATE_OP_ERROR;
			op->err = -ENOENT;
		}
	} else {
		op->state = CREATE_OP_ERROR;
		op->err = rc;
	}

	if (err)
		*err = op->err;
	return op;
}

bool susfs_create_vfs_is_name(struct susfs_create_op *op)
{
	return op && (op->state == CREATE_OP_EXISTS ||
		      op->state == CREATE_OP_ABSENT);
}

int susfs_create_vfs_lock(struct susfs_create_op *op)
{
	if (!op)
		return -EINVAL;
	if (op->state == CREATE_OP_EXISTS || op->state == CREATE_OP_ABSENT)
		return 0;
	return op->err ? op->err : -EINVAL;
}

int susfs_create_vfs_status(struct susfs_create_op *op,
			    struct susfs_create_view *view)
{
	struct inode *inode;

	if (!op || !view)
		return -EINVAL;
	if (op->state == CREATE_OP_NOT_NAME) {
		memset(view, 0, sizeof(*view));
		view->state = SUSFS_CREATE_ST_NOT_NAME;
		return 1;
	}
	if (op->state == CREATE_OP_ABSENT) {
		memset(view, 0, sizeof(*view));
		view->state = SUSFS_CREATE_ST_ABSENT;
		return 0;
	}
	if (op->state != CREATE_OP_EXISTS || !op->target_held ||
	    !op->target.dentry)
		return op->err ? op->err : 0;

	inode = d_inode(op->target.dentry);
	if (!inode)
		return 0;

	memset(view, 0, sizeof(*view));
	view->state = SUSFS_CREATE_ST_EXISTS;
	view->ino = inode->i_ino;
	view->s_dev = inode->i_sb->s_dev;
	view->i_uid = inode->i_uid.val;
	view->sb_magic = inode->i_sb->s_magic;
	strscpy(view->name, op->target.dentry->d_name.name, sizeof(view->name));
	return 1;
}

void susfs_create_vfs_parent_permission_op(struct susfs_create_op *op)
{
	struct dentry *parent;

	if (!op || !op->target_held || !op->target.dentry)
		return;
	parent = dget_parent(op->target.dentry);
	if (parent) {
		create_parent_permission(d_inode(parent));
		dput(parent);
	}
}

int susfs_create_vfs_path(struct susfs_create_op *op, char *buf, size_t len)
{
	char tmp[SUSFS_CREATE_PATH_MAX];
	char *p;

	if (!op || !buf || !len)
		return -EINVAL;
	if (op->state == CREATE_OP_ABSENT) {
		if (!op->pending_path[0])
			return -ENOENT;
		if (strscpy(buf, op->pending_path, len) < 0)
			return -ENAMETOOLONG;
		return 0;
	}
	if (op->state != CREATE_OP_EXISTS || !op->target_held ||
	    !create_d_path_fn)
		return -EOPNOTSUPP;
	if (len > sizeof(tmp))
		len = sizeof(tmp);
	p = create_d_path(&op->target, tmp, (int)len);
	if (IS_ERR_OR_NULL(p))
		return -EIO;
	if (strscpy(buf, p, len) < 0)
		return -ENAMETOOLONG;
	return 0;
}

void susfs_create_vfs_end(struct susfs_create_op *op)
{
	if (!op)
		return;
	if (op->target_held && op->target.mnt && op->target.dentry)
		path_put(&op->target);
	kfree(op);
}

int susfs_create_vfs_commit(struct susfs_create_op *op, umode_t mode)
{
	return -EOPNOTSUPP;
}
