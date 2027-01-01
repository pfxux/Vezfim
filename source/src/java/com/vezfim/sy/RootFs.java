package com.vezfim.sy;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

public final class RootFs {
    public interface Progress { void onProgress(String message); }

    private RootFs() {}

    public static boolean isArchive(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(Locale.US);
        return n.endsWith(".tar") || n.endsWith(".tar.gz") || n.endsWith(".tgz");
    }

    public static boolean isBootable(File dir) {
        return dir != null && dir.isDirectory() && new File(dir, "bin/sh").exists();
    }

    public static File rootFor(File dir, String name) {
        String base = name.replaceAll("\\.(tar\\.gz|tgz|tar)$", "");
        base = base.replaceAll("[^A-Za-z0-9._-]", "_");
        return new File(new File(dir.getParentFile(), "rootfs"), base.isEmpty() ? "rootfs" : base);
    }

    public static void extract(File archive, File target, Progress progress) throws IOException {
        try (InputStream raw = new FileInputStream(archive);
             InputStream in = archive.getName().toLowerCase(Locale.US).endsWith(".tar")
                     ? raw : new GZIPInputStream(raw)) {
            extractStream(in, target, progress);
        }
        markExecutable(new File(target, "bin"));
        markExecutable(new File(target, "sbin"));
        markExecutable(new File(target, "usr/bin"));
        markExecutable(new File(target, "usr/sbin"));
        if (!isBootable(target)) throw new IOException("RootFS 缺少 bin/sh，无法启动 proot 引擎");
    }

    public static void extractPlain(File archive, File target, Progress progress) throws IOException {
        try (InputStream raw = new FileInputStream(archive);
             InputStream in = archive.getName().toLowerCase(Locale.US).endsWith(".tar")
                     ? raw : new GZIPInputStream(raw)) {
            extractStream(in, target, progress);
        }
    }

    public static void extractStream(InputStream in, File target, Progress progress) throws IOException {
        if (target.exists()) deleteRecursive(target);
        if (!target.mkdirs()) throw new IOException("无法创建解压目录");
        TarStream tar = new TarStream(in);
            String longName = null;
            while (true) {
                TarHeader h = tar.next();
                if (h == null) break;
                if (h.name == null) continue;
                if ("L".equals(h.type) || "K".equals(h.type)) {
                    byte[] b = tar.readPayload((int) h.size);
                    String s = new String(b, 0, b.length, "UTF-8").replace("\0", "");
                    if ("L".equals(h.type)) longName = s;
                    continue;
                }
                String name = longName != null ? longName : h.name;
                longName = null;
                String safe = clean(name);
                if (safe.isEmpty()) continue;
                File out = new File(target, safe);
                if (!out.getCanonicalPath().startsWith(target.getCanonicalPath() + File.separator)
                        && !out.getCanonicalPath().equals(target.getCanonicalPath())) continue;
                if (progress != null && (tar.index % 40 == 0)) progress.onProgress("解包 RootFS：" + safe);
                switch (h.type) {
                    case "5":
                        out.mkdirs();
                        break;
                    case "2":
                        File link = new File(out.getParentFile(), clean(h.linkname));
                        try { java.nio.file.Files.createSymbolicLink(out.toPath(), link.toPath()); } catch (Exception ignored) {}
                        break;
                    case "1":
                        File hard = new File(target, clean(h.linkname));
                        if (hard.exists()) {
                            out.getParentFile().mkdirs();
                            try { java.nio.file.Files.createLink(out.toPath(), hard.toPath()); } catch (Exception ignored) {}
                        }
                        break;
                    default:
                        if (h.size > 0) {
                            out.getParentFile().mkdirs();
                            try (FileOutputStream f = new FileOutputStream(out)) {
                                long left = h.size;
                                byte[] buf = new byte[64 * 1024];
                                while (left > 0) {
                                    int n = tar.read(buf, 0, (int) Math.min(buf.length, left));
                                    if (n <= 0) throw new IOException("RootFS 数据不完整");
                                    f.write(buf, 0, n);
                                    left -= n;
                                }
                            }
                        }
                }
            tar.skipPadding(h.size);
        }
    }

    private static String clean(String path) {
        if (path == null) return "";
        String p = path.replace('\\', '/');
        while (p.startsWith("./")) p = p.substring(2);
        while (p.startsWith("/")) p = p.substring(1);
        if (p.equals(".") || p.equals("..")) return "";
        return p.replace("../", "");
    }

    private static void markExecutable(File dir) {
        File[] files = dir == null ? null : dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isFile()) f.setExecutable(true, false);
        }
    }

    public static void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) for (File c : children) deleteRecursive(c);
        f.delete();
    }

    private static final class TarHeader {
        String name, linkname, type = "0";
        long size;
    }

    private static final class TarStream {
        private final InputStream in;
        int index;
        TarStream(InputStream in) { this.in = in; }

        TarHeader next() throws IOException {
            byte[] buf = readBlock();
            if (buf == null) return null;
            index++;
            if (isZero(buf)) return null;
            TarHeader h = new TarHeader();
            String prefix = str(buf, 345, 155);
            h.name = str(buf, 0, 100);
            if (!prefix.isEmpty()) h.name = prefix + "/" + h.name;
            h.linkname = str(buf, 157, 100);
            h.type = str(buf, 156, 1);
            if (h.type.isEmpty()) h.type = "0";
            h.size = octal(str(buf, 124, 12));
            return h;
        }

        byte[] readPayload(int size) throws IOException {
            byte[] out = new byte[size];
            int off = 0;
            while (off < size) {
                int n = in.read(out, off, size - off);
                if (n <= 0) throw new IOException("tar 读取失败");
                off += n;
            }
            skipPadding(size);
            return out;
        }

        int read(byte[] buf, int off, int len) throws IOException { return in.read(buf, off, len); }

        void skipPadding(long size) throws IOException {
            int pad = (int) ((512 - (size % 512)) % 512);
            long skip = pad;
            while (skip > 0) {
                long n = in.skip(skip);
                if (n <= 0) { if (in.read() < 0) throw new IOException("tar 填充损坏"); n = 1; }
                skip -= n;
            }
        }

        private byte[] readBlock() throws IOException {
            byte[] b = new byte[512];
            int off = 0;
            while (off < 512) {
                int n = in.read(b, off, 512 - off);
                if (n < 0) return off == 0 ? null : b;
                off += n;
            }
            return b;
        }

        private static boolean isZero(byte[] b) {
            for (byte x : b) if (x != 0) return false;
            return true;
        }

        private static String str(byte[] b, int off, int len) {
            int end = off;
            while (end < off + len && end < b.length && b[end] != 0) end++;
            return new String(b, off, end - off, java.nio.charset.StandardCharsets.UTF_8);
        }

        private static long octal(String s) {
            try {
                s = s.trim().replace("\0", "");
                return s.isEmpty() ? 0 : Long.parseLong(s, 8);
            } catch (Exception e) { return 0; }
        }
    }
}
