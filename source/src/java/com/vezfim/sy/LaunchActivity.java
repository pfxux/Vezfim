package com.vezfim.sy;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

public class LaunchActivity extends Activity {

    private FrameLayout layer;
    private LinearLayout bar;
    private View ball;
    private boolean barVisible = true;
    private File image;

    private float downX;
    private float downY;
    private int startLeft;
    private int startTop;
    private boolean moved;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String path = getIntent().getStringExtra("path");
        image = path == null ? null : new File(path);

        layer = new FrameLayout(this);
        layer.setBackgroundColor(0xFF07080A);
        setContentView(layer);

        layer.addView(stage());

        bar = actionBar();
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        blp.gravity = Gravity.BOTTOM;
        layer.addView(bar, blp);

        if (Prefs.ballEnabled(this)) {
            layer.addView(makeBall());
        }
    }

    private View stage() {
        LinearLayout col = Ui.vbox(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        lp.setMargins(Ui.dp(this, 14), Ui.dp(this, 26), Ui.dp(this, 14), Ui.dp(this, 118));
        col.setLayoutParams(lp);
        col.setBackground(Ui.roundStroke(0xFF0B0D11, Ui.dp(this, 18), 0xFF23262D, 1));
        int pad = Ui.dp(this, 16);
        col.setPadding(pad, pad, pad, pad);

        LinearLayout head = Ui.hbox(this);
        head.addView(Ui.pill(this, "运行界面", Ui.ACCENT, 0xFF16223F));
        TextView resTag = Ui.pill(this, Prefs.resolution(this), 0xFF98A1AE, 0xFF1A1D23);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = Ui.dp(this, 8);
        head.addView(resTag, plp);
        col.addView(head);

        TextView name = Ui.text(this, image == null ? "未选择镜像" : image.getName(), 16f, 0xFFF3F5F9);
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        name.setPadding(0, Ui.dp(this, 12), 0, 0);
        col.addView(name);

        TextView meta = Ui.text(this, image == null
                ? "返回上一页选择一个镜像文件"
                : Ui.humanSize(image.length()) + " · " + Prefs.cpuCores(this) + " 核 · "
                + Prefs.memoryMb(this) + " MB 内存 · " + Prefs.displayLink(this), 12f, 0xFF98A1AE);
        meta.setPadding(0, Ui.dp(this, 5), 0, 0);
        col.addView(meta);

        View fb = new View(this);
        fb.setBackground(Ui.roundStroke(0xFF05060A, Ui.dp(this, 12), 0xFF1D2028, 1));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        flp.topMargin = Ui.dp(this, 14);
        col.addView(fb, flp);

        TextView tip = Ui.text(this, "启动后进入操作布局：显示输出、输入与悬浮球已就绪；"
                + "虚拟化引擎（QEMU / VNC）尚未内置，帧缓冲区域暂为占位。", 11.5f, 0xFF7B8391);
        tip.setLineSpacing(Ui.dp(this, 3), 1f);
        tip.setPadding(0, Ui.dp(this, 12), 0, 0);
        col.addView(tip);
        return col;
    }

    private LinearLayout actionBar() {
        LinearLayout box = Ui.vbox(this);
        box.setBackgroundColor(0xFF101318);
        box.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 18));

        LinearLayout row = Ui.hbox(this);
        row.setLayoutParams(Ui.fill());
        String[] labels = {"返回", "键盘", "全屏", "设置", "退出"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView b = Ui.text(this, labels[i], 12f, 0xFFE6EAF2);
            b.setGravity(Gravity.CENTER);
            b.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            b.setBackground(Ui.round(0xFF1A1F27, Ui.dp(this, 11)));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onAction(idx);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
            row.addView(b, lp);
        }
        box.addView(row);
        return box;
    }

    private void onAction(int idx) {
        switch (idx) {
            case 0:
                finish();
                break;
            case 1:
                Toast.makeText(this, "键盘透传需内置引擎后可用", Toast.LENGTH_SHORT).show();
                break;
            case 2:
                setBarVisible(!barVisible);
                break;
            case 3:
                startActivity(new Intent(this, MainActivity.class));
                break;
            case 4:
                finish();
                break;
            default:
                break;
        }
    }

    private void setBarVisible(boolean visible) {
        barVisible = visible;
        bar.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (ball != null) {
            ball.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    private View makeBall() {
        final TextView b = Ui.text(this, "V", 15f, 0xFFFFFFFF);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.round(Ui.ACCENT, Ui.dp(this, 25)));
        b.setAlpha(Prefs.ballAlpha(this) / 255f);

        DisplayMetrics dm = getResources().getDisplayMetrics();
        final int screenW = dm.widthPixels;
        final int screenH = dm.heightPixels;
        int size = Ui.dp(this, 50);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.leftMargin = screenW - size - Ui.dp(this, 16);
        lp.topMargin = screenH - size - Ui.dp(this, 190);
        b.setLayoutParams(lp);
        ball = b;

        b.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) v.getLayoutParams();
                int action = e.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX();
                    downY = e.getRawY();
                    startLeft = p.leftMargin;
                    startTop = p.topMargin;
                    moved = false;
                    v.setAlpha(1f);
                    return true;
                }
                if (action == MotionEvent.ACTION_MOVE) {
                    int dx = (int) (e.getRawX() - downX);
                    int dy = (int) (e.getRawY() - downY);
                    if (Math.abs(dx) > Ui.dp(LaunchActivity.this, 6)
                            || Math.abs(dy) > Ui.dp(LaunchActivity.this, 6)) {
                        moved = true;
                    }
                    p.leftMargin = Math.max(0, Math.min(screenW - v.getWidth(), startLeft + dx));
                    p.topMargin = Math.max(0, Math.min(screenH - v.getHeight(), startTop + dy));
                    v.setLayoutParams(p);
                    return true;
                }
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    v.setAlpha(Prefs.ballAlpha(LaunchActivity.this) / 255f);
                    if (!moved && action == MotionEvent.ACTION_UP) {
                        setBarVisible(!barVisible);
                    }
                    return true;
                }
                return false;
            }
        });
        return b;
    }
}