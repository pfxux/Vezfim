package com.vezfim.sy;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 内置 QEMU 引擎（qemu-system-x86_64 / qemu-system-aarch64）。
 * 首次启动时从 assets/qemu.tgz 解压到应用私有目录，之后直接复用。
 */
public final class QemuEngine {
    public interface Progress { void onProgress(int percent, String message); }

    public static final String BUNDLE_VERSION = "11.1.4";
    private static final String ASSET = "qemu.tgz";
    private static final String[] LIB_HINTS = {"libglib-2.0.so.0", "libpixman-1.so", "libslirp.so", "libgnutls.so"};

    private QemuEngine() {}

    public static File dir(Context c) { return new File(c.getFilesDir(), "qemu"); }
    public static File binDir(Context c) { return new File(dir(c), "bin"); }
    public static File libDir(Context c) { return new File(dir(c), "lib"); }
    public static File shareDir(Context c) { return new File(dir(c), "share/qemu"); }
    public static File x86(Context c) { return new File(binDir(c), "qemu-system-x86_64"); }
    public static File aarch64(Context c) { return new File(binDir(c), "qemu-system-aarch64"); }

    private static File marker(Context c) { return new File(dir(c), ".bundle-" + BUNDLE_VERSION); }

    public static boolean installed(Context c) {
        if (!marker(c).exists() || !x86(c).exists()) return false;
        for (String lib : LIB_HINTS) if (!new File(libDir(c), lib).exists()) return false;
        return true;
    }

    public static long installedSize(Context c) {
        return dirSize(dir(c));
    }

    public static synchronized void ensureInstalled(Context c, Progress progress) throws IOException {
        if (installed(c)) {
            if (progress != null) progress.onProgress(100, "QEMU 引擎已就绪");
            return;
        }
        File dir = dir(c);
        RootFs.deleteRecursive(dir);
        if (!dir.mkdirs()) throw new IOException("无法创建 QEMU 引擎目录");
        if (progress != null) progress.onProgress(3, "首次使用：正在解压 QEMU 引擎（约 100 MB）…");
        try (InputStream in = c.getAssets().open(ASSET)) {
            RootFs.extractStream(in, dir, new RootFs.Progress() {
                @Override public void onProgress(String message) {
                    if (progress != null) progress.onProgress(20, "正在解压 QEMU 引擎组件…");
                }
            });
        } catch (Exception e) {
            RootFs.deleteRecursive(dir);
            throw new IOException("QEMU 引擎解压失败：" + e.getMessage());
        }
        markExecutable(binDir(c), true);
        markExecutable(libDir(c), false);
        if (!x86(c).exists()) throw new IOException("QEMU 引擎包不完整（缺少 qemu-system-x86_64）");
        try (OutputStream out = new FileOutputStream(marker(c))) {
            out.write(BUNDLE_VERSION.getBytes("UTF-8"));
        }
        if (progress != null) progress.onProgress(42, "QEMU 引擎解压完成");
    }

