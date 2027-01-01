package com.vezfim.sy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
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
    private static final int REQ_CHANGE_DISK = 1104;
    private final VmStore store;
    private final SnapshotStore snapshots = new SnapshotStore(act);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String pendingChangeVm = "";
    private boolean busy;
    private String busyMessage = "";
    private LinearLayout listBox;

    public VmPage(Activity act) { super(act); store = new VmStore(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "我的虚拟机", dark()));
        root.addView(Ui.pageSub(act, "点「一键创建」，Vezfim 会自动识别你的镜像、选好引擎并配好内存。创建完点「开机」即可。", dark()));
        root.addView(overview());
        root.addView(actions());
        if (busy) {
            LinearLayout b = Ui.card(act, dark());
            b.addView(Ui.rowTitle(act, busyMessage, dark()));
            root.addView(b);
        }
        root.addView(features());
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
        TextView v = Ui.text(act, value, 17, Ui.accent(act));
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
        LinearLayout box = Ui.vbox(act);
        TextView create = Ui.button(act, "一键创建虚拟机（推荐）", true);
        create.setEnabled(!busy);
        create.setOnClickListener(v -> oneClickCreate());
        box.addView(create, Ui.fill());

        LinearLayout row = Ui.hbox(act);
        LinearLayout.LayoutParams rp = Ui.fill();
        rp.topMargin = Ui.dp(act, 8);
        row.setLayoutParams(rp);
        TextView manual = Ui.quietButton(act, "从文件新建");
        manual.setEnabled(!busy);
        manual.setOnClickListener(v -> askCreate());
        row.addView(manual, Ui.weight());
        TextView restore = Ui.quietButton(act, "导入备份");
        restore.setEnabled(!busy);
        restore.setOnClickListener(v -> pick(REQ_IMPORT_BACKUP, "application/zip"));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = Ui.dp(act, 8);
        row.addView(restore, p);
        box.addView(row);
        LinearLayout.LayoutParams bp = Ui.fill();
        bp.bottomMargin = Ui.dp(act, 10);
        box.setLayoutParams(bp);
        return box;
    }

    private View features() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.sectionHeader(act, "更多功能", dark()));
        int[] icons = {IconView.SNAPSHOT, IconView.RECOVERY, IconView.ADB, IconView.MAPPING,
                IconView.FLOAT, IconView.LOG, IconView.FOLDER, IconView.SETTINGS};
        String[] labels = {"快照存档", "刷机 OTA", "ADB 直连", "设备映射",
                "悬浮窗", "运行日志", "共享目录", "启动设置"};
        Runnable[] actions = {
                () -> openSub(new SnapshotPage(act)),
                () -> openSub(new FlashPage(act)),
                () -> openSub(new AdbPage(act)),
                () -> ((MainActivity) act).select(3),
                () -> toggleOverlay(),
                () -> openSub(new LogPage(act)),
                () -> pick(REQ_SHARE_FOLDER, "*/*"),
                () -> ((MainActivity) act).select(4)
        };
        for (int i = 0; i < icons.length; i += 4) {
            LinearLayout row = Ui.hbox(act);
            for (int j = i; j < Math.min(i + 4, icons.length); j++) {
                LinearLayout cell = Ui.vbox(act);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(Ui.dp(act, 4), Ui.dp(act, 9), Ui.dp(act, 4), Ui.dp(act, 9));
                cell.setBackground(Ui.round(Ui.soft(act), 12, act));
                cell.addView(icon(icons[j], Ui.accent(act), 20));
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
        if (vms.isEmpty()) {
            LinearLayout empty = Ui.card(act, dark());
            empty.addView(Ui.rowTitle(act, "还没有虚拟机，3 步就能建好", dark()));
            empty.addView(Ui.rowSub(act, "1. 先准备一个镜像（点底部「下载」选 Alpine Linux，64 MB 很快）\n"
                    + "2. 回到这里点「一键创建虚拟机」\n"
                    + "3. 创建完成后点「开机」", dark()));
            LinearLayout row = Ui.hbox(act);
            LinearLayout.LayoutParams rp = Ui.fill();
            rp.topMargin = Ui.dp(act, 12);
            row.setLayoutParams(rp);
            TextView down = Ui.button(act, "去下载系统", true);
            down.setOnClickListener(v -> ((MainActivity) act).select(1));
            row.addView(down, Ui.weight());
            TextView file = Ui.quietButton(act, "我有本地文件");
            LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(0, -2, 1);
            fp.leftMargin = Ui.dp(act, 8);
            file.setOnClickListener(v -> pick(REQ_CREATE, "*/*"));
            row.addView(file, fp);
            empty.addView(row);
            listBox.addView(empty);
            return;
        }
        listBox.addView(Ui.sectionHeader(act, "实例列表 · " + vms.size(), dark()));
        for (VmStore.Vm vm : vms) listBox.addView(vmCard(vm));
    }

    private View vmCard(final VmStore.Vm vm) {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        LinearLayout badge = Ui.hbox(act);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(Ui.soft(act), 10, act));
        badge.addView(icon(IconView.VM, Ui.accent(act), 20));
        head.addView(badge);
        LinearLayout box = Ui.vbox(act);
        box.setLayoutParams(Ui.weight());
        TextView name = Ui.rowTitle(act, vm.name, dark());
        name.setSingleLine(true);
        box.addView(name);
        box.addView(Ui.rowSub(act, vm.engineLabel() + " · " + vm.android + " · " + vm.memory + " · " + vm.cpu, dark()));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.leftMargin = Ui.dp(act, 10);
        head.addView(box, bp);
        int statusColor = vm.running() ? Ui.OK : (vm.bootable() ? Ui.accent(act) : Ui.WARN);
        head.addView(Ui.pill(act, vm.status(), statusColor, Ui.soft(act)));
        card.addView(head);

        TextView desc = Ui.rowSub(act, vm.engineDesc(), dark());
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-1, -2);
        dp.topMargin = Ui.dp(act, 8);
        card.addView(desc, dp);

        LinearLayout actions = Ui.hbox(act);
        LinearLayout.LayoutParams ap = Ui.fill();
        ap.topMargin = Ui.dp(act, 12);
        actions.setLayoutParams(ap);
        TextView start = Ui.button(act, vm.running() ? (vm.isQemu() ? "查看画面" : "查看引擎") : "开机", true);
        start.setOnClickListener(v -> launch(vm));
        actions.addView(start, Ui.weight());
        if (vm.running()) {
            TextView stop = Ui.quietButton(act, "停止");
            stop.setOnClickListener(v -> confirmStop(vm));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
            pp.leftMargin = Ui.dp(act, 6);
            actions.addView(stop, pp);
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
        List<String> options = new ArrayList<>();
        options.add("重命名");
        options.add("克隆");
        options.add("导出备份");
        options.add("创建桌面快捷方式");
        options.add("停止引擎");
        if (vm.isQemu()) options.add("更换镜像文件");
        else options.add("配置启动命令");
        options.add("删除虚拟机");
        final String[] arr = options.toArray(new String[0]);
        new AlertDialog.Builder(act).setTitle(vm.name)
                .setItems(arr, (d, which) -> {
                    String pick = arr[which];
                    if ("重命名".equals(pick)) rename(vm);
                    else if ("克隆".equals(pick)) clone(vm);
                    else if ("导出备份".equals(pick)) exportVm(vm);
                    else if ("创建桌面快捷方式".equals(pick)) { store.shortcut(vm); toast("已发送快捷方式创建请求"); }
                    else if ("停止引擎".equals(pick)) { stopEngine(); toast("已停止引擎"); }
                    else if ("更换镜像文件".equals(pick)) { pendingChangeVm = vm.id; pick(REQ_CHANGE_DISK, "*/*"); }
                    else if ("配置启动命令".equals(pick)) bootCommand(vm);
                    else if ("删除虚拟机".equals(pick)) confirmDelete(vm);
                }).show();
    }

    private void launch(final VmStore.Vm vm) {
        if (!vm.bootable()) {
            new AlertDialog.Builder(act).setTitle("这个虚拟机还不能开机")
                    .setMessage(vm.isQemu() ? "镜像文件找不到了（可能被删除或移动）。\n\n可以在「管理 → 更换镜像文件」重新指定。"
                            : "RootFS 没有解包完整。\n\n请删除后重新创建，或导入 .tar / .tar.gz / .tgz 归档。")
                    .setPositiveButton("知道了", null).show();
            return;
        }
        VezfimPrefs.setActiveVm(act, vm.id);
        try { store.markBoot(vm); } catch (Exception ignored) {}
        if (EngineRuntime.state() == EngineRuntime.RUNNING && EngineRuntime.alive()) {
            File cur = EngineRuntime.rootfs();
            File want = vm.launchTarget();
            boolean same = cur != null && want != null && cur.getAbsolutePath().equals(want.getAbsolutePath());
            if (!same) {
                new AlertDialog.Builder(act).setTitle("已有虚拟机在运行")
                        .setMessage("同时只建议运行一台虚拟机。要先停止当前运行的虚拟机，再启动「" + vm.name + "」吗？")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("停止并启动", (d, w) -> {
                            EngineRuntime.stop();
                            EngineService.stop(act);
                            Intent i = new Intent(act, LaunchActivity.class);
                            i.putExtra("path", want.getAbsolutePath());
                            act.startActivity(i);
                        }).show();
                return;
            }
            if (vm.isQemu() && EngineRuntime.vncPort() > 0) {
                Intent i = new Intent(act, VncActivity.class);
                i.putExtra("port", EngineRuntime.vncPort());
                act.startActivity(i);
            } else {
                openSub(new LogPage(act));
            }
            return;
        }
        Intent i = new Intent(act, LaunchActivity.class);
        i.putExtra("path", vm.launchTarget().getAbsolutePath());
        act.startActivity(i);
    }

    private void confirmStop(final VmStore.Vm vm) {
        new AlertDialog.Builder(act).setTitle("停止虚拟机")
                .setMessage("确定要关闭「" + vm.name + "」吗？未保存的数据可能会丢失。")
                .setNegativeButton("继续运行", null)
                .setPositiveButton("停止", (d, w) -> { stopEngine(); toast("已停止"); }).show();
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
        new AlertDialog.Builder(act).setTitle("给虚拟机起个新名字").setView(input)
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
        new AlertDialog.Builder(act).setTitle("克隆虚拟机").setView(input)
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
        String extra = vm.isQemu() ? "\n\n注意：只删除虚拟机配置，不会删除你下载的镜像文件。" : "";
        new AlertDialog.Builder(act).setTitle("删除虚拟机")
                .setMessage("将删除「" + vm.name + "」及其用户数据，不可恢复。" + extra)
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
        new AlertDialog.Builder(act).setTitle("启动命令（proot 内执行）").setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    VezfimPrefs.setBootCommand(act, input.getText().toString().trim());
                    toast("启动命令已保存");
                }).show();
    }

    /** 一键创建：自动挑一个镜像，自动判断引擎并配置。 */
    private void oneClickCreate() {
        if (busy) return;
        final List<File> media = new MirrorStore(act).listMedia();
        if (media.isEmpty()) {
            new AlertDialog.Builder(act).setTitle("还没有可用的系统镜像")
                    .setMessage("先去下载一个系统，或者把你手机里的 .iso / .img / .tar.gz 文件选进来。")
                    .setNegativeButton("选择手机文件", (d, w) -> pick(REQ_CREATE, "*/*"))
                    .setPositiveButton("去下载系统", (d, w) -> ((MainActivity) act).select(1))
                    .show();
            return;
        }
        final File file = media.get(0);
        final boolean archive = RootFs.isArchive(file.getName());
        String type = archive ? "RootFS 压缩包 → proot 引擎（轻量、启动快）" : "磁盘 / 光盘镜像 → QEMU 引擎（完整系统）";
        new AlertDialog.Builder(act).setTitle("一键创建虚拟机")
                .setMessage("检测到镜像：" + file.getName() + "\n大小：" + Ui.humanSize(file.length())
                        + "\n类型：" + type + "\n\n将自动分配 " + DeviceProfile.recommendedMemoryMb(act) + " MB 内存、"
                        + DeviceProfile.recommendedCores() + " 核 CPU。")
                .setNegativeButton("取消", null)
                .setPositiveButton("立即创建", (d, w) -> createFromMedia(file))
                .show();
    }

    private void createFromMedia(final File file) {
        if (file == null || !file.exists()) { toast("镜像文件不存在"); return; }
        final String name = HomePage.baseName(file.getName());
        if (RootFs.isArchive(file.getName())) {
            runBusy("正在解包并创建「" + name + "」…", () -> {
                VmStore.Vm vm = store.create(name, "Linux RootFS", file, msg -> ui.post(() -> busyMessage = msg));
                ui.post(() -> toast("创建成功：" + vm.name + "，点「开机」即可启动"));
            });
        } else if (MirrorStore.isImage(file.getName())) {
            runBusy("正在创建 QEMU 虚拟机「" + name + "」…", () -> {
                VmStore.Vm vm = store.createQemu(name, HomePage.labelOf(file.getName()), file);
                ui.post(() -> toast("创建成功：" + vm.name + "，点「开机」即可启动"));
            });
        } else {
            new AlertDialog.Builder(act).setTitle("不支持的文件类型")
                    .setMessage("只支持：\n• 光盘 / 磁盘镜像：.iso .img .qcow2 .raw\n• RootFS 压缩包：.tar .tar.gz .tgz\n\n你选的是：" + file.getName())
                    .setPositiveButton("知道了", null).show();
        }
    }

    private void askCreate() {
        if (busy) return;
        final List<File> media = new MirrorStore(act).listMedia();
        String[] options = {
                media.isEmpty() ? "从手机存储选择文件…（当前没有已下载镜像）" : "已下载 / 已导入的镜像（" + media.size() + " 个）",
                "从手机存储选择文件…"
        };
        new AlertDialog.Builder(act).setTitle("从哪里选择系统镜像？")
                .setItems(options, (d, which) -> {
                    if (which == 1 || media.isEmpty()) {
                        pick(REQ_CREATE, "*/*");
                    } else {
                        String[] names = new String[media.size()];
                        for (int i = 0; i < media.size(); i++) names[i] = media.get(i).getName() + "  (" + Ui.humanSize(media.get(i).length()) + ")";
                        new AlertDialog.Builder(act).setTitle("选择镜像")
                                .setItems(names, (d2, idx) -> createFromMedia(media.get(idx))).show();
                    }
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
            if (!RootFs.isArchive(name) && !MirrorStore.isImage(name)) {
                new AlertDialog.Builder(act).setTitle("不支持的文件")
                        .setMessage("支持 .iso / .img / .qcow2 / .raw 磁盘镜像，以及 .tar / .tar.gz / .tgz RootFS 压缩包。\n\n你选择的是：" + name)
                        .setPositiveButton("知道了", null).show();
                return;
            }
            final boolean archive = RootFs.isArchive(name);
            runBusy("正在导入 " + name + "…", () -> {
                try (InputStream in = act.getContentResolver().openInputStream(uri)) {
                    if (in == null) throw new Exception("无法读取文件");
                    if (archive) {
                        File tmp = new File(act.getCacheDir(), "import-" + System.currentTimeMillis() + "-" + name);
                        try (java.io.FileOutputStream f = new java.io.FileOutputStream(tmp)) {
                            byte[] buf = new byte[256 * 1024];
                            int n;
                            while ((n = in.read(buf)) != -1) f.write(buf, 0, n);
                        }
                        try {
                            VmStore.Vm vm = store.create(HomePage.baseName(name), "Linux RootFS", tmp, msg -> ui.post(() -> busyMessage = msg));
                            ui.post(() -> toast("创建成功：" + vm.name + "，点「开机」即可启动"));
                        } finally { tmp.delete(); }
                    } else {
                        MirrorStore ms = new MirrorStore(act);
                        File target = ms.fileFor(MirrorStore.sanitize(name));
                        if (!target.exists()) target = ms.importFrom(in, name);
                        final File img = target;
                        ui.post(() -> {
                            busy = false; busyMessage = ""; redraw();
                            new AlertDialog.Builder(act).setTitle("镜像已导入")
                                    .setMessage("已保存为 " + img.getName() + "（" + Ui.humanSize(img.length()) + "）\n\n要现在创建虚拟机吗？")
                                    .setNegativeButton("以后再说", null)
                                    .setPositiveButton("创建虚拟机", (d, w) -> createFromMedia(img))
                                    .show();
                        });
                    }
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
        } else if (requestCode == REQ_CHANGE_DISK) {
            if (!MirrorStore.isImage(name)) { toast("请选择 .iso / .img / .qcow2 / .raw 镜像"); return; }
            final VmStore.Vm vm = store.get(pendingChangeVm);
            if (vm == null) return;
            runBusy("正在更换镜像…", () -> {
                try (InputStream in = act.getContentResolver().openInputStream(uri)) {
                    if (in == null) throw new Exception("无法读取文件");
                    MirrorStore ms = new MirrorStore(act);
                    File target = ms.fileFor(MirrorStore.sanitize(name));
                    if (!target.exists()) target = ms.importFrom(in, name);
                    final File chosen = target;
                    store.setConfig(vm, "disk", chosen.getAbsolutePath());
                    store.setConfig(vm, "image", chosen.getName());
                    ui.post(() -> toast("已更换镜像：" + chosen.getName()));
                }
            });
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
