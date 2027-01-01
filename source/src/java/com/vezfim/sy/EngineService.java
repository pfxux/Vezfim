package com.vezfim.sy;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import java.io.File;

public class EngineService extends Service {
    public static final String ACTION_START = "com.vezfim.sy.ENGINE_START";
    public static final String ACTION_STOP = "com.vezfim.sy.ENGINE_STOP";
    public static final String EXTRA_PATH = "path";
    private static final String CHANNEL = "vezfim_engine";
    private PowerManager.WakeLock wakeLock;
    private final Runnable observer = this::updateNotification;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable autoStop = this::onAutoShutdown;
    private long startedAt;

    public static void start(Context c, File rootfs) {
        Intent i = new Intent(c, EngineService.class);
        i.setAction(ACTION_START);
        if (rootfs != null) i.putExtra(EXTRA_PATH, rootfs.getAbsolutePath());
        c.startForegroundService(i);
    }

    public static void stop(Context c) {
        Intent i = new Intent(c, EngineService.class);
        i.setAction(ACTION_STOP);
        c.startService(i);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "vezfim:engine");
        EngineRuntime.observe(observer);
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, notification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        else startForeground(1, notification());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_STICKY;
        if (ACTION_STOP.equals(intent.getAction())) {
            EngineRuntime.stop();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_START.equals(intent.getAction())) {
            String path = intent.getStringExtra(EXTRA_PATH);
            if (path != null) {
                if (wakeLock != null && !wakeLock.isHeld()) wakeLock.acquire(4 * 60 * 60 * 1000L);
                EngineRuntime.start(this, new File(path));
                UsageStats.addBoot(this);
                startedAt = System.currentTimeMillis();
                scheduleAutoShutdown();
            }
        }
        return START_STICKY;
    }

    /** 独家功能：定时关机（设置页配置，0 = 不关机）。 */
    private void scheduleAutoShutdown() {
        handler.removeCallbacks(autoStop);
        int minutes = Prefs.autoShutdownMin(this);
        if (minutes > 0 && EngineRuntime.state() != EngineRuntime.IDLE) {
            handler.postDelayed(autoStop, minutes * 60 * 1000L);
        }
    }

    private void onAutoShutdown() {
        if (EngineRuntime.state() == EngineRuntime.IDLE) return;
        EngineRuntime.stop();
        android.widget.Toast.makeText(this, "已按设置在 " + Prefs.autoShutdownMin(this) + " 分钟后自动关机", android.widget.Toast.LENGTH_LONG).show();
        stopForeground(true);
        stopSelf();
    }

    private void updateNotification() {
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(1, notification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            else startForeground(1, notification());
        } catch (Exception ignored) {}
    }

    private Notification notification() {
        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Vezfim 引擎")
                .setContentText(EngineRuntime.message())
                .setOngoing(true)
                .setProgress(100, EngineRuntime.progress(), EngineRuntime.state() == EngineRuntime.STARTING);
        Intent i = new Intent(this, MainActivity.class);
        b.setContentIntent(android.app.PendingIntent.getActivity(this, 0, i, android.app.PendingIntent.FLAG_IMMUTABLE));
        return b.build();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Vezfim 引擎", NotificationManager.IMPORTANCE_LOW));
            }
        }
    }

    @Override
    public void onDestroy() {
        EngineRuntime.unobserve(observer);
        handler.removeCallbacks(autoStop);
        if (startedAt > 0) {
            int minutes = (int) Math.max(0, (System.currentTimeMillis() - startedAt) / 60000L);
            UsageStats.addRunMinutes(this, minutes);
        }
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
