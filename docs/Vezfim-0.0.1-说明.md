---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: 9f05ceaf8236527df64dfbd636ee550e_0a982a2602a411f2b8f452540038ca45
    ReservedCode1: kae+RYFyrZp7x/+XVOrD3mpFrgkJCtdkBrgw1Fjj/jwv/J5LIN50Hg+5YAVDquuDsC6XJYclXGrxYuSJYwByFyjki+iWjO/kJzznH/4pGV3xqAyvYsxKg+CV8DIpxf7IbQ+r+GLsTkga47P01IZTJAImi/aYh8MXMtKWJVNI9Rl7JDaxKnuh3KEugoc=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: 9f05ceaf8236527df64dfbd636ee550e_0a982a2602a411f2b8f452540038ca45
    ReservedCode2: kae+RYFyrZp7x/+XVOrD3mpFrgkJCtdkBrgw1Fjj/jwv/J5LIN50Hg+5YAVDquuDsC6XJYclXGrxYuSJYwByFyjki+iWjO/kJzznH/4pGV3xqAyvYsxKg+CV8DIpxf7IbQ+r+GLsTkga47P01IZTJAImi/aYh8MXMtKWJVNI9Rl7JDaxKnuh3KEugoc=
---

# Vezfim 0.0.1

面向 Android 的虚拟机/系统镜像运行器外壳应用（对标 AndVM 形态）。

## 包信息

| 项 | 值 |
| --- | --- |
| 应用名 | Vezfim |
| 包名 / applicationId | com.vezfim.sy |
| versionCode / versionName | 1 / 0.0.1 |
| minSdk / targetSdk | 26 / 34 |
| 入口 Activity | com.vezfim.sy.MainActivity |
| 签名 | CN=Vezfim，SHA-256 80b8891ff875eeac6038831497eab8fee25a3ce49a00b764df324efa180794d0 |
| APK 体积 | 83,161 字节 |

## 界面结构

顶部导航三页：

1. 下载：按 Windows / Linux 分类，点击选择版本下载系统镜像。
   - Windows 11 / Windows 10：指向微软官方下载页（无稳定直链）。
   - Alpine Linux 3.20.9、Debian 13.8.0、Ubuntu Server 24.04.5 LTS：官方 ISO 直链，已验证可达。
2. 启动：列出已下载 / 已导入的系统镜像，支持「导入本地镜像」。
3. 设置：
   - 显示 → 分辨率
   - 显示 → 显示增强
   - 显示器 → 链接
   - 操作模式 → 触屏 / 键盘 / 其他
   - 主题 → 浅色 / 暗色 / 跟随系统

## 安装

```
adb install -r Vezfim-0.0.1.apk
```

## 构建方式

本包不使用 Gradle，直接调用 Android SDK build-tools：

aapt2 compile → aapt2 link → javac → d8 → 追加 classes.dex → zipalign → keytool 生成签名 → apksigner 签名并校验。

构建脚本与全部源码见 `Vezfim-0.0.1-src.zip`（内含 `run_build.sh`、`tools/make_icons.py`、图标资源与 9 个 Java 源文件）。

## 当前能力边界

本版本为可安装运行的完整界面外壳：镜像清单浏览、直链下载、下载进度、镜像登记与导入入口、全部设置项持久化均已实现。尚未内置 QEMU/VNC 等真实虚拟化执行引擎——「启动」页登记镜像后可启动壳层，真实开机需后续接入原生虚拟化组件（NDK 编译）。此点在源码 README 与本文档中一致声明，未做能力夸大。
*（内容由AI生成，仅供参考）*
