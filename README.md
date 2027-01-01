# Vezfim

在 Android 手机上运行 Linux / Android RootFS 镜像的虚拟机应用。

- 包名：`com.vezfim.sy`
- 当前版本：**0.2.1**（versionCode 21）
- 最低系统：Android 8.0（minSdk 26） / 目标系统：Android 14（targetSdk 34）
- 原生架构：ARM64（`lib/arm64-v8a/`）
- 启动引擎：**Vezfim 内置 proot**，不依赖 AndVM / AndBox / GSI 等第三方引擎
- 语言：Java（原生 View，无第三方 Java 依赖）
- 构建：不使用 Gradle，直接调用 Android SDK build-tools

## 当前能力

| 模块 | 状态 |
| --- | --- |
| ROM 市场与镜像下载（多线路测速、4 分块并发、断点续传、取消、仅 Wi-Fi） | 已实现 |
| 本地镜像与 RootFS 导入（.iso / .img / .qcow2 / .raw / .tar / .tar.gz / .tgz） | 已实现 |
| 多实例管理（创建、启动 / 暂停 / 停止、重命名、克隆、备份导出 / 导入、快捷方式） | 已实现 |
| 启动引擎（内置 proot，绑定 `/data` 持久化，Android 10+ 执行回退） | 已实现 |
| 快照（新建 / 恢复 / 丢弃 / 校验，暂停与刷入前自动快照） | 已实现 |
| 刷机与 OTA（完整 OTA、Recovery ZIP、Magisk / KernelSU、系统补丁、刷入前快照） | 已实现 |
| ADB 直连与 RootFS 内 shell 终端 | 已实现 |
| 九项设备映射（摄像头、麦克风、GPS、Wi-Fi、蓝牙、基站、传感器、震动、电量） | 已实现 |
| 悬浮窗运行、运行日志、共享目录 | 已实现 |
| 全屏进度启动页、紧凑自绘导航栏、浅色 / 深色主题 | 已实现 |
| QEMU / KVM 硬件虚拟化 | **未内置** |

> **能力边界**：启动引擎为 proot 用户态 RootFS 运行，不是 QEMU / KVM 硬件虚拟化。刷机流程会执行校验、刷入前快照与刷入包登记，实际系统分区写入取决于 RootFS 内工具与宿主权限。

## 下载与版本说明

[releases/README.md](releases/README.md) 是版本总索引；**每个 APK 旁边都有同名 `.md` 文档，包含该版本的单独介绍、包信息、更新内容与已知限制**：

| 版本 | 安装包 | 单独介绍与更新内容 |
| --- | --- | --- |
| **0.2.1** | [Vezfim-0.2.1.apk](releases/Vezfim-0.2.1.apk) | [Vezfim-0.2.1.md](releases/Vezfim-0.2.1.md) — 当前推荐，纯 Vezfim proot 引擎并修复原生库路径 |
| 0.2.0 | [Vezfim-0.2.0.apk](releases/Vezfim-0.2.0.apk) | [Vezfim-0.2.0.md](releases/Vezfim-0.2.0.md) — 多实例 / 快照 / 映射 / 全屏启动页 |
| 0.1.0 | [Vezfim-0.1.0.apk](releases/Vezfim-0.1.0.apk) | [Vezfim-0.1.0.md](releases/Vezfim-0.1.0.md) — 卡片式界面重构与本地镜像管理 |
| 0.0.2 | [Vezfim-0.0.2.apk](releases/Vezfim-0.0.2.apk) | [Vezfim-0.0.2.md](releases/Vezfim-0.0.2.md) — 设计系统与并发下载器 |
| 0.0.1 | [Vezfim-0.0.1.apk](releases/Vezfim-0.0.1.apk) | [Vezfim-0.0.1.md](releases/Vezfim-0.0.1.md) — 首个可安装外壳版本 |

**签名兼容**：0.0.1 / 0.0.2 与 0.1.0 及之后版本使用不同签名证书，从 0.0.x 升级到 0.1.0+ 需先卸载旧版（会清除应用内已下载镜像）；0.1.0 → 0.2.0 → 0.2.1 可直接覆盖安装。

## 目录结构

```
source/                       最新源码（0.2.1）
  src/java/com/vezfim/sy/      Java 源文件
  res/                         资源（含 5 档 mipmap 图标）
  lib/arm64-v8a/               内置 proot 原生库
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

流水线：`aapt2 compile` → `aapt2 link` → `javac` → `d8` → 追加 `classes.dex` → 打包 `lib/arm64-v8a` → `zipalign` → `apksigner` 签名并校验。
