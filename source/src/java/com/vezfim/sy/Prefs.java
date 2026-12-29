package com.vezfim.sy;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {

    private static final String FILE = "vezfim";

    public static final String KEY_THEME = "theme";
    public static final String KEY_RESOLUTION = "resolution";
    public static final String KEY_ENHANCE = "enhance";
    public static final String KEY_OP_MODE = "op_mode";
    public static final String KEY_DISPLAY_LINK = "display_link";
    public static final String KEY_MEMORY = "memory_mb";
    public static final String KEY_CPU = "cpu_cores";
    public static final String KEY_BALL = "ball_enabled";
    public static final String KEY_BALL_ALPHA = "ball_alpha";

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    private Prefs() {
    }

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String theme(Context c) {
        return get(c).getString(KEY_THEME, THEME_SYSTEM);
    }

    public static void setTheme(Context c, String v) {
        get(c).edit().putString(KEY_THEME, v).apply();
    }

    public static String resolution(Context c) {
        return get(c).getString(KEY_RESOLUTION, "1280x720");
    }

    public static void setResolution(Context c, String v) {
        get(c).edit().putString(KEY_RESOLUTION, v).apply();
    }

    public static boolean enhance(Context c) {
        return get(c).getBoolean(KEY_ENHANCE, false);
    }

    public static void setEnhance(Context c, boolean v) {
        get(c).edit().putBoolean(KEY_ENHANCE, v).apply();
    }

    public static String opMode(Context c) {
        return get(c).getString(KEY_OP_MODE, "touch");
    }

    public static void setOpMode(Context c, String v) {
        get(c).edit().putString(KEY_OP_MODE, v).apply();
    }

    public static String displayLink(Context c) {
        return get(c).getString(KEY_DISPLAY_LINK, "内置显示");
    }

    public static void setDisplayLink(Context c, String v) {
        get(c).edit().putString(KEY_DISPLAY_LINK, v).apply();
    }

    public static int memoryMb(Context c) {
        return get(c).getInt(KEY_MEMORY, 2048);
    }

    public static void setMemoryMb(Context c, int v) {
        get(c).edit().putInt(KEY_MEMORY, v).apply();
    }

    public static int cpuCores(Context c) {
        return get(c).getInt(KEY_CPU, 2);
    }

    public static void setCpuCores(Context c, int v) {
        get(c).edit().putInt(KEY_CPU, v).apply();
    }

    public static boolean ballEnabled(Context c) {
        return get(c).getBoolean(KEY_BALL, false);
    }

    public static void setBallEnabled(Context c, boolean v) {
        get(c).edit().putBoolean(KEY_BALL, v).apply();
    }

    public static int ballAlpha(Context c) {
        return get(c).getInt(KEY_BALL_ALPHA, 210);
    }

    public static void setBallAlpha(Context c, int v) {
        get(c).edit().putInt(KEY_BALL_ALPHA, v).apply();
    }
}