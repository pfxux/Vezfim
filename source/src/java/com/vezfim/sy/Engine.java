package com.vezfim.sy;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;

public final class Engine {
    private Engine() {}
    public static File dir(Context c) {
        String path = c.getApplicationInfo().nativeLibraryDir;
        return path == null ? new File(c.getFilesDir(), "engine") : new File(path);
    }
    public static File proot(Context c) { return new File(dir(c), "libproot.so"); }
    public static File loader(Context c) { return new File(dir(c), "libprootloader.so"); }
    public static File talloc(Context c) { return new File(dir(c), "libtalloc.so"); }
    public static File shmem(Context c) { return new File(dir(c), "libandroid-shmem.so"); }
    public static boolean present(Context c) { return proot(c).exists() && loader(c).exists() && talloc(c).exists() && shmem(c).exists(); }

    public static String describe(Context c) {
        return "proot " + Ui.humanSize(proot(c).length()) + " · loader " + (loader(c).exists() ? "在位" : "缺失")
                + " · talloc " + (talloc(c).exists() ? "在位" : "缺失") + " · shmem " + (shmem(c).exists() ? "在位" : "缺失");
    }

    public static String selfTest(Context c) {
        File f = proot(c);
        if (!f.exists()) return "引擎未随包落地";
        if (!f.canExecute()) f.setExecutable(true);
        if (!f.canExecute()) return "引擎已内置，但系统限制直接执行";
        Process p = null;
        try {
            ProcessBuilder b = new ProcessBuilder(f.getAbsolutePath(), "--version");
            b.redirectErrorStream(true);
            b.environment().put("PROOT_LOADER", loader(c).getAbsolutePath());
            b.environment().put("PROOT_NO_SECCOMP", "1");
            p = b.start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line = r.readLine();
            r.close();
            int code = p.waitFor();
            return line == null ? "引擎可执行，退出码 " + code : line;
        } catch (Exception e) {
            return "引擎执行被系统拒绝：" + e.getMessage();
        } finally {
            if (p != null) p.destroy();
        }
    }
}
