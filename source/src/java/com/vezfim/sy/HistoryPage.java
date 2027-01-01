package com.vezfim.sy;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 下载历史（独家功能）：查看最近下载，可一键重新下载或清空。 */
public class HistoryPage extends Page {
    public HistoryPage(Activity act) { super(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        List<DownloadManager.HistoryItem> items = UsageStats.history(act);
        if (items.isEmpty()) {
            LinearLayout empty = Ui.card(act, dark());
            empty.addView(Ui.rowTitle(act, "还没有下载记录", dark()));
            empty.addView(Ui.rowSub(act, "下载过的镜像会出现在这里，方便找回和重新下载。", dark()));
            root.addView(empty);
            return root;
        }
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        head.addView(Ui.iconBadge(act, IconView.HISTORY, Ui.accent(act), Ui.tintSoft(Ui.accent(act), dark()), 34, 16));
        LinearLayout hb = Ui.vbox(act);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
        hp.leftMargin = Ui.dp(act, 10);
        hb.setLayoutParams(hp);
        hb.addView(Ui.rowTitle(act, "最近下载 " + items.size() + " 条", dark()));
        hb.addView(Ui.rowSub(act, "保留最近 20 条记录。", dark()));
        head.addView(hb);
        TextView clear = Ui.dangerButton(act, "清空");
        clear.setOnClickListener(v -> new AlertDialog.Builder(act)
                .setTitle("清空下载历史")
                .setMessage("只清空记录，不会删除已下载的镜像文件。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", (d, w) -> {
                    UsageStats.clearHistory(act);
                    redraw();
                })
                .show());
        head.addView(clear);
        card.addView(head);

        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            DownloadManager.HistoryItem h = items.get(i);
            LinearLayout row = Ui.hbox(act);
            row.setPadding(0, Ui.dp(act, 9), 0, Ui.dp(act, 9));
            LinearLayout box = Ui.vbox(act);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, -2, 1);
            box.setLayoutParams(bp);
            box.addView(Ui.rowTitle(act, h.name, dark()));
            box.addView(Ui.rowSub(act, Ui.humanSize(h.size) + " · " + h.timeText(), dark()));
            row.addView(box);
            TextView again = Ui.quietButton(act, "重新下载");
            again.setOnClickListener(v -> {
                if (h.url == null || h.url.isEmpty()) {
                    toast("这条记录没有保存链接，请到「下载」页重新下载");
                    return;
                }
                DownloadManager.startUrl(act, h.url, MirrorStore.sanitize(h.name));
            });
            row.addView(again);
            TextView del = Ui.quietButton(act, "删除");
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-2, -2);
            dp.leftMargin = Ui.dp(act, 7);
            del.setOnClickListener(v -> {
                UsageStats.removeHistory(act, index);
                redraw();
            });
            row.addView(del, dp);
            card.addView(row);
        }
        root.addView(card);
        return root;
    }

    @Override public String title() { return "下载历史"; }
}
