package com.vezfim.sy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 可下载系统目录：所有直链均经过在线验证（2027-01），并尽量附带官方 SHA-256。 */
public final class MirrorCatalog {
    private MirrorCatalog() {}

    public static List<Mirror> all() {
        List<Mirror> list = new ArrayList<>();
        // ---------- 轻量 RootFS（proot，ARM64） ----------
        list.add(new Mirror("Alpine Linux", "Linux", "3.20.9 · minirootfs",
                "只有 4 MB 的极简 Linux，秒下秒开，新手第一次体验首选。",
                3949657L, true, "ARM64", "proot",
                "7e8b4adbf33b1363b90b50e614bbe7bf3d2c8863f9f1718cbc65a883b27c2f43",
                new String[]{"官方源", "清华源", "南大源"},
                "https://dl-cdn.alpinelinux.org/alpine/v3.20/releases/aarch64/alpine-minirootfs-3.20.9-aarch64.tar.gz",
                "https://mirrors.tuna.tsinghua.edu.cn/alpine/v3.20/releases/aarch64/alpine-minirootfs-3.20.9-aarch64.tar.gz",
                "https://mirrors.nju.edu.cn/alpine/v3.20/releases/aarch64/alpine-minirootfs-3.20.9-aarch64.tar.gz"));
        list.add(new Mirror("Ubuntu Base", "Linux", "24.04.3 LTS",
                "Ubuntu 官方最小根文件系统，含 apt，可自行安装桌面。",
                29865086L, true, "ARM64", "proot",
                "7b2dced6dd56ad5e4a813fa25c8de307b655fdabc6ea9213175a92c48dabb048",
                new String[]{"官方源", "清华源"},
                "https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/ubuntu-base-24.04.3-base-arm64.tar.gz",
                "https://mirrors.tuna.tsinghua.edu.cn/ubuntu-cdimage/ubuntu-base/releases/24.04/release/ubuntu-base-24.04.3-base-arm64.tar.gz"));
        list.add(new Mirror("Ubuntu Base", "Linux", "22.04.5 LTS",
                "上一代长期支持版根文件系统，兼容性老牌稳定。",
                27671306L, true, "ARM64", "proot",
                "075d4abd2817a5023ab0a82f5cb314c5ec0aa64a9c0b40fd3154ca3bfdae979f",
                new String[]{"官方源", "清华源"},
                "https://cdimage.ubuntu.com/ubuntu-base/releases/22.04/release/ubuntu-base-22.04.5-base-arm64.tar.gz",
                "https://mirrors.tuna.tsinghua.edu.cn/ubuntu-cdimage/ubuntu-base/releases/22.04/release/ubuntu-base-22.04.5-base-arm64.tar.gz"));
        list.add(new Mirror("Void Linux", "Linux", "20250202 · ROOTFS",
                "独立发行版，runit 启动极快，xbps 包管理器轻巧。",
                45789416L, true, "ARM64", "proot", null,
                new String[]{"官方源", "清华源"},
                "https://repo-default.voidlinux.org/live/current/void-aarch64-ROOTFS-20250202.tar.xz",
                "https://mirrors.tuna.tsinghua.edu.cn/voidlinux/live/current/void-aarch64-ROOTFS-20250202.tar.xz"));
        list.add(new Mirror("Arch Linux ARM", "Linux", "latest · aarch64",
                "滚动更新的 Arch 用户态，pacman 生态齐全，适合折腾。",
                829367415L, true, "ARM64", "proot", null,
                new String[]{"官方源"},
                "http://os.archlinuxarm.org/os/ArchLinuxARM-aarch64-latest.tar.gz"));
        // ---------- QEMU 光盘镜像（ARM64，本机模拟，速度相对好） ----------
        list.add(new Mirror("Alpine Linux", "Linux", "3.20.9 · virt · ARM64",
                "约 73 MB 的轻量安装盘，QEMU 里体验完整 Linux 开机流程。",
                73000960L, true, "ARM64", "QEMU",
                "923bbf135939a218696566b89bb6fb2b004e7008ae1369cc75dedcf3e1003357",
                new String[]{"官方源", "清华源", "南大源", "华为云"},
                "https://dl-cdn.alpinelinux.org/alpine/v3.20/releases/aarch64/alpine-virt-3.20.9-aarch64.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/alpine/v3.20/releases/aarch64/alpine-virt-3.20.9-aarch64.iso",
                "https://mirrors.nju.edu.cn/alpine/v3.20/releases/aarch64/alpine-virt-3.20.9-aarch64.iso",
                "https://mirrors.huaweicloud.com/alpine/v3.20/releases/aarch64/alpine-virt-3.20.9-aarch64.iso"));
        list.add(new Mirror("Debian", "Linux", "13.8.0 · netinst · ARM64",
                "官方网络安装盘，装完约 1.5 GB，软件生态完整。",
                737456128L, true, "ARM64", "QEMU",
                "f4e05f67b5c74e3ff7b24c2a8f889960f9eb31fe0c1ac8513d27d5656958b6b3",
                new String[]{"官方源", "清华源", "华为云"},
                "https://cdimage.debian.org/debian-cd/current/arm64/iso-cd/debian-13.8.0-arm64-netinst.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/debian-cd/current/arm64/iso-cd/debian-13.8.0-arm64-netinst.iso",
                "https://mirrors.huaweicloud.com/debian-cd/current/arm64/iso-cd/debian-13.8.0-arm64-netinst.iso"));
        list.add(new Mirror("Fedora Server", "Linux", "43 · netinst · ARM64",
                "红帽系最新版服务器安装盘，体验新内核与新工具链。",
                1198647296L, true, "ARM64", "QEMU", null,
                new String[]{"官方源", "清华源"},
                "https://download.fedoraproject.org/pub/fedora/linux/releases/43/Server/aarch64/iso/Fedora-Server-netinst-aarch64-43-1.6.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/fedora/releases/43/Server/aarch64/iso/Fedora-Server-netinst-aarch64-43-1.6.iso"));
        // ---------- QEMU 光盘镜像（x86_64 电脑模拟） ----------
        list.add(new Mirror("Alpine Linux", "Linux", "3.20.9 · virt · x86_64",
                "x86 电脑版轻量安装盘，约 64 MB，QEMU 里启动最顺畅。",
                63963136L, true, "x86_64", "QEMU",
                "0cc777ecd9220aca7fa8b91a8de73cd99ce2553329bf990abd19efd2c5c93508",
                new String[]{"官方源", "清华源", "南大源", "华为云"},
                "https://dl-cdn.alpinelinux.org/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso",
                "https://mirrors.nju.edu.cn/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso",
                "https://mirrors.huaweicloud.com/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso"));
        list.add(new Mirror("Tiny Core Linux", "Linux", "15.0 · Pure64",
                "经典迷你系统，安装后仅 100 多 MB，开机只要十几秒。",
                33554432L, true, "x86_64", "QEMU", null,
                new String[]{"官方源"},
                "http://tinycorelinux.net/15.x/x86_64/release/TinyCorePure64-15.0.iso"));
        list.add(new Mirror("Debian", "Linux", "13.8.0 · netinst · x86_64",
                "x86 电脑版网络安装盘，桌面 / 服务器全都有。",
                794820608L, true, "x86_64", "QEMU",
                "3770c7a54890f7574a68a8b402e553806a81d6bccfb379554caad3a9a857931e",
                new String[]{"官方源", "清华源", "华为云"},
                "https://cdimage.debian.org/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso",
                "https://mirrors.huaweicloud.com/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso"));
        list.add(new Mirror("Arch Linux", "Linux", "latest · x86_64",
                "滚动更新的主流发行版，官方 ISO 每月更新（约 1.3 GB）。",
                1285193728L, true, "x86_64", "QEMU", null,
                new String[]{"官方源", "官方源 2", "清华源"},
                "https://mirrors.edge.kernel.org/archlinux/iso/latest/archlinux-x86_64.iso",
                "https://geo.mirror.pkgbuild.com/iso/latest/archlinux-x86_64.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/archlinux/iso/latest/archlinux-x86_64.iso"));
        list.add(new Mirror("Fedora Server", "Linux", "43 · netinst · x86_64",
                "x86 电脑版服务器安装盘，约 1.2 GB。",
                1182896128L, true, "x86_64", "QEMU", null,
                new String[]{"官方源", "清华源"},
                "https://download.fedoraproject.org/pub/fedora/linux/releases/43/Server/x86_64/iso/Fedora-Server-netinst-x86_64-43-1.6.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/fedora/releases/43/Server/x86_64/iso/Fedora-Server-netinst-x86_64-43-1.6.iso"));
        list.add(new Mirror("Ubuntu Server", "Linux", "24.04.5 LTS · x86_64",
                "长期支持到 2029 年的服务器版，约 4 GB，需要耐心。",
                4080486400L, true, "x86_64", "QEMU", null,
                new String[]{"官方源", "清华源", "华为云"},
                "https://releases.ubuntu.com/24.04/ubuntu-24.04.5-live-server-amd64.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/ubuntu-releases/24.04/ubuntu-24.04.5-live-server-amd64.iso",
                "https://mirrors.huaweicloud.com/ubuntu-releases/24.04/ubuntu-24.04.5-live-server-amd64.iso"));
        // ---------- 官网跳转 ----------
        list.add(new Mirror("Bliss OS", "Android", "15 · Android 12L",
                "第三方 x86 桌面安卓，界面接近平板，官网选择镜像后可导入。", 0, false, "x86_64", "跳转", null,
                new String[]{}, "https://blissos.org/"));
        list.add(new Mirror("Android-x86", "Android", "9.0-r2",
                "社区维护的 x86 安卓，兼容性较好，官网下载后导入。", 0, false, "x86_64", "跳转", null,
                new String[]{}, "https://www.android-x86.org/download"));
        list.add(new Mirror("Windows 11", "Windows", "23H2",
                "微软官方下载页，导出 ISO 后可导入安装（手机模拟很慢）。", 0, false, "x86_64", "跳转", null,
                new String[]{}, "https://www.microsoft.com/software-download/windows11"));
        return list;
    }

    public static List<String> categories() { return Arrays.asList("全部", "Linux", "Android", "Windows"); }

    public static String fileNameOf(Mirror m) {
        if (m.direct && !m.urls.isEmpty()) {
            String u = m.urls.get(0);
            int i = u.lastIndexOf('/');
            if (i >= 0 && i + 1 < u.length()) return u.substring(i + 1);
        }
        return (m.title + "-" + m.version).replaceAll("[^A-Za-z0-9._-]", "") + ".iso";
    }

    /** 按文件名反查目录项（用于校验比对）。 */
    public static Mirror byFileName(String name) {
        for (Mirror m : all()) if (m.direct && fileNameOf(m).equals(name)) return m;
        return null;
    }

    public static void sort(List<Mirror> list, String mode) {
        if ("size".equals(mode)) {
            Collections.sort(list, Comparator.comparingLong(m -> m.size > 0 ? m.size : Long.MAX_VALUE));
        } else if ("name".equals(mode)) {
            Collections.sort(list, Comparator.comparing(m -> m.title + m.version));
        }
    }
}
