# Vezfim

在 Android 手机上运行 Linux / Android RootFS 镜像的虚拟机应用。

- 包名：`com.vezfim.sy`
- 当前版本：**0.4.0**（versionCode 40）
- 最低系统：Android 8.0（minSdk 26） / 目标版本：Android 9（targetSdk 28，兼容 Android 8–15）
- 原生架构：ARM64（`lib/arm64-v8a/`）
- 启动引擎：**内置 QEMU 11.1.4**（x86_64 / arm64，含内置 VNC 画面）+ **内置 proot**（轻量 RootFS），不依赖任何第三方引擎
- 语言：Java（原生 View，无第三方 Java 依赖）
- 构建：不使用 Gradle，直接调用 Android SDK build-tools

## 当前能力

| 模块 | 状态 |
| --- | --- |
| 下载系统（14 个直链系统、多线路自选、一键测速、断点续传、HTTP 416 兼容、分块并发 1/2/4/8、限速、SHA-256 自动校验、通知栏进度） | 已实现 |
| 下载增强（任意链接下载、下载历史、收藏星标、重新下载、存储不足检查） | 已实现 |
| 本地镜像与 RootFS 导入（.iso / .img / .qcow2 / .raw / .tar / .tar.gz / .tgz） | 已实现 |
| 多实例管理（创建、启动 / 暂停 / 停止、重命名、克隆、备份导出 / 导入、快捷方式） | 已实现 |
| QEMU 引擎（内置 11.1.4，ISO/IMG/QCOW2/RAW，自动数据盘，内置 VNC 画面） | 已实现 |
| proot 引擎（RootFS，绑定 `/data` 持久化，Android 10+ 执行回退） | 已实现 |
| 悬浮提示新手教程（先常用功能后差异，带进度点，可跳过重看） | 已实现 |
| 快照（新建 / 恢复 / 丢弃 / 校验，暂停与刷入前自动快照） | 已实现 |
| 刷机与 OTA（完整 OTA、Recovery ZIP、Magisk / KernelSU、系统补丁、刷入前快照） | 已实现 |
| ADB 直连与 RootFS 内 shell 终端 | 已实现 |
| 九项设备映射（摄像头、麦克风、GPS、Wi-Fi、蓝牙、基站、传感器、震动、电量） | 已实现 |
| 工具箱（诊断中心、存储清理、SHA-256 手动校验、使用统计、导出报告） | 已实现 |
| 个性化（6 色主题、字体 4 档、应用锁 PIN、每日贴士、快速恢复） | 已实现 |
| 悬浮窗运行、运行日志、共享目录、定时关机、画面常亮 | 已实现 |
| 全屏进度启动页、紧凑自绘导航栏 | 已实现 |
| KVM 硬件加速 | **未内置**（QEMU 使用 TCG 软件模拟，较慢但兼容） |

> **能力边界**：QEMU 以 TCG 软件模拟运行，无 KVM 硬件加速；proot 为用户态 RootFS 运行。刷机流程会执行校验、刷入前快照与刷入包登记，实际系统分区写入取决于 RootFS 内工具与宿主权限。

## 下载与版本说明

[releases/README.md](releases/README.md) 是版本总索引；**每个 APK 旁边都有同名 `.md` 文档，包含该版本的单独介绍、包信息、更新内容与已知限制**：

| 版本 | 安装包 | 单独介绍与更新内容 |
| --- | --- | --- |
| **0.4.0** | [Vezfim-0.4.0.apk](releases/Vezfim-0.4.0.apk) | [Vezfim-0.4.0.md](releases/Vezfim-0.4.0.md) — 当前推荐，修复下载、线路自选、悬浮教程与 19 项独家功能 |
| 0.3.0 | [Vezfim-0.3.0.apk](releases/Vezfim-0.3.0.apk) | [Vezfim-0.3.0.md](releases/Vezfim-0.3.0.md) — 新增 QEMU 引擎、内置 VNC、首页改版与萌新教程 |
| 0.2.1 | [Vezfim-0.2.1.apk](releases/Vezfim-0.2.1.apk) | [Vezfim-0.2.1.md](releases/Vezfim-0.2.1.md) — 纯 Vezfim proot 引擎并修复原生库路径 |
| 0.2.0 | [Vezfim-0.2.0.apk](releases/Vezfim-0.2.0.apk) | [Vezfim-0.2.0.md](releases/Vezfim-0.2.0.md) — 多实例 / 快照 / 映射 / 全屏启动页 |
| 0.1.0 | [Vezfim-0.1.0.apk](releases/Vezfim-0.1.0.apk) | [Vezfim-0.1.0.md](releases/Vezfim-0.1.0.md) — 卡片式界面重构与本地镜像管理 |
| 0.0.2 | [Vezfim-0.0.2.apk](releases/Vezfim-0.0.2.apk) | [Vezfim-0.0.2.md](releases/Vezfim-0.0.2.md) — 设计系统与并发下载器 |
| 0.0.1 | [Vezfim-0.0.1.apk](releases/Vezfim-0.0.1.apk) | [Vezfim-0.0.1.md](releases/Vezfim-0.0.1.md) — 首个可安装外壳版本 |

**签名兼容**：0.0.1 / 0.0.2 与 0.1.0 及之后版本使用不同签名证书，从 0.0.x 升级到 0.1.0+ 需先卸载旧版（会清除应用内已下载镜像）；0.1.0 → 0.2.0 → 0.2.1 → 0.3.0 → 0.4.0 可直接覆盖安装。

## 目录结构

```
source/                       最新源码（0.4.0）
  src/java/com/vezfim/sy/      Java 源文件（41 个）
  res/                         资源（含 5 档 mipmap 图标）
  lib/arm64-v8a/               内置 proot 原生库
  assets/qemu.tgz              QEMU 11.1.4 引擎、依赖库与固件（约 29 MB）
  AndroidManifest.xml
  build.sh                     构建与签名脚本
  vezfim-release.keystore      发布签名密钥
releases/                     各版本 APK 与同名介绍文档
  README.md                    版本索引与签名说明
docs/                          0.0.1 / 0.0.2 早期说明
```

## 构建

依赖 JDK 17 与 Android SDK build-tools 34.0.0，设置 `ANDROID_HOME` 后执行：

```bash
cd source
ANDROID_HOME=/path/to/android-sdk bash build.sh
```

流水线：`aapt2 compile` → `aapt2 link`（含 `assets/qemu.tgz`，tgz 不压缩存储）→ `javac` → `d8` → 追加 `classes.dex` → 打包 `lib/arm64-v8a` → `zipalign` → `apksigner` 签名并校验。

QEMU 引擎来源：Termux/Android bionic 构建的 `qemu-system-x86_64` / `qemu-system-aarch64` 11.1.4（GPL-2.0），依赖库与 SeaBIOS / VGABIOS / EDK2 固件一并打包。
