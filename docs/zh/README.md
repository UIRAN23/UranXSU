# UranXSU

一个 [`tiann/KernelSU`](https://github.com/tiann/KernelSU) 的下游分支，集成 Material 3 Expressive UI、内置 SUSFS、NoMount 与 NyaZygisk。

[![最新发行](https://img.shields.io/github/v/release/UIRAN23/UranXSU?label=Release&logo=github)](https://github.com/UIRAN23/UranXSU/releases/latest)
[![Kernel License: GPL v2](https://img.shields.io/badge/License-GPL%20v2-orange.svg?logo=gnu)](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)
[![其他部分 License：GPL v3](https://img.shields.io/github/license/UIRAN23/UranXSU?logo=gnu)](../../LICENSE)

## 特性

1. 基于内核的 `su` 和权限管理。
2. 支持内置 NoMount VFS 路径重定向与 [metamodules](https://kernelsu.org/zh_CN/guide/metamodule.html) 挂载引擎。
3. 内置 SUSFS 管理器与 SUSFS LKM 自动加载，内置 NyaZygisk 运行时与配置。
4. [App Profile](https://kernelsu.org/zh_CN/guide/app-profile.html)：精细化应用权限与隐藏控制。
5. 可高度自定义的管理器外观（主页卡片、壁纸、自定义文本与 `.uxtheme` 导入/导出）。
6. 多管理器支持，默认支持使用 [官方 KernelSU](https://github.com/tiann/KernelSU) / [KOWSU](https://github.com/KOWX712/KernelSU) 作为管理器与 UranXSU 内核共同工作。

## 兼容状态

- 支持 GKI 2.0（内核 5.10+）以及带手动 Hook 的旧版内核（3.4+）。
- 支持架构：`arm64-v8a`、`armeabi-v7a`、`x86_64`。

## 许可证

- 目录 `kernel` 下所有文件为 [GPL-2.0-only](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)。
- 其余部分为 [GPL-3.0-or-later](https://www.gnu.org/licenses/gpl-3.0.html)。

## 鸣谢

- [KernelSU](https://github.com/tiann/KernelSU): 上游
- [FinaSU](https://github.com/LyraVoid/FinaSU) / [SukiSU-Nova](https://github.com/SukiSU-Nova/SukiSU-Nova)
- [NoMount](https://github.com/maxsteeel/nomount) / [SusFS-LKM-by-uran](https://github.com/UIRAN23/SusFS-LKM-by-uran)
- [kernel-assisted-superuser](https://git.zx2c4.com/kernel-assisted-superuser/about/) & [Magisk](https://github.com/topjohnwu/Magisk)
