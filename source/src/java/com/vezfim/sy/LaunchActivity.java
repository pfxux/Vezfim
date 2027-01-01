package com.vezfim.sy;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

public class LaunchActivity extends Activity {
    private static final int REQ_NOTIFY = 201;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private float smooth;
    private boolean finishing;
    private ProgressLine bar;
    private TextView hint;
    private LinearLayout container;
    private File target;
    private boolean opened;
    private final Runnable observer = () -> ui.post(this::render);
    private final Runnable ticker = this::tick;

    private void tick() {
        if (bar == null || finishing) return;
        float goal = goal();
        smooth += (goal - smooth) * 0.16f;
        if (smooth > goal) smooth = goal;
        bar.setProgress(smooth);
        ui.postDelayed(ticker, 100);
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String path = getIntent() == null ? null : getIntent().getStringExtra("path");
        target = path == null ? null : new File(path);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        getWindow().setStatusBarColor(0xFF0A0C10);
        getWindow().setNavigationBarColor(0xFF0A0C10);

        LinearLayout root = Ui.vbox(this);
        container = root;
        root.setBackgroundColor(0xFF0A0C10);
        int pad = Ui.dp(this, 34);
        root.setPadding(pad, 0, pad, Ui.dp(this, 42));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(spacer);

        LinearLayout bottom = Ui.vbox(this);
        bar = new ProgressLine(this, 0xFF212936, Ui.accent(this));
        bar.setLayoutParams(new LinearLayout.LayoutParams(-1, Ui.dp(this, 4)));
        bottom.addView(bar);
        hint = Ui.text(this, "正在准备启动引擎…", 12, 0xFF98A4B5);
        hint.setPadding(0, Ui.dp(this, 12), 0, 0);
        bottom.addView(hint);
        root.addView(bottom);
        setContentView(root);

        EngineRuntime.observe(observer);
        render();
        ui.post(ticker);
        launch();
    }

    private float goal() {
        int state = EngineRuntime.state();
        if (state == EngineRuntime.STARTING) return Math.max(0.06f, EngineRuntime.progress() / 100f);
        if (state == EngineRuntime.RUNNING) return 0.96f;
        if (state == EngineRuntime.ERROR) return 1f;
        return 0f;
    }

    private void launch() {
        if (EngineRuntime.state() == EngineRuntime.RUNNING) {
            render();
            ui.postDelayed(this::finish, 1000);
            return;
        }
        EngineService.start(this, target);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        launch();
    }

    private void render() {
        if (hint == null) return;
        int state = EngineRuntime.state();
        hint.setText(EngineRuntime.message());
        if (state == EngineRuntime.RUNNING && !finishing) {
            finishing = true;
            smooth = 1f;
            if (bar != null) bar.setProgress(smooth);
            ui.postDelayed(this::enterVm, 900);
        } else if (state == EngineRuntime.ERROR && !finishing) {
            finishing = true;
            smooth = 1f;
            if (bar != null) bar.setProgress(smooth);
            hint.setText(EngineRuntime.message() + "\n\n点一下屏幕返回，可在「运行日志」查看详情");
            hint.setTextColor(0xFFFF9A9A);
            if (container != null) container.setOnClickListener(v -> finish());
        }
    }

    private void enterVm() {
        if (opened) { finish(); return; }
        opened = true;
        if ("qemu".equals(EngineRuntime.engineType()) && EngineRuntime.vncPort() > 0) {
            try {
                android.content.Intent i = new android.content.Intent(this, VncActivity.class);
                i.putExtra("port", EngineRuntime.vncPort());
                startActivity(i);
            } catch (Exception ignored) {}
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(ticker);
        EngineRuntime.unobserve(observer);
        super.onDestroy();
    }
}
