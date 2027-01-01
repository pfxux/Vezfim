package com.vezfim.sy;

import android.content.Context;
import android.content.Intent;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class VmStore {
    private final Context ctx;

    public VmStore(Context c) { ctx = c.getApplicationContext(); }

    public File dir() {
        File d = new File(ctx.getFilesDir(), "vms");
        if (!d.exists() && !d.mkdirs()) throw new IllegalStateException("无法创建虚拟机目录");
        return d;
    }

    public static final class Vm {
        public final String id;
        public final File dir;
        public final String name;
        public final String android;
        public final String image;
        public final String created;
        public final String lastBoot;
        public final String resolution;
        public final String memory;
        public final String cpu;
        public final String display;
        public final String engine;
        public final String diskPath;
        Vm(Context c, File dir, Properties p) {
            this.dir = dir;
            this.id = p.getProperty("id", dir.getName());
            this.name = p.getProperty("name", dir.getName());
            this.android = p.getProperty("android", "Android 15");
            this.image = p.getProperty("image", "");
            this.created = p.getProperty("created", "");
            this.lastBoot = p.getProperty("lastBoot", "");
            this.resolution = p.getProperty("resolution", Prefs.resolution(c));
            this.memory = p.getProperty("memory", Prefs.memoryMb(c) + " MB");
            this.cpu = p.getProperty("cpu", Prefs.cpuCores(c) + " 核");
            this.display = p.getProperty("display", Prefs.displayLink(c));
            this.engine = p.getProperty("engine", "proot");
            this.diskPath = p.getProperty("disk", "");
        }
        public File rootfs() { return new File(dir, "rootfs"); }
        public File userdata() { return new File(dir, "userdata"); }
        public File disk() { return diskPath == null || diskPath.isEmpty() ? null : new File(diskPath); }
        public boolean isQemu() { return "qemu".equals(engine) || (disk() != null && disk().exists() && !RootFs.isBootable(rootfs())); }
        public String engineLabel() { return isQemu() ? "QEMU 引擎" : "proot 引擎"; }
        public String engineDesc() {
            return isQemu() ? "完整电脑模拟，可装 ISO / 磁盘系统" : "轻量容器，直接跑 RootFS 压缩包";
        }
        public boolean bootable() {
            if (isQemu()) {
                File d = disk();
                return d != null && d.exists() && d.length() > 0;
            }
            return RootFs.isBootable(rootfs());
        }
        public File launchTarget() { return isQemu() ? disk() : rootfs(); }
        public boolean running() {
            if (!EngineRuntime.alive() || EngineRuntime.rootfs() == null) return false;
            File t = launchTarget();
            return t != null && EngineRuntime.rootfs().getAbsolutePath().equals(t.getAbsolutePath());
        }
        public String status() {
            if (running()) return "运行中";
            if (bootable()) return isQemu() ? "QEMU 就绪" : "已就绪";
            if (isQemu()) return "镜像丢失";
            return "需解包 RootFS";
        }
    }

    public List<Vm> list() {
        List<Vm> out = new ArrayList<>();
        File[] dirs = dir().listFiles();
        if (dirs == null) return out;
        for (File d : dirs) {
            File meta = new File(d, "vm.properties");
            if (!d.isDirectory() || !meta.exists()) continue;
            Properties p = new Properties();
            try (InputStream in = new FileInputStream(meta)) { p.load(in); }
            catch (IOException ignored) { continue; }
            out.add(new Vm(ctx, d, p));
        }
        out.sort((a, b) -> b.created.compareTo(a.created));
        return out;
    }

    public Vm get(String id) {
        for (Vm vm : list()) if (vm.id.equals(id)) return vm;
        return null;
    }

    private Properties meta(Vm vm) {
        Properties p = new Properties();
        File f = new File(vm.dir, "vm.properties");
        try (InputStream in = new FileInputStream(f)) { p.load(in); } catch (Exception ignored) {}
        return p;
    }

    private void save(Vm vm, Properties p) throws IOException {
        try (OutputStream out = new FileOutputStream(new File(vm.dir, "vm.properties"))) {
            p.store(out, "Vezfim VM");
        }
    }

    public Vm create(String name, String android, File source, RootFs.Progress progress) throws IOException {
        String safe = name.replaceAll("[^A-Za-z0-9._\\u4e00-\\u9fff-]", "_").trim();
        if (safe.isEmpty()) safe = "VM";
        String id = "vm-" + System.currentTimeMillis();
        File dir = new File(dir(), id);
        if (!dir.mkdirs()) throw new IOException("无法创建虚拟机目录");
        Properties p = new Properties();
        p.setProperty("id", id);
        p.setProperty("name", safe);
        p.setProperty("android", android == null ? "Android 15" : android);
        p.setProperty("image", source == null ? "" : source.getName());
        p.setProperty("created", now());
        p.setProperty("lastBoot", "");
        p.setProperty("resolution", Prefs.resolution(ctx));
        p.setProperty("memory", Prefs.memoryMb(ctx) + " MB");
        p.setProperty("cpu", Prefs.cpuCores(ctx) + " 核");
        p.setProperty("display", Prefs.displayLink(ctx));
        p.setProperty("engine", "proot");
        p.setProperty("disk", "");
        File rootfs = new File(dir, "rootfs");
        if (source != null && RootFs.isArchive(source.getName())) {
            if (progress != null) progress.onProgress("解包 RootFS：" + source.getName());
            RootFs.extract(source, rootfs, progress);
        } else if (source != null && source.isDirectory()) {
            if (progress != null) progress.onProgress("复制 RootFS 目录…");
            RootFs.deleteRecursive(rootfs);
            copyTree(source, rootfs);
        }
        save(new Vm(ctx, dir, p), p);
        return new Vm(ctx, dir, p);
    }

    /** 直接使用一个 ISO / IMG / QCOW2 / RAW 镜像创建 QEMU 虚拟机（不复制大文件）。 */
    public Vm createQemu(String name, String osLabel, File image) throws IOException {
        if (image == null || !image.isFile()) throw new IOException("镜像文件不存在");
        String safe = name.replaceAll("[^A-Za-z0-9._\\u4e00-\\u9fff-]", "_").trim();
        if (safe.isEmpty()) safe = "QEMU VM";
        String id = "vm-" + System.currentTimeMillis();
        File dir = new File(dir(), id);
        if (!dir.mkdirs()) throw new IOException("无法创建虚拟机目录");
        Properties p = new Properties();
        p.setProperty("id", id);
        p.setProperty("name", safe);
        p.setProperty("android", osLabel == null || osLabel.isEmpty() ? "自定义系统" : osLabel);
        p.setProperty("image", image.getName());
        p.setProperty("created", now());
        p.setProperty("lastBoot", "");
        p.setProperty("resolution", Prefs.resolution(ctx));
        p.setProperty("memory", DeviceProfile.recommendedMemoryMb(ctx) + " MB");
        p.setProperty("cpu", DeviceProfile.recommendedCores() + " 核");
        p.setProperty("display", "内置显示");
        p.setProperty("engine", "qemu");
        p.setProperty("disk", image.getAbsolutePath());
        save(new Vm(ctx, dir, p), p);
        return new Vm(ctx, dir, p);
    }

    public void rename(Vm vm, String name) throws IOException {
        Properties p = meta(vm);
        p.setProperty("name", name.trim().isEmpty() ? vm.name : name.trim());
        save(vm, p);
    }

    public void setConfig(Vm vm, String key, String value) throws IOException {
        Properties p = meta(vm);
        p.setProperty(key, value);
        save(vm, p);
    }

    public void markBoot(Vm vm) throws IOException {
        Properties p = meta(vm);
        p.setProperty("lastBoot", now());
        save(vm, p);
    }

    public Vm clone(Vm vm, String newName) throws IOException {
        Vm copy = create(newName == null ? vm.name + " 副本" : newName, vm.android, null, null);
        if (vm.bootable()) copyTree(vm.rootfs(), copy.rootfs());
        if (vm.userdata().exists()) copyTree(vm.userdata(), copy.userdata());
        Properties p = meta(copy);
        p.setProperty("image", vm.image);
        p.setProperty("resolution", vm.resolution);
        p.setProperty("memory", vm.memory);
        p.setProperty("cpu", vm.cpu);
        p.setProperty("display", vm.display);
        p.setProperty("engine", vm.engine);
        p.setProperty("disk", vm.diskPath == null ? "" : vm.diskPath);
        save(copy, p);
        return get(copy.id);
    }

    public void delete(Vm vm) {
        if (vm.running()) EngineRuntime.stop();
        RootFs.deleteRecursive(vm.dir);
    }

    public File exportBackup(Vm vm, File target) throws IOException {
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(target))) {
            z.putNextEntry(new ZipEntry("vm.properties"));
            write(new File(vm.dir, "vm.properties"), z);
            z.closeEntry();
            if (vm.userdata().exists()) addTree(vm.userdata(), "userdata", z);
            if (vm.bootable()) addTree(vm.rootfs(), "rootfs", z);
        }
        return target;
    }

    public Vm importBackup(InputStream in, RootFs.Progress progress) throws IOException {
        String id = "vm-" + System.currentTimeMillis();
        File dir = new File(dir(), id);
        if (!dir.mkdirs()) throw new IOException("无法创建导入目录");
        ZipInputStream z = new ZipInputStream(in);
        ZipEntry e;
        byte[] buf = new byte[128 * 1024];
        while ((e = z.getNextEntry()) != null) {
            String name = e.getName();
            if (name.contains("..") || name.startsWith("/")) continue;
            File out = new File(dir, name);
            if (e.isDirectory()) { out.mkdirs(); continue; }
            out.getParentFile().mkdirs();
            try (FileOutputStream f = new FileOutputStream(out)) {
                int n;
                while ((n = z.read(buf)) != -1) f.write(buf, 0, n);
            }
            if (progress != null && name.endsWith("vm.properties")) progress.onProgress("已导入：" + name);
            z.closeEntry();
        }
        File meta = new File(dir, "vm.properties");
        if (!meta.exists()) {
            RootFs.deleteRecursive(dir);
            throw new IOException("备份缺少 vm.properties");
        }
        Properties p = new Properties();
        try (InputStream pi = new FileInputStream(meta)) { p.load(pi); }
        p.setProperty("id", id);
        save(new Vm(ctx, dir, p), p);
        return get(id);
    }

    public void shortcut(Vm vm) {
        try {
            Intent i = new Intent("com.android.launcher.action.INSTALL_SHORTCUT");
            i.putExtra("duplicate", false);
            Intent target = new Intent(ctx, MainActivity.class);
            target.putExtra("tab", 1);
            target.putExtra("vm", vm.id);
            target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            i.putExtra(Intent.EXTRA_SHORTCUT_INTENT, target);
            i.putExtra(Intent.EXTRA_SHORTCUT_NAME, vm.name);
            i.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE, Intent.ShortcutIconResource.fromContext(ctx, R.mipmap.ic_launcher));
            ctx.sendBroadcast(i);
        } catch (Exception ignored) {}
    }

    private static void addTree(File from, String prefix, ZipOutputStream z) throws IOException {
        File[] children = from.listFiles();
        if (children == null) return;
        for (File f : children) {
            String path = prefix + "/" + f.getName();
            if (f.isDirectory()) addTree(f, path, z);
            else {
                z.putNextEntry(new ZipEntry(path));
                write(f, z);
                z.closeEntry();
            }
        }
    }

    private static void write(File f, OutputStream out) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[128 * 1024];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        }
    }

    private static void copyTree(File from, File to) throws IOException {
        if (from.isDirectory()) {
            if (!to.exists() && !to.mkdirs()) throw new IOException("无法创建目录 " + to);
            File[] children = from.listFiles();
            if (children != null) for (File c : children) copyTree(c, new File(to, c.getName()));
        } else {
            to.getParentFile().mkdirs();
            try (InputStream in = new FileInputStream(from); FileOutputStream out = new FileOutputStream(to)) {
                byte[] buf = new byte[256 * 1024];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            }
        }
    }

    private static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date());
    }
}
