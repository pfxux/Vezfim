# Vezfim 0.0.2

> 安装包：[Vezfim-0.0.2.apk](Vezfim-0.0.2.apk) · 界面设计系统与下载器重写

## 软件介绍

在 0.0.1 的基础上重写了整套设计系统与下载模块，统一浅色 / 深色色板，扩充镜像目录至 9 个系统，并引入多线路测速择优与分块并发下载。运行界面改为独立的 `LaunchActivity`，提供底部操作栏与可拖动悬浮球。

## 包信息

| 项目 | 值 |
| --- | --- |
| 包名 | `com.vezfim.sy` |
| 版本 | versionCode `2` / versionName `0.0.2` |
| 系统要求 | Android 8.0+（minSdk 26 / targetSdk 34） |
| 架构 | 通用（无原生库） |
| 安装包大小 | 87,257 字节（86 KB） |
| APK SHA-256 | `2e25c271f5291139d2bd6d24f05fc3e6de930ae9bfdb8a0c9ee56db147100245` |
| 签名证书 SHA-256 | `80b8891ff875eeac6038831497eab8fee25a3ce49a00b764df324efa180794d0` |

与 0.0.1 签名一致，可直接覆盖安装。

## 更新内容（相对 0.0.1）

### 界面
- 重写 `Ui.java`：统一浅色 / 深色两套色板（BG / CARD / NAV / TEXT / SUB / ACCENT / DIVIDER / STROKE），统一圆角、间距、字号与按钮样式。
- 新增 `Theme.java`：主题三态（跟随系统 / 浅色 / 深色），全局统一取色入口。
- 新增 `ProgressLine.java`：自绘进度条，支持下载进度与速度显示。
- 主界面改为 header + 可滚动内容区 + 底部导航栏结构，切换页面不再重建整屏。

### 镜像与下载
- `MirrorCatalog.java` 扩充为 9 个系统、三大分类：
  - Android：Bliss OS 15（Android 12L）、Bliss OS 14（Android 11）、Android-x86 9.0-r2、Android-x86 7.1-r5
  - Linux：Alpine Linux 3.20.9、Debian 13.8.0、Ubuntu Server 24.04.5 LTS
  - Windows：Windows 11 23H2、Windows 10 22H2
- 每个镜像标注文件大小，内置多线路（官方 / 清华 / 华为云）。
- `Downloader.java` 重写：多线路测速排序择优、4 分块并发（最小分块 2 MB）、断点续传、实时速度、可取消；UA 更新为 `Vezfim/0.0.2 (Android)`。
- 下载页支持按分类过滤（全部 / Android / Linux / Windows），单任务锁避免并发冲突。

### 启动与操作
- 修复启动链路，启动镜像跳转新的 `LaunchActivity`。
- `LaunchActivity` 提供底部操作栏（返回 / 键盘 / 全屏 / 设置 / 退出）与可拖动悬浮球，位置与透明度由设置项控制。
- 引导页新增本地镜像导入与删除二次确认。

### 设置
- 新增并可持久化：主题、分辨率、内存大小（默认 2048 MB）、CPU 核心数（默认 2）、显示链路、操作模式、悬浮球开关与透明度、增强模式。

## 已知限制

- 仍为**界面外壳与流程演示**，未内置 QEMU / VNC / KVM 等虚拟化引擎，镜像无法真正启动为可交互系统。
- 部分镜像站点对境外或自动化请求返回 403 / 404，实际可用线路以运行时测速结果为准。

## 安装

```bash
adb install -r Vezfim-0.0.2.apk
```

历史版本说明另见 [docs/Vezfim-0.0.2-说明.md](../docs/Vezfim-0.0.2-说明.md)。
