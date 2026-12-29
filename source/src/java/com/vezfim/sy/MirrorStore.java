package com.vezfim.sy;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class MirrorStore {

    private static final String[] EXTS = {".iso", ".img", ".qcow2", ".raw"};

    private final Context ctx;

    public MirrorStore(Context c) {
        this.ctx = c.getApplicationContext();
    }

    public File dir() {
        File d = new File(ctx.getFilesDir(), "mirrors");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public File fileFor(String name) {
        return new File(dir(), name);
    }

    public List<File> list() {
        List<File> out = new ArrayList<File>();
        File[] files = dir().listFiles();
        if (files == null) return out;
        for (File f : files) {
            if (f.isFile() && isImage(f.getName())) out.add(f);
        }
        Arrays.sort(out.toArray(new File[0]), new Comparator<File>() {
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
        List<File> sorted = new ArrayList<File>(Arrays.asList(out.toArray(new File[0])));
        sorted.sort(new Comparator<File>() {
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
        return sorted;
    }

    public static boolean isImage(String name) {
        String lower = name.toLowerCase(java.util.Locale.US);
        for (String e : EXTS) {
            if (lower.endsWith(e)) return true;
        }
        return false;
    }

    public File importFrom(InputStream in, String name) throws Exception {
        File dest = new File(dir(), sanitize(name));
        OutputStream os = new FileOutputStream(dest);
        byte[] buf = new byte[256 * 1024];
        int n;
        try {
            while ((n = in.read(buf)) > 0) {
                os.write(buf, 0, n);
            }
            os.flush();
        } finally {
            try { os.close(); } catch (Exception ignored) { }
        }
        return dest;
    }

    public static String sanitize(String name) {
        String base = name == null ? "image.img" : new File(name).getName();
        base = base.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (base.trim().length() == 0) base = "image.img";
        return base;
    }

    public boolean delete(File f) {
        return f != null && f.exists() && f.delete();
    }
}
