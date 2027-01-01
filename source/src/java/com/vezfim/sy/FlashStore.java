package com.vezfim.sy;

import android.content.Context;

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

public final class FlashStore {
    public static final String[] TYPES = {
            "完整 OTA", "Recovery ZIP", "Magisk / KernelSU APK", "系统补丁", "第三方组件"
    };
    private final Context ctx;

    public FlashStore(Context c) { ctx = c.getApplicationContext(); }

    public File dir() {
        File d = new File(ctx.getFilesDir(), "flash");
        if (!d.exists() && !d.mkdirs()) throw new IllegalStateException("无法创建刷机目录");
        return d;
    }

    public static final class Record {
        public final File file;
        public final String vmId;
        public final String vmName;
        public final String type;
        public final String packageName;
        public final String time;
        public final String result;
        public final String snapshot;
        Record(File file, Properties p) {
            this.file = file;
            this.vmId = p.getProperty("vmId", "");
            this.vmName = p.getProperty("vmName", "");
            this.type = p.getProperty("type", "");
            this.packageName = p.getProperty("package", "");
            this.time = p.getProperty("time", "");
            this.result = p.getProperty("result", "");
            this.snapshot = p.getProperty("snapshot", "");
        }
    }

    public List<Record> list() {
        List<Record> out = new ArrayList<>();
        File[] files = dir().listFiles();
        if (files == null) return out;
        for (File f : files) {
            if (!f.isDirectory() || !new File(f, "flash.properties").exists()) continue;
            Properties p = new Properties();
            try (InputStream in = new FileInputStream(new File(f, "flash.properties"))) { p.load(in); }
            catch (IOException ignored) { continue; }
            out.add(new Record(f, p));
        }
        out.sort((a, b) -> b.time.compareTo(a.time));
        return out;
    }

    public String check(String type, String name, long size) {
        if (name == null || name.isEmpty()) return "未选择刷入包";
        String lower = name.toLowerCase(Locale.US);
        if ("完整 OTA".equals(type) && !(lower.endsWith(".zip") || lower.endsWith(".img")))
            return "完整 OTA 需为 .zip 或 .img 文件";
        if ("Recovery ZIP".equals(type) && !lower.endsWith(".zip"))
            return "Recovery ZIP 需为 .zip 文件";
        if ("Magisk / KernelSU APK".equals(type) && !lower.endsWith(".apk"))
            return "Magisk / KernelSU 需为 .apk 文件";
        if (size <= 0) return "文件内容为空";
        if (size > 8L * 1024 * 1024 * 1024) return "刷入包超过 8 GB，无法处理";
        return "检查通过";
    }

    public Record apply(String type, File packageFile, VmStore.Vm vm, SnapshotStore snapshots) throws IOException {
        String check = check(type, packageFile.getName(), packageFile.length());
        if (!"检查通过".equals(check)) throw new IOException(check);
        if (vm.running()) throw new IOException("请先停止虚拟机后再刷入");
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date());
        String id = "flash-" + System.currentTimeMillis();
        File dir = new File(dir(), id);
        if (!dir.mkdirs()) throw new IOException("无法创建刷机记录目录");
        File copy = new File(dir, packageFile.getName());
        try (InputStream in = new FileInputStream(packageFile); FileOutputStream out = new FileOutputStream(copy)) {
            byte[] buf = new byte[256 * 1024];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        }
        String snapName = "";
        if (snapshots != null) {
            SnapshotStore.Snapshot s = snapshots.create(vm.rootfs(), "刷入前 · " + vm.name + " · " + time);
            snapName = s.name;
        }
        Properties p = new Properties();
        p.setProperty("vmId", vm.id);
        p.setProperty("vmName", vm.name);
        p.setProperty("type", type);
        p.setProperty("package", packageFile.getName());
        p.setProperty("time", time);
        p.setProperty("result", "已登记待生效");
        p.setProperty("snapshot", snapName);
        p.setProperty("path", copy.getAbsolutePath());
        try (OutputStream out = new FileOutputStream(new File(dir, "flash.properties"))) { p.store(out, "Vezfim Flash"); }
        return new Record(dir, p);
    }

    public void rollback(Record record, VmStore.Vm vm, SnapshotStore snapshots) throws IOException {
        if (record.snapshot == null || record.snapshot.isEmpty()) throw new IOException("该记录没有刷入前快照");
        SnapshotStore.Snapshot target = null;
        for (SnapshotStore.Snapshot s : snapshots.list()) {
            if (s.name.equals(record.snapshot)) { target = s; break; }
        }
        if (target == null) throw new IOException("刷入前快照不存在");
        snapshots.restore(target);
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(new File(record.file, "flash.properties"))) { p.load(in); }
        catch (IOException ignored) {}
        p.setProperty("result", "已回退");
        try (OutputStream out = new FileOutputStream(new File(record.file, "flash.properties"))) { p.store(out, "Vezfim Flash"); }
    }

    public void delete(Record record) { RootFs.deleteRecursive(record.file); }
}
