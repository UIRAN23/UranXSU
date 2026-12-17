// SPDX-License-Identifier: GPL-2.0-only
/*
 * susfs_priority_hooks.c - syscall face of priority_uid_filter.
 *
 * Upstream 2.4.0 answers -EINVAL in four syscalls when the caller is an app
 * (uid % 100000 >= 10000) and the target uid is in the filter bitmap:
 *
 *   kernel/sys.c   setpriority(PRIO_USER, uid, ...) / getpriority(PRIO_USER, uid)
 *   block/ioprio.c ioprio_set(IOPRIO_WHO_USER, uid, ...) / ioprio_get(...)
 *
 * Same entries here, replaced in sys_call_table through the shared FP layer.
 * Process/pgroup targets carry a pid, not a uid, and keep the kernel's answer -
 * exactly the branches upstream leaves alone.
 */

#include <linux/kernel.h>
#include <linux/module.h>
#include <linux/sched.h>
#include <linux/cred.h>
#include <linux/ioprio.h>

#include <asm/unistd.h>

#include "susfs_fp_hook.h"
#include "susfs_hooks.h"
#include "susfs_priority_uid.h"
#include "susfs_log.h"

#ifndef PRIO_USER
#define PRIO_USER 2
#endif
#ifndef IOPRIO_WHO_USER
#define IOPRIO_WHO_USER 3
#endif

/* AArch32 syscall numbers from arch/arm/tools/syscall.tbl */
#define COMPAT_GETPRIORITY_NR 96
#define COMPAT_SETPRIORITY_NR 97
#define COMPAT_IOPRIO_SET_NR 314
#define COMPAT_IOPRIO_GET_NR 315

enum priority_syscall {
	PRIORITY_SETPRIORITY,
	PRIORITY_GETPRIORITY,
	PRIORITY_IOPRIO_SET,
	PRIORITY_IOPRIO_GET,
	PRIORITY_SYSCALL_COUNT,
};

static susfs_syscall_fn_t priority_slots[PRIORITY_SYSCALL_COUNT];
static susfs_syscall_fn_t priority_slots_compat[PRIORITY_SYSCALL_COUNT];

static bool priority_target_filtered(int which, unsigned long who, int user_which)
{
	return which == user_which && (current_uid().val % 100000) >= 10000 &&
	       susfs_priority_uid_filtered((uid_t)who);
}

static __nocfi long priority_check_or_orig(const struct pt_regs *regs,
					   enum priority_syscall slot,
					   int user_which, bool compat)
{
	susfs_syscall_fn_t orig;

	if (compat)
		orig = READ_ONCE(priority_slots_compat[slot]);
	else
		orig = READ_ONCE(priority_slots[slot]);

	if (!orig)
		return -ENOSYS;
	if (priority_target_filtered((int)regs->regs[0],
				     compat ? (unsigned int)regs->regs[1] : regs->regs[1],
				     user_which))
		return -EINVAL;
	return orig(regs);
}

#define PRIORITY_WRAPPERS(nm, slot, user_which)					\
	static __nocfi noinline long priority_wrap_##nm(const struct pt_regs *regs) \
	{									\
		return priority_check_or_orig(regs, slot, user_which, false);	\
	}									\
	static __nocfi noinline long priority_wrap_compat_##nm(const struct pt_regs *regs) \
	{									\
		return priority_check_or_orig(regs, slot, user_which, true);	\
	}

PRIORITY_WRAPPERS(setpriority, PRIORITY_SETPRIORITY, PRIO_USER)
PRIORITY_WRAPPERS(getpriority, PRIORITY_GETPRIORITY, PRIO_USER)
PRIORITY_WRAPPERS(ioprio_set, PRIORITY_IOPRIO_SET, IOPRIO_WHO_USER)
PRIORITY_WRAPPERS(ioprio_get, PRIORITY_IOPRIO_GET, IOPRIO_WHO_USER)

static struct susfs_fp_hook priority_hooks[] = {
	{ .nr = __NR_setpriority, .nr_compat = COMPAT_SETPRIORITY_NR,
	  .name = "priority/setpriority",
	  .sym = "__arm64_sys_setpriority", .wrapper = priority_wrap_setpriority,
	  .wrapper_compat = priority_wrap_compat_setpriority,
	  .orig_slot = &priority_slots[PRIORITY_SETPRIORITY],
	  .orig_slot_compat = &priority_slots_compat[PRIORITY_SETPRIORITY] },
	{ .nr = __NR_getpriority, .nr_compat = COMPAT_GETPRIORITY_NR,
	  .name = "priority/getpriority",
	  .sym = "__arm64_sys_getpriority", .wrapper = priority_wrap_getpriority,
	  .wrapper_compat = priority_wrap_compat_getpriority,
	  .orig_slot = &priority_slots[PRIORITY_GETPRIORITY],
	  .orig_slot_compat = &priority_slots_compat[PRIORITY_GETPRIORITY] },
	{ .nr = __NR_ioprio_set, .nr_compat = COMPAT_IOPRIO_SET_NR,
	  .name = "priority/ioprio_set",
	  .sym = "__arm64_sys_ioprio_set", .wrapper = priority_wrap_ioprio_set,
	  .wrapper_compat = priority_wrap_compat_ioprio_set,
	  .orig_slot = &priority_slots[PRIORITY_IOPRIO_SET],
	  .orig_slot_compat = &priority_slots_compat[PRIORITY_IOPRIO_SET] },
	{ .nr = __NR_ioprio_get, .nr_compat = COMPAT_IOPRIO_GET_NR,
	  .name = "priority/ioprio_get",
	  .sym = "__arm64_sys_ioprio_get", .wrapper = priority_wrap_ioprio_get,
	  .wrapper_compat = priority_wrap_compat_ioprio_get,
	  .orig_slot = &priority_slots[PRIORITY_IOPRIO_GET],
	  .orig_slot_compat = &priority_slots_compat[PRIORITY_IOPRIO_GET] },
};

static struct susfs_hook priority_reg[ARRAY_SIZE(priority_hooks)];

int susfs_priority_hooks_init(void)
{
	int i, installed = 0;

	for (i = 0; i < (int)ARRAY_SIZE(priority_hooks); i++) {
		priority_reg[i].owner = "priority";
		priority_reg[i].name = priority_hooks[i].name;
		priority_reg[i].target = SUSFS_HOOK_TARGET_FP;
		priority_reg[i].fp = &priority_hooks[i];
		if (susfs_hook_register(&priority_reg[i]) < 0) {
			pr_warn("priority: %s not installed - that syscall answers the kernel's own way\n",
				priority_hooks[i].name);
			continue;
		}
		installed++;
	}
	if (!installed)
		return -ENOSYS;
	SUSFS_LOGI("priority: %d/%zu syscall hooks armed\n",
		   installed, ARRAY_SIZE(priority_hooks));
	return 0;
}

void susfs_priority_hooks_exit(void)
{
	int i;

	for (i = 0; i < (int)ARRAY_SIZE(priority_hooks); i++)
		if (priority_reg[i].backend != SUSFS_HOOK_BACKEND_NONE)
			susfs_hook_unregister(&priority_reg[i]);
}
