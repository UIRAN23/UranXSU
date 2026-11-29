#ifndef __KSU_H_APK_V2_SIGN
#define __KSU_H_APK_V2_SIGN

#include <linux/types.h>
#include "ksu.h"

/*
 * Upper bound for the first DER-encoded certificate of an APK v2 signing
 * block. A 1 KiB ceiling used to reject managers signed with 4096-bit RSA
 * keys (~1.2 KiB DER cert). Share with dynamic_manager so accepted sizes
 * always verify cleanly without putting large buffers on the kernel stack.
 */
#define KSU_APK_CERT_MAX_SIZE 8192U

bool is_manager_apk(char *path, u8 *signature_index);
int get_pkg_from_apk_path(char *pkg, const char *path);

bool is_dynamic_manager_apk(char *path, int *signature_index);

#endif