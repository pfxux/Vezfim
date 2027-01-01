package com.vezfim.sy;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** 使用统计（独家功能）：下载次数/流量、开机次数、运行时长、下载历史。 */
public final class UsageStats {
    private static final String KEY_DL_COUNT = "stat_dl_count";
    private static final String KEY_DL_BYTES = "stat_dl_bytes";
    private static final String KEY_BOOT_COUNT = "stat_boot_count";
    private static final String KEY_RUN_MINUTES = "stat_run_minutes";
    private static final String KEY_HISTORY = "stat_history";
    private static final String KEY_LAST_BOOT = "stat_last_boot";
    private static final int HISTORY_MAX = 20;

    private UsageStats() {}

    private static android.content.SharedPreferences p(Context c) {
        return c.getSharedPreferences("vezfim_stats", Context.MODE_PRIVATE);
    }

    public static int downloads(Context c) { return p(c).getInt(KEY_DL_COUNT, 0); }
    public static long downloadBytes(Context c) { return p(c).getInt(KEY_DL_BYTES, 0); }
    public static int boots(Context c) { return p(c).getInt(KEY_BOOT_COUNT, 0); }
    public static long runMinutes(Context c) { return p(c).getLong(KEY_RUN_MINUTES, 0); }
    public static long lastBoot(Context c) { return p(c).getLong(KEY_LAST_BOOT, 0); }

    public static void addDownload(Context c, long bytes) {
        p(c).edit().putInt(KEY_DL_COUNT, p(c).getInt(KEY_DL_COUNT, 0) + 1)
                .putInt(KEY_DL_BYTES, (int) Math.min(Integer.MAX_VALUE, p(c).getInt(KEY_DL_BYTES, 0) + bytes / 1024))
                .apply();
    }

    public static void addBoot(Context c) {
        p(c).edit().putInt(KEY_BOOT_COUNT, p(c).getInt(KEY_BOOT_COUNT, 0) + 1)
                .putLong(KEY_LAST_BOOT, System.currentTimeMillis())
                .apply();
    }

    public static void addRunMinutes(Context c, int minutes) {
        if (minutes <= 0) return;
        p(c).edit().putLong(KEY_RUN_MINUTES, p(c).getLong(KEY_RUN_MINUTES, 0) + minutes).apply();
    }

    public static List<DownloadManager.HistoryItem> history(Context c) {
        List<DownloadManager.HistoryItem> out = new ArrayList<>();
        String raw = p(c).getString(KEY_HISTORY, "");
        for (String line : raw.split("\n")) {
            if (line.trim().isEmpty()) continue;
            DownloadManager.HistoryItem h = DownloadManager.HistoryItem.decode(line);
            if (h != null) out.add(h);
        }
        return out;
    }

    public static void addHistory(Context c, DownloadManager.HistoryItem item) {
        List<DownloadManager.HistoryItem> cur = history(c);
        cur.add(0, item);
        while (cur.size() > HISTORY_MAX) cur.remove(cur.size() - 1);
        StringBuilder sb = new StringBuilder();
        for (DownloadManager.HistoryItem h : cur) sb.append(h.encode()).append("\n");
        p(c).edit().putString(KEY_HISTORY, sb.toString()).apply();
    }

    public static void removeHistory(Context c, int index) {
        List<DownloadManager.HistoryItem> cur = history(c);
        if (index < 0 || index >= cur.size()) return;
        cur.remove(index);
        StringBuilder sb = new StringBuilder();
        for (DownloadManager.HistoryItem h : cur) sb.append(h.encode()).append("\n");
        p(c).edit().putString(KEY_HISTORY, sb.toString()).apply();
    }

    public static void clearHistory(Context c) { p(c).edit().remove(KEY_HISTORY).apply(); }

    public static String summary(Context c) {
        return "下载 " + downloads(c) + " 次 · 开机 " + boots(c) + " 次 · 累计运行约 " + runMinutes(c) + " 分钟";
    }
}
