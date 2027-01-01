package com.vezfim.sy;

import java.util.ArrayList;
import java.util.List;

public final class Mirror {
    public final String title;
    public final String category;
    public final String version;
    public final String note;
    public final long size;
    public final boolean direct;
    /** 线路名 → 链接（保持插入顺序）。 */
    public final List<String> lineNames;
    public final List<String> urls;
    /** 架构：ARM64 / x86_64 / 通用。 */
    public final String arch;
    /** 引擎：QEMU / proot / 跳转。 */
    public final String engine;
    /** 官方 SHA-256（可为空）。 */
    public final String sha256;

    public Mirror(String title, String category, String version, String note,
                  long size, boolean direct, String arch, String engine, String sha256,
                  String[] lineNames, String... urls) {
        this.title = title;
        this.category = category;
        this.version = version;
        this.note = note;
        this.size = size;
        this.direct = direct;
        this.arch = arch;
        this.engine = engine;
        this.sha256 = sha256 == null || sha256.isEmpty() ? null : sha256;
        this.lineNames = new ArrayList<>();
        java.util.Collections.addAll(this.lineNames, lineNames);
        this.urls = new ArrayList<>();
        java.util.Collections.addAll(this.urls, urls);
    }

    public String sizeText() { return direct && size > 0 ? Ui.humanSize(size) : "以官方页为准"; }
    public String id() { return title + "-" + version; }
    public String engineText() {
        if (!direct) return "官网下载";
        if ("QEMU".equals(engine)) return "QEMU 引擎";
        if ("proot".equals(engine)) return "proot 引擎";
        return engine;
    }
}
