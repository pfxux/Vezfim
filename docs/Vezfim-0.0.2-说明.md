---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: 9f05ceaf8236527df64dfbd636ee550e_3e57ab52037311f292fc5254008d8a86
    ReservedCode1: evBxQSusH2qGcCYFYpgc+jhFWgzRj7+YgvjRMYhz5YsnzELCgSh65dil0xwEJGpTruBnCrY3D4f5dYOB95BiwPpcfm45cMRfoubtuv+PTRtCcp2Vo4O7bjn4mk8nuAPE4+Z991QF/TtiYl/S8KE+rEc7WLE0RLFhTEIvHZ7Ox+VZ60RWwNcGlI4/chE=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: 9f05ceaf8236527df64dfbd636ee550e_3e57ab52037311f292fc5254008d8a86
    ReservedCode2: evBxQSusH2qGcCYFYpgc+jhFWgzRj7+YgvjRMYhz5YsnzELCgSh65dil0xwEJGpTruBnCrY3D4f5dYOB95BiwPpcfm45cMRfoubtuv+PTRtCcp2Vo4O7bjn4mk8nuAPE4+Z991QF/TtiYl/S8KE+rEc7WLE0RLFhTEIvHZ7Ox+VZ60RWwNcGlI4/chE=
---

# Vezfim 0.0.2 说明

## 基本信息

| 项目 | 值 |
| --- | --- |
| 包名 | com.vezfim.sy |
| 版本 | versionCode 2 / versionName 0.0.2 |
| 最低系统 | Android 8.0（minSdk 26） |
| 目标系统 | Android 14（targetSdk 34） |
| 安装包大小 | 87,257 字节 |
| APK SHA-256 | 2e25c271f5291139d2bd6d24f05fc3e6de930ae9bfdb8a0c9ee56db147100245 |
| 签名 | CN=Vezfim, OU=Vezfim, O=Vezfim, L=NA, ST=NA, C=CN |
| 证书 SHA-256 | 80b8891ff875eeac6038831497eab8fee25a3ce49a00b764df324efa180794d0 |

签名与 0.0.1 一致，可直接覆盖安装，无需先卸载。

## 0.0.2 相对 0.0.1 的改动

### 界面
- 重写设计系统 `Ui.java`：统一浅色/深色两套色板（BG/CARD/NAV/TEXT/SUB/ACCENT/DIVIDER/STROKE），统一圆角、间距、字号与按钮样式。
- 新增 `Theme.java`：主题三态（跟随系统 / 浅色 / 深色），全局统一取色入口。
- 新增 `ProgressLine.java`：自绘进度条，支持下载进度与速度显示。
- 主界面改为 header + 可滚动内容区 + 底部导航栏结构，切换页面不再重建整屏。

### 镜像与下载
- `MirrorCatalog.java` 扩充为 9 个系统、三大分类：
  - Android：Bliss OS 15（Android 12L）、Bliss OS 14（Android 11）、Android-x86 9.0-r2、Android-x86 7.1-r5
  - Linux：Alpine Linux 3.20.9、Debian 13.8.0、Ubuntu Server 24.04.5 LTS
  - Windows：Windows 11 23H2、Windows 10 22H2
- 每个镜像标注文件大小，并内置多线路（官方 / 清华 / 华为云）。
- `Downloader.java` 重写：多线路测速排序择优、4 分块并发下载（最小分块 2MB）、断点续传、实时速度计算、可取消；UA 更新为 `Vezfim/0.0.2 (Android)`。
- 下载页支持按分类过滤（全部 / Android / Linux / Windows），带进度条与速度显示，单任务锁避免并发冲突。

### 启动与操作
- 修复启动链路 bug，启动镜像跳转新的 `LaunchActivity` 运行界面。
- `LaunchActivity` 提供底部操作栏（返回 / 键盘 / 全屏 / 设置 / 退出）与可拖动悬浮球，位置与透明度由设置项控制。
- 引导页（`BootPage`）新增本地镜像导入（系统文件选择器）、删除二次确认。

### 设置项
- 新增并可持久化：主题、分辨率、内存大小（默认 2048MB）、CPU 核心数（默认 2）、显示链路、操作模式、悬浮球开关与透明度、增强模式。

## 安装方式

1. 手机开启「允许安装未知来源应用」。
2. 安装 `Vezfim-0.0.2.apk`（覆盖安装即可，签名与 0.0.1 相同）。
3. 首次进入主界面，在「下载」页选择系统镜像并下载，或在「引导」页导入本地镜像文件。

## 能力边界（如实声明）

- 本应用为**界面外壳与流程演示**，未内置 QEMU、VNC、KVM 等虚拟化引擎，所选镜像**无法真正启动**为可交互的虚拟机系统。
- 「运行」界面为布局与交互演示：操作栏、悬浮球、全屏切换可用，但不连接任何后端图形通道。
- 镜像下载、断点续传、多线路择优、本地导入、配置持久化、主题切换为真实实现。
- 部分镜像站点对境外或自动化请求返回 403/404，实际可用线路以运行时测速结果为准。

## 源码包内容

`Vezfim-0.0.2-src.zip`（79KB，43 个文件）含 `src/java/com/vezfim/sy/` 下 13 个 Java 源文件、`res/` 资源、`AndroidManifest.xml`、`run_build.sh` 构建脚本与图标生成脚本 `tools/make_icons_v2.py`。已排除构建目录、日志、签名库（`keys/vezfim.jks`）与旧版备份。签名库仍保留在工程目录中，如需自行打包请自备或复用该库（口令不在源码包内）。

## 构建方式（不使用 Gradle）

```
bash run_build.sh
```

流水线：aapt2 compile → aapt2 link → javac → d8 → 追加 classes.dex → zipalign → keytool → apksigner，共 8 步。依赖 JDK 17 与 Android SDK build-tools 34.0.0。
*（内容由AI生成，仅供参考）*
