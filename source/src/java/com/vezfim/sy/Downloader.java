package com.vezfim.sy;

import java.io.BufferedInputStream;
import java.io.File;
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

/**
 * 多线路下载器（0.4.0 全面加固）：
 * - 更长的连接 / 读取超时，弱网更稳
 * - 每条线路自动重试一次，失败再换下一条
 * - 断点续传兼容 HTTP 416（断点已满时自动完成收尾）
 * - 空间不足时给出明确提示
 * - 支持用户指定线路、测速排序、分块数与限速
 */
public final class Downloader {
    public interface Listener {
        void onStage(String stage);
        void onProgress(long done, long total, long speed);
        void onDone(File file);
        void onError(String message);
        void onCancelled();
    }

    private static final long MIN_SPLIT = 4 * 1024 * 1024;
    private static final String UA = "Mozilla/5.0 (Linux; Android 14) Vezfim/0.4.0";
    /** 全局限速（字节/秒，0 = 不限速），由设置页控制。 */
    public static volatile long limitBytesPerSec = 0;
    /** 全局并发分块数（1/2/4/8）。 */
    public static volatile int chunks = 4;

    private volatile boolean cancelled;

    public void cancel() { cancelled = true; }

    public void download(List<String> urls, File target, Listener listener) {
        download(urls, -1, target, listener);
    }

    /**
     * @param fixedIndex 用户指定线路下标；-1 表示自动测速选择。
     */
    public void download(List<String> urls, int fixedIndex, File target, Listener listener) {
        cancelled = false;
        Thread t = new Thread(() -> {
            try {
                run(urls, fixedIndex, target, listener);
            } catch (Cancelled e) {
                if (listener != null) listener.onCancelled();
            } catch (Exception e) {
                if (listener != null) listener.onError(message(e));
            }
        }, "vezfim-download");
        t.setDaemon(true);
        t.start();
    }

    private void run(List<String> urls, int fixedIndex, File target, Listener listener) throws Exception {
        if (urls == null || urls.isEmpty()) throw new IOException("没有可用线路");
        List<String> ordered;
        if (fixedIndex >= 0 && fixedIndex < urls.size()) {
            ordered = new ArrayList<>();
            ordered.add(urls.get(fixedIndex));
            for (int i = 0; i < urls.size(); i++) if (i != fixedIndex) ordered.add(urls.get(i));
        } else {
            if (listener != null) listener.onStage("正在测速挑选最快线路…");
            ordered = orderBySpeed(urls);
        }
        Exception last = null;
        int attempt = 0;
        for (int i = 0; i < ordered.size(); i++) {
            for (int retry = 0; retry < 2; retry++) {
                if (cancelled) throw new Cancelled();
                attempt++;
                String url = ordered.get(i);
                String tag = retry == 0 ? "" : "（重试）";
                if (listener != null) listener.onStage("线路 " + (i + 1) + "/" + ordered.size() + " · " + host(url) + tag);
                try {
                    fetch(url, target, listener);
                    return;
                } catch (Cancelled e) {
                    throw e;
                } catch (Exception e) {
                    last = e;
                    if (cancelled) throw new Cancelled();
                    // 换线路前稍等片刻，避免网络抖动时连环失败
                    try { Thread.sleep(800L * (retry + 1)); } catch (InterruptedException ie) { throw new Cancelled(); }
                }
            }
        }
        if (last == null) last = new IOException("全部线路均失败");
        throw last;
    }

    private void fetch(String url, File target, Listener listener) throws Exception {
        Probe probe = probe(url);
        File part = new File(target.getAbsolutePath() + ".part");
        long total = probe.total;
        if (probe.range && total >= MIN_SPLIT && Math.max(1, chunks) > 1) {
            splitFetch(url, part, total, listener);
        } else {
            singleFetch(url, part, total, listener);
        }
        if (cancelled) throw new Cancelled();
        if (total > 0 && part.length() != total) throw new IOException("文件校验失败，已保留断点");
        checkFreeSpace(target, total);
        if (target.exists() && !target.delete()) throw new IOException("目标文件被占用");
        if (!part.renameTo(target)) throw new IOException("保存失败，请重试");
        if (listener != null) listener.onDone(target);
    }

    private void checkFreeSpace(File target, long total) throws IOException {
        if (total <= 0) return;
        try {
            long free = target.getAbsoluteFile().getParentFile().getUsableSpace();
            if (free < 256 * 1024 * 1024L) {
                throw new IOException("手机存储空间不足（剩余 " + Ui.humanSize(free) + "），请先清理空间");
            }
        } catch (IOException e) {
            throw e;
        } catch (Exception ignored) {}
    }

