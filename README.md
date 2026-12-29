# Vezfim

在 Android 手机上运行 Linux / Android 镜像的虚拟机应用。

- 包名：`com.vezfim.sy`
- 当前版本：**0.0.2**（versionCode 2）
- 最低系统：Android 8.0（minSdk 26） / 目标系统：Android 14（targetSdk 34）
- 语言：Java（原生 View，无第三方依赖）
- 构建：不使用 Gradle，直接调用 Android SDK build-tools

## 当前能力

| 模块 | 状态 |
| --- | --- |
| 镜像下载（多线路测速择优、4 分块并发、断点续传） | 已实现 |
| 本地镜像导入（.iso / .img / .qcow2 / .raw） | 已实现 |
| 镜像目录（Android / Linux / Windows 共 9 个系统） | 已实现 |
| 界面与主题（浅色 / 深色 / 跟随系统） | 已实现 |
| 显示、内存、CPU、操作模式等配置持久化 | 已实现 |
| 运行界面（底部操作栏 + 可拖动悬浮球） | 交互已实现 |
| 真实虚拟化引擎（QEMU / VNC / KVM） | **未内置** |

> 说明：当前版本为界面外壳与流程演示版。没有内置虚拟化引擎，所选镜像无法真正启动为可交互的虚拟机系统。「运行」界面为布局与交互演示，不连接任何后端图形通道。

## 目录结构

```
source/                     完整源码
  src/java/com/vezfim/sy/   13 个 Java 源文件
  res/                      资源（含 5 档 mipmap 图标）
  AndroidManifest.xml
  run_build.sh              8 步构建脚本
  build.sh                  旧版构建脚本
  tools/make_icons_v2.py    图标生成脚本
releases/                   历史 APK
docs/                       版本说明
```

## 构建

依赖 JDK 17 与 Android SDK build-tools 34.0.0。

```bash
cd source
bash run_build.sh
```

流水线共 8 步：`aapt2 compile` → `aapt2 link` → `javac` → `d8` → 追加 `classes.dex` → `zipalign` → `keytool` → `apksigner`。

签名库 (`keys/vezfim.jks`) 未包含在仓库中，如需自行打包请自备签名。

## 下载

见 [releases/](releases/) 目录中的 APK。各版本签名一致，可直接覆盖安装。

## 版本

| 版本 | 说明 |
| --- | --- |
| 0.0.2 | 重写 UI 设计系统、镜像目录扩充至 9 个系统、多线路并发下载、运行界面与悬浮球 |
| 0.0.1 | 首个可安装外壳版本 |

详细说明见 [docs/](docs/)。
