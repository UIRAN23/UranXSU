/* SPDX-License-Identifier: GPL-2.0-only */
#include <linux/spinlock.h>
#include <linux/string.h>
#include "susfs_log.h"
#include "susfs_hooks.h"
#include "susfs_uname_data.h"
#include "susfs_uname_policy.h"
#include "susfs_uname_phys.h"

bool susfs_uname_snapshot(long result, bool has_buffer, struct susfs_uname_values *out)
{
	unsigned long flags;

	if (!susfs_uname_should_apply(result, READ_ONCE(susfs_uname_enabled), has_buffer))
		return false;
	spin_lock_irqsave(&susfs_uname_buf_lock, flags);
	*out = susfs_uname_state_values;
	spin_unlock_irqrestore(&susfs_uname_buf_lock, flags);
	return true;
}

static int uname_register_locked(struct susfs_hook *hook)
{
	int rc;

	if (susfs_uname_registered)
		return 0;
	rc = susfs_hook_register(hook);
	if (rc < 0)
		return rc;
	susfs_uname_registered = true;
	susfs_uname_inline = hook->backend == SUSFS_HOOK_BACKEND_INLINE;
	if (susfs_uname_inline)
		SUSFS_LOGI("uname spoof armed inline: release=%s version=%s\n",
			   susfs_uname_state_values.release, susfs_uname_state_values.version);
	else
		SUSFS_LOGI("uname spoof armed: release=%s version=%s\n",
			   susfs_uname_state_values.release, susfs_uname_state_values.version);
	return 0;
}

void susfs_uname_policy_init(struct susfs_hook *hook)
{
	susfs_uname_phys_init();
	susfs_uname_data_pad();
	if (READ_ONCE(susfs_uname_enabled) &&
	    (susfs_uname_state_values.release[0] || susfs_uname_state_values.version[0])) {
		bool uts_ok;
		int rc;

		if (!susfs_uname_state_values.release[0])
			strscpy_pad(susfs_uname_state_values.release,
				    susfs_uname_orig_values.release, SUSFS_UNAME_LEN);
		if (!susfs_uname_state_values.version[0])
			strscpy_pad(susfs_uname_state_values.version,
				    susfs_uname_orig_values.version, SUSFS_UNAME_LEN);

		mutex_lock(&susfs_uname_ctl_lock);
		uts_ok = susfs_uname_apply_uts(&susfs_uname_state_values);
		rc = uname_register_locked(hook);
		mutex_unlock(&susfs_uname_ctl_lock);

		if (rc && !uts_ok)
			pr_warn("uname: hook registration failed %d\n", rc);
		else
			SUSFS_LOGI("uname spoof armed: release=%s version=%s (uts=%s)\n",
				   susfs_uname_state_values.release,
				   susfs_uname_state_values.version,
				   uts_ok ? "ok" : "hook-only");
	} else {
		SUSFS_LOGI("uname spoof: disabled (enable via CMD_SUSFS_SET_UNAME; uts=%s)\n",
			   susfs_uname_uts_ready() ? "ready" : "hook-only");
	}
}

void susfs_uname_policy_exit(struct susfs_hook *hook)
{
	mutex_lock(&susfs_uname_ctl_lock);
	WRITE_ONCE(susfs_uname_enabled, false);
	susfs_uname_apply_uts(&susfs_uname_orig_values);
	if (susfs_uname_registered) {
		susfs_hook_unregister(hook);
		susfs_uname_registered = false;
		susfs_uname_inline = false;
	}
	mutex_unlock(&susfs_uname_ctl_lock);
}

int susfs_uname_set(struct susfs_hook *hook, const struct susfs_uname_values *input)
{
	struct susfs_uname_values orig, next;
	bool default_release = !strcmp(input->release, "default");
	bool default_version = !strcmp(input->version, "default");
	unsigned long flags;
	bool is_custom, uts_ok;
	int rc = 0;

	susfs_uname_read_current(&orig);
	strscpy_pad(next.release,
		    default_release ? orig.release : input->release,
		    SUSFS_UNAME_LEN);
	strscpy_pad(next.version,
		    default_version ? orig.version : input->version,
		    SUSFS_UNAME_LEN);
	is_custom = strcmp(next.release, orig.release) ||
		    strcmp(next.version, orig.version);

	mutex_lock(&susfs_uname_ctl_lock);
	spin_lock_irqsave(&susfs_uname_buf_lock, flags);
	susfs_uname_state_values = next;
	spin_unlock_irqrestore(&susfs_uname_buf_lock, flags);

	uts_ok = susfs_uname_apply_uts(&next);
	WRITE_ONCE(susfs_uname_enabled, is_custom);
	if (is_custom) {
		rc = uname_register_locked(hook);
		if (rc && uts_ok) {
			pr_warn("uname: hook registration failed %d (init_uts_ns updated)\n", rc);
			rc = 0;
		}
	}
	mutex_unlock(&susfs_uname_ctl_lock);

	if (!rc) {
		if (is_custom)
			SUSFS_LOGI("uname spoof set: release=%s version=%s (uts=%s)\n",
				   next.release, next.version,
				   uts_ok ? "ok" : "hook-only");
		else
			SUSFS_LOGI("uname spoof reset to stock: release=%s version=%s\n",
				   next.release, next.version);
	}
	return rc;
}