    private static void markExecutable(File d, boolean all) {
        File[] files = d == null ? null : d.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (!f.isFile()) continue;
            String n = f.getName();
            if (all || n.contains(".so")) {
                f.setReadable(true, false);
                f.setExecutable(true, false);
            }
        }
    }

    /** 运行 qemu-system-x86_64 --version，返回版本信息；失败返回错误说明。 */
    public static String selfTest(Context c) {
        if (!installed(c)) return "QEMU 引擎尚未安装";
        File bin = x86(c);
        Process p = null;
        try {
            ProcessBuilder b = new ProcessBuilder(bin.getAbsolutePath(), "--version");
            b.redirectErrorStream(true);
            b.environment().put("LD_LIBRARY_PATH", libDir(c).getAbsolutePath());
            b.environment().put("HOME", c.getFilesDir().getAbsolutePath());
            b.environment().put("TMPDIR", c.getCacheDir().getAbsolutePath());
            p = b.start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line = r.readLine();
            r.close();
            int code = p.waitFor();
            if (line == null || line.trim().isEmpty()) return "QEMU 可执行，退出码 " + code;
            return line.trim();
        } catch (Exception e) {
            return "QEMU 执行失败：" + e.getMessage();
        } finally {
            if (p != null) p.destroy();
        }
    }

    public static boolean isArmImage(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(Locale.US);
        return n.contains("arm64") || n.contains("aarch64");
    }

    public static int freePort(int from, int to) {
        for (int p = from; p <= to; p++) {
            try (java.net.ServerSocket s = new java.net.ServerSocket(p)) {
                return p;
            } catch (Exception ignored) {}
        }
        return from;
    }

    public static ProcessBuilder build(Context c, VmStore.Vm vm, int vncPort) throws IOException {
        File disk = vm.disk();
        if (disk == null || !disk.exists()) throw new IOException("找不到虚拟机镜像文件：" + (disk == null ? "未指定" : disk.getName()));
        boolean arm = isArmImage(disk.getName()) || isArmImage(vm.android);
        File bin = arm ? aarch64(c) : x86(c);
        if (!bin.exists()) throw new IOException("缺少 " + bin.getName());

        List<String> args = new ArrayList<>();
        args.add(bin.getAbsolutePath());
        args.add("-name");
        args.add(sanitizeName(vm.name));
        args.add("-L");
        args.add(shareDir(c).getAbsolutePath());
        args.add("-m");
        args.add(String.valueOf(parseInt(vm.memory, 1024)));
        args.add("-smp");
        args.add(String.valueOf(parseInt(vm.cpu, 2)));
        args.add("-accel");
        args.add("tcg,thread=multi");

        String lower = disk.getName().toLowerCase(Locale.US);
        boolean iso = lower.endsWith(".iso");
        if (arm) {
            args.add("-M"); args.add("virt");
            args.add("-cpu"); args.add("max");
            args.add("-device"); args.add("virtio-gpu-pci");
            if (iso) {
                args.add("-drive"); args.add("file=" + disk.getAbsolutePath() + ",format=raw,if=none,id=cd0,readonly=on");
                args.add("-device"); args.add("virtio-blk-pci,drive=cd0");
            } else {
                String fmt = lower.endsWith(".qcow2") ? "qcow2" : "raw";
                args.add("-drive"); args.add("file=" + disk.getAbsolutePath() + ",format=" + fmt + ",if=virtio");
            }
            args.add("-netdev"); args.add("user,id=n0");
            args.add("-device"); args.add("virtio-net-device,netdev=n0");
            args.add("-device"); args.add("qemu-xhci");
            args.add("-device"); args.add("usb-tablet");
        } else {
            args.add("-cpu"); args.add("max");
            args.add("-vga"); args.add("std");
            if (iso) {
                args.add("-drive"); args.add("file=" + disk.getAbsolutePath() + ",format=raw,if=ide,index=2,media=cdrom,readonly=on");
                args.add("-boot"); args.add("order=d");
                File data = dataDisk(vm);
                args.add("-drive"); args.add("file=" + data.getAbsolutePath() + ",format=raw,if=ide,index=0,media=disk");
            } else {
                String fmt = lower.endsWith(".qcow2") ? "qcow2" : "raw";
                args.add("-drive"); args.add("file=" + disk.getAbsolutePath() + ",format=" + fmt + ",if=ide,index=0,media=disk");
            }
            args.add("-rtc"); args.add("base=localtime");
            args.add("-netdev"); args.add("user,id=n0");
            args.add("-device"); args.add("e1000,netdev=n0");
            args.add("-device"); args.add("qemu-xhci");
            args.add("-device"); args.add("usb-tablet");
        }
        args.add("-monitor"); args.add("none");
        args.add("-display"); args.add("none");
        args.add("-vnc"); args.add("127.0.0.1:" + Math.max(0, vncPort - 5900));
        return new ProcessBuilder(args);
    }

    /** 给 ISO 启动的虚拟机自动准备一块可写数据盘（稀疏文件，不占实际空间）。 */
    public static File dataDisk(VmStore.Vm vm) throws IOException {
        File data = new File(vm.dir, "data.img");
        if (!data.exists()) {
            try (java.io.RandomAccessFile f = new java.io.RandomAccessFile(data, "rw")) {
                f.setLength(1024L * 1024 * 1024); // 1 GB sparse
            }
        }
        return data;
    }

    private static String sanitizeName(String name) {
        if (name == null) return "Vezfim";
        String s = name.replaceAll("[^A-Za-z0-9._\\u4e00-\\u9fff -]", "_").trim();
        return s.isEmpty() ? "Vezfim" : s;
    }

    private static int parseInt(String text, int fallback) {
        if (text == null) return fallback;
        try {
            String digits = text.replaceAll("[^0-9]", "");
            return digits.isEmpty() ? fallback : Integer.parseInt(digits);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long total = 0;
        File[] children = f.listFiles();
        if (children != null) for (File c : children) total += dirSize(c);
        return total;
    }
}
