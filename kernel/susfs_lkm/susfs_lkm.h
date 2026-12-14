/* SPDX-License-Identifier: GPL-2.0 */
#ifndef __KSU_SUSFS_LKM_H
#define __KSU_SUSFS_LKM_H

#include <linux/types.h>
#include <linux/init.h>

#ifdef CONFIG_KSU_SUSFS_LKM
int __init ksu_susfs_lkm_init(void);
void __exit ksu_susfs_lkm_exit(void);
void ksu_susfs_lkm_post_fs_data(void);
bool ksu_susfs_lkm_is_active(void);
bool susfs_supercall_cmd_handled(unsigned int cmd);
int susfs_supercall_defer(unsigned int cmd, void __user *payload);
void susfs_priority_observer_hit(const void *qstr);
#else
static inline int __init ksu_susfs_lkm_init(void)
{
	return 0;
}
static inline void __exit ksu_susfs_lkm_exit(void) {}
static inline void ksu_susfs_lkm_post_fs_data(void) {}
static inline bool ksu_susfs_lkm_is_active(void)
{
	return false;
}
static inline bool susfs_supercall_cmd_handled(unsigned int cmd)
{
	(void)cmd;
	return false;
}
static inline int susfs_supercall_defer(unsigned int cmd, void __user *payload)
{
	(void)cmd;
	(void)payload;
	return -EOPNOTSUPP;
}
static inline void susfs_priority_observer_hit(const void *qstr)
{
	(void)qstr;
}
#endif

#endif /* __KSU_SUSFS_LKM_H */
