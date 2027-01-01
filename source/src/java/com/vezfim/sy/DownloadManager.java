package com.vezfim.sy;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;

import java.io.File;

public final class DownloadManager {
    public interface UiListener {
        void onStateChanged();
    }

    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static Downloader downloader;
    private static Mirror mirror;
    private static File target;
    private static UiListener listener;
    private static boolean running;
    private static String key = "";
    private static String stage = "";
    private static long done;
    private static long total;
    private static long speed;

    private DownloadManager() {}

    public static void observe(UiListener l) {
        listener = l;
        notifyChanged();
    }

    public static void unobserve(UiListener l) {
        if (listener == l) listener = null;
    }

    public static boolean isRunning() { return running; }
    public static boolean isRunning(Mirror m) { return running && m != null && m.id().equals(key); }
    public static String key() { return key; }
    public static String stage() { return stage; }
    public static long done() { return done; }
    public static long total() { return total; }
    public static long speed() { return speed; }
    public static float progress() { return total > 0 ? Math.min(1f, (float) done / total) : 0f; }

    public static void start(Context c, Mirror m, File file) {
        if (running) return;
        if (Prefs.wifiOnly(c) && !isWifi(c)) {
            Toast(c, "已开启仅 Wi-Fi 下载，请连接 Wi-Fi 后重试");
            return;
        }
        mirror = m;
        key = m.id();
        target = file;
        running = true;
        done = 0;
        total = m.size;
        speed = 0;
        stage = "准备中…";
        notifyChanged();
        Downloader d = new Downloader();
        downloader = d;
        d.download(m.urls, file, new Downloader.Listener() {
            @Override public void onStage(String s) { stage = s; notifyChanged(); }
            @Override public void onProgress(long d, long t, long s) { done = d; total = t; speed = s; notifyChanged(); }
            @Override public void onDone(File f) {
                running = false; speed = 0; stage = "下载完成";
                notifyChanged();
                Toast(c.getApplicationContext(), "下载完成！可以创建虚拟机了");
                UI.post(() -> { if (doneListener != null) doneListener.onDownloadDone(f); });
            }
            @Override public void onError(String message) {
                running = false; speed = 0; stage = "下载失败：" + message;
                notifyChanged();
                Toast(c.getApplicationContext(), stage);
            }
            @Override public void onCancelled() {
                running = false; speed = 0; stage = "已取消，断点已保留";
                notifyChanged();
            }
        });
    }

    /** 下载完成回调（用于自动引导创建虚拟机）。 */
    public interface DoneListener { void onDownloadDone(File file); }
    private static DoneListener doneListener;

    public static void setDoneListener(DoneListener l) { doneListener = l; }

    public static void cancel() {
        if (downloader != null) downloader.cancel();
    }

    public static boolean hasPart(Context c, Mirror m) {
        return new MirrorStore(c).partFor(new MirrorStore(c).fileFor(MirrorCatalog.fileNameOf(m))).length() > 0;
    }

    private static void notifyChanged() {
        UI.post(() -> { if (listener != null) listener.onStateChanged(); });
    }

    private static boolean isWifi(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            android.net.Network network = cm.getActiveNetwork();
            if (network == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(network);
            return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        } catch (Exception e) {
            return true;
        }
    }

    private static void Toast(Context c, String text) {
        android.widget.Toast.makeText(c, text, android.widget.Toast.LENGTH_SHORT).show();
    }
}
