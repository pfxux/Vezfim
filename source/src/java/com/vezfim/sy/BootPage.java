package com.vezfim.sy;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BootPage extends Page {
    private static final int REQ_IMPORT = 1001;
    private final MirrorStore store;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
    private final List<File> shown = new ArrayList<>();
    private LinearLayout listBox;
    private LinearLayout statusBox;
    private String query = "";
    private String sort = "recent";
    private String rootLine = "检测中…";
    private String rootDetail = "正在读取设备授权状态";
    private String engineLine = "检测中…";
    private String engineDetail = "正在校验内置 proot 引擎";
    private boolean detecting;

    public BootPage(Activity act) { super(act); store = new MirrorStore(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "本地镜像", dark()));
        root.addView(Ui.pageSub(act, "导入、整理并启动本地镜像。当前运行界面为演示模式，尚未接入 QEMU / VNC。", dark()));
        root.addView(summary());
        LinearLayout actions = Ui.hbox(act);
        TextView importBtn = Ui.button(act, "导入镜像", true);
        importBtn.setOnClickListener(v -> startImport());
        actions.addView(importBtn);
        TextView batch = Ui.quietButton(act, "批量管理");
        batch.setOnClickListener(v -> batchDelete());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.leftMargin = Ui.dp(act, 8);
        actions.addView(batch, bp);
        LinearLayout.LayoutParams ap = Ui.fill();
        ap.topMargin = Ui.dp(act, 4);
        actions.setLayoutParams(ap);
        root.addView(actions);
        root.addView(searchAndSort());
        statusBox = Ui.vbox(act);
        root.addView(statusBox);
        renderStatus();
        detectAsync();
        listBox = Ui.vbox(act);
        root.addView(listBox);
        renderList();
        return root;
    }

    private View summary() {
        List<File> files = store.list();
        LinearLayout card = Ui.card(act, dark());
        LinearLayout row = Ui.hbox(act);
        LinearLayout a = metric(String.valueOf(files.size()), "个镜像");
        LinearLayout b = metric(Ui.humanSize(store.totalSize()), "已占用");
        row.addView(a, Ui.weight());
        row.addView(b, Ui.weight());
        card.addView(row);
        TextView path = Ui.text(act, store.dir().getAbsolutePath(), 10, Ui.subColor(act));
        path.setPadding(0, Ui.dp(act, 12), 0, 0);
        card.addView(path);
        return card;
    }

    private LinearLayout metric(String value, String label) {
        LinearLayout l = Ui.vbox(act);
        l.setGravity(Gravity.CENTER);
        TextView v = Ui.text(act, value, 18, Ui.accent(act));
        v.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        v.setGravity(Gravity.CENTER);
        l.addView(v);
        TextView t = Ui.text(act, label, 10, Ui.subColor(act));
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.topMargin = Ui.dp(act, 3);
        l.addView(t, p);
        return l;
    }

    private View searchAndSort() {
        LinearLayout row = Ui.hbox(act);
        EditText input = new EditText(act);
        input.setHint("搜索本地镜像");
        input.setText(query);
        input.setTextSize(13);
        input.setSingleLine(true);
        input.setTextColor(Ui.textColor(act));
        input.setHintTextColor(Ui.subColor(act));
        input.setPadding(Ui.dp(act, 13), Ui.dp(act, 10), Ui.dp(act, 13), Ui.dp(act, 10));
        input.setBackground(Ui.roundStroke(Ui.cardColor(act), 13, Ui.stroke(act), act));
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { query = s.toString(); renderList(); }
        });
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        TextView sortBtn = Ui.quietButton(act, sortLabel());
        sortBtn.setOnClickListener(v -> {
            sort = "recent".equals(sort) ? "name" : "name".equals(sort) ? "size" : "recent";
            sortBtn.setText(sortLabel());
            renderList();
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = Ui.dp(act, 8);
        row.addView(sortBtn, p);
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.topMargin = Ui.dp(act, 10);
        row.setLayoutParams(lp);
        return row;
    }

    private String sortLabel() {
        return "recent".equals(sort) ? "最近导入" : "name".equals(sort) ? "按名称" : "按体积";
    }

    private void renderList() {
        if (listBox == null) return;
        listBox.removeAllViews();
        shown.clear();
        shown.addAll(store.list());
        shown.removeIf(f -> !f.getName().toLowerCase(Locale.US).contains(query.toLowerCase(Locale.US)));
        if ("name".equals(sort)) shown.sort(Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        else if ("size".equals(sort)) shown.sort(Comparator.comparingLong(File::length));
        if (shown.isEmpty()) {
            LinearLayout empty = Ui.card(act, dark());
            empty.addView(Ui.rowTitle(act, query.isEmpty() ? "还没有本地镜像" : "没有匹配的镜像", dark()));
            empty.addView(Ui.rowSub(act, query.isEmpty() ? "下载或导入 .iso / .img / .qcow2 / .raw 文件后，会显示在这里。" : "请尝试其他关键词。", dark()));
            listBox.addView(empty);
            return;
        }
        listBox.addView(Ui.sectionHeader(act, "镜像列表 · " + shown.size() + " 个", dark()));
        for (File file : shown) listBox.addView(imageCard(file));
    }

    private View imageCard(File file) {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        TextView icon = Ui.text(act, file.getName().toLowerCase(Locale.US).endsWith(".iso") ? "ISO" : "IMG", 12, Ui.accent(act));
        icon.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(Ui.round(Ui.soft(act), 12, act));
        icon.setPadding(Ui.dp(act, 11), Ui.dp(act, 10), Ui.dp(act, 11), Ui.dp(act, 10));
        head.addView(icon);
        LinearLayout box = Ui.vbox(act);
        box.setLayoutParams(Ui.weight());
        TextView name = Ui.rowTitle(act, file.getName(), dark());
        name.setSingleLine(true);
        box.addView(name);
        box.addView(Ui.rowSub(act, Ui.humanSize(file.length()) + " · " + format.format(new Date(file.lastModified())), dark()));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.leftMargin = Ui.dp(act, 11);
        head.addView(box, bp);
        card.addView(head);
        LinearLayout actions = Ui.hbox(act);
        TextView launch = Ui.button(act, "启动", true);
        launch.setOnClickListener(v -> {
            Intent i = new Intent(act, LaunchActivity.class);
            i.putExtra("path", file.getAbsolutePath());
            act.startActivity(i);
        });
        actions.addView(launch);
        TextView rename = Ui.quietButton(act, "重命名");
        rename.setOnClickListener(v -> rename(file));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
        rp.leftMargin = Ui.dp(act, 8);
        actions.addView(rename, rp);
        TextView delete = Ui.dangerButton(act, "删除");
        delete.setOnClickListener(v -> confirmDelete(file));
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-2, -2);
        dp.leftMargin = Ui.dp(act, 8);
        actions.addView(delete, dp);
        LinearLayout.LayoutParams ap = Ui.fill();
        ap.topMargin = Ui.dp(act, 13);
        actions.setLayoutParams(ap);
        card.addView(actions);
        return card;
    }

    private void rename(File file) {
        EditText input = new EditText(act);
        input.setSingleLine(true);
        input.setText(file.getName());
        input.setSelection(input.getText().length());
        int pad = Ui.dp(act, 18);
        input.setPadding(pad, Ui.dp(act, 12), pad, Ui.dp(act, 12));
        new android.app.AlertDialog.Builder(act).setTitle("重命名镜像").setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    String name = MirrorStore.sanitize(input.getText().toString());
                    if (!MirrorStore.isImage(name)) {
                        android.widget.Toast.makeText(act, "仅支持 .iso / .img / .qcow2 / .raw", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    File target = new File(file.getParentFile(), name);
                    if (target.exists() && !target.equals(file)) {
                        android.widget.Toast.makeText(act, "已存在同名文件", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!file.renameTo(target)) android.widget.Toast.makeText(act, "重命名失败", android.widget.Toast.LENGTH_SHORT).show();
                    else redraw();
                }).show();
    }

    private void confirmDelete(File file) {
        new android.app.AlertDialog.Builder(act).setTitle("删除镜像")
                .setMessage("将从本机删除 " + file.getName() + "（" + Ui.humanSize(file.length()) + "），此操作不可恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    if (file.delete()) redraw(); else android.widget.Toast.makeText(act, "删除失败", android.widget.Toast.LENGTH_SHORT).show();
                }).show();
    }

    private void batchDelete() {
        List<File> files = store.list();
        if (files.isEmpty()) {
            android.widget.Toast.makeText(act, "没有可管理的镜像", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = new String[files.size()];
        boolean[] checked = new boolean[files.size()];
        for (int i = 0; i < files.size(); i++) names[i] = files.get(i).getName();
        new android.app.AlertDialog.Builder(act).setTitle("批量管理")
                .setMultiChoiceItems(names, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setNegativeButton("取消", null)
                .setPositiveButton("删除所选", (d, w) -> {
                    int count = 0;
                    for (int i = 0; i < files.size(); i++) if (checked[i] && files.get(i).delete()) count++;
                    android.widget.Toast.makeText(act, "已删除 " + count + " 个镜像", android.widget.Toast.LENGTH_SHORT).show();
                    redraw();
                }).show();
    }

    private View divider() {
        View v = new View(act);
        v.setBackgroundColor(Ui.divider(act));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(act, 0.5f)));
        p.topMargin = Ui.dp(act, 12);
        p.bottomMargin = Ui.dp(act, 12);
        v.setLayoutParams(p);
        return v;
    }

    private void renderStatus() {
        if (statusBox == null) return;
        statusBox.removeAllViews();
        statusBox.addView(Ui.sectionHeader(act, "运行环境", dark()));
        LinearLayout card = Ui.card(act, dark());
        LinearLayout rootRow = Ui.hbox(act);
        LinearLayout rootBox = Ui.vbox(act);
        rootBox.setLayoutParams(Ui.weight());
        rootBox.addView(Ui.rowTitle(act, "设备 Root 状态", dark()));
        rootBox.addView(Ui.rowSub(act, rootDetail, dark()));
        rootRow.addView(rootBox);
        rootRow.addView(Ui.pill(act, rootLine, rootLine.contains("未 Root") ? Ui.OK : Ui.WARN, Ui.soft(act)));
        card.addView(rootRow);
        card.addView(divider());
        card.addView(Ui.rowTitle(act, "内置引擎 · proot", dark()));
        card.addView(Ui.rowSub(act, engineDetail, dark()));
        TextView engine = Ui.text(act, engineLine, 10, Ui.subColor(act));
        engine.setPadding(0, Ui.dp(act, 8), 0, 0);
        card.addView(engine);
        TextView detect = Ui.quietButton(act, detecting ? "检测中…" : "重新检测");
        detect.setEnabled(!detecting);
        detect.setOnClickListener(v -> detectAsync());
        LinearLayout.LayoutParams p = Ui.fill();
        p.topMargin = Ui.dp(act, 12);
        card.addView(detect, p);
        statusBox.addView(card);
    }

    private void detectAsync() {
        if (detecting) return;
        detecting = true;
        rootLine = "检测中…"; rootDetail = "正在读取设备授权状态";
        engineLine = "检测中…"; engineDetail = "正在校验内置 proot 引擎";
        renderStatus();
        new Thread(() -> {
            RootCheck.Result rr = RootCheck.detect();
            String detail = Engine.describe(act);
            String test = Engine.selfTest(act);
            ui.post(() -> {
                rootLine = rr.line; rootDetail = rr.detail;
                engineDetail = detail; engineLine = test;
                detecting = false; renderStatus();
            });
        }, "vezfim-detect").start();
    }

    private void startImport() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try { act.startActivityForResult(i, REQ_IMPORT); }
        catch (Exception e) { android.widget.Toast.makeText(act, "无法打开文件选择器", android.widget.Toast.LENGTH_SHORT).show(); }
    }

    public void onResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_IMPORT || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        String name = uri.getLastPathSegment();
        try (android.database.Cursor cursor = act.getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex("_display_name");
                if (idx >= 0 && cursor.getString(idx) != null) name = cursor.getString(idx);
            }
        } catch (Exception ignored) {}
        final String importName = name;
        if (!MirrorStore.isImage(importName)) {
            android.widget.Toast.makeText(act, "请选择 .iso / .img / .qcow2 / .raw 文件", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        android.widget.Toast.makeText(act, "正在导入…", android.widget.Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try (InputStream in = act.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new Exception("无法读取文件");
                File file = store.importFrom(in, importName);
                ui.post(() -> {
                    android.widget.Toast.makeText(act, "已导入 " + file.getName(), android.widget.Toast.LENGTH_SHORT).show();
                    redraw();
                });
            } catch (Exception e) {
                ui.post(() -> android.widget.Toast.makeText(act, "导入失败：" + e.getMessage(), android.widget.Toast.LENGTH_LONG).show());
            }
        }, "vezfim-import").start();
    }

    @Override public String title() { return "本地镜像"; }
}
