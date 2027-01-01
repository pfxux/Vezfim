# Vezfim 0.2.1（当前推荐）

> 安装包：[Vezfim-0.2.1.apk](Vezfim-0.2.1.apk) · 纯 Vezfim 内置 proot 引擎，修复原生库路径

## 软件介绍

Vezfim 0.2.1 是当前的推荐版本。完整保留 0.2.0 的多实例、快照、刷机与 OTA、ADB、九项设备映射、悬浮窗、日志、全屏进度启动页与自绘紧凑导航栏，并**彻底移除 AndVM / AndBox / GSI 引擎相关引用**，只使用 Vezfim 自带的 proot 引擎运行 RootFS。

## 包信息

| 项目 | 值 |
| --- | --- |
| 包名 | `com.vezfim.sy` |
| 版本 | versionCode `21` / versionName `0.2.1` |
| 系统要求 | Android 8.0+（minSdk 26 / targetSdk 34） |
| 原生架构 | arm64-v8a |
| 安装包大小 | 283,848 字节（278 KB） |
| APK SHA-256 | `01f4f209ae53ccbe57a39374247874a61efefd494e22aa49795312eec80df4a6` |
| 签名证书 SHA-256 | `c0a548f8a7b5e3d6d621f10239904473581322b8c00a08b5c0b0ad4baa86ca41` |

与 0.1.0 / 0.2.0 签名一致，可直接覆盖安装。

## 更新内容（相对 0.2.0）

### 引擎与兼容性
- **修复原生库路径**：4 个内置 proot 库（`libproot.so`、`libprootloader.so`、`libtalloc.so`、`libandroid-shmem.so`）正确打包至 `lib/arm64-v8a/`，Android 可正常识别并加载到 `nativeLibraryDir`。
- **Android 10+ W^X 执行回退**：当系统限制直接从原生库目录执行 proot 时，自动将库复制到应用私有目录 `files/engine` 并赋予执行权限，同时设置 `LD_LIBRARY_PATH`，避免启动被系统拒绝。
- **纯 Vezfim 引擎**：不依赖任何 AndVM / AndBox / GSI 第三方引擎。

### 清理与命名
- 全项目移除 `AndVM` / `AndBox` / `GSI` 字样：配置类 `AndVmPrefs` 改为 `VezfimPrefs`，共享配置改为 `vezfim_vm`，共享目录挂载路径改为 `/sdcard/Vezfim Share`。
- 设置页与刷机页说明更新为如实描述内置 proot 引擎，不再引用外部引擎。
- 主界面版本标识更新为 `0.2.1 · 本地虚拟机`。

### 保留功能
- 全屏进度启动页（仅底部进度条与进度提示）、紧凑 4 项自绘导航栏、全 Canvas 自绘图标。
- ROM 市场 / 镜像下载（多线路测速、分块并发、断点续传、取消、仅 Wi-Fi）、本地导入。
- 多实例管理、snapshot 快照、刷机与 OTA、ADB 直连与终端、九项设备映射、悬浮窗、运行日志、备份导出。

## 能力边界

- 启动引擎为 Vezfim 内置 **proot**，可启动 `.tar / .tar.gz / .tgz` 解包的 RootFS，并非 QEMU / KVM 硬件虚拟化。
- 刷机页会执行校验、刷入前快照与刷入包登记；实际系统分区写入取决于 RootFS 内工具与宿主权限。
- 仅支持 ARM64 设备。

## 安装

```bash
adb install -r Vezfim-0.2.1.apk
```
