#ifndef __KSU_H_UTS_SPOOF
#define __KSU_H_UTS_SPOOF

#include <linux/rwsem.h>
#include <linux/utsname.h>

#ifdef CONFIG_KSU_UTS_SPOOF
void ksu_spoof_version(const char *spoof_release, const char *spoof_version);
int ksu_set_spoof_version(const char *release, const char *version);
#else
static inline void ksu_spoof_version(const char *spoof_release, const char *spoof_version)
{
    (void)spoof_release;
    (void)spoof_version;
}
static inline int ksu_set_spoof_version(const char *release, const char *version)
{
    (void)release;
    (void)version;
    return -EOPNOTSUPP;
}
#endif

#endif /* __KSU_H_UTS_SPOOF */
