# Vezfim 0.0.1

> 安装包：[Vezfim-0.0.1.apk](Vezfim-0.0.1.apk) · 首个可安装外壳版本

## 软件介绍

Vezfim 是面向 Android 的虚拟机 / 系统镜像管理外壳应用。0.0.1 是第一个可安装运行的版本，建立了「下载镜像 → 启动镜像 → 设置参数」的核心流程，采用顶部三页导航，所有设置项持久化到本地。

## 包信息

| 项目 | 值 |
| --- | --- |
| 包名 | `com.vezfim.sy` |
| 版本 | versionCode `1` / versionName `0.0.1` |
| 系统要求 | Android 8.0+（minSdk 26 / targetSdk 34） |
| 架构 | 通用（无原生库） |
| 安装包大小 | 83,161 字节（82 KB） |
| APK SHA-256 | `692ebe2eedefb8d354833d6c16e388ee70d1470d60663cb09596d01d8e63da39` |
| 签名证书 SHA-256 | `80b8891ff875eeac6038831497eab8fee25a3ce49a00b764df324efa180794d0` |

## 更新内容（首个版本）

- 建立顶部三页导航：下载、启动、设置。
- 下载页按 Windows / Linux 分类，提供 Windows 11、Windows 10 官方下载页入口，以及 Alpine Linux 3.20.9、Debian 13.8.0、Ubuntu Server 24.04.5 LTS 官方 ISO 直链。
- 启动页列出已下载 / 已导入镜像，提供「导入本地镜像」入口。
- 设置页支持分辨率、显示增强、显示链路、操作模式、浅色 / 暗色 / 跟随系统主题。
- 不使用 Gradle，直接通过 Android SDK build-tools 构建并签名。

## 已知限制

- 仅为界面外壳与流程演示，**未内置 QEMU / VNC / KVM 虚拟化引擎**，镜像无法真正开机运行。
- 无原生库，不含启动引擎。

## 安装

```bash
adb install -r Vezfim-0.0.1.apk
```

历史版本说明另见 [docs/Vezfim-0.0.1-说明.md](../docs/Vezfim-0.0.1-说明.md)。
