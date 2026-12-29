package com.vezfim.sy;

import java.io.File;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class Downloader {

    public interface Listener {
        void onStage(String text);

        void onProgress(long done, long total, long bytesPerSec);

        void onDone(File file);

        void onError(String message);
    }

    private static final String UA = "Vezfim/0.0.2 (Android)";
    private static final int PARTS = 4;
    private static final long MIN_SPLIT = 2L * 1024L * 1024L;

    private volatile boolean cancelled;

    public void cancel() {
        cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void download(final List<String> urls, final File dest, final Listener listener) {
        cancelled = false;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    runDownload(urls, dest, listener);
                } catch (Cancelled ex) {
                    File part = new File(dest.getAbsolutePath() + ".part");
                    if (part.exists()) {
                        part.delete();
                    }
                    if (listener != null) {
                        listener.onError("已取消");
                    }
                } catch (Exception e) {
                    if (listener != null) {
                        listener.onError(e.getMessage() == null ? e.toString() : e.getMessage());
                    }
                }
            }
        }, "vezfim-dl");
        t.setDaemon(true);
        t.start();
    }

    private void runDownload(List<String> urls, File dest, Listener listener) throws Exception {
        if (urls == null || urls.isEmpty()) {
            throw new IllegalStateException("没有可用线路");
        }
        if (listener != null) {
            listener.onStage("正在测速选择最快线路…");
        }
        List<String> ordered = orderBySpeed(urls);
        Exception last = null;
        for (int i = 0; i < ordered.size(); i++) {
            String u = ordered.get(i);
            if (cancelled) {
                throw new Cancelled();
            }
            try {
                if (listener != null) {
                    listener.onStage("线路 " + (i + 1) + "/" + ordered.size() + " · " + hostOf(u));
                }
                fetch(u, dest, listener);
                return;
            } catch (Cancelled ce) {
                throw ce;
            } catch (Exception e) {
                last = e;
            }
        }
        throw last == null ? new IllegalStateException("全部线路均失败") : last;
    }

    private List<String> orderBySpeed(List<String> urls) {
        List<String> r = new ArrayList<String>();
        List<Object[]> cost = new ArrayList<Object[]>();
        for (String u : urls) {
            long t0 = System.currentTimeMillis();
            long c;
            try {
                probe(u, false);
                c = System.currentTimeMillis() - t0;
            } catch (Exception e) {
                c = Long.MAX_VALUE / 2 + cost.size();
            }
            cost.add(new Object[]{u, Long.valueOf(c)});
        }
        for (int i = 0; i < cost.size(); i++) {
            int best = 0;
            for (int j = 1; j < cost.size(); j++) {
                if (((Long) cost.get(j)[1]).longValue() < ((Long) cost.get(best)[1]).longValue()) {
                    best = j;
                }
            }
            r.add((String) cost.remove(best)[0]);
        }
        return r;
    }

    private static final class Probe {
        long total;
        boolean range;
    }

    private Probe probe(String url, boolean body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(12000);
            c.setReadTimeout(20000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Range", "bytes=0-0");
            c.connect();
            int code = c.getResponseCode();
            Probe p = new Probe();
            String cr = c.getHeaderField("Content-Range");
            if (code == 206) {
                p.range = true;
                if (cr != null && cr.indexOf('/') > 0) {
                    try {
                        p.total = Long.parseLong(cr.substring(cr.indexOf('/') + 1).trim());
                    } catch (NumberFormatException ignored) {
                        p.total = 0;
                    }
                }
            } else if (code == 200) {
                p.total = c.getContentLength();
                String ar = c.getHeaderField("Accept-Ranges");
                p.range = ar != null && ar.toLowerCase().contains("bytes");
            } else {
                throw new IllegalStateException("HTTP " + code);
            }
            return p;
        } finally {
            c.disconnect();
        }
    }

    private void fetch(String url, File dest, Listener listener) throws Exception {
        Probe p = probe(url, false);
        long total = p.total;
        File part = new File(dest.getAbsolutePath() + ".part");
        if (part.exists() && total > 0 && part.length() == total) {
            finish(part, dest, listener);
            return;
        }
        if (part.exists() && !part.delete()) {
            throw new IllegalStateException("无法清理旧临时文件");
        }
        final AtomicLong done = new AtomicLong(0);
        if (p.range && total > MIN_SPLIT) {
            splitFetch(url, part, total, done, listener);
        } else {
            singleFetch(url, part, total, done, listener);
        }
        if (cancelled) {
            part.delete();
            throw new Cancelled();
        }
        finish(part, dest, listener);
    }

    private void finish(File part, File dest, Listener listener) {
        if (dest.exists() && !dest.delete()) {
            throw new IllegalStateException("目标文件被占用");
        }
        if (!part.renameTo(dest)) {
            throw new IllegalStateException("重命名失败");
        }
        if (listener != null) {
            listener.onDone(dest);
        }
    }

    private void splitFetch(String url, File part, final long total, final AtomicLong done,
                            Listener listener) throws Exception {
        RandomAccessFile raf = new RandomAccessFile(part, "rw");
        raf.setLength(total);
        raf.close();
        long chunk = total / PARTS;
        List<Thread> threads = new ArrayList<Thread>();
        final AtomicReference<Exception> err = new AtomicReference<Exception>();
        for (int i = 0; i < PARTS; i++) {
            final long start = i * chunk;
            final long end = (i == PARTS - 1) ? total - 1 : (start + chunk - 1);
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        rangeFetch(url, part, start, end, done);
                    } catch (Exception e) {
                        err.compareAndSet(null, e);
                    }
                }
            }, "vezfim-part-" + i);
            t.setDaemon(true);
            threads.add(t);
            t.start();
        }
        long lastDone = 0;
        long lastTime = System.currentTimeMillis();
        while (true) {
            boolean alive = false;
            for (int i = 0; i < threads.size(); i++) {
                if (threads.get(i).isAlive()) {
                    alive = true;
                    break;
                }
            }
            long now = System.currentTimeMillis();
            long d = done.get();
            if (listener != null) {
                listener.onProgress(d, total, speed(lastDone, d, now - lastTime));
            }
            lastDone = d;
            lastTime = now;
            if (cancelled) {
                throw new Cancelled();
            }
            if (err.get() != null) {
                throw err.get();
            }
            if (!alive) {
                break;
            }
            Thread.sleep(350);
        }
        long len = part.length();
        if (len != total) {
            part.delete();
            throw new IllegalStateException("分块校验失败，已回退重试");
        }
    }

    private void rangeFetch(String url, File part, long start, long end, AtomicLong done) throws Exception {
        HttpURLConnection c = null;
        RandomAccessFile raf = null;
        InputStream in = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000);
            c.setReadTimeout(25000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Range", "bytes=" + start + "-" + end);
            c.connect();
            int code = c.getResponseCode();
            if (code != 206 && code != 200) {
                throw new IllegalStateException("分块 HTTP " + code);
            }
            raf = new RandomAccessFile(part, "rw");
            raf.seek(start);
            in = c.getInputStream();
            byte[] buf = new byte[96 * 1024];
            long remain = end - start + 1;
            while (remain > 0 && !cancelled) {
                int n = in.read(buf, 0, (int) Math.min(buf.length, remain));
                if (n <= 0) {
                    break;
                }
                raf.write(buf, 0, n);
                remain -= n;
                done.addAndGet(n);
            }
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
            if (raf != null) {
                try {
                    raf.close();
                } catch (Exception ignored) {
                }
            }
            if (c != null) {
                c.disconnect();
            }
        }
    }

    private void singleFetch(String url, File part, long total, AtomicLong done,
                            Listener listener) throws Exception {
        HttpURLConnection c = null;
        InputStream in = null;
        java.io.FileOutputStream out = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000);
            c.setReadTimeout(25000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", UA);
            c.connect();
            int code = c.getResponseCode();
            if (code != 200 && code != 206) {
                throw new IllegalStateException("HTTP " + code);
            }
            if (total <= 0) {
                total = c.getContentLength();
            }
            in = c.getInputStream();
            out = new java.io.FileOutputStream(part);
            byte[] buf = new byte[128 * 1024];
            long lastDone = 0;
            long lastTime = System.currentTimeMillis();
            int n;
            while ((n = in.read(buf)) > 0) {
                if (cancelled) {
                    throw new Cancelled();
                }
                out.write(buf, 0, n);
                done.addAndGet(n);
                long now = System.currentTimeMillis();
                if (listener != null && now - lastTime >= 300) {
                    listener.onProgress(done.get(), total, speed(lastDone, done.get(), now - lastTime));
                    lastDone = done.get();
                    lastTime = now;
                }
            }
            out.flush();
            if (listener != null) {
                listener.onProgress(done.get(), total <= 0 ? done.get() : total, 0);
            }
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Exception ignored) {
                }
            }
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
            if (c != null) {
                c.disconnect();
            }
        }
    }

    private static long speed(long lastDone, long nowDone, long ms) {
        if (ms <= 0) {
            return 0;
        }
        return (nowDone - lastDone) * 1000L / ms;
    }

    private static String hostOf(String u) {
        try {
            return new URL(u).getHost();
        } catch (Exception e) {
            return u;
        }
    }

    private static final class Cancelled extends Exception {
        private static final long serialVersionUID = 1L;
    }
}