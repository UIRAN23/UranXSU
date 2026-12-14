# NoMount upstream provenance

NoMount is vendored into UranXSU so that `<kmi>_nomount.ko` modules are compiled
by this repository's own CI pipeline instead of being downloaded at runtime.

Only the kernel-side sources (`kernel/src/`) are vendored here; the userspace
keyring protocol is implemented natively in Rust inside `userspace/ksud`.

## Pinned sources

- Upstream repository: https://github.com/maxsteeel/nomount (protocol v23)
- Vendored kernel sources from `kernel/src/`: `nomount.c` (with `nm_unwrap_virtual_backing`),
  `nomount.h`, `Kconfig`, `Makefile`
- Build harness (`build-lkm.sh`, `NOTICE`) adapted from FinaSU's `userspace/nomount/`

## License mapping

- `kernel/**`: GNU General Public License v2.0 (`kernel/LICENSE`), declaring
  `MODULE_LICENSE("GPL")` and `MODULE_AUTHOR("maxsteeel")`.
- Top-level `LICENSE`: GNU General Public License v3.0 text retained for provenance.
- `build-lkm.sh`: `SPDX-License-Identifier: GPL-2.0-only`.
