package com.vezfim.sy;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class OverlayService extends Service {
    public static final String ACTION_START = "com.vezfim.sy.OVERLAY_START";
    public static final String ACTION_STOP = "com.vezfim.sy.OVERLAY_STOP";
    private static final String CHANNEL = "vezfim_overlay";
    private WindowManager wm;
    private View overlay;
    private final Runnable observer = this::update;

    public static boolean permitted(Context c) { return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c); }

    public static void start(Context c) {
        if (!permitted(c)) return;
        Intent i = new Intent(c, OverlayService.class);
        i.setAction(ACTION_START);
        c.startForegroundService(i);
    }

    public static void stop(Context c) {
        Intent i = new Intent(c, OverlayService.class);
        i.setAction(ACTION_STOP);
        c.startService(i);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        if (Build.VERSION.SDK_INT >= 34) startForeground(2, notification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(2, notification());
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        EngineRuntime.observe(observer);
        buildOverlay();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            EngineRuntime.unobserve(observer);
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    private void buildOverlay() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        root.setBackground(Ui.roundStroke(Ui.CARD_DARK, 16, Ui.STROKE_DARK, this));
        IconView icon = new IconView(this, IconView.CHIP, Ui.accent(this));
        icon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26)));
        root.addView(icon);
        TextView label = Ui.text(this, "VM", 11, Ui.TEXT_DARK);
        label.setGravity(Gravity.CENTER);
        root.addView(label);
        LinearLayout controls = Ui.hbox(this);
        TextView home = Ui.text(this, "主页", 10, Ui.accent(this));
        home.setPadding(Ui.dp(this, 6), Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3));
        home.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
        TextView stop = Ui.text(this, "停止", 10, Ui.DANGER);
        stop.setPadding(Ui.dp(this, 6), Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3));
        stop.setOnClickListener(v -> { EngineRuntime.stop(); stop(this); });
        controls.addView(home);
        controls.addView(stop);
        controls.setVisibility(View.GONE);
        root.addView(controls);

        final boolean[] expanded = {false};
        final float[] down = {0, 0};
        final int[] start = {0, 0};
        final boolean[] moved = {false};
        root.setOnTouchListener((v, e) -> {
            WindowManager.LayoutParams lp = (WindowManager.LayoutParams) root.getLayoutParams();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down[0] = e.getRawX(); down[1] = e.getRawY();
                    start[0] = lp.x; start[1] = lp.y; moved[0] = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = Math.round(e.getRawX() - down[0]);
                    int dy = Math.round(e.getRawY() - down[1]);
                    if (Math.abs(dx) + Math.abs(dy) > 8) moved[0] = true;
                    lp.x = start[0] + dx;
                    lp.y = start[1] + dy;
                    wm.updateViewLayout(root, lp);
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved[0]) {
                        expanded[0] = !expanded[0];
                        controls.setVisibility(expanded[0] ? View.VISIBLE : View.GONE);
                    }
                    return true;
            }
            return false;
        });
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                Ui.dp(this, 74), Ui.dp(this, 74),
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = 16;
        p.y = Ui.dp(this, 180);
        overlay = root;
        wm.addView(root, p);
    }

    private void update() {
        if (overlay == null) return;
        if (EngineRuntime.state() == EngineRuntime.IDLE && !EngineRuntime.alive()) stop(this);
    }

    private Notification notification() {
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Vezfim 悬浮窗")
                .setContentText("虚拟机控制悬浮窗已开启")
                .setOngoing(true)
                .build();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Vezfim 悬浮窗", NotificationManager.IMPORTANCE_LOW));
            }
        }
    }

    @Override
    public void onDestroy() {
        if (overlay != null && wm != null) { try { wm.removeView(overlay); } catch (Exception ignored) {} }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
