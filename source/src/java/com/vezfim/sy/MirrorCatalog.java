package com.vezfim.sy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class MirrorCatalog {

    public static final String CAT_LINUX = "Linux";
    public static final String CAT_ANDROID = "Android";
    public static final String CAT_WINDOWS = "Windows";

    public static final class Mirror {
        public final String name;
        public final String category;
        public final String version;
        public final String note;
        public final String url;
        public final List<String> urls;
        public final long sizeBytes;
        public final boolean direct;

        Mirror(String name, String category, String version, String note, long sizeBytes,
                boolean direct, String... urls) {
            this.name = name;
            this.category = category;
            this.version = version;
            this.note = note;
            this.sizeBytes = sizeBytes;
            this.direct = direct;
            this.urls = new ArrayList<String>(Arrays.asList(urls));
            this.url = urls.length > 0 ? urls[0] : "";
        }

        public String title() {
            return name + " " + version;
        }

        public String sizeText() {
            if (sizeBytes <= 0) {
                return "体积以官方页为准";
            }
            return Ui.humanSize(sizeBytes);
        }
    }

    private MirrorCatalog() {
    }

    public static List<String> categories() {
        return Arrays.asList(CAT_LINUX, CAT_ANDROID, CAT_WINDOWS);
    }

    public static List<Mirror> all() {
        List<Mirror> l = new ArrayList<Mirror>();

        l.add(new Mirror("Alpine Linux", CAT_LINUX, "3.20.9",
                "virt 精简版，体积最小、开机最快，适合低配机试水", 63963136L, true,
                "https://dl-cdn.alpinelinux.org/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso",
                "https://mirrors.huaweicloud.com/alpine/v3.20/releases/x86_64/alpine-virt-3.20.9-x86_64.iso"));

        l.add(new Mirror("Debian", CAT_LINUX, "13.8.0",
                "netinst 网络安装版，生态最全、稳定性优先", 794820608L, true,
                "https://cdimage.debian.org/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso",
                "https://mirrors.huaweicloud.com/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso"));

        l.add(new Mirror("Ubuntu Server", CAT_LINUX, "24.04.5 LTS",
                "live-server 版，长期支持到 2029 年，文档最丰富", 4080486400L, true,
                "https://releases.ubuntu.com/24.04/ubuntu-24.04.5-live-server-amd64.iso",
                "https://mirrors.tuna.tsinghua.edu.cn/ubuntu-releases/24.04/ubuntu-24.04.5-live-server-amd64.iso",
                "https://mirrors.huaweicloud.com/ubuntu-releases/24.04/ubuntu-24.04.5-live-server-amd64.iso"));

        l.add(new Mirror("Bliss OS", CAT_ANDROID, "15 · 基于 Android 12L",
                "第三方 x86 桌面安卓，界面最接近平板体验，跳官方页选镜像", 0L, false,
                "https://blissos.org/"));

        l.add(new Mirror("Bliss OS", CAT_ANDROID, "14 · 基于 Android 11",
                "第三方 x86 桌面安卓，兼容老显卡的旧分支，跳官方页选镜像", 0L, false,
                "https://blissos.org/"));

        l.add(new Mirror("Android-x86", CAT_ANDROID, "9.0-r2",
                "社区维护的 Android 9 x86 版本，兼容性口碑较好", 0L, false,
                "https://www.android-x86.org/download"));

        l.add(new Mirror("Android-x86", CAT_ANDROID, "7.1-r5",
                "社区维护的 Android 7.1 x86 版本，适合极低配置", 0L, false,
                "https://www.android-x86.org/download"));

        l.add(new Mirror("Windows 11", CAT_WINDOWS, "23H2",
                "微软官方下载页，选版本后生成直链，需手动确认硬件要求", 0L, false,
                "https://www.microsoft.com/software-download/windows11"));

        l.add(new Mirror("Windows 10", CAT_WINDOWS, "22H2",
                "微软官方下载页，需用媒体创建工具导出 ISO", 0L, false,
                "https://www.microsoft.com/software-download/windows10"));

        return l;
    }

    public static List<Mirror> byCategory(String category) {
        List<Mirror> r = new ArrayList<Mirror>();
        for (Mirror m : all()) {
            if (m.category.equals(category)) {
                r.add(m);
            }
        }
        return r;
    }

    public static String fileNameOf(Mirror m) {
        if (m.direct && m.url.length() > 0) {
            int i = m.url.lastIndexOf('/');
            if (i >= 0 && i + 1 < m.url.length()) {
                return m.url.substring(i + 1);
            }
        }
        String base = m.name.replace(' ', '-') + "-" + m.version;
        base = base.replace("·", "").replaceAll("\\s+", "").replaceAll("[^A-Za-z0-9._-]", "");
        return base + ".iso";
    }
}