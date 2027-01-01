package com.vezfim.sy;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    public static final String KEY_THEME = "theme";
    public static final String KEY_RESOLUTION = "resolution";
    public static final String KEY_MEMORY = "memory_mb";
    public static final String KEY_CPU = "cpu_cores";
    public static final String KEY_DISPLAY = "display_link";
    public static final String KEY_OP = "op_mode";
    public static final String KEY_BALL = "ball_enabled";
    public static final String KEY_ALPHA = "ball_alpha";
    public static final String KEY_ENHANCE = "enhance";
    public static final String KEY_WIFI_ONLY = "wifi_only";
    public static final String KEY_SORT = "download_sort";

    private Prefs() {}
    private static SharedPreferences p(Context c) { return c.getSharedPreferences("vezfim", Context.MODE_PRIVATE); }

    public static String theme(Context c) { return p(c).getString(KEY_THEME, "system"); }
    public static String resolution(Context c) { return p(c).getString(KEY_RESOLUTION, "1280x720"); }
    public static int memoryMb(Context c) { return p(c).getInt(KEY_MEMORY, 2048); }
    public static int cpuCores(Context c) { return p(c).getInt(KEY_CPU, 2); }
    public static String displayLink(Context c) { return p(c).getString(KEY_DISPLAY, "内置显示"); }
    public static String opMode(Context c) { return p(c).getString(KEY_OP, "touch"); }
    public static boolean ballEnabled(Context c) { return p(c).getBoolean(KEY_BALL, false); }
    public static int ballAlpha(Context c) { return p(c).getInt(KEY_ALPHA, 210); }
    public static boolean enhance(Context c) { return p(c).getBoolean(KEY_ENHANCE, false); }
    public static boolean wifiOnly(Context c) { return p(c).getBoolean(KEY_WIFI_ONLY, false); }
    public static String downloadSort(Context c) { return p(c).getString(KEY_SORT, "recommended"); }

    public static void set(Context c, String key, Object value) {
        SharedPreferences.Editor e = p(c).edit();
        if (value instanceof String) e.putString(key, (String) value);
        else if (value instanceof Integer) e.putInt(key, (Integer) value);
        else if (value instanceof Boolean) e.putBoolean(key, (Boolean) value);
        else return;
        e.apply();
    }

    public static void reset(Context c) { p(c).edit().clear().apply(); }
}
