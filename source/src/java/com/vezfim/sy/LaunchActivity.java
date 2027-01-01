package com.vezfim.sy;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

public class LaunchActivity extends Activity {
    private FrameLayout layer;
    private LinearLayout stage;
    private LinearLayout bar;
    private View ball;
    private TextView console;
    private EditText command;
    private File image;
    private boolean fullscreen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String path = getIntent().getStringExtra("path");
        if (path != null) image = new File(path);
        layer = new FrameLayout(this);
        layer.setBackgroundColor(Ui.BG_DARK);
        setContentView(layer);
        buildStage();
        buildBar();
        if (Prefs.ballEnabled(this)) layer.addView(makeBall());
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    private void buildStage() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        stage = Ui.vbox(this);
        stage.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 130));
        scroll.addView(stage);
        layer.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout head = Ui.hbox(this);
        head.addView(Ui.pill(this, "运行演示", Ui.ACCENT, Ui.SOFT_DARK));
        TextView resolution = Ui.pill(this, Prefs.resolution(this), Ui.SUB_DARK, Ui.CARD_DARK);
        FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(-2, -2);
        rp.leftMargin = Ui.dp(this, 8);
        head.addView(resolution, rp);
        stage.addView(head);

        TextView title = Ui.text(this, image == null ? "未选择镜像" : image.getName(), 21, Ui.TEXT_DARK);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setPadding(0, Ui.dp(this, 18), 0, 0);
        stage.addView(title);
        String info = image == null ? "返回上一页选择镜像文件" :
                Ui.humanSize(image.length()) + "  ·  " + Prefs.cpuCores(this) + " 核  ·  " + Prefs.memoryMb(this) + " MB  ·  " + Prefs.displayLink(this);
        TextView meta = Ui.text(this, info, 12, Ui.SUB_DARK);
        meta.setPadding(0, Ui.dp(this, 6), 0, 0);
        stage.addView(meta);

        LinearLayout notice = Ui.vbox(this);
        notice.setPadding(Ui.dp(this, 15), Ui.dp(this, 13), Ui.dp(this, 15), Ui.dp(this, 13));
        notice.setBackground(Ui.roundStroke(Ui.CARD_DARK, 16, Ui.STROKE_DARK, this));
        LinearLayout.LayoutParams np = Ui.fill();
        np.topMargin = Ui.dp(this, 18);
        stage.addView(notice, np);
        notice.addView(Ui.rowTitle(this, "演示模式", true));
        notice.addView(Ui.rowSub(this, "当前版本尚未接入 QEMU / VNC。下方终端用于展示未来运行输出与命令交互，不会真正启动虚拟机。", true));

        LinearLayout terminal = Ui.vbox(this);
        terminal.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 13));
        terminal.setBackground(Ui.roundStroke(Color.parseColor("#090C11"), 16, Ui.STROKE_DARK, this));
        LinearLayout.LayoutParams tp = Ui.fill();
        tp.topMargin = Ui.dp(this, 12);
        stage.addView(terminal, tp);
        TextView termTitle = Ui.text(this, "VEZFIM CONSOLE", 10, Ui.OK);
        termTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        terminal.addView(termTitle);
        console = Ui.text(this, "", 11, Ui.SUB_DARK);
        console.setTypeface(Typeface.MONOSPACE);
        console.setLineSpacing(Ui.dp(this, 3), 1f);
        console.setPadding(0, Ui.dp(this, 10), 0, 0);
        terminal.addView(console);
        append("Vezfim 0.1.0 · interactive demo");
        append("Engine: proot components detected");
        append("Virtualization backend: not bundled");
        append("Ready. Type 'help' for demo commands.");

        command = new EditText(this);
        command.setHint("输入命令，例如 help、status、clear");
        command.setTextColor(Ui.TEXT_DARK);
        command.setHintTextColor(Ui.SUB_DARK);
        command.setTextSize(12);
        command.setSingleLine();
        command.setPadding(Ui.dp(this, 13), Ui.dp(this, 10), Ui.dp(this, 13), Ui.dp(this, 10));
        command.setBackground(Ui.roundStroke(Ui.CARD_DARK, 12, Ui.STROKE_DARK, this));
        command.setOnEditorActionListener((v, actionId, event) -> { runCommand(); return true; });
        LinearLayout.LayoutParams cp = Ui.fill();
        cp.topMargin = Ui.dp(this, 12);
        stage.addView(command, cp);
    }

    private void append(String line) {
        console.append(line + "\n");
    }

    private void runCommand() {
        String text = command.getText().toString().trim();
        if (text.isEmpty()) return;
        append("$ " + text);
        switch (text.toLowerCase(java.util.Locale.US)) {
            case "help":
                append("Available: status, engine, image, clear, exit");
                break;
            case "status":
                append("Mode: demo · Image: " + (image == null ? "none" : image.getName()));
                break;
            case "engine":
                append(Engine.describe(this));
                append(Engine.selfTest(this));
                break;
            case "image":
                append(image == null ? "No image selected" : image.getAbsolutePath());
                break;
            case "clear":
                console.setText("");
                break;
            case "exit":
                finish();
                break;
            default:
                append("Command not found. Type 'help'.");
        }
        command.setText("");
    }

    private void buildBar() {
        bar = Ui.vbox(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 9), Ui.dp(this, 10), Ui.dp(this, 12));
        bar.setBackgroundColor(Ui.CARD_DARK);
        LinearLayout row = Ui.hbox(this);
        String[] labels = {"返回", "键盘", "全屏", "设置", "退出"};
        for (int i = 0; i < labels.length; i++) {
            final int action = i;
            TextView b = Ui.text(this, labels[i], 12, i == 4 ? Ui.DANGER : Ui.TEXT_DARK);
            b.setGravity(Gravity.CENTER);
            b.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
            b.setBackground(Ui.round(i == 0 ? Ui.SOFT_DARK : Ui.CARD_DARK, 11, this));
            b.setOnClickListener(v -> onAction(action));
            row.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        bar.addView(row);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        layer.addView(bar, p);
    }

    private View makeBall() {
        TextView b = Ui.text(this, "V", 18, Color.WHITE);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.round(Ui.ACCENT, 30, this));
        b.setAlpha(Prefs.ballAlpha(this) / 255f);
        int size = Ui.dp(this, 54);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(size, size, Gravity.BOTTOM | Gravity.END);
        p.rightMargin = Ui.dp(this, 16);
        p.bottomMargin = Ui.dp(this, 88);
        b.setLayoutParams(p);
        final float[] down = new float[2];
        final int[] origin = new int[2];
        final boolean[] moved = {false};
        b.setOnTouchListener((v, event) -> {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) v.getLayoutParams();
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    down[0] = event.getRawX(); down[1] = event.getRawY();
                    origin[0] = lp.leftMargin; origin[1] = lp.topMargin;
                    moved[0] = false;
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    int dx = Math.round(event.getRawX() - down[0]);
                    int dy = Math.round(event.getRawY() - down[1]);
                    if (Math.abs(dx) + Math.abs(dy) > 10) moved[0] = true;
                    lp.leftMargin = Math.max(0, Math.min(layer.getWidth() - size, origin[0] - dx));
                    lp.topMargin = Math.max(0, Math.min(layer.getHeight() - size, origin[1] - dy));
                    lp.gravity = Gravity.TOP | Gravity.LEFT;
                    v.setLayoutParams(lp);
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    if (!moved[0]) bar.setVisibility(bar.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                    return true;
            }
            return false;
        });
        return b;
    }

    private void onAction(int action) {
        switch (action) {
            case 0: finish(); break;
            case 1:
                command.requestFocus();
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(command, InputMethodManager.SHOW_IMPLICIT);
                break;
            case 2:
                fullscreen = !fullscreen;
                if (fullscreen) {
                    getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
                } else {
                    getWindow().getDecorView().setSystemUiVisibility(0);
                }
                break;
            case 3:
                Intent i = new Intent(this, MainActivity.class);
                i.putExtra("tab", 2);
                startActivity(i);
                break;
            case 4: finish(); break;
        }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        layer = null;
    }
}
