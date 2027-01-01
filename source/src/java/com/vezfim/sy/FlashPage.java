package com.vezfim.sy;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

public class FlashPage extends Page {
    private static final int REQ_PICK = 1201;
    private final FlashStore flash;
    private final VmStore vms;
    private final SnapshotStore snapshots = new SnapshotStore(act);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String type = FlashStore.TYPES[0];
    private File selected;
    private String selectedName = "";
    private long selectedSize;

    public FlashPage(Activity act) { super(act); flash = new FlashStore(act); vms = new VmStore(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "刷机与 OTA", dark()));
        root.addView(Ui.pageSub(act, "通过检查 → 备份 → 刷入 → 重启的流程，管理完整 OTA、Recovery ZIP、Magisk / KernelSU、系统补丁与第三方组件。", dark()));

        LinearLayout note = Ui.card(act, dark());
        note.addView(Ui.rowTitle(act, "引擎说明", dark()));
        note.addView(Ui.rowSub(act, "启动引擎为 Vezfim 内置 proot，不依赖第三方引擎；刷入操作会先创建可回退快照并登记刷入包，实际分区写入取决于 RootFS 内工具与宿主权限。", dark()));
        root.addView(note);

        root.addView(Ui.sectionHeader(act, "选择刷入内容", dark()));
        LinearLayout types = Ui.card(act, dark());
        LinearLayout chips = Ui.hbox(act);
        for (final String t : FlashStore.TYPES) {
            boolean active = t.equals(type);
            TextView chip = Ui.text(act, t, 11, active ? Ui.accent(act) : Ui.subColor(act));
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(act, 10), Ui.dp(act, 8), Ui.dp(act, 10), Ui.dp(act, 8));
            chip.setBackground(active ? Ui.round(Ui.soft(act), 9, act) : Ui.roundStroke(Ui.cardColor(act), 9, Ui.stroke(act), act));
            chip.setOnClickListener(v -> { type = t; redraw(); });
            chips.addView(chip, Ui.weight());
        }
        types.addView(chips);
        root.addView(types);

        LinearLayout pick = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        head.addView(icon(IconView.FOLDER, Ui.accent(act), 22));
        LinearLayout box = Ui.vbox(act);
        box.setLayoutParams(Ui.weight());
        box.addView(Ui.rowTitle(act, selectedName.isEmpty() ? "选择文件" : selectedName, dark()));
        box.addView(Ui.rowSub(act, selectedName.isEmpty() ? "从本机选择兼容的刷入包" : Ui.humanSize(selectedSize), dark()));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.leftMargin = Ui.dp(act, 10);
        head.addView(box, bp);
        pick.addView(head);
        TextView choose = Ui.quietButton(act, "选择文件");
        choose.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            try { act.startActivityForResult(i, REQ_PICK); } catch (Exception e) { toast("无法打开文件选择器"); }
        });
        LinearLayout.LayoutParams cp = Ui.fill();
        cp.topMargin = Ui.dp(act, 12);
        pick.addView(choose, cp);
        root.addView(pick);

        String check = selected == null ? "未选择刷入包" : flash.check(type, selectedName, selectedSize);
        LinearLayout checkCard = Ui.card(act, dark());
        LinearLayout row = Ui.hbox(act);
        row.addView(icon("检查通过".equals(check) ? IconView.CHECK : IconView.CLOSE,
                "检查通过".equals(check) ? Ui.OK : Ui.WARN, 18));
        TextView checkText = Ui.rowSub(act, check, dark());
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.leftMargin = Ui.dp(act, 8);
        row.addView(checkText, tp);
        checkCard.addView(row);
        TextView apply = Ui.button(act, "备份并刷入", "检查通过".equals(check));
        apply.setEnabled("检查通过".equals(check));
        apply.setOnClickListener(v -> confirmApply());
        LinearLayout.LayoutParams ap = Ui.fill();
        ap.topMargin = Ui.dp(act, 12);
        apply.setLayoutParams(ap);
        checkCard.addView(apply);
        root.addView(checkCard);

        List<FlashStore.Record> history = flash.list();
        root.addView(Ui.sectionHeader(act, "刷机记录 · " + history.size(), dark()));
        if (history.isEmpty()) {
            LinearLayout empty = Ui.card(act, dark());
            empty.addView(Ui.rowSub(act, "尚无刷机记录。", dark()));
            root.addView(empty);
        }
        for (final FlashStore.Record r : history) {
            LinearLayout card = Ui.card(act, dark());
            card.addView(Ui.rowTitle(act, r.type + " · " + r.packageName, dark()));
            card.addView(Ui.rowSub(act, r.vmName + " · " + r.time + " · " + r.result, dark()));
            if (!r.snapshot.isEmpty()) card.addView(Ui.rowSub(act, "回退快照：" + r.snapshot, dark()));
            LinearLayout actions = Ui.hbox(act);
            TextView rollback = Ui.quietButton(act, "回退");
            rollback.setOnClickListener(v -> {
                VmStore.Vm vm = vms.get(r.vmId);
                if (vm == null) { toast("原虚拟机已不存在"); return; }
                try {
                    flash.rollback(r, vm, snapshots);
                    toast("已回退至刷入前快照");
                    redraw();
                } catch (Exception e) { toast("回退失败：" + e.getMessage()); }
            });
            actions.addView(rollback);
            TextView del = Ui.dangerButton(act, "删除记录");
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-2, -2);
            dp.leftMargin = Ui.dp(act, 8);
            actions.addView(del, dp);
            del.setOnClickListener(v -> { flash.delete(r); redraw(); });
            LinearLayout.LayoutParams hp = Ui.fill();
            hp.topMargin = Ui.dp(act, 10);
            actions.setLayoutParams(hp);
            card.addView(actions);
            root.addView(card);
        }
        return root;
    }

    private void confirmApply() {
        final List<VmStore.Vm> list = vms.list();
        if (list.isEmpty()) { toast("请先创建虚拟机"); return; }
        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++) names[i] = list.get(i).name;
        final VmStore.Vm[] target = {list.get(0)};
        new android.app.AlertDialog.Builder(act).setTitle("选择目标虚拟机")
                .setSingleChoiceItems(names, 0, (d, which) -> target[0] = list.get(which))
                .setNegativeButton("取消", null)
                .setPositiveButton("检查并刷入", (d, w) -> {
                    if (target[0].running()) { toast("请先停止虚拟机"); return; }
                    new Thread(() -> {
                        try {
                            flash.apply(type, selected, target[0], snapshots);
                            ui.post(() -> { toast("刷入完成，已创建回退快照"); redraw(); });
                        } catch (Exception e) {
                            ui.post(() -> toast("刷入失败：" + e.getMessage()));
                        }
                    }, "vezfim-flash").start();
                }).show();
    }

    public void onResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_PICK || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        String name = uri.getLastPathSegment();
        try (android.database.Cursor c = act.getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex("_display_name");
                if (idx >= 0 && c.getString(idx) != null) name = c.getString(idx);
            }
        } catch (Exception ignored) {}
        final String fileName = name == null ? "package" : name;
        new Thread(() -> {
            try (InputStream in = act.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new Exception("无法读取文件");
                File tmp = new File(act.getCacheDir(), "flash-" + System.currentTimeMillis() + "-" + fileName);
                try (FileOutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[256 * 1024];
                    int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                }
                final File f = tmp;
                ui.post(() -> { selected = f; selectedName = fileName; selectedSize = f.length(); redraw(); });
            } catch (Exception e) {
                ui.post(() -> toast("读取失败：" + e.getMessage()));
            }
        }, "vezfim-flash-pick").start();
    }

    private IconView icon(int kind, int color, int sizeDp) {
        IconView iv = new IconView(act, kind, color);
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(act, sizeDp), Ui.dp(act, sizeDp)));
        return iv;
    }

    @Override public String title() { return "刷机与 OTA"; }
}