    private void singleFetch(String url, File part, long total, Listener listener) throws Exception {
        long existing = part.exists() ? part.length() : 0;
        HttpURLConnection conn = connect(url);
        try {
            if (existing > 0) conn.setRequestProperty("Range", "bytes=" + existing + "-");
            int code = conn.getResponseCode();
            if (code == 416) {
                // 断点文件已经超过服务器文件大小：重置断点重来
                if (!part.delete()) throw new IOException("无法重置断点文件");
                conn.disconnect();
                singleFetch(url, part, total, listener);
                return;
            }
            if (code == 200 && existing > 0) {
                existing = 0;
                if (!part.delete()) throw new IOException("无法重置断点文件");
            } else if (code != 200 && code != 206) {
                throw new IOException("服务器返回 HTTP " + code);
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
                    throttle(n);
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
        int parts = Math.max(1, Math.min(8, chunks));
        File posFile = new File(part.getAbsolutePath() + ".pos");
        long chunk = (total + parts - 1) / parts;
        try (RandomAccessFile positions = new RandomAccessFile(posFile, "rw")) {
            if (positions.length() != parts * 8L) {
                positions.setLength(parts * 8L);
                for (int i = 0; i < parts; i++) positions.seek(i * 8L);
            }
            try (RandomAccessFile file = new RandomAccessFile(part, "rw")) {
                file.setLength(total);
            }
            AtomicLong done = new AtomicLong(0);
            for (int i = 0; i < parts; i++) {
                positions.seek(i * 8L);
                long start = i * chunk;
                long end = Math.min(total - 1, start + chunk - 1);
                long used = positions.readLong();
                done.addAndGet(Math.min(Math.max(0, used), end - start + 1));
            }
            if (listener != null) listener.onProgress(done.get(), total, 0);
            List<Thread> threads = new ArrayList<>();
            AtomicReference<Exception> error = new AtomicReference<>();
            for (int i = 0; i < parts; i++) {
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
            if (code != 206) throw new IOException("分块下载失败（HTTP " + code + "）");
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
                    throttle(n);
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
        Probe p = new Probe();
        IOException first = null;
        try {
            return probeWith(url, true, p);
        } catch (IOException e) {
            first = e;
        }
        // 带 Range 探测失败时，退回普通 GET
        try {
            return probeWith(url, false, p);
        } catch (IOException e) {
            throw first != null ? first : e;
        }
    }

    private Probe probeWith(String url, boolean withRange, Probe p) throws IOException {
        HttpURLConnection conn = connect(url);
        try {
            if (withRange) conn.setRequestProperty("Range", "bytes=0-0");
            int code = conn.getResponseCode();
            if (code != 200 && code != 206) throw new IOException("服务器返回 HTTP " + code);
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

    /** 对每条线路做真实测速：下载 256 KB 计算吞吐，失败退回连接耗时排序。 */
    public static List<String> orderBySpeed(List<String> urls) {
        List<Object[]> scored = new ArrayList<>();
        for (String url : urls) {
            long t0 = System.currentTimeMillis();
            long bytes = 0;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                c.setInstanceFollowRedirects(true);
                c.setRequestProperty("User-Agent", UA);
                c.setRequestProperty("Range", "bytes=0-262143");
                try (InputStream in = c.getInputStream()) {
                    byte[] buf = new byte[32 * 1024];
                    int n;
                    while ((n = in.read(buf)) != -1 && bytes < 262144) bytes += n;
                }
                c.disconnect();
            } catch (Exception ignored) {}
            long ms = System.currentTimeMillis() - t0;
            scored.add(new Object[]{url, bytes, ms});
        }
        Collections.sort(scored, (a, b) -> {
            long ba = (long) a[1], bb = (long) b[1];
            if (ba == 0 && bb == 0) return Long.compare((long) a[2], (long) b[2]);
            if (ba == 0) return 1;
            if (bb == 0) return -1;
            double rateA = ba / Math.max(1d, (long) a[2]);
            double rateB = bb / Math.max(1d, (long) b[2]);
            return Double.compare(rateB, rateA);
        });
        List<String> out = new ArrayList<>();
        for (Object[] s : scored) out.add((String) s[0]);
        return out;
    }

    /** 单条线路测速：返回字节/秒；失败返回 -1。 */
    public static long measure(String url) {
        long t0 = System.currentTimeMillis();
        long bytes = 0;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Range", "bytes=0-262143");
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[32 * 1024];
                int n;
                while ((n = in.read(buf)) != -1 && bytes < 262144) bytes += n;
            }
            c.disconnect();
        } catch (Exception e) {
            return -1;
        }
        long ms = Math.max(1, System.currentTimeMillis() - t0);
        return bytes * 1000 / ms;
    }

    /** 软限速：记录窗口内写入字节，超出预算时休眠补足。 */
    private long throttleWindowStart = System.currentTimeMillis();
    private long throttleWindowBytes = 0;

    private void throttle(int bytes) {
        long limit = limitBytesPerSec;
        if (limit <= 0 || bytes <= 0) return;
        throttleWindowBytes += bytes;
        long now = System.currentTimeMillis();
        long elapsed = now - throttleWindowStart;
        if (elapsed < 200) return;
        long allowed = limit * elapsed / 1000;
        if (throttleWindowBytes > allowed) {
            long sleep = (throttleWindowBytes - allowed) * 1000 / limit;
            try {
                Thread.sleep(Math.min(sleep, 800));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        throttleWindowStart = System.currentTimeMillis();
        throttleWindowBytes = 0;
    }

    private HttpURLConnection connect(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(30000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept", "*/*");
        return c;
    }

    private static String host(String url) {
        try { return new URL(url).getHost(); } catch (Exception e) { return "未知线路"; }
    }

    private static String message(Exception e) {
        String m = e.getMessage() == null ? e.toString() : e.getMessage();
        if (m != null && (m.contains("ENOSPC") || m.contains("No space left"))) return "手机存储空间不足，请先清理空间再下载";
        return m;
    }

    private static final class Probe {
        long total;
        boolean range;
    }

    private static final class Cancelled extends Exception {
        Cancelled() { super("cancelled"); }
    }
}
