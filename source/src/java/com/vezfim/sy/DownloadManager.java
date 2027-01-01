package com.vezfim.sy;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 全局下载管理：单任务 + 断点续传 + 通知栏进度 + 历史/统计记录。 */
public final class DownloadManager {
    public interface UiListener {
        void onStateChanged();
    }

    public static final String ACTION_CANCEL = "com.vezfim.sy.DOWNLOAD_CANCEL";
    private static final String CHANNEL = "vezfim_download";
    private static final int NOTIFY_ID = 3;

    public static class HistoryItem {
        public final String name;
        public final long size;
        public final long time;
        public final String url;
        public HistoryItem(String name, long size, long time, String url) {
            this.name = name; this.size = size; this.time = time; this.url = url == null ? "" : url;
        }
        String encode() { return name + "|" + size + "|" + time + "|" + url.replace("|", "%7C"); }
        static HistoryItem decode(String s) {
            String[] p = s.split("\\|", -1);
            if (p.length < 4) return null;
            try { return new HistoryItem(p[0], Long.parseLong(p[1]), Long.parseLong(p[2]), p[3]); }
            catch (Exception e) { return null; }
        }
        public String timeText() {
            return SimpleDateFormat.getDateTimeInstance(SimpleDateFormat.SHORT, SimpleDateFormat.SHORT, Locale.CHINA).format(new Date(time));
        }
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

    public static void observe(UiListener l) { listener = l; notifyChanged(); }
    public static void unobserve(UiListener l) { if (listener == l) listener = null; }

    public static boolean isRunning() { return running; }
    public static boolean isRunning(Mirror m) { return running && m != null && m.id().equals(key); }
    public static String key() { return key; }
    public static String stage() { return stage; }
    public static long done() { return done; }
    public static long total() { return total; }
    public static long speed() { return speed; }
    public static float progress() { return total > 0 ? Math.min(1f, (float) done / total) : 0f; }

    public static void start(Context c, Mirror m, File file) {
        start(c, m, file, -1);
    }

    public static void start(Context c, Mirror m, File file, int fixedLine) {
        if (running) return;
        if (Prefs.wifiOnly(c) && !isWifi(c)) {
            Toast(c, "已开启「仅 Wi-Fi 下载」，请连接 Wi-Fi 后重试（可在设置中关闭）");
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
        Downloader.limitBytesPerSec = Prefs.speedLimit(c);
        Downloader.chunks = Prefs.chunks(c);
        notifyChanged();
        notifyProgress(c, 0, m.size, "准备中");
        Downloader d = new Downloader();
        downloader = d;
        d.download(m.urls, fixedLine, file, new Downloader.Listener() {
            @Override public void onStage(String s) { stage = s; notifyChanged(); notifyProgress(c, done, total, s); }
            @Override public void onProgress(long d, long t, long s) {
                done = d; total = t; speed = s; notifyChanged();
                if (t > 0) notifyProgress(c, d, t, stage);
            }
            @Override public void onDone(File f) {
                running = false; speed = 0; stage = "下载完成";
                notifyChanged();
                cancelNotification(c);
                UsageStats.addDownload(c, f.length());
                UsageStats.addHistory(c, new HistoryItem(f.getName(), f.length(), System.currentTimeMillis(), firstUrl()));
                Toast(c.getApplicationContext(), "下载完成！可以创建虚拟机了");
                UI.post(() -> { if (doneListener != null) doneListener.onDownloadDone(f); });
            }
            @Override public void onError(String message) {
                running = false; speed = 0; stage = "下载失败：" + message;
                notifyChanged();
                cancelNotification(c);
                Toast(c.getApplicationContext(), stage);
            }
            @Override public void onCancelled() {
                running = false; speed = 0; stage = "已取消，断点已保留";
                notifyChanged();
                cancelNotification(c);
            }
        });
    }

    /** 任意链接下载（独家功能：粘贴 URL 直接下载镜像）。 */
    public static void startUrl(Context c, String url, String fileName) {
        if (running) return;
        if (Prefs.wifiOnly(c) && !isWifi(c)) {
            Toast(c, "已开启「仅 Wi-Fi 下载」，请连接 Wi-Fi 后重试");
            return;
        }
        List<String> urls = new ArrayList<>();
        urls.add(url);
        Mirror m = new Mirror(fileName, "自定义", "链接下载", "从链接下载的自定义镜像", 0, true, "通用", "自动", null,
                new String[]{"自定义链接"}, url);
        File file = new MirrorStore(c).fileFor(fileName);
        start(c, m, file, 0);
    }

    private static String firstUrl() {
        try { return mirror.urls.get(0); } catch (Exception e) { return ""; }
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

    // ---------- 通知栏进度（独家功能） ----------
    private static void notifyProgress(Context c, long d, long t, String text) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "下载进度", NotificationManager.IMPORTANCE_LOW);
                nm.createNotificationChannel(ch);
            }
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
            b.setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("正在下载系统镜像")
                    .setContentText(text + (t > 0 ? " · " + Math.round(d * 100f / t) + "%" : ""))
                    .setOngoing(true)
                    .setProgress(t > 0 ? 100 : 0, t > 0 ? (int) (d * 100 / t) : 0, t <= 0);
            Intent open = new Intent(c, MainActivity.class);
            b.setContentIntent(PendingIntent.getActivity(c, 1, open, PendingIntent.FLAG_IMMUTABLE));
            Intent cancel = new Intent(ACTION_CANCEL);
            cancel.setPackage(c.getPackageName());
            b.addAction(new Notification.Action.Builder(null, "取消下载",
                    PendingIntent.getBroadcast(c, 2, cancel, PendingIntent.FLAG_IMMUTABLE)).build());
            nm.notify(NOTIFY_ID, b.build());
        } catch (Exception ignored) {}
    }

    private static void cancelNotification(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIFY_ID);
        } catch (Exception ignored) {}
    }

    /** 通知栏「取消下载」按钮的接收器。 */
    public static class CancelReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            if (ACTION_CANCEL.equals(intent.getAction())) DownloadManager.cancel();
        }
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
