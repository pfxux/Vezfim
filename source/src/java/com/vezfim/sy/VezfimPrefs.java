package com.vezfim.sy;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Arrays;
import java.util.List;

public final class VezfimPrefs {
    public static final String[] DEVICES = {
            "摄像头", "麦克风", "GPS 位置", "Wi-Fi", "蓝牙", "基站", "传感器", "震动", "电量与电池状态"
    };
    public static final String[] MODES = {"宿主真实", "虚拟数据", "禁用"};
    public static final String KEY_PREFIX = "map_";
    public static final String KEY_ADB_ENABLE = "adb_enable";
    public static final String KEY_ADB_PORT = "adb_port";
    public static final String KEY_BOOT_CMD = "boot_cmd";
    public static final String KEY_OVERLAY = "overlay_enabled";
    public static final String KEY_SNAPSHOT_AUTO = "snapshot_auto";
    public static final String KEY_SHIZUKU = "shizuku_enabled";
    public static final String KEY_INDEPENDENT_KERNEL = "independent_kernel";
    public static final String KEY_SHARE_DIR = "share_dir";
    public static final String KEY_LOG_LEVEL = "log_level";
    public static final String KEY_ACTIVE_VM = "active_vm";
    public static final String KEY_CUSTOM_WIFI = "custom_wifi";
    public static final String KEY_CUSTOM_BT = "custom_bt";
    public static final String KEY_CUSTOM_CELL = "custom_cell";
    public static final String KEY_TUTORIAL_DONE = "tutorial_done";
    public static final String KEY_GUIDE_STEP = "guide_step";
    // 0.4.0 新增
    public static final String KEY_PIN = "app_lock_pin";
    public static final String KEY_FAVS = "fav_mirrors";
    public static final String KEY_DAILY_TIP_DATE = "daily_tip_date";

    private VezfimPrefs() {}

    private static SharedPreferences p(Context c) { return c.getSharedPreferences("vezfim_vm", Context.MODE_PRIVATE); }

    public static String device(Context c, String device) { return p(c).getString(KEY_PREFIX + device, "虚拟数据"); }
    public static void setDevice(Context c, String device, String mode) { p(c).edit().putString(KEY_PREFIX + device, mode).apply(); }
    public static String deviceFor(Context c, String vmId, String device) {
        return p(c).getString(KEY_PREFIX + vmId + "_" + device, device(c, device));
    }
    public static void setDeviceFor(Context c, String vmId, String device, String mode) {
        p(c).edit().putString(KEY_PREFIX + vmId + "_" + device, mode).apply();
    }
    public static void resetDevices(Context c, String vmId) {
        SharedPreferences.Editor e = p(c).edit();
        for (String d : DEVICES) e.remove(KEY_PREFIX + vmId + "_" + d);
        e.apply();
    }

    public static boolean adbEnabled(Context c) { return p(c).getBoolean(KEY_ADB_ENABLE, true); }
    public static void setAdbEnabled(Context c, boolean v) { p(c).edit().putBoolean(KEY_ADB_ENABLE, v).apply(); }
    public static int adbPort(Context c) { return p(c).getInt(KEY_ADB_PORT, 5555); }
    public static void setAdbPort(Context c, int v) { p(c).edit().putInt(KEY_ADB_PORT, v).apply(); }
    public static String bootCommand(Context c) { return p(c).getString(KEY_BOOT_CMD, "/bin/sh -c 'while true; do sleep 3600; done'"); }
    public static void setBootCommand(Context c, String v) { p(c).edit().putString(KEY_BOOT_CMD, v).apply(); }
    public static boolean overlayEnabled(Context c) { return p(c).getBoolean(KEY_OVERLAY, false); }
    public static void setOverlayEnabled(Context c, boolean v) { p(c).edit().putBoolean(KEY_OVERLAY, v).apply(); }
    public static boolean snapshotAuto(Context c) { return p(c).getBoolean(KEY_SNAPSHOT_AUTO, true); }
    public static void setSnapshotAuto(Context c, boolean v) { p(c).edit().putBoolean(KEY_SNAPSHOT_AUTO, v).apply(); }
    public static boolean shizukuEnabled(Context c) { return p(c).getBoolean(KEY_SHIZUKU, false); }
    public static void setShizukuEnabled(Context c, boolean v) { p(c).edit().putBoolean(KEY_SHIZUKU, v).apply(); }
    public static boolean independentKernel(Context c) { return p(c).getBoolean(KEY_INDEPENDENT_KERNEL, false); }
    public static void setIndependentKernel(Context c, boolean v) { p(c).edit().putBoolean(KEY_INDEPENDENT_KERNEL, v).apply(); }
    public static String shareDir(Context c) { return p(c).getString(KEY_SHARE_DIR, ""); }
    public static void setShareDir(Context c, String v) { p(c).edit().putString(KEY_SHARE_DIR, v).apply(); }
    public static String logLevel(Context c) { return p(c).getString(KEY_LOG_LEVEL, "信息"); }
    public static void setLogLevel(Context c, String v) { p(c).edit().putString(KEY_LOG_LEVEL, v).apply(); }
    public static String activeVm(Context c) { return p(c).getString(KEY_ACTIVE_VM, ""); }
    public static void setActiveVm(Context c, String v) { p(c).edit().putString(KEY_ACTIVE_VM, v == null ? "" : v).apply(); }

    public static String custom(Context c, String key) { return p(c).getString(key, ""); }
    public static void setCustom(Context c, String key, String value) { p(c).edit().putString(key, value).apply(); }

    public static boolean tutorialDone(Context c) { return p(c).getBoolean(KEY_TUTORIAL_DONE, false); }
    public static void setTutorialDone(Context c, boolean v) { p(c).edit().putBoolean(KEY_TUTORIAL_DONE, v).apply(); }

    // ---------- 应用锁（独家功能） ----------
    public static String pin(Context c) { return p(c).getString(KEY_PIN, ""); }
    public static void setPin(Context c, String pin) { p(c).edit().putString(KEY_PIN, pin == null ? "" : pin).apply(); }
    public static boolean lockEnabled(Context c) { return !pin(c).isEmpty(); }

    // ---------- 收藏星标（独家功能） ----------
    public static boolean isFavorite(Context c, String mirrorId) {
        return p(c).getString(KEY_FAVS, "").contains(mirrorId + ",");
    }
    public static void toggleFavorite(Context c, String mirrorId) {
        String cur = p(c).getString(KEY_FAVS, "");
        if (cur.contains(mirrorId + ",")) cur = cur.replace(mirrorId + ",", "");
        else cur = cur + mirrorId + ",";
        p(c).edit().putString(KEY_FAVS, cur).apply();
    }
    public static java.util.List<String> favorites(Context c) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String s : p(c).getString(KEY_FAVS, "").split(",")) if (!s.trim().isEmpty()) out.add(s);
        return out;
    }

    public static List<String> devices() { return Arrays.asList(DEVICES); }
    public static List<String> modes() { return Arrays.asList(MODES); }
}
