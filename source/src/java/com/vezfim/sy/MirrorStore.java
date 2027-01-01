package com.vezfim.sy;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class MirrorStore {
    private final Context ctx;
    private static final String[] EXTS = {".iso", ".img", ".qcow2", ".raw"};

    public MirrorStore(Context c) { this.ctx = c.getApplicationContext(); }

    public File dir() {
        File d = new File(ctx.getFilesDir(), "mirrors");
        if (!d.exists() && !d.mkdirs()) throw new IllegalStateException("无法创建镜像目录");
        return d;
    }

    public File fileFor(String name) { return new File(dir(), sanitize(name)); }
    public File partFor(File file) { return new File(file.getAbsolutePath() + ".part"); }

    public static boolean isImage(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(java.util.Locale.US);
        for (String e : EXTS) if (n.endsWith(e)) return true;
        return false;
    }

    public static String sanitize(String name) {
        if (name == null) return "image.img";
        String n = new File(name).getName().replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return n.isEmpty() ? "image.img" : n;
    }

    public List<File> list() {
        File[] files = dir().listFiles();
        List<File> out = new ArrayList<>();
        if (files != null) for (File f : files) if (f.isFile() && isImage(f.getName())) out.add(f);
        out.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return out;
    }

    /** 列出镜像目录里所有可用于创建虚拟机的文件（磁盘镜像 + RootFS 归档）。 */
    public List<File> listMedia() {
        File[] files = dir().listFiles();
        List<File> out = new ArrayList<>();
        if (files != null) for (File f : files) {
            if (!f.isFile()) continue;
            if (isImage(f.getName()) || RootFs.isArchive(f.getName())) out.add(f);
        }
        out.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return out;
    }

    public long totalSize() {
        long total = 0;
        for (File f : list()) total += f.length();
        return total;
    }

    public File importFrom(InputStream in, String name) throws IOException {
        File target = fileFor(name);
        if (target.exists()) throw new IOException("已存在同名镜像");
        File temp = new File(dir(), sanitize(name) + ".import");
        try (InputStream input = in; FileOutputStream out = new FileOutputStream(temp)) {
            byte[] buf = new byte[256 * 1024];
            int n;
            while ((n = input.read(buf)) != -1) out.write(buf, 0, n);
            out.getFD().sync();
        } catch (IOException e) {
            temp.delete();
            throw e;
        }
        if (!temp.renameTo(target)) {
            temp.delete();
            throw new IOException("导入完成但重命名失败");
        }
        return target;
    }
}
