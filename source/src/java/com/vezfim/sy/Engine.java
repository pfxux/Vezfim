package com.vezfim.sy;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;

public final class Engine {
    private static final String[] LIBS = {
            "libproot.so", "libprootloader.so", "libtalloc.so", "libandroid-shmem.so"
    };
    private static volatile File resolvedDir;

    private Engine() {}

    public static File nativeDir(Context c) {
        String path = c.getApplicationInfo().nativeLibraryDir;
        return path == null ? new File(c.getFilesDir(), "engine") : new File(path);
    }

    public static File dir(Context c) {
        File cached = resolvedDir;
        if (cached != null && cached.exists() && new File(cached, "libproot.so").exists()) return cached;
        File nativeDir = nativeDir(c);
        if (!new File(nativeDir, "libproot.so").exists()) return nativeDir;
        if (canExecute(nativeDir)) {
            resolvedDir = nativeDir;
            return nativeDir;
        }
        File local = new File(c.getFilesDir(), "engine");
        if (!local.exists()) local.mkdirs();
        boolean ok = true;
        for (String name : LIBS) {
            File from = new File(nativeDir, name);
            File to = new File(local, name);
            if (!from.exists()) continue;
            try {
                if (!to.exists() || to.length() != from.length()) {
                    try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
                        byte[] buf = new byte[16384];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                }
                to.setExecutable(true, false);
                to.setReadable(true, false);
                to.setWritable(false, false);
                if (!to.canExecute()) ok = false;
            } catch (Exception e) {
                ok = false;
            }
        }
        resolvedDir = ok ? local : nativeDir;
        return resolvedDir;
    }

    private static boolean canExecute(File dir) {
        File f = new File(dir, "libproot.so");
        if (!f.exists()) return false;
        if (!f.canExecute()) f.setExecutable(true, false);
        if (!f.canExecute()) return false;
        Process p = null;
        try {
            ProcessBuilder b = new ProcessBuilder(f.getAbsolutePath(), "--version");
            b.redirectErrorStream(true);
            b.environment().put("PROOT_LOADER", new File(dir, "libprootloader.so").getAbsolutePath());
            b.environment().put("LD_LIBRARY_PATH", dir.getAbsolutePath());
            b.environment().put("PROOT_NO_SECCOMP", "1");
            p = b.start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            r.readLine();
            r.close();
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        } finally {
            if (p != null) p.destroy();
        }
    }

    public static File proot(Context c) { return new File(dir(c), "libproot.so"); }
    public static File loader(Context c) { return new File(dir(c), "libprootloader.so"); }
    public static File talloc(Context c) { return new File(dir(c), "libtalloc.so"); }
    public static File shmem(Context c) { return new File(dir(c), "libandroid-shmem.so"); }
    public static boolean present(Context c) {
        File nativeDir = nativeDir(c);
        for (String name : LIBS) {
            if (!new File(nativeDir, name).exists()) return false;
        }
        return true;
    }

    public static String describe(Context c) {
        return "proot " + Ui.humanSize(proot(c).length()) + " · loader " + (loader(c).exists() ? "在位" : "缺失")
                + " · talloc " + (talloc(c).exists() ? "在位" : "缺失") + " · shmem " + (shmem(c).exists() ? "在位" : "缺失");
    }

    public static String selfTest(Context c) {
        File f = proot(c);
        if (!f.exists()) return "引擎未随包落地";
        if (!f.canExecute()) f.setExecutable(true);
        if (!f.canExecute()) return "引擎已内置，但当前目录不允许直接执行（Android 10+ W^X 限制）";
        Process p = null;
        try {
            ProcessBuilder b = new ProcessBuilder(f.getAbsolutePath(), "--version");
            b.redirectErrorStream(true);
            b.environment().put("PROOT_LOADER", loader(c).getAbsolutePath());
            b.environment().put("LD_LIBRARY_PATH", dir(c).getAbsolutePath() + ":" + nativeDir(c).getAbsolutePath());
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
