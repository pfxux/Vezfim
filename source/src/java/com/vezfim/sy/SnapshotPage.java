package com.vezfim.sy;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class SnapshotPage extends Page {
    private final SnapshotStore store;
    private final VmStore vms;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String status = "";

    public SnapshotPage(Activity act) { super(act); store = new SnapshotStore(act); vms = new VmStore(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "快照", dark()));
        root.addView(Ui.pageSub(act, "保存当前虚拟机的数据状态，随时回退。暂停时自动保存运行现场。", dark()));

        LinearLayout settings = Ui.card(act, dark());
        LinearLayout row = Ui.hbox(act);
        LinearLayout box = Ui.vbox(act);
        box.setLayoutParams(Ui.weight());
        box.addView(Ui.rowTitle(act, "暂停时自动保存", dark()));
        box.addView(Ui.rowSub(act, "暂停虚拟机前自动创建一个运行快照", dark()));
        row.addView(box);
        boolean auto = VezfimPrefs.snapshotAuto(act);
        row.addView(Ui.pill(act, auto ? "已开启" : "已关闭", auto ? Ui.OK : Ui.subColor(act), Ui.soft(act)));
        settings.addView(row);
        settings.setOnClickListener(v -> {
            VezfimPrefs.setSnapshotAuto(act, !auto);
            redraw();
        });
        settings.setClickable(true);
        root.addView(settings);

        LinearLayout actions = Ui.hbox(act);
        TextView create = Ui.button(act, "新建快照", true);
        create.setOnClickListener(v -> askCreate());
        actions.addView(create, Ui.weight());
        TextView verify = Ui.quietButton(act, "校验快照");
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-2, -2);
        vp.leftMargin = Ui.dp(act, 8);
        actions.addView(verify, vp);
        verify.setOnClickListener(v -> {
            List<SnapshotStore.Snapshot> all = store.list();
            int ok = 0;
            for (SnapshotStore.Snapshot s : all) if (s.data().exists()) ok++;
            status = "校验完成：" + ok + "/" + all.size() + " 个快照数据完整";
            redraw();
        });
        LinearLayout.LayoutParams ap = Ui.fill();
        ap.topMargin = Ui.dp(act, 8);
        actions.setLayoutParams(ap);
        root.addView(actions);
        if (!status.isEmpty()) {
            TextView s = Ui.text(act, status, 11, Ui.accent(act));
            s.setPadding(0, Ui.dp(act, 8), 0, 0);
            root.addView(s);
        }

        List<SnapshotStore.Snapshot> list = store.list();
        root.addView(Ui.sectionHeader(act, "已保存快照 · " + list.size(), dark()));
        if (list.isEmpty()) {
            LinearLayout empty = Ui.card(act, dark());
            empty.addView(Ui.rowTitle(act, "暂无快照", dark()));
            empty.addView(Ui.rowSub(act, "启动虚拟机并保存状态后，快照会显示在这里。", dark()));
            root.addView(empty);
            return root;
        }
        for (final SnapshotStore.Snapshot s : list) {
            LinearLayout card = Ui.card(act, dark());
            LinearLayout head = Ui.hbox(act);
            LinearLayout badge = Ui.hbox(act);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(Ui.round(Ui.soft(act), 9, act));
            badge.addView(icon(IconView.SNAPSHOT, Ui.accent(act), 18));
            head.addView(badge);
            LinearLayout infoBox = Ui.vbox(act);
            infoBox.setLayoutParams(Ui.weight());
            TextView title = Ui.rowTitle(act, s.name, dark());
            title.setSingleLine(true);
            infoBox.addView(title);
            infoBox.addView(Ui.rowSub(act, s.created + " · " + s.config, dark()));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
            bp.leftMargin = Ui.dp(act, 10);
            head.addView(infoBox, bp);
            head.addView(Ui.pill(act, s.hasData() ? "完整" : "仅配置", s.hasData() ? Ui.OK : Ui.WARN, Ui.soft(act)));
            card.addView(head);
            LinearLayout actions2 = Ui.hbox(act);
            TextView restore = Ui.button(act, "恢复", true);
            restore.setOnClickListener(v -> confirmRestore(s));
            actions2.addView(restore, Ui.weight());
            TextView del = Ui.dangerButton(act, "丢弃");
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-2, -2);
            dp.leftMargin = Ui.dp(act, 8);
            actions2.addView(del, dp);
            del.setOnClickListener(v -> new android.app.AlertDialog.Builder(act)
                    .setTitle("丢弃快照").setMessage("确定丢弃「" + s.name + "」？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("丢弃", (d, w) -> { store.delete(s); toast("已丢弃快照"); redraw(); }).show());
            LinearLayout.LayoutParams rp = Ui.fill();
            rp.topMargin = Ui.dp(act, 12);
            actions2.setLayoutParams(rp);
            card.addView(actions2);
            root.addView(card);
        }
        return root;
    }

    private void askCreate() {
        List<VmStore.Vm> list = vms.list();
        if (list.isEmpty()) { toast("请先创建虚拟机"); return; }
        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++) names[i] = list.get(i).name;
        final VmStore.Vm[] chosen = {list.get(0)};
        new android.app.AlertDialog.Builder(act).setTitle("选择虚拟机")
                .setSingleChoiceItems(names, 0, (d, which) -> chosen[0] = list.get(which))
                .setNegativeButton("取消", null)
                .setPositiveButton("下一步", (d, w) -> {
                    EditText input = new EditText(act);
                    input.setText("快照 " + chosen[0].name);
                    int pad = Ui.dp(act, 16);
                    input.setPadding(pad, Ui.dp(act, 10), pad, Ui.dp(act, 10));
                    new android.app.AlertDialog.Builder(act).setTitle("快照名称").setView(input)
                            .setNegativeButton("取消", null)
                            .setPositiveButton("保存", (d2, w2) -> {
                                String title = input.getText().toString().trim();
                                if (title.isEmpty()) title = "快照 " + chosen[0].name;
                                saveSnapshot(chosen[0], title);
                            }).show();
                }).show();
    }

    private void saveSnapshot(final VmStore.Vm vm, final String title) {
        new Thread(() -> {
            try {
                store.create(vm.rootfs(), title);
                ui.post(() -> { toast("快照已保存"); redraw(); });
            } catch (Exception e) {
                ui.post(() -> toast("保存失败：" + e.getMessage()));
            }
        }, "vezfim-snapshot").start();
    }

    private void confirmRestore(final SnapshotStore.Snapshot s) {
        new android.app.AlertDialog.Builder(act).setTitle("恢复快照")
                .setMessage("将把数据恢复到「" + s.name + "」（" + s.created + "），当前未保存的更改会被覆盖。")
                .setNegativeButton("取消", null)
                .setPositiveButton("恢复", (d, w) -> {
                    if (EngineRuntime.alive()) EngineRuntime.stop();
                    new Thread(() -> {
                        try {
                            store.restore(s);
                            ui.post(() -> { toast("已恢复快照"); redraw(); });
                        } catch (Exception e) {
                            ui.post(() -> toast("恢复失败：" + e.getMessage()));
                        }
                    }, "vezfim-restore").start();
                }).show();
    }

    private IconView icon(int kind, int color, int sizeDp) {
        IconView iv = new IconView(act, kind, color);
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(act, sizeDp), Ui.dp(act, sizeDp)));
        return iv;
    }

    @Override public String title() { return "快照"; }
}
