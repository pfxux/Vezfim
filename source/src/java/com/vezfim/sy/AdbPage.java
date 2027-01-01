package com.vezfim.sy;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AdbPage extends Page {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final VmStore vms;
    private String command = "";
    private String output = "等待输入命令…";
    private boolean running;

    public AdbPage(Activity act) { super(act); vms = new VmStore(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "ADB 直连", dark()));
        root.addView(Ui.pageSub(act, "开启后显示连接地址与端口，可复制命令模板；终端命令在虚拟机 RootFS 内执行。", dark()));

        root.addView(statusCard());
        root.addView(connectCard());
        root.addView(templates());
        root.addView(terminal());
        return root;
    }

    private View statusCard() {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout row = Ui.hbox(act);
        LinearLayout box = Ui.vbox(act);
        box.setLayoutParams(Ui.weight());
        box.addView(Ui.rowTitle(act, "无线 ADB 调试", dark()));
        box.addView(Ui.rowSub(act, "开启后可通过 adb connect 连接虚拟机", dark()));
        row.addView(box);
        boolean on = VezfimPrefs.adbEnabled(act);
        row.addView(Ui.pill(act, on ? "已开启" : "已关闭", on ? Ui.OK : Ui.subColor(act), Ui.soft(act)));
        card.addView(row);
        card.setOnClickListener(v -> { VezfimPrefs.setAdbEnabled(act, !on); redraw(); });
        card.setClickable(true);
        LinearLayout portRow = Ui.hbox(act);
        portRow.addView(Ui.rowSub(act, "监听端口：" + VezfimPrefs.adbPort(act), dark()));
        TextView editPort = Ui.quietButton(act, "修改端口");
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-2, -2);
        ep.leftMargin = Ui.dp(act, 10);
        portRow.addView(editPort, ep);
        LinearLayout.LayoutParams pr = Ui.fill();
        pr.topMargin = Ui.dp(act, 10);
        portRow.setLayoutParams(pr);
        card.addView(portRow);
        editPort.setOnClickListener(v -> {
            EditText input = new EditText(act);
            input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            input.setText(String.valueOf(VezfimPrefs.adbPort(act)));
            int pad = Ui.dp(act, 16);
            input.setPadding(pad, Ui.dp(act, 10), pad, Ui.dp(act, 10));
            new android.app.AlertDialog.Builder(act).setTitle("ADB 端口").setView(input)
                    .setNegativeButton("取消", null)
                    .setPositiveButton("保存", (d, w) -> {
                        try {
                            int p = Integer.parseInt(input.getText().toString().trim());
                            if (p < 1024 || p > 65535) throw new NumberFormatException();
                            VezfimPrefs.setAdbPort(act, p);
                            redraw();
                        } catch (Exception e) { toast("请输入 1024–65535 之间的端口"); }
                    }).show();
        });
        return card;
    }

    private View connectCard() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.rowTitle(act, "连接地址与命令", dark()));
        String cmd = "adb connect 127.0.0.1:" + VezfimPrefs.adbPort(act);
        TextView code = Ui.text(act, cmd, 13, Ui.accent(act));
        code.setTypeface(Typeface.MONOSPACE);
        code.setPadding(Ui.dp(act, 10), Ui.dp(act, 10), Ui.dp(act, 10), Ui.dp(act, 10));
        code.setBackground(Ui.round(Ui.soft(act), 9, act));
        LinearLayout.LayoutParams cp = Ui.fill();
        cp.topMargin = Ui.dp(act, 10);
        card.addView(code, cp);
        TextView copy = Ui.button(act, "复制命令", true);
        copy.setOnClickListener(v -> copy(cmd));
        LinearLayout.LayoutParams bp = Ui.fill();
        bp.topMargin = Ui.dp(act, 10);
        copy.setLayoutParams(bp);
        card.addView(copy);
        card.addView(Ui.rowSub(act, "连接状态：" + (EngineRuntime.alive() ? "引擎运行中" : "引擎未启动，请先启动虚拟机"), dark()));
        return card;
    }

    private View templates() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.sectionHeader(act, "命令模板", dark()));
        HorizontalScrollView scroll = new HorizontalScrollView(act);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.hbox(act);
        String[] items = {"adb devices", "adb shell", "adb install app.apk", "adb push", "adb pull", "adb logcat"};
        for (final String item : items) {
            TextView chip = Ui.quietButton(act, item);
            chip.setOnClickListener(v -> copy(item));
            row.addView(chip);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = Ui.dp(act, 6);
            chip.setLayoutParams(p);
        }
        scroll.addView(row);
        card.addView(scroll);
        return card;
    }

    private View terminal() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.rowTitle(act, "虚拟机终端", dark()));
        card.addView(Ui.rowSub(act, "在 RootFS 内执行 shell 命令，例如 uname -a、ls /、cat /etc/os-release", dark()));
        EditText input = new EditText(act);
        input.setHint("输入命令");
        input.setText(command);
        input.setSingleLine(true);
        input.setTextSize(13);
        input.setTextColor(Ui.textColor(act));
        input.setHintTextColor(Ui.subColor(act));
        input.setPadding(Ui.dp(act, 11), Ui.dp(act, 9), Ui.dp(act, 11), Ui.dp(act, 9));
        input.setBackground(Ui.roundStroke(Ui.cardColor(act), 10, Ui.stroke(act), act));
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { command = s.toString(); }
        });
        LinearLayout.LayoutParams ip = Ui.fill();
        ip.topMargin = Ui.dp(act, 10);
        card.addView(input, ip);
        TextView run = Ui.button(act, "执行", true);
        run.setEnabled(!running);
        LinearLayout.LayoutParams rp = Ui.fill();
        rp.topMargin = Ui.dp(act, 8);
        run.setLayoutParams(rp);
        card.addView(run);
        TextView out = Ui.text(act, output, 11, dark() ? Ui.SUB_DARK : Ui.SUB_LIGHT);
        out.setTypeface(Typeface.MONOSPACE);
        out.setPadding(Ui.dp(act, 10), Ui.dp(act, 10), Ui.dp(act, 10), Ui.dp(act, 10));
        out.setBackground(Ui.round(dark() ? 0xFF0C1017 : 0xFFF0F3F8, 9, act));
        LinearLayout.LayoutParams op = Ui.fill();
        op.topMargin = Ui.dp(act, 8);
        card.addView(out, op);
        run.setOnClickListener(v -> {
            final String cmd = command.trim();
            if (cmd.isEmpty()) { toast("请输入命令"); return; }
            VmStore.Vm vm = activeVm();
            if (vm == null || !vm.bootable()) { output = "未找到可启动的 RootFS，无法执行命令"; redraw(); return; }
            running = true;
            output = "$ " + cmd + "\n执行中…";
            redraw();
            new Thread(() -> {
                final String result = EngineRuntime.runProotCommand(act, vm.rootfs(), cmd);
                ui.post(() -> { output = "$ " + cmd + "\n" + (result.isEmpty() ? "(无输出)" : result); running = false; redraw(); });
            }, "vezfim-adb-shell").start();
        });
        return card;
    }

    private VmStore.Vm activeVm() {
        String id = VezfimPrefs.activeVm(act);
        VmStore.Vm vm = id.isEmpty() ? null : vms.get(id);
        if (vm == null) {
            java.util.List<VmStore.Vm> list = vms.list();
            if (!list.isEmpty()) vm = list.get(0);
        }
        return vm;
    }

    private void copy(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("ADB", text));
            toast("已复制：" + text);
        } catch (Exception e) { toast("复制失败"); }
    }

    private IconView icon(int kind, int color, int sizeDp) {
        IconView iv = new IconView(act, kind, color);
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(act, sizeDp), Ui.dp(act, sizeDp)));
        return iv;
    }

    @Override public String title() { return "ADB 直连"; }
}
