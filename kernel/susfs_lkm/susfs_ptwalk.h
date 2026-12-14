/* SPDX-License-Identifier: GPL-2.0-only */
#ifndef __SUSFS_PTWALK_H
#define __SUSFS_PTWALK_H

#ifdef __aarch64__
#include <linux/errno.h>
#include <linux/version.h>
#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 11, 0)
#include <linux/math.h>
#else
#include <linux/kernel.h>
#include <linux/math64.h>
#endif
#include <linux/mm.h>
#include <linux/types.h>
#include <asm/memory.h>
#include <asm/pgtable.h>
#include <asm/sysreg.h>

/*
 * Walk kernel VA space using the live TTBR1 geometry from TCR_EL1 rather than
 * compile-time PGDIR_SHIFT / CONFIG_PGTABLE_LEVELS so 48-bit GKI builds safely
 * walk 39-bit 3-level vendor kernels without indexing past or off the root.
 *
 * Level outputs match HK_WALK_*: 0=PTE, 1=PMD, 2=PUD, 3=P4D/top.
 */
static inline int susfs_tcr_walk_pt(struct mm_struct *mm, unsigned long addr,
				      unsigned long *pa_out, unsigned long *desc_out,
				      pte_t **pte_out, int *level_out)
{
	u64 tcr = read_sysreg(tcr_el1);
	unsigned int tg1 = (tcr >> 30) & 3;
	unsigned int page_shift = tg1 == 2 ? 12 : tg1 == 1 ? 14 : tg1 == 3 ? 16 : 0;
	unsigned int va_bits = 64 - ((tcr >> 16) & 63);
	unsigned int stride, levels;
	int i;
	u64 *table;

	if (!mm || !mm->pgd)
		return -ENOENT;
	if (!tg1 || page_shift != PAGE_SHIFT || va_bits <= page_shift)
		return -EINVAL;
	stride = page_shift - 3;
	if (!stride || (va_bits - page_shift) > stride * 5)
		return -EINVAL;
	levels = DIV_ROUND_UP(va_bits - page_shift, stride);
	if (levels < 2 || levels > 5)
		return -EINVAL;

	table = (u64 *)mm->pgd;
	for (i = (int)levels - 1; i >= 0; i--) {
		unsigned int shift = page_shift + (unsigned int)i * stride;
		unsigned int width = (i == (int)levels - 1) ? (va_bits - shift) : stride;
		unsigned long idx, desc;
		phys_addr_t phys;

		if (!width || width > stride)
			return -EINVAL;
		idx = (addr >> shift) & ((1UL << width) - 1);
		desc = READ_ONCE(table[idx]);
		if (!(desc & 1UL))
			return -ENOENT;

		if (i == 0) {
			if ((desc & 3UL) != 3UL)
				return -ENOENT;
			phys = __pte_to_phys(__pte(desc));
			if (pa_out)
				*pa_out = (unsigned long)(phys + (addr & ((1UL << page_shift) - 1)));
			if (desc_out)
				*desc_out = desc;
			if (pte_out)
				*pte_out = (pte_t *)&table[idx];
			if (level_out)
				*level_out = 0;
			return 0;
		}

		if ((desc & 3UL) == 1UL) {
			phys = __pte_to_phys(__pte(desc)) & ~((phys_addr_t)((1ULL << shift) - 1));
			if (pa_out)
				*pa_out = (unsigned long)(phys + (addr & ((1UL << shift) - 1)));
			if (desc_out)
				*desc_out = desc;
			if (pte_out)
				*pte_out = NULL;
			if (level_out)
				*level_out = i <= 3 ? i : 3;
			return 0;
		}

		if ((desc & 3UL) != 3UL)
			return -ENOENT;

		phys = __pte_to_phys(__pte(desc)) & PAGE_MASK;
		table = (u64 *)phys_to_virt(phys);
	}

	return -ENOENT;
}

#endif /* __aarch64__ */
#endif /* __SUSFS_PTWALK_H */
