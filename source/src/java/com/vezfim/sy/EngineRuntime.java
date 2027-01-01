package com.vezfim.sy;

import android.content.Context;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** 统一启动引擎：目录 → proot；镜像文件 → QEMU。 */
public final class EngineRuntime {
    public static final int IDLE = 0, STARTING = 1, RUNNING = 2, ERROR = 3;
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile int state = IDLE;
    private static volatile int progress;
    private static volatile String message = "准备启动";
    private static volatile File rootfs;
    private static volatile Process process;
    private static volatile File logFile;
    private static volatile String engineType = "proot";
    private static volatile int vncPort = 0;

    private EngineRuntime() {}

    public static void observe(Runnable r) { LISTENERS.add(r); }
    public static void unobserve(Runnable r) { LISTENERS.remove(r); }
    public static int state() { return state; }
    public static int progress() { return progress; }
    public static String message() { return message; }
    public static File rootfs() { return rootfs; }
    public static String engineType() { return engineType; }
    public static int vncPort() { return vncPort; }
    public static boolean alive() { return process != null && process.isAlive(); }

    private static void set(int state, int progress, String message) {
        EngineRuntime.state = state;
        EngineRuntime.progress = progress;
        EngineRuntime.message = message;
        for (Runnable r : LISTENERS) r.run();
    }

    /** target 为目录时用 proot 启动 RootFS，为文件（ISO/IMG/QCOW2/RAW）时用 QEMU 启动。 */
    public static void start(Context ctx, File target) {
        if (state == STARTING || state == RUNNING) return;
        rootfs = target;
        logFile = new File(ctx.getFilesDir(), "logs/engine.log");
        logFile.getParentFile().mkdirs();
        final Context app = ctx.getApplicationContext();
        new Thread(() -> {
            try {
                if (target != null && target.isFile()) runQemu(app, target);
                else runProot(app, target);
            } catch (Exception e) {
                String detail = e.getMessage() == null ? e.toString() : e.getMessage();
                set(ERROR, 100, "启动失败：" + detail);
            }
        }, "vezfim-engine").start();
    }

    private static void runProot(Context ctx, File target) throws Exception {
        engineType = "proot";
        vncPort = 0;
        set(STARTING, 8, "校验 proot 引擎");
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
        set(RUNNING, 100, "proot 运行中 · " + target.getName());
        int code = p.waitFor();
        if (state == RUNNING) {
            set(code == 0 ? IDLE : ERROR, 100, code == 0 ? "引擎已正常退出" : "引擎退出，代码 " + code + " · 查看日志");
        }
    }

    private static void runQemu(Context ctx, File image) throws Exception {
        engineType = "qemu";
        set(STARTING, 3, "准备 QEMU 引擎…");
        VmStore store = new VmStore(ctx);
        VmStore.Vm vm = null;
        String active = VezfimPrefs.activeVm(ctx);
        if (active != null && !active.isEmpty()) {
            VmStore.Vm candidate = store.get(active);
            File d = candidate == null ? null : candidate.disk();
            if (d != null && d.getAbsolutePath().equals(image.getAbsolutePath())) vm = candidate;
        }
        if (vm == null) {
            long newest = -1;
            for (VmStore.Vm item : store.list()) {
                File d = item.disk();
                if (d != null && d.getAbsolutePath().equals(image.getAbsolutePath()) && item.dir.lastModified() > newest) {
                    vm = item;
                    newest = item.dir.lastModified();
                }
            }
        }
        if (vm == null) throw new Exception("找不到对应的虚拟机实例，请在「虚拟机」页重新创建");

        QemuEngine.ensureInstalled(ctx, (percent, text) -> {
            int mapped = 5 + (int) (Math.max(0, Math.min(100, percent)) * 0.5f);
            set(STARTING, mapped, text);
        });
        String version = QemuEngine.selfTest(ctx);
        if (version.startsWith("QEMU 执行失败") || version.startsWith("QEMU 引擎尚未安装")) throw new Exception(version);

        set(STARTING, 60, "分配显示端口与虚拟硬件…");
        int port = QemuEngine.freePort(5900, 5990);
        vncPort = port;
        ProcessBuilder b = QemuEngine.build(ctx, vm, port);
        b.redirectErrorStream(true);
        b.redirectOutput(logFile);
        b.environment().put("LD_LIBRARY_PATH", QemuEngine.libDir(ctx).getAbsolutePath());
        b.environment().put("HOME", ctx.getFilesDir().getAbsolutePath());
        b.environment().put("TMPDIR", ctx.getCacheDir().getAbsolutePath());
        set(STARTING, 78, "正在启动 QEMU 虚拟机（首次较慢，请稍候）…");
        Process p;
        try {
            p = b.start();
        } catch (Exception e) {
            throw new Exception("QEMU 无法执行：" + e.getMessage());
        }
        process = p;
        Thread.sleep(700);
        if (!p.isAlive()) {
            int code = p.exitValue();
            String tail = tailLog(260).replace('\n', ' ').trim();
            throw new Exception("QEMU 启动后立即退出（代码 " + code + "）" + (tail.isEmpty() ? "" : "：" + tail));
        }
        set(RUNNING, 100, "QEMU 运行中 · 画面端口 " + port);
        int code = p.waitFor();
        if (state == RUNNING) {
            String tail = tailLog(200).replace('\n', ' ').trim();
            set(code == 0 ? IDLE : ERROR, 100, code == 0 ? "QEMU 已正常退出" : "QEMU 退出，代码 " + code + (tail.isEmpty() ? "" : "：" + tail));
        }
    }

    public static void stop() {
        Process p = process;
        if (p != null && p.isAlive()) p.destroy();
        process = null;
        vncPort = 0;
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
            try (java.io.InputStream in = p.getInputStream()) {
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
