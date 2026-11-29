#ifndef __KSU_H_AVC_COMPAT
#define __KSU_H_AVC_COMPAT

#include <linux/cred.h>
#include <linux/version.h>

#include "avc.h"
#include "compat/kernel_compat.h"
#include "objsec.h"

// 6.6+ or 4.14-
// android has backport in 4.14
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 6, 0) ||                                                                   \
    (LINUX_VERSION_CODE < KERNEL_VERSION(5, 10, 0) && !defined(KSU_COMPAT_USE_SELINUX_STATE))
#define ksu_avc_has_perm_compat(...) avc_has_perm(__VA_ARGS__)
#else
#define ksu_avc_has_perm_compat(...) avc_has_perm(&selinux_state, __VA_ARGS__)
#endif

static inline u32 ksu_avc_current_sid(void)
{
#ifdef KSU_COMPAT_HAS_CURRENT_SID
    return current_sid();
#elif LINUX_VERSION_CODE < KERNEL_VERSION(5, 10, 0) && !defined(KSU_COMPAT_USE_SELINUX_STATE)
    const struct task_security_struct *tsec = current_security();
    return tsec->sid;
#elif LINUX_VERSION_CODE < KERNEL_VERSION(6, 18, 0)
    const struct task_security_struct *tsec = selinux_cred(current_cred());
    return tsec->sid;
#else
    const struct cred_security_struct *tsec = selinux_cred(current_cred());
    return tsec->sid;
#endif
}

#endif
