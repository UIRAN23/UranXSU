/* SPDX-License-Identifier: GPL-2.0-only */
/*
 * spoof_cmdline_policy.c - bootconfig spoof decision (L layer)
 */

#include <linux/kernel.h>
#include <linux/slab.h>
#include <linux/string.h>

#include "spoof_cmdline_phys.h"
#include "spoof_cmdline_policy.h"

/* Allocate first, publish second.  "default"/"restore" restores stock pointers live. */
int spoof_cmdline_set(const char *fake)
{
	char *dup;

	if (!fake || !strcmp(fake, "default") || !strcmp(fake, "restore")) {
		spoof_cmdline_restore();
		return 0;
	}
	dup = kstrdup(fake, GFP_KERNEL);
	if (!dup)
		return -ENOMEM;
	spoof_cmdline_publish(dup);
	return 0;
}
