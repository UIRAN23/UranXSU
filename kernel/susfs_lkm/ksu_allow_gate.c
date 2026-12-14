// SPDX-License-Identifier: GPL-2.0
/*
 * ksu_allow_gate.c - resolve KernelSU's allow predicate once, at load, and hand it to the layers.
 *
 * The address is resolved by NAME through kallsyms (kernel/symbol_resolver.c), the same way
 * ksu_umount_gate.c does it and for the same two reasons: a weak import is emitted as a GOT entry
 * that arm64's module relocator cannot handle (the module then refuses to load at all), and
 * resolving by name answers the environment question directly - the symbol is there or it is not.
 *
 * Two spellings are tried.  The SukiSU build on the test device exports the compiler-prefixed
 * __ksu_is_allow_uid_for_current; another fork may have it without the prefix.  A KernelSU loaded
 * after this module is not noticed until this module is reloaded, and one that is UNLOADED leaves
 * the saved address dangling - both are the same residual ksu_umount_gate.c already documents,
 * nothing here holds a module reference.
 */
#include <linux/kernel.h>
#include <linux/module.h>
#include <linux/types.h>

#include "ksu_allow_gate.h"
#include "ksu_allow_gate_data.h"
#include "symbol_resolver.h"
#include "susfs_control.h"
#include "susfs_log.h"
#ifdef KSU_SUSFS_MERGED
#include "../policy/allowlist.h"
#endif

static const char *const ksu_allow_symbols[] = {
	"__ksu_is_allow_uid_for_current",
	"ksu_is_allow_uid_for_current",
};

static bool (*ksu_allow_fn)(uid_t uid);

bool __nocfi noinline susfs_ksu_allow_ask(uid_t uid)
{
	switch (READ_ONCE(susfs_ksu_allow_kind)) {
	case 1:
#ifdef KSU_SUSFS_MERGED
		return ksu_is_allow_uid_for_current(uid);
#else
		return ksu_allow_fn(uid);
#endif
	default:
		return uid == 0;
	}
}

int susfs_ksu_allow_gate_init(void)
{
#ifdef KSU_SUSFS_MERGED
	WRITE_ONCE(susfs_ksu_allow_kind, 1);
	SUSFS_LOGI("ksu_allow_gate: wired directly to KernelSU ksu_is_allow_uid_for_current\n");
	return 0;
#else
	unsigned long addr = 0;
	const char *used = NULL;
	int i;

	for (i = 0; i < ARRAY_SIZE(ksu_allow_symbols); i++) {
		addr = ksu_kallsyms_lookup_name(ksu_allow_symbols[i]);
		if (addr) {
			used = ksu_allow_symbols[i];
			break;
		}
	}

	if (!addr) {
		WRITE_ONCE(susfs_ksu_allow_kind, 0);
		if (SUSFS_CONTROL_GATE_CAN_WIDEN && READ_ONCE(susfs_expose_proc))
			pr_warn("susfs_guard_lkm: neither %s nor %s is in kallsyms - the privileged-view predicate falls back to uid == 0, so a su-granted app and the manager app are NOT covered here.\n",
				ksu_allow_symbols[0], ksu_allow_symbols[1]);
		else
			SUSFS_LOGI("ksu_allow_gate: no KernelSU predicate here, and nothing to ask it: the control surface is root-only on this kernel\n");
		return 0;
	}

	ksu_allow_fn = (bool (*)(uid_t))addr;
	WRITE_ONCE(susfs_ksu_allow_kind, 1);	/* only now is there something to ask */
	SUSFS_LOGI("ksu_allow_gate: resolved %s at %px - the privileged-view predicate now answers KernelSU\n",
		   used, (void *)addr);
	return 0;
#endif
}