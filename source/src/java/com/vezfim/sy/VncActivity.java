package com.vezfim.sy;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** QEMU 虚拟机画面：内置 VNC 客户端 + 简易工具栏。 */
public class VncActivity extends Activity {
    private VncView view;
    private TextView status;
    private int port;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        port = getIntent() == null ? 5900 : getIntent().getIntExtra("port", 5900);
        // 独家功能：画面常亮（可在设置中关闭）
        if (Prefs.keepScreenOn(this)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        boolean dark = true;

        LinearLayout root = Ui.vbox(this);
        root.setBackgroundColor(0xFF000000);

        LinearLayout bar = Ui.hbox(this);
        bar.setBackgroundColor(0xFF10141B);
        bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));

        LinearLayout back = Ui.hbox(this);
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(this, 9), Ui.dp(this, 7), Ui.dp(this, 9), Ui.dp(this, 7));
        back.setBackground(Ui.round(0xFF1E2633, 10, this));
        back.addView(iv(IconView.BACK, 0xFFE8EEF8, 18));
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        TextView title = Ui.text(this, "虚拟机画面 · 端口 " + port, 13, 0xFFE8EEF8);
        title.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.leftMargin = Ui.dp(this, 10);
        bar.addView(title, tp);

        TextView keyboard = Ui.text(this, "键盘", 12, 0xFFE8EEF8);
        keyboard.setGravity(Gravity.CENTER);
        keyboard.setPadding(Ui.dp(this, 11), Ui.dp(this, 7), Ui.dp(this, 11), Ui.dp(this, 7));
        keyboard.setBackground(Ui.round(0xFF1E2633, 10, this));
        keyboard.setOnClickListener(v -> openKeyboard());
        bar.addView(keyboard);

        TextView stop = Ui.text(this, "停止", 12, 0xFFFF8A8A);
        stop.setGravity(Gravity.CENTER);
        stop.setPadding(Ui.dp(this, 11), Ui.dp(this, 7), Ui.dp(this, 11), Ui.dp(this, 7));
        stop.setBackground(Ui.round(0xFF2A1A1C, 10, this));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
        sp.leftMargin = Ui.dp(this, 8);
        stop.setOnClickListener(v -> confirmStop());
        bar.addView(stop, sp);
        root.addView(bar);

        android.widget.FrameLayout frame = new android.widget.FrameLayout(this);
        frame.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        view = new VncView(this);
        frame.addView(view, new android.widget.FrameLayout.LayoutParams(-1, -1));
        status = Ui.text(this, "正在连接虚拟机画面…", 13, 0xFFDCE6FF);
        status.setGravity(Gravity.CENTER);
        status.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        status.setBackground(Ui.round(0xCC1A2230, 12, this));
        android.widget.FrameLayout.LayoutParams stp = new android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        frame.addView(status, stp);
        root.addView(frame);

        TextView help = Ui.text(this, "手指点击 = 鼠标左键 · 长按 = 右键 · 「键盘」按钮可输入文字", 11, 0xFF7C8798);
        help.setGravity(Gravity.CENTER);
        help.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 8));
        root.addView(help);

        setContentView(root);

        view.setListener(new VncView.Listener() {
            @Override public void onReady() {
                status.setVisibility(View.GONE);
            }
            @Override public void onError(String message) {
                status.setVisibility(View.VISIBLE);
                status.setText("画面连接失败：" + message + "\n\n点这里重试（如果刚开机，请等几秒再试）");
                status.setOnClickListener(v -> {
                    status.setText("正在重新连接…");
                    view.connect("127.0.0.1", port);
                });
            }
        });
        // 稍等片刻让 QEMU 的 VNC 端口就绪
        view.postDelayed(() -> view.connect("127.0.0.1", port), 350);
    }

    private IconView iv(int kind, int color, int sizeDp) {
        IconView v = new IconView(this, kind, color);
        v.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, sizeDp), Ui.dp(this, sizeDp)));
        return v;
    }

    private void openKeyboard() {
        final EditText input = new EditText(this);
        input.setHint("输入要发送到虚拟机的文字");
        input.setTextSize(14);
        int pad = Ui.dp(this, 16);
        input.setPadding(pad, Ui.dp(this, 10), pad, Ui.dp(this, 10));
        new AlertDialog.Builder(this)
                .setTitle("发送文字到虚拟机")
                .setView(input)
                .setNegativeButton("取消", null)
                .setNeutralButton("回车", (d, w) -> view.sendChars("\n"))
                .setPositiveButton("发送", (d, w) -> {
                    String t = input.getText().toString();
                    if (!t.isEmpty()) view.sendChars(t);
                }).show();
    }

    private void confirmStop() {
        new AlertDialog.Builder(this)
                .setTitle("停止虚拟机")
                .setMessage("将关闭正在运行的虚拟机，未保存的数据可能丢失。只返回桌面不会停止虚拟机。")
                .setNegativeButton("继续运行", null)
                .setPositiveButton("停止并退出", (d, w) -> {
                    EngineRuntime.stop();
                    EngineService.stop(this);
                    finish();
                }).show();
    }

    @Override
    protected void onDestroy() {
        if (view != null) view.disconnect();
        super.onDestroy();
    }
}
