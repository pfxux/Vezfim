package com.vezfim.sy;

import java.util.List;

public final class Mirror {
    public final String title;
    public final String category;
    public final String version;
    public final String note;
    public final long size;
    public final boolean direct;
    public final List<String> urls;

    public Mirror(String title, String category, String version, String note, long size, boolean direct, String... urls) {
        this.title = title;
        this.category = category;
        this.version = version;
        this.note = note;
        this.size = size;
        this.direct = direct;
        this.urls = java.util.Arrays.asList(urls);
    }

    public String sizeText() { return direct && size > 0 ? Ui.humanSize(size) : "以官方页为准"; }
    public String id() { return title + "-" + version; }
}
