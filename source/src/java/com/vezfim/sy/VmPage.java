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
import java.util.ArrayList;
import java.util.List;

public class VmPage extends Page {
    private static final int REQ_CREATE = 1101;
    private static final int REQ_IMPORT_BACKUP = 1102;
    private static final int REQ_SHARE_FOLDER = 1103;
    private final VmStore store;
    private final SnapshotStore snapshots = new SnapshotStore(act);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String query = "";
    private String pendingName = "Android 15";
    private String pendingAndroid = "Android 15";
    private boolean busy;
    private String busyMessage = "";
    private LinearLayout listBox;

    public VmPage(Activity act) { super(act); store = new VmStore(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "我的虚拟机", dark()));
        root.addView(Ui.pageSub(act, "创建、启动与管理独立的 Android 运行环境。启动引擎基于内置 proot，支持 RootFS 归档解包与 /data 持久化。", dark()));
        root.addView(overview());
        root.addView(actions());
        root.addView(features());
        if (busy) {
            LinearLayout b = Ui.card(act, dark());
            b.addView(Ui.rowTitle(act, busyMessage, dark()));
            root.addView(b);
        }
        LinearLayout search = Ui.hbox(act);
        EditText input = new EditText(act);
        input.setHint("搜索虚拟机");
        input.setText(query);
        input.setTextSize(13);
        input.setSingleLine(true);
        input.setTextColor(Ui.textColor(act));
        input.setHintTextColor(Ui.subColor(act));
        input.setPadding(Ui.dp(act, 12), Ui.dp(act, 9), Ui.dp(act, 12), Ui.dp(act, 9));
        input.setBackground(Ui.roundStroke(Ui.cardColor(act), 12, Ui.stroke(act), act));
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { query = s.toString(); renderList(); }
        });
        search.addView(input, Ui.weight());
        LinearLayout.LayoutParams sp = Ui.fill();
        sp.topMargin = Ui.dp(act, 10);
        search.setLayoutParams(sp);
        root.addView(search);
        listBox = Ui.vbox(act);
        root.addView(listBox);
        renderList();
        return root;
    }

    private View overview() {
        List<VmStore.Vm> vms = store.list();
        int running = 0;
        long size = 0;
        for (VmStore.Vm vm : vms) {
            if (vm.running()) running++;
            size += dirSize(vm.dir);
        }
        LinearLayout card = Ui.card(act, dark());
        LinearLayout row = Ui.hbox(act);
        row.addView(metric(String.valueOf(vms.size()), "个虚拟机"), Ui.weight());
        row.addView(metric(String.valueOf(running), "运行中"), Ui.weight());
        row.addView(metric(Ui.humanSize(size), "已占用"), Ui.weight());
        card.addView(row);
        return card;
    }

    private LinearLayout metric(String value, String label) {
        LinearLayout l = Ui.vbox(act);
        l.setGravity(Gravity.CENTER);
        TextView v = Ui.text(act, value, 17, Ui.ACCENT);
        v.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        v.setGravity(Gravity.CENTER);
        l.addView(v);
        TextView t = Ui.text(act, label, 10, Ui.subColor(act));
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.topMargin = Ui.dp(act, 2);
        l.addView(t, p);
        return l;
    }

    private View actions() {
        LinearLayout row = Ui.hbox(act);
        TextView create = Ui.button(act, "新建虚拟机", true);
        create.setEnabled(!busy);
        create.setOnClickListener(v -> askCreate());
        row.addView(create, Ui.weight());
        TextView restore = Ui.quietButton(act, "导入备份");
        restore.setEnabled(!busy);
        restore.setOnClickListener(v -> pick(REQ_IMPORT_BACKUP, "application/zip"));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = Ui.dp(act, 8);
        row.addView(restore, p);
        LinearLayout.LayoutParams rp = Ui.fill();
        rp.topMargin = Ui.dp(act, 8);
        row.setLayoutParams(rp);
        return row;
    }

    private View features() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.sectionHeader(act, "虚拟机功能", dark()));
        int[] icons = {IconView.SNAPSHOT, IconView.RECOVERY, IconView.ADB, IconView.MAPPING,
                IconView.FLOAT, IconView.LOG, IconView.FOLDER, IconView.SETTINGS};
        String[] labels = {"快照", "刷机与 OTA", "ADB 直连", "设备映射",
                "悬浮窗", "运行日志", "共享目录", "启动设置"};
        Runnable[] actions = {
                () -> openSub(new SnapshotPage(act)),
                () -> openSub(new FlashPage(act)),
                () -> openSub(new AdbPage(act)),
                () -> openSub(new MappingPage(act)),
                () -> toggleOverlay(),
                () -> openSub(new LogPage(act)),
                () -> pick(REQ_SHARE_FOLDER, "*/*"),
                () -> ((MainActivity) act).select(3)
        };
        for (int i = 0; i < icons.length; i += 4) {
            LinearLayout row = Ui.hbox(act);
            for (int j = i; j < Math.min(i + 4, icons.length); j++) {
                LinearLayout cell = Ui.vbox(act);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(Ui.dp(act, 4), Ui.dp(act, 8), Ui.dp(act, 4), Ui.dp(act, 8));
                cell.setBackground(Ui.round(Ui.soft(act), 12, act));
                cell.addView(icon(icons[j], Ui.ACCENT, 20));
                TextView label = Ui.text(act, labels[j], 10, Ui.textColor(act));
                label.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.topMargin = Ui.dp(act, 5);
                cell.addView(label, lp);
                final int idx = j;
                cell.setOnClickListener(v -> actions[idx].run());
                row.addView(cell, Ui.weight());
                if (j < Math.min(i + 4, icons.length) - 1) {
                    LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(Ui.dp(act, 6), -2);
                    row.addView(new View(act), gap);
                }
            }
            card.addView(row);
        }
        return card;
    }

    private IconView icon(int kind, int color, int sizeDp) {
        IconView iv = new IconView(act, kind, color);
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(act, sizeDp), Ui.dp(act, sizeDp)));
        return iv;
    }

    private void renderList() {
        if (listBox == null) return;
        listBox.removeAllViews();
        List<VmStore.Vm> vms = store.list();
        final List<VmStore.Vm> shown = new ArrayList<>();
        for (VmStore.Vm vm : vms) {
            if (query.isEmpty() || vm.name.toLowerCase(java.util.Locale.US).contains(query.toLowerCase(java.util.Locale.US))
                    || vm.android.toLowerCase(java.util.Locale.US).contains(query.toLowerCase(java.util.Locale.US))) shown.add(vm);
        }
        if (shown.isEmpty()) {
            LinearLayout empty = Ui.card(act, dark());
            empty.addView(Ui.rowTitle(act, query.isEmpty() ? "还没有虚拟机" : "没有匹配的虚拟机", dark()));
            empty.addView(Ui.rowSub(act, query.isEmpty() ? "点击「新建虚拟机」，选择 .tar / .tar.gz / .tgz RootFS 归档即可创建。" : "请尝试其他关键词。", dark()));
            listBox.addView(empty);
            return;
        }
        listBox.addView(Ui.sectionHeader(act, "实例列表 · " + shown.size(), dark()));
        for (VmStore.Vm vm : shown) listBox.addView(vmCard(vm));
    }

    private View vmCard(final VmStore.Vm vm) {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        LinearLayout badge = Ui.hbox(act);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(Ui.soft(act), 10, act));
        badge.addView(icon(IconView.VM, Ui.ACCENT, 20));
        head.addView(badge);
        LinearLayout box = Ui.vbox(act);
        box.setLayoutParams(Ui.weight());
        TextView name = Ui.rowTitle(act, vm.name, dark());
        name.setSingleLine(true);
        box.addView(name);
        box.addView(Ui.rowSub(act, vm.android + " · " + vm.resolution + " · " + vm.memory + " · " + vm.cpu, dark()));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.leftMargin = Ui.dp(act, 10);
        head.addView(box, bp);
        int statusColor = vm.running() ? Ui.OK : (vm.bootable() ? Ui.ACCENT : Ui.WARN);
        head.addView(Ui.pill(act, vm.status(), statusColor, Ui.soft(act)));
        card.addView(head);

        LinearLayout actions = Ui.hbox(act);
        LinearLayout.LayoutParams ap = Ui.fill();
        ap.topMargin = Ui.dp(act, 12);
        actions.setLayoutParams(ap);
        TextView start = Ui.button(act, vm.running() ? "查看引擎" : "启动", true);
        start.setOnClickListener(v -> launch(vm));
        actions.addView(start, Ui.weight());
        if (vm.running()) {
            TextView pause = Ui.quietButton(act, "暂停");
            pause.setOnClickListener(v -> pause(vm));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
            pp.leftMargin = Ui.dp(act, 6);
            actions.addView(pause, pp);
        }
        TextView more = Ui.quietButton(act, "管理");
        more.setOnClickListener(v -> vmMenu(vm));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-2, -2);
        mp.leftMargin = Ui.dp(act, 6);
        actions.addView(more, mp);
        card.addView(actions);
        return card;
    }

    private void vmMenu(final VmStore.Vm vm) {
        String[] options = {"重命名", "克隆", "导出备份", "创建桌面快捷方式", "停止引擎", "配置启动命令", "删除虚拟机"};
        new android.app.AlertDialog.Builder(act).setTitle(vm.name)
                .setItems(options, (d, which) -> {
                    switch (which) {
                        case 0: rename(vm); break;
                        case 1: clone(vm); break;
                        case 2: exportVm(vm); break;
                        case 3: store.shortcut(vm); toast("已发送快捷方式创建请求"); break;
                        case 4: stopEngine(); break;
                        case 5: bootCommand(vm); break;
                        case 6: confirmDelete(vm); break;
                    }
                }).show();
    }

    private void launch(final VmStore.Vm vm) {
        if (!vm.bootable()) {
            toast("该实例尚未解包 RootFS，请重新导入 .tar / .tar.gz / .tgz 归档");
            return;
        }
        VezfimPrefs.setActiveVm(act, vm.id);
        try { store.markBoot(vm); } catch (Exception ignored) {}
        if (EngineRuntime.state() == EngineRuntime.RUNNING && EngineRuntime.alive()) {
            toast("引擎正在运行中：" + EngineRuntime.message());
            openSub(new LogPage(act));
            return;
        }
        Intent i = new Intent(act, LaunchActivity.class);
        i.putExtra("path", vm.rootfs().getAbsolutePath());
        act.startActivity(i);
    }

    private void pause(final VmStore.Vm vm) {
        if (VezfimPrefs.snapshotAuto(act)) {
            new Thread(() -> {
                try { snapshots.create(vm.rootfs(), "暂停 · " + vm.name); }
                catch (Exception ignored) {}
            }, "vezfim-pause").start();
            toast("已保存运行快照，正在停止引擎");
        }
        stopEngine();
    }

    private void stopEngine() {
        EngineRuntime.stop();
        EngineService.stop(act);
        redraw();
    }

    private void rename(final VmStore.Vm vm) {
        EditText input = new EditText(act);
        input.setText(vm.name);
        input.setSingleLine(true);
        int pad = Ui.dp(act, 16);
        input.setPadding(pad, Ui.dp(act, 10), pad, Ui.dp(act, 10));
        new android.app.AlertDialog.Builder(act).setTitle("重命名虚拟机").setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    try { store.rename(vm, input.getText().toString()); redraw(); }
                    catch (Exception e) { toast("重命名失败：" + e.getMessage()); }
                }).show();
    }

    private void clone(final VmStore.Vm vm) {
        EditText input = new EditText(act);
        input.setText(vm.name + " 副本");
        input.setSingleLine(true);
        int pad = Ui.dp(act, 16);
        input.setPadding(pad, Ui.dp(act, 10), pad, Ui.dp(act, 10));
        new android.app.AlertDialog.Builder(act).setTitle("克隆虚拟机").setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("克隆", (d, w) -> runBusy("正在克隆 " + vm.name + "…", () -> {
                    store.clone(vm, input.getText().toString());
                    toast("克隆完成");
                })).show();
    }

    private void exportVm(final VmStore.Vm vm) {
        runBusy("正在导出 " + vm.name + "…", () -> {
            File out = new File(act.getExternalFilesDir("backups"), vm.name + "-backup.zip");
            out.getParentFile().mkdirs();
            store.exportBackup(vm, out);
            ui.post(() -> toast("已导出至 " + out.getAbsolutePath()));
        });
    }

    private void confirmDelete(final VmStore.Vm vm) {
        new android.app.AlertDialog.Builder(act).setTitle("删除虚拟机")
                .setMessage("将删除「" + vm.name + "」及其 RootFS 与用户数据，此操作不可恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    store.delete(vm);
                    VezfimPrefs.resetDevices(act, vm.id);
                    toast("已删除虚拟机");
                    redraw();
                }).show();
    }

    private void bootCommand(final VmStore.Vm vm) {
        EditText input = new EditText(act);
        input.setText(VezfimPrefs.bootCommand(act));
        input.setSingleLine(true);
        int pad = Ui.dp(act, 14);
        input.setPadding(pad, Ui.dp(act, 10), pad, Ui.dp(act, 10));
        new android.app.AlertDialog.Builder(act).setTitle("启动命令（proot 内执行）").setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    VezfimPrefs.setBootCommand(act, input.getText().toString().trim());
                    toast("启动命令已保存");
                }).show();
    }

    private void askCreate() {
        String[] androids = {"Android 10", "Android 11", "Android 12", "Android 13", "Android 14", "Android 15", "Android 16", "Android 17"};
        new android.app.AlertDialog.Builder(act).setTitle("选择目标系统版本")
                .setItems(androids, (d, which) -> {
                    pendingAndroid = androids[which];
                    askName();
                }).show();
    }

    private void askName() {
        EditText input = new EditText(act);
        input.setText(pendingAndroid + " 虚拟机");
        input.setSingleLine(true);
        int pad = Ui.dp(act, 16);
        input.setPadding(pad, Ui.dp(act, 10), pad, Ui.dp(act, 10));
        new android.app.AlertDialog.Builder(act).setTitle("虚拟机名称").setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("下一步", (d, w) -> {
                    pendingName = input.getText().toString().trim();
                    if (pendingName.isEmpty()) pendingName = pendingAndroid;
                    pick(REQ_CREATE, "*/*");
                }).show();
    }

    private void pick(int req, String mime) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(mime);
        try { act.startActivityForResult(i, req); }
        catch (Exception e) { toast("无法打开文件选择器"); }
    }

    private void toggleOverlay() {
        if (!OverlayService.permitted(act)) {
            try {
                act.startActivity(new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION",
                        Uri.parse("package:" + act.getPackageName())));
            } catch (Exception ignored) {}
            toast("请先授予悬浮窗权限，再返回开启");
            return;
        }
        boolean on = !VezfimPrefs.overlayEnabled(act);
        VezfimPrefs.setOverlayEnabled(act, on);
        if (on) OverlayService.start(act); else OverlayService.stop(act);
        toast(on ? "悬浮窗已开启" : "悬浮窗已关闭");
        redraw();
    }

    private interface Work { void run() throws Exception; }

    private void runBusy(String message, Work work) {
        busy = true;
        busyMessage = message;
        redraw();
        new Thread(() -> {
            try { work.run(); }
            catch (Exception e) { ui.post(() -> toast("操作失败：" + e.getMessage())); }
            ui.post(() -> { busy = false; busyMessage = ""; redraw(); });
        }, "vezfim-vm-op").start();
    }

    public void onResult(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        final String name = displayName(uri);
        if (requestCode == REQ_CREATE) {
            if (!RootFs.isArchive(name)) {
                toast("请选择 .tar / .tar.gz / .tgz RootFS 归档；ISO/IMG 镜像请先解包为 RootFS");
                return;
            }
            runBusy("正在创建 " + pendingName + "…", () -> {
                try (InputStream in = act.getContentResolver().openInputStream(uri)) {
                    if (in == null) throw new Exception("无法读取文件");
                    File tmp = new File(act.getCacheDir(), "import-" + System.currentTimeMillis() + "-" + name);
                    try (java.io.FileOutputStream f = new java.io.FileOutputStream(tmp)) {
                        byte[] buf = new byte[256 * 1024];
                        int n;
                        while ((n = in.read(buf)) != -1) f.write(buf, 0, n);
                    }
                    VmStore.Vm vm = store.create(pendingName, pendingAndroid, tmp, msg -> ui.post(() -> busyMessage = msg));
                    tmp.delete();
                    ui.post(() -> toast("已创建虚拟机：" + vm.name));
                }
            });
        } else if (requestCode == REQ_IMPORT_BACKUP) {
            runBusy("正在导入 VM 备份…", () -> {
                try (InputStream in = act.getContentResolver().openInputStream(uri)) {
                    if (in == null) throw new Exception("无法读取备份");
                    VmStore.Vm vm = store.importBackup(in, null);
                    ui.post(() -> toast("已导入虚拟机：" + vm.name));
                }
            });
        } else if (requestCode == REQ_SHARE_FOLDER) {
            VezfimPrefs.setShareDir(act, uri.toString());
            toast("已设置共享目录（proot 内挂载至 /sdcard/Vezfim Share）");
            redraw();
        }
    }

    private String displayName(Uri uri) {
        String name = uri.getLastPathSegment();
        try (android.database.Cursor cursor = act.getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex("_display_name");
                if (idx >= 0 && cursor.getString(idx) != null) name = cursor.getString(idx);
            }
        } catch (Exception ignored) {}
        return name == null ? "" : name;
    }

    private static long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long total = 0;
        File[] children = f.listFiles();
        if (children != null) for (File c : children) total += dirSize(c);
        return total;
    }

    @Override public String title() { return "我的虚拟机"; }
}
