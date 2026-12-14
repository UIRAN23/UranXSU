#ifndef __KSU_H_AVC_SPOOF
#define __KSU_H_AVC_SPOOF

#ifdef CONFIG_KSU_AVC_SPOOF
void ksu_avc_spoof_init(void);
void ksu_avc_spoof_exit(void);
#else
static inline void ksu_avc_spoof_init(void)
{
}
static inline void ksu_avc_spoof_exit(void)
{
}
#endif

#endif /* __KSU_H_AVC_SPOOF */
