package com.vezfim.sy;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public final class SnapshotStore {
    private final Context ctx;

    public SnapshotStore(Context c) { ctx = c.getApplicationContext(); }

    public File dir() {
        File d = new File(ctx.getFilesDir(), "snapshots");
        if (!d.exists() && !d.mkdirs()) throw new IllegalStateException("无法创建快照目录");
        return d;
    }

    public static final class Snapshot {
        public final File dir;
        public final String name;
        public final String source;
        public final String created;
        public final String config;
        Snapshot(File dir, String name, String source, String created, String config) {
            this.dir = dir; this.name = name; this.source = source; this.created = created; this.config = config;
        }
        public boolean hasData() { return new File(dir, "userdata").exists() || new File(dir, "userdata.img").exists(); }
        public File data() {
            File d = new File(dir, "userdata");
            return d.exists() ? d : new File(dir, "userdata.img");
        }
    }

    public List<Snapshot> list() {
        List<Snapshot> out = new ArrayList<>();
        File[] dirs = dir().listFiles();
        if (dirs == null) return out;
        for (File d : dirs) {
            File meta = new File(d, "snapshot.properties");
            if (!d.isDirectory() || !meta.exists()) continue;
            Properties p = new Properties();
            try (FileInputStream in = new FileInputStream(meta)) { p.load(in); }
            catch (IOException ignored) { continue; }
            out.add(new Snapshot(d, p.getProperty("name", d.getName()), p.getProperty("source", ""),
                    p.getProperty("created", ""), p.getProperty("config", "")));
        }
        out.sort((a, b) -> b.created.compareTo(a.created));
        return out;
    }

    public Snapshot create(File rootfs, String name) throws IOException {
        if (rootfs == null || !rootfs.exists()) throw new IOException("请先选择可启动的 RootFS");
        String id = "snap-" + System.currentTimeMillis();
        File dir = new File(dir(), id);
        if (!dir.mkdirs()) throw new IOException("无法创建快照目录");
        File meta = new File(dir, "snapshot.properties");
        Properties p = new Properties();
        p.setProperty("name", name);
        p.setProperty("source", rootfs.getAbsolutePath());
        p.setProperty("created", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date()));
        p.setProperty("config", Prefs.resolution(ctx) + " · " + Prefs.cpuCores(ctx) + " 核 · " + Prefs.memoryMb(ctx) + " MB");
        try (FileOutputStream out = new FileOutputStream(meta)) { p.store(out, "Vezfim Snapshot"); }
        File userdata = new File(rootfs.getParentFile(), "userdata");
        if (userdata.exists()) copyTree(userdata, new File(dir, "userdata"));
        File legacy = new File(rootfs.getParentFile(), "userdata.img");
        if (legacy.exists()) copy(legacy, new File(dir, "userdata.img"));
        return new Snapshot(dir, name, rootfs.getAbsolutePath(), p.getProperty("created"), p.getProperty("config"));
    }

    public void restore(Snapshot s) throws IOException {
        File source = new File(s.source);
        if (!source.exists()) throw new IOException("原始 RootFS 已不存在");
        if (s.hasData()) {
            File from = s.data();
            File parent = source.getParentFile();
            if (parent == null) throw new IOException("无法定位用户数据目录");
            if (from.isDirectory()) copyTree(from, new File(parent, "userdata"));
            else copy(from, new File(parent, "userdata.img"));
        }
    }

    public boolean delete(Snapshot s) {
        RootFs.deleteRecursive(s.dir);
        return !s.dir.exists();
    }

    private static void copyTree(File from, File to) throws IOException {
        if (from.isDirectory()) {
            if (!to.exists() && !to.mkdirs()) throw new IOException("无法创建快照数据目录");
            File[] children = from.listFiles();
            if (children != null) for (File c : children) copyTree(c, new File(to, c.getName()));
        } else {
            copy(from, to);
        }
    }

    private static void copy(File from, File to) throws IOException {
        try (FileInputStream in = new FileInputStream(from); FileOutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[256 * 1024];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            out.getFD().sync();
        }
    }
}
