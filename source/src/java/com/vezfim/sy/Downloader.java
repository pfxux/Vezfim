package com.vezfim.sy;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class Downloader {
    public interface Listener {
        void onStage(String stage);
        void onProgress(long done, long total, long speed);
        void onDone(File file);
        void onError(String message);
        void onCancelled();
    }

    private static final long MIN_SPLIT = 4 * 1024 * 1024;
    private static final int PARTS = 4;
    private static final String UA = "Vezfim/0.1.0 (Android)";
    private volatile boolean cancelled;

    public void cancel() { cancelled = true; }

    public void download(List<String> urls, File target, Listener listener) {
        cancelled = false;
        Thread t = new Thread(() -> {
            try {
                run(urls, target, listener);
            } catch (Cancelled e) {
                if (listener != null) listener.onCancelled();
            } catch (Exception e) {
                if (listener != null) listener.onError(message(e));
            }
        }, "vezfim-download");
        t.setDaemon(true);
        t.start();
    }

    private void run(List<String> urls, File target, Listener listener) throws Exception {
        if (urls == null || urls.isEmpty()) throw new IOException("没有可用线路");
        if (listener != null) listener.onStage("正在测速选择最快线路…");
        List<String> ordered = orderBySpeed(urls);
        Exception last = null;
        for (int i = 0; i < ordered.size(); i++) {
            if (cancelled) throw new Cancelled();
            String url = ordered.get(i);
            if (listener != null) listener.onStage("线路 " + (i + 1) + "/" + ordered.size() + " · " + host(url));
            try {
                fetch(url, target, listener);
                return;
            } catch (Cancelled e) {
                throw e;
            } catch (Exception e) {
                last = e;
            }
        }
        if (last == null) last = new IOException("全部线路均失败");
        throw last;
    }

    private void fetch(String url, File target, Listener listener) throws Exception {
        Probe probe = probe(url);
        File part = new File(target.getAbsolutePath() + ".part");
        long total = probe.total;
        if (probe.range && total >= MIN_SPLIT) {
            splitFetch(url, part, total, listener);
        } else {
            singleFetch(url, part, total, listener);
        }
        if (cancelled) throw new Cancelled();
        if (total > 0 && part.length() != total) throw new IOException("文件校验失败，已保留断点");
        if (target.exists() && !target.delete()) throw new IOException("目标文件被占用");
        if (!part.renameTo(target)) throw new IOException("重命名失败");
        if (listener != null) listener.onDone(target);
    }

    private void singleFetch(String url, File part, long total, Listener listener) throws Exception {
        long existing = part.exists() ? part.length() : 0;
        HttpURLConnection conn = connect(url);
        try {
            if (existing > 0) conn.setRequestProperty("Range", "bytes=" + existing + "-");
            int code = conn.getResponseCode();
            if (code == 200 && existing > 0) {
                existing = 0;
                if (!part.delete()) throw new IOException("无法重置断点文件");
            } else if (code != 200 && code != 206) {
                throw new IOException("HTTP " + code);
            }
            long size = total > 0 ? total : conn.getContentLength();
            try (InputStream raw = new BufferedInputStream(conn.getInputStream());
                 FileOutputStream out = new FileOutputStream(part, existing > 0)) {
                byte[] buf = new byte[128 * 1024];
                AtomicLong done = new AtomicLong(existing);
                long lastTime = System.currentTimeMillis();
                long lastBytes = existing;
                int n;
                while ((n = raw.read(buf)) != -1) {
                    if (cancelled) throw new Cancelled();
                    out.write(buf, 0, n);
                    done.addAndGet(n);
                    long now = System.currentTimeMillis();
                    if (now - lastTime >= 300) {
                        long speed = (done.get() - lastBytes) * 1000 / Math.max(1, now - lastTime);
                        if (listener != null) listener.onProgress(done.get(), size, speed);
                        lastTime = now;
                        lastBytes = done.get();
                    }
                }
                out.flush();
                out.getFD().sync();
                if (size > 0 && done.get() != size) throw new IOException("下载不完整，已保留断点");
                if (listener != null) listener.onProgress(done.get(), size > 0 ? size : done.get(), 0);
            }
        } finally {
            conn.disconnect();
        }
    }

    private void splitFetch(String url, File part, long total, Listener listener) throws Exception {
        File posFile = new File(part.getAbsolutePath() + ".pos");
        long chunk = (total + PARTS - 1) / PARTS;
        try (RandomAccessFile positions = new RandomAccessFile(posFile, "rw")) {
            if (positions.length() != PARTS * 8L) {
                positions.setLength(PARTS * 8L);
                for (int i = 0; i < PARTS; i++) positions.seek(i * 8L);
            }
            try (RandomAccessFile file = new RandomAccessFile(part, "rw")) {
                file.setLength(total);
            }
            AtomicLong done = new AtomicLong(0);
            for (int i = 0; i < PARTS; i++) {
                positions.seek(i * 8L);
                long start = i * chunk;
                long end = Math.min(total - 1, start + chunk - 1);
                long used = positions.readLong();
                done.addAndGet(Math.min(Math.max(0, used), end - start + 1));
            }
            if (listener != null) listener.onProgress(done.get(), total, 0);
            List<Thread> threads = new ArrayList<>();
            AtomicReference<Exception> error = new AtomicReference<>();
            for (int i = 0; i < PARTS; i++) {
                final int index = i;
                final long start = i * chunk;
                final long end = Math.min(total - 1, start + chunk - 1);
                Thread t = new Thread(() -> {
                    try {
                        rangeFetch(url, part, posFile, index, start, end, done, listener, total);
                    } catch (Cancelled e) {
                        cancelled = true;
                    } catch (Exception e) {
                        error.compareAndSet(null, e);
                        cancelled = true;
                    }
                }, "vezfim-part-" + i);
                t.setDaemon(true);
                threads.add(t);
                t.start();
            }
            long lastTime = System.currentTimeMillis();
            long lastBytes = done.get();
            while (true) {
                boolean alive = false;
                for (Thread t : threads) if (t.isAlive()) { alive = true; break; }
                long now = System.currentTimeMillis();
                if (now - lastTime >= 350) {
                    long speed = (done.get() - lastBytes) * 1000 / Math.max(1, now - lastTime);
                    if (listener != null) listener.onProgress(done.get(), total, speed);
                    lastTime = now;
                    lastBytes = done.get();
                }
                if (!alive) break;
                Thread.sleep(80);
            }
            if (cancelled) throw new Cancelled();
            if (error.get() != null) throw error.get();
            if (done.get() != total || part.length() != total) throw new IOException("分块校验失败，已保留断点");
            if (listener != null) listener.onProgress(total, total, 0);
        }
        posFile.delete();
    }

    private void rangeFetch(String url, File part, File posFile, int index, long start, long end,
                            AtomicLong done, Listener listener, long total) throws Exception {
        long used;
        try (RandomAccessFile pos = new RandomAccessFile(posFile, "rw")) {
            pos.seek(index * 8L);
            used = pos.readLong();
        }
        long position = start + used;
        if (position > end) return;
        HttpURLConnection conn = connect(url);
        try {
            conn.setRequestProperty("Range", "bytes=" + position + "-" + end);
            int code = conn.getResponseCode();
            if (code != 206) throw new IOException("分块 HTTP " + code);
            try (InputStream raw = new BufferedInputStream(conn.getInputStream());
                 RandomAccessFile file = new RandomAccessFile(part, "rw")) {
                file.seek(position);
                byte[] buf = new byte[96 * 1024];
                int n;
                long sinceSave = 0;
                while ((n = raw.read(buf)) != -1) {
                    if (cancelled) throw new Cancelled();
                    long remain = end - position + 1;
                    if (n > remain) n = (int) remain;
                    file.write(buf, 0, n);
                    position += n;
                    used += n;
                    done.addAndGet(n);
                    sinceSave += n;
                    if (sinceSave >= 512 * 1024) {
                        try (RandomAccessFile pos = new RandomAccessFile(posFile, "rw")) {
                            pos.seek(index * 8L);
                            pos.writeLong(used);
                        }
                        sinceSave = 0;
                    }
                }
                if (position != end + 1) throw new IOException("分块下载不完整");
                try (RandomAccessFile pos = new RandomAccessFile(posFile, "rw")) {
                    pos.seek(index * 8L);
                    pos.writeLong(used);
                }
            }
        } finally {
            conn.disconnect();
        }
    }

    private Probe probe(String url) throws IOException {
        HttpURLConnection conn = connect(url);
        try {
            conn.setRequestProperty("Range", "bytes=0-0");
            int code = conn.getResponseCode();
            if (code != 200 && code != 206) throw new IOException("HTTP " + code);
            Probe p = new Probe();
            p.total = conn.getContentLength();
            p.range = code == 206;
            String range = conn.getHeaderField("Content-Range");
            if (range != null && range.contains("/")) {
                try { p.total = Long.parseLong(range.substring(range.lastIndexOf('/') + 1).trim()); } catch (Exception ignored) {}
            }
            if (code == 200) {
                String accept = conn.getHeaderField("Accept-Ranges");
                p.range = accept != null && accept.toLowerCase(java.util.Locale.US).contains("bytes");
            }
            return p;
        } finally {
            conn.disconnect();
        }
    }

    private List<String> orderBySpeed(List<String> urls) {
        List<long[]> scored = new ArrayList<>();
        for (String url : urls) {
            long start = System.currentTimeMillis();
            boolean ok = false;
            try { probe(url); ok = true; } catch (Exception ignored) {}
            scored.add(new long[]{ok ? 0 : 1, ok ? System.currentTimeMillis() - start : Long.MAX_VALUE});
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < urls.size(); i++) order.add(i);
        Collections.sort(order, (a, b) -> {
            int c = Long.compare(scored.get(a)[0], scored.get(b)[0]);
            return c != 0 ? c : Long.compare(scored.get(a)[1], scored.get(b)[1]);
        });
        List<String> out = new ArrayList<>();
        for (int i : order) out.add(urls.get(i));
        return out;
    }

    private HttpURLConnection connect(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000);
        c.setReadTimeout(25000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", UA);
        return c;
    }

    private static String host(String url) {
        try { return new URL(url).getHost(); } catch (Exception e) { return "未知线路"; }
    }

    private static String message(Exception e) {
        return e.getMessage() == null ? e.toString() : e.getMessage();
    }

    private static final class Probe {
        long total;
        boolean range;
    }

    private static final class Cancelled extends Exception {
        Cancelled() { super("cancelled"); }
    }
}
