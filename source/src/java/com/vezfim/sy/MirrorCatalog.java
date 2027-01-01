package com.vezfim.sy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class MirrorCatalog {
    private MirrorCatalog() {}

    public static List<Mirror> all() {
        List<Mirror> list = new ArrayList<>();
        list.add(new Mirror("Alpine Linux", "Linux", "3.20.9", "virt 精简版，体积最小、启动快，适合低配设备体验。", 63963136L, true,
                "https://dl-cdn.alpinelinux.org/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso",
                "https://mirrors.huaweicloud.com/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso"));
        list.add(new Mirror("Debian", "Linux", "13.8.0", "netinst 网络安装版，生态完整，稳定性优先。", 794820608L, true,
                "https://cdimage.debian.org/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso",
                "https://mirrors.huaweicloud.com/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso"));
        list.add(new Mirror("Ubuntu Server", "Linux", "24.04.5 LTS", "live-server 版，长期支持至 2029 年，文档丰富。", 4080486400L, true,
                "https://releases.ubuntu.com/24.04/ubuntu-24.04.5-live-server-amd64.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/ubuntu-releases/24.04/ubuntu-24.04.5-live-server-amd64.iso",
                "https://mirrors.huaweicloud.com/ubuntu-releases/24.04/ubuntu-24.04.5-live-server-amd64.iso"));
        list.add(new Mirror("Bliss OS", "Android", "15 · Android 12L", "第三方 x86 桌面安卓，界面接近平板，前往官网选择。", 0, false, "https://blissos.org/"));
        list.add(new Mirror("Bliss OS", "Android", "14 · Android 11", "兼容老显卡的旧分支，前往官网选择镜像。", 0, false, "https://blissos.org/"));
        list.add(new Mirror("Android-x86", "Android", "9.0-r2", "社区维护版本，兼容性较好，前往官网下载。", 0, false, "https://www.android-x86.org/download"));
        list.add(new Mirror("Android-x86", "Android", "7.1-r5", "适合极低配置设备，前往官网下载。", 0, false, "https://www.android-x86.org/download"));
        list.add(new Mirror("Windows 11", "Windows", "23H2", "微软官方下载页，需手动确认硬件要求。", 0, false, "https://www.microsoft.com/software-download/windows11"));
        list.add(new Mirror("Windows 10", "Windows", "22H2", "需使用媒体创建工具导出 ISO。", 0, false, "https://www.microsoft.com/software-download/windows10"));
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

    public static void sort(List<Mirror> list, String mode) {
        if ("size".equals(mode)) {
            Collections.sort(list, Comparator.comparingLong(m -> m.size > 0 ? m.size : Long.MAX_VALUE));
        } else if ("name".equals(mode)) {
            Collections.sort(list, Comparator.comparing(m -> m.title + m.version));
        }
    }
}
