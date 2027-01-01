package com.vezfim.sy;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class EngineRuntime {
    public static final int IDLE = 0, STARTING = 1, RUNNING = 2, ERROR = 3;
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile int state = IDLE;
    private static volatile int progress;
    private static volatile String message = "准备启动";
    private static volatile File rootfs;
    private static volatile Process process;
    private static volatile File logFile;

    private EngineRuntime() {}

    public static void observe(Runnable r) { LISTENERS.add(r); }
    public static void unobserve(Runnable r) { LISTENERS.remove(r); }
    public static int state() { return state; }
    public static int progress() { return progress; }
    public static String message() { return message; }
    public static File rootfs() { return rootfs; }
    public static boolean alive() { return process != null && process.isAlive(); }

    private static void set(int state, int progress, String message) {
        EngineRuntime.state = state;
        EngineRuntime.progress = progress;
        EngineRuntime.message = message;
        for (Runnable r : LISTENERS) r.run();
    }

    public static void start(Context ctx, File target) {
        if (state == STARTING || state == RUNNING) return;
        rootfs = target;
        logFile = new File(ctx.getFilesDir(), "logs/engine.log");
        logFile.getParentFile().mkdirs();
        new Thread(() -> {
            try {
                set(STARTING, 8, "校验内置 proot 引擎");
                if (!Engine.present(ctx)) throw new Exception("内置 proot 引擎组件不完整");
                File proot = Engine.proot(ctx);
                if (!proot.canExecute()) proot.setExecutable(true, false);
                String version = Engine.selfTest(ctx);
                if (version.startsWith("引擎执行被系统拒绝")) throw new Exception(version);

                set(STARTING, 25, "检查 RootFS 文件系统");
                if (target == null || !target.exists()) throw new Exception("未找到 RootFS 目录");
                if (!RootFs.isBootable(target)) throw new Exception("该镜像不是已解包的 RootFS，无法由 proot 启动；请导入 .tar.gz / .tar RootFS");

                set(STARTING, 46, "绑定设备与运行环境");
                String cmd = VezfimPrefs.bootCommand(ctx);
                ProcessBuilder b = prootBuilder(ctx, target, "/bin/sh", "-c", cmd);
                b.redirectErrorStream(true);
                b.redirectOutput(logFile);
                set(STARTING, 72, "启动 proot 引擎…");
                Process p = b.start();
                process = p;
                set(RUNNING, 100, "引擎运行中 · " + target.getName());
                int code = p.waitFor();
                if (state == RUNNING) {
                    set(code == 0 ? IDLE : ERROR, 100, code == 0 ? "引擎已正常退出" : "引擎退出，代码 " + code + " · 查看日志");
                }
            } catch (Exception e) {
                String detail = e.getMessage() == null ? e.toString() : e.getMessage();
                set(ERROR, 100, "启动失败：" + detail);
            }
        }, "vezfim-engine").start();
    }

    public static void stop() {
        Process p = process;
        if (p != null && p.isAlive()) p.destroy();
        process = null;
        set(IDLE, 0, "引擎已停止");
    }

    public static String tailLog(int maxChars) {
        if (logFile == null || !logFile.exists()) return "";
        try {
            byte[] bytes = java.nio.file.Files.readAllBytes(logFile.toPath());
            String s = new String(bytes, StandardCharsets.UTF_8);
            return s.length() > maxChars ? s.substring(s.length() - maxChars) : s;
        } catch (Exception e) { return ""; }
    }

    public static String runProotCommand(Context ctx, File target, String shellCommand) {
        if (target == null || !RootFs.isBootable(target)) return "未找到可启动 RootFS，无法执行";
        Process p = null;
        try {
            ProcessBuilder b = prootBuilder(ctx, target, "/bin/sh", "-c", shellCommand);
            b.redirectErrorStream(true);
            p = b.start();
            StringBuilder out = new StringBuilder();
            try (InputStream in = p.getInputStream()) {
                byte[] buf = new byte[8192];
                int n;
                long start = System.currentTimeMillis();
                while ((n = in.read(buf)) != -1 && System.currentTimeMillis() - start < 30000) {
                    out.append(new String(buf, 0, n, StandardCharsets.UTF_8));
                    if (out.length() > 8000) break;
                }
            }
            return out.toString().trim();
        } catch (Exception e) {
            return "执行失败：" + e.getMessage();
        } finally {
            if (p != null) p.destroy();
        }
    }

    private static ProcessBuilder prootBuilder(Context ctx, File rootfs, String... command) {
        ProcessBuilder b = new ProcessBuilder();
        b.command().add(Engine.proot(ctx).getAbsolutePath());
        b.command().add("--rootfs");
        b.command().add(rootfs.getAbsolutePath());
        String[] binds = {"/dev", "/proc", "/sys", "/system", "/vendor", "/sdcard"};
        for (String path : binds) {
            b.command().add("--bind");
            b.command().add(path + ":" + path);
        }
        File data = new File(rootfs.getParentFile(), "userdata");
        if (!data.exists()) data.mkdirs();
        b.command().add("--bind");
        b.command().add(data.getAbsolutePath() + ":/data");
        String share = VezfimPrefs.shareDir(ctx);
        if (share != null && share.startsWith("/") && new File(share).isDirectory()) {
            b.command().add("--bind");
            b.command().add(share + ":/sdcard/Vezfim Share");
        }
        for (String c : command) b.command().add(c);
        b.environment().put("PROOT_LOADER", Engine.loader(ctx).getAbsolutePath());
        b.environment().put("LD_LIBRARY_PATH", Engine.dir(ctx).getAbsolutePath() + ":" + Engine.nativeDir(ctx).getAbsolutePath());
        b.environment().put("PROOT_NO_SECCOMP", "1");
        b.environment().put("PROOT_TMP_DIR", ctx.getCacheDir().getAbsolutePath());
        b.environment().put("TMPDIR", ctx.getCacheDir().getAbsolutePath());
        b.environment().put("HOME", "/root");
        b.environment().put("PATH", "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin");
        String vmId = VezfimPrefs.activeVm(ctx);
        b.environment().put("VEZFIM_ADB", VezfimPrefs.adbEnabled(ctx) ? "1" : "0");
        b.environment().put("VEZFIM_ADB_PORT", String.valueOf(VezfimPrefs.adbPort(ctx)));
        b.environment().put("VEZFIM_LOG_LEVEL", VezfimPrefs.logLevel(ctx));
        for (int i = 0; i < VezfimPrefs.DEVICES.length; i++) {
            String device = VezfimPrefs.DEVICES[i];
            String mode = (vmId == null || vmId.isEmpty()) ? VezfimPrefs.device(ctx, device)
                    : VezfimPrefs.deviceFor(ctx, vmId, device);
            b.environment().put("VEZFIM_MAP_" + i, mode);
        }
        return b;
    }
}
