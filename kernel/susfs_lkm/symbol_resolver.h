/* SPDX-License-Identifier: GPL-2.0 */
#ifndef __SUSFS_SYMBOL_RESOLVER_H
#define __SUSFS_SYMBOL_RESOLVER_H

/* Namespace SusFS resolver symbols to prevent link collisions inside kernelsu.ko. */
#define ksu_resolve_symbol_for_functable_hook susfs_resolve_symbol_for_functable_hook
#define find_kernel_symbol_exact susfs_find_kernel_symbol_exact
#define find_kernel_symbol_exact_any susfs_find_kernel_symbol_exact_any
#define ksu_find_symbol_all susfs_find_symbol_all
#define ksu_kallsyms_lookup_name susfs_kallsyms_lookup_name
#define ksu_symbol_name_of susfs_symbol_name_of
#define ksu_symbol_is_start susfs_symbol_is_start
#define ksu_addr_is_named susfs_addr_is_named
#define ksu_init_symbol_resolver susfs_init_symbol_resolver

void *ksu_resolve_symbol_for_functable_hook(const char *symbol_name);
unsigned long find_kernel_symbol_exact(const char *symbol_name);
unsigned long find_kernel_symbol_exact_any(const char *symbol_name);
int ksu_find_symbol_all(const char *name, unsigned long *addrs, int max);
unsigned long ksu_kallsyms_lookup_name(const char *name);
int ksu_symbol_name_of(unsigned long addr, char *buf, char **module_out);
int ksu_symbol_is_start(unsigned long addr, const char *name);
int ksu_addr_is_named(unsigned long addr, const char *name);
int ksu_init_symbol_resolver(void);

#endif
