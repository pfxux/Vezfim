package com.vezfim.sy;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.StatFs;

import java.util.Locale;

/** 设备能力探测：给小白用户自动推荐合适的虚拟机配置。 */
public final class DeviceProfile {
    private DeviceProfile() {}

    public static long totalRamMb(Context c) {
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(info);
                if (info.totalMem > 0) return info.totalMem / (1024 * 1024);
            }
        } catch (Exception ignored) {}
        return 4096;
    }

    public static int cores() {
        return Math.max(1, Runtime.getRuntime().availableProcessors());
    }

    public static String abi() {
        String[] abis = Build.SUPPORTED_ABIS;
        if (abis != null && abis.length > 0 && abis[0] != null) return abis[0];
        return "arm64-v8a";
    }

    public static long freeStorageMb(Context c) {
        try {
            StatFs fs = new StatFs(c.getFilesDir().getAbsolutePath());
            return fs.getAvailableBytes() / (1024 * 1024);
        } catch (Exception e) {
            return 0;
        }
    }

    /** 推荐内存：取物理内存的 1/4，限制在 512MB~2048MB，按 256MB 取整。 */
    public static int recommendedMemoryMb(Context c) {
        long ram = totalRamMb(c);
        long rec = ram / 4;
        rec = (rec / 256) * 256;
        if (rec < 512) rec = 512;
        if (rec > 2048) rec = 2048;
        return (int) rec;
    }

    /** 推荐 CPU 核心：最多使用一半核心，限制在 1~4 核。 */
    public static int recommendedCores() {
        int c = cores() / 2;
        if (c < 1) c = 1;
        if (c > 4) c = 4;
        return c;
    }

    /** 把推荐配置写入全局偏好。 */
    public static void applyRecommended(Context c) {
        Prefs.set(c, Prefs.KEY_MEMORY, recommendedMemoryMb(c));
        Prefs.set(c, Prefs.KEY_CPU, recommendedCores());
    }

    public static String grade(Context c) {
        long ram = totalRamMb(c);
        if (ram >= 8192) return "流畅";
        if (ram >= 6144) return "良好";
        if (ram >= 4096) return "够用";
        return "偏小，建议使用轻量系统（Alpine / proot）";
    }

    public static String summary(Context c) {
        return "内存 " + totalRamMb(c) + " MB · " + cores() + " 核 · " + abi()
                + " · 可用存储 " + freeStorageMb(c) + " MB";
    }

    public static String recommendText(Context c) {
        return "推荐分配 " + recommendedMemoryMb(c) + " MB 内存、" + recommendedCores() + " 核 CPU（" + grade(c) + "）";
    }

    public static boolean isArm64() {
        String a = abi().toLowerCase(Locale.US);
        return a.contains("arm64") || a.contains("aarch64");
    }
}
