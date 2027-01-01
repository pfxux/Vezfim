package com.vezfim.sy;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

public class LogPage extends Page {
    private final String[] levels = {"详细", "信息", "警告", "错误"};

    public LogPage(Activity act) { super(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "运行日志", dark()));
        root.addView(Ui.pageSub(act, "查看启动引擎输出与运行状态，支持筛选等级、复制与清空。", dark()));

        LinearLayout levelCard = Ui.card(act, dark());
        levelCard.addView(Ui.sectionHeader(act, "日志等级 · " + VezfimPrefs.logLevel(act), dark()));
        LinearLayout chips = Ui.hbox(act);
        for (final String lv : levels) {
            boolean active = lv.equals(VezfimPrefs.logLevel(act));
            TextView chip = Ui.text(act, lv, 12, active ? Ui.accent(act) : Ui.subColor(act));
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(Ui.dp(act, 14), Ui.dp(act, 8), Ui.dp(act, 14), Ui.dp(act, 8));
            chip.setBackground(active ? Ui.round(Ui.soft(act), 9, act) : Ui.roundStroke(Ui.cardColor(act), 9, Ui.stroke(act), act));
            chip.setOnClickListener(v -> { VezfimPrefs.setLogLevel(act, lv); redraw(); });
            chips.addView(chip);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = Ui.dp(act, 6);
            chip.setLayoutParams(p);
        }
        levelCard.addView(chips);
        root.addView(levelCard);

        String log = EngineRuntime.tailLog(12000);
        if (log.isEmpty()) log = "暂无引擎日志。启动虚拟机后将自动记录输出。";
        final String logText = log;
        LinearLayout textCard = Ui.card(act, dark());
        TextView out = Ui.text(act, log, 11, dark() ? Ui.SUB_DARK : Ui.SUB_LIGHT);
        out.setTypeface(Typeface.MONOSPACE);
        out.setPadding(Ui.dp(act, 10), Ui.dp(act, 10), Ui.dp(act, 10), Ui.dp(act, 10));
        out.setBackground(Ui.round(dark() ? 0xFF0C1017 : 0xFFF0F3F8, 9, act));
        textCard.addView(out);
        root.addView(textCard);

        LinearLayout actions = Ui.hbox(act);
        TextView copy = Ui.quietButton(act, "复制日志");
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Vezfim Log", logText));
            toast("日志已复制");
        });
        actions.addView(copy, Ui.weight());
        TextView share = Ui.quietButton(act, "分享");
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
        sp.leftMargin = Ui.dp(act, 8);
        actions.addView(share, sp);
        share.setOnClickListener(v -> {
            try {
                File f = new File(act.getCacheDir(), "vezfim-engine.log");
                java.nio.file.Files.write(f.toPath(), logText.getBytes("UTF-8"));
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, logText);
                act.startActivity(Intent.createChooser(i, "分享日志"));
            } catch (Exception e) { toast("分享失败"); }
        });
        TextView clear = Ui.dangerButton(act, "清空");
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
        cp.leftMargin = Ui.dp(act, 8);
        actions.addView(clear, cp);
        clear.setOnClickListener(v -> {
            File f = new File(act.getFilesDir(), "logs/engine.log");
            if (f.exists()) f.delete();
            toast("日志已清空");
            redraw();
        });
        root.addView(actions);
        return root;
    }

    @Override public String title() { return "运行日志"; }
}
