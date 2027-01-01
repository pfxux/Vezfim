package com.vezfim.sy;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.List;

/** 首页：小白也能看懂的三步流程 + 一键智能配置。 */
public class HomePage extends Page {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean busy;
    private String busyText = "";

    public HomePage(Activity act) { super(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "你好，欢迎使用 Vezfim", dark()));
        root.addView(Ui.pageSub(act, "不用刷机、不用 Root：下载一个系统镜像，就能在手机上体验 Linux / Android / Windows。跟着下面三步走，新手也能一次成功。", dark()));

        root.addView(heroCard());
        root.addView(stepCard());
        if (busy) {
            LinearLayout b = Ui.card(act, dark());
            b.addView(Ui.rowTitle(act, busyText, dark()));
            root.addView(b);
        }
        root.addView(deviceCard());
        root.addView(quickCard());
        root.addView(tipsCard());
        return root;
    }

    private View heroCard() {
        LinearLayout card = Ui.vbox(act);
        card.setPadding(Ui.dp(act, 18), Ui.dp(act, 18), Ui.dp(act, 18), Ui.dp(act, 18));
        card.setBackground(Ui.round(Ui.ACCENT, 18, act));
        LinearLayout.LayoutParams cp = Ui.fill();
        cp.bottomMargin = Ui.dp(act, 12);
        card.setLayoutParams(cp);

        TextView title = Ui.text(act, "第一次用？先看新手教程", 17, android.graphics.Color.WHITE);
        title.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        card.addView(title);
        TextView sub = Ui.text(act, "6 张图卡讲清楚：装什么、怎么装、怎么用。看完就会，大概 3 分钟。", 12, 0xFFDCE6FF);
        sub.setLineSpacing(Ui.dp(act, 2), 1f);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = Ui.dp(act, 8);
        card.addView(sub, sp);
        TextView go = Ui.text(act, "开始看教程  >", 13, Ui.ACCENT);
        go.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        go.setGravity(Gravity.CENTER);
        go.setPadding(Ui.dp(act, 12), Ui.dp(act, 9), Ui.dp(act, 12), Ui.dp(act, 9));
        go.setBackground(Ui.round(android.graphics.Color.WHITE, 12, act));
        go.setOnClickListener(v -> openSub(new GuidePage(act)));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, -2);
        gp.topMargin = Ui.dp(act, 14);
        card.addView(go, gp);
        return card;
    }

    private View stepCard() {
        List<File> media = new MirrorStore(act).listMedia();
        List<VmStore.Vm> vms = new VmStore(act).list();
        boolean hasMedia = !media.isEmpty();
        boolean hasVm = !vms.isEmpty();
        boolean canBoot = false;
        for (VmStore.Vm vm : vms) if (vm.bootable()) { canBoot = true; break; }

        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.sectionHeader(act, "三步开始", dark()));
        card.addView(stepRow(1, "准备系统镜像", hasMedia ? "已准备好 " + media.size() + " 个镜像" : "去下载一个现成的系统，或导入手机里的文件",
                hasMedia, () -> selectTab(1)));
        card.addView(stepRow(2, "创建虚拟机", hasVm ? "已创建 " + vms.size() + " 个虚拟机" : "点「一键创建」，自动识别镜像并配好内存",
                hasVm, () -> selectTab(2)));
        card.addView(stepRow(3, "开机使用", canBoot ? "已就绪，点开就能启动" : "启动后会自动打开画面，触摸即可操作",
                canBoot, () -> selectTab(2)));

        TextView smart = Ui.button(act, hasVm ? "打开我的虚拟机" : "一键智能配置（推荐）", true);
        smart.setOnClickListener(v -> smartSetup());
        LinearLayout.LayoutParams p = Ui.fill();
        p.topMargin = Ui.dp(act, 14);
        card.addView(smart, p);
        TextView hint = Ui.text(act, "智能配置会自动检测手机内存与核心数，并帮你选好镜像和引擎。", 11, Ui.subColor(act));
        hint.setPadding(0, Ui.dp(act, 8), 0, 0);
        card.addView(hint);
        return card;
    }

    private View stepRow(int index, String title, String desc, boolean done, Runnable onClick) {
        LinearLayout row = Ui.hbox(act);
        row.setPadding(0, Ui.dp(act, 7), 0, Ui.dp(act, 7));
        LinearLayout badge = Ui.hbox(act);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(done ? (dark() ? 0xFF123027 : 0xFFE7F6F0) : Ui.soft(act), 13, act));
        if (done) badge.addView(icon(IconView.CHECK, Ui.OK, 14));
        else {
            TextView num = Ui.text(act, String.valueOf(index), 12, Ui.ACCENT);
            num.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
            badge.addView(num);
        }
        row.addView(badge, new LinearLayout.LayoutParams(Ui.dp(act, 26), Ui.dp(act, 26)));
        LinearLayout box = Ui.vbox(act);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, -2, 1);
        bp.leftMargin = Ui.dp(act, 11);
        row.addView(box, bp);
        box.addView(Ui.rowTitle(act, title, dark()));
        box.addView(Ui.rowSub(act, desc, dark()));
        row.addView(Ui.pill(act, done ? "已完成" : "待完成", done ? Ui.OK : Ui.WARN,
                done ? (dark() ? 0xFF123027 : 0xFFE7F6F0) : (dark() ? 0xFF332B18 : 0xFFFFF4DB)));
        row.setOnClickListener(v -> onClick.run());
        return row;
    }

    private View deviceCard() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.sectionHeader(act, "手机体检", dark()));
        card.addView(Ui.rowTitle(act, DeviceProfile.recommendText(act), dark()));
        card.addView(Ui.rowSub(act, DeviceProfile.summary(act), dark()));
        LinearLayout row = Ui.hbox(act);
        LinearLayout.LayoutParams rp = Ui.fill();
        rp.topMargin = Ui.dp(act, 12);
        row.setLayoutParams(rp);
        TextView apply = Ui.quietButton(act, "应用推荐配置");
        apply.setOnClickListener(v -> {
            DeviceProfile.applyRecommended(act);
            toast("已应用推荐配置：" + DeviceProfile.recommendedMemoryMb(act) + " MB 内存 / " + DeviceProfile.recommendedCores() + " 核");
            redraw();
        });
        row.addView(apply, Ui.weight());
        TextView guide = Ui.quietButton(act, "重新看教程");
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, -2, 1);
        gp.leftMargin = Ui.dp(act, 8);
        guide.setOnClickListener(v -> openSub(new GuidePage(act)));
        row.addView(guide, gp);
        card.addView(row);
        return card;
    }

    private View quickCard() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.sectionHeader(act, "常用入口", dark()));
        int[] icons = {IconView.DOWNLOAD, IconView.VM, IconView.MAPPING, IconView.LOG};
        String[] labels = {"下载系统", "我的虚拟机", "设备映射", "运行日志"};
        Runnable[] actions = {
                () -> selectTab(1),
                () -> selectTab(2),
                () -> selectTab(3),
                () -> openSub(new LogPage(act))
        };
        LinearLayout row = Ui.hbox(act);
        for (int i = 0; i < icons.length; i++) {
            LinearLayout cell = Ui.vbox(act);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(Ui.dp(act, 4), Ui.dp(act, 10), Ui.dp(act, 4), Ui.dp(act, 10));
            cell.setBackground(Ui.round(Ui.soft(act), 12, act));
            cell.addView(icon(icons[i], Ui.ACCENT, 21));
            TextView label = Ui.text(act, labels[i], 10, Ui.textColor(act));
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = Ui.dp(act, 6);
            cell.addView(label, lp);
            final int idx = i;
            cell.setOnClickListener(v -> actions[idx].run());
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i < icons.length - 1) cp.rightMargin = Ui.dp(act, 6);
            row.addView(cell, cp);
        }
        card.addView(row);
        return card;
    }

    private View tipsCard() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.sectionHeader(act, "小白提示", dark()));
        card.addView(tip("不知道选哪个系统？", "先试 Alpine Linux：体积最小、下载快、占内存少，适合第一次体验。"));
        card.addView(tip("两个引擎有什么区别？", "QEMU 像一台完整电脑，能运行 ISO 安装盘；proot 像轻量容器，直接跑 RootFS 压缩包，更省内存。"));
        card.addView(tip("启动失败怎么办？", "别急，打开「设置 → 运行日志」看最后几行；多数是镜像没下完整或手机内存不足。"));
        return card;
    }

    private View tip(String title, String body) {
        LinearLayout box = Ui.vbox(act);
        box.setPadding(0, Ui.dp(act, 6), 0, Ui.dp(act, 6));
        box.addView(Ui.rowTitle(act, title, dark()));
        box.addView(Ui.rowSub(act, body, dark()));
        return box;
    }

    private IconView icon(int kind, int color, int sizeDp) {
        IconView iv = new IconView(act, kind, color);
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(act, sizeDp), Ui.dp(act, sizeDp)));
        return iv;
    }

    private void selectTab(int tab) {
        if (act instanceof MainActivity) ((MainActivity) act).select(tab);
    }

    /** 一键智能配置：自动检测设备 → 选镜像 → 建虚拟机。 */
    private void smartSetup() {
        if (busy) return;
        DeviceProfile.applyRecommended(act);
        VmStore vmStore = new VmStore(act);
        List<VmStore.Vm> vms = vmStore.list();
        if (!vms.isEmpty()) {
            selectTab(2);
            toast("已跳到「我的虚拟机」，点「开机」就能启动");
            return;
        }
        List<File> media = new MirrorStore(act).listMedia();
        if (media.isEmpty()) {
            new AlertDialog.Builder(act)
                    .setTitle("还没有系统镜像")
                    .setMessage("要先去下载一个推荐系统吗？\n\n推荐 Alpine Linux（约 64 MB）：体积小、下载快，最适合第一次体验。")
                    .setNegativeButton("我手机里有文件", (d, w) -> selectTab(2))
                    .setPositiveButton("去下载 Alpine", (d, w) -> selectTab(1))
                    .show();
            return;
        }
        final File first = media.get(0);
        busy = true;
        busyText = "正在自动创建虚拟机：" + first.getName() + "…";
        redraw();
        new Thread(() -> {
            try {
                VmStore.Vm vm;
                if (RootFs.isArchive(first.getName())) {
                    String name = baseName(first.getName());
                    vm = vmStore.create(name, "Linux RootFS", first, msg -> ui.post(() -> { busyText = msg; redraw(); }));
                } else {
                    vm = vmStore.createQemu(baseName(first.getName()), labelOf(first.getName()), first);
                }
                ui.post(() -> {
                    busy = false;
                    toast("已自动创建「" + vm.name + "」，可以直接开机");
                    selectTab(2);
                });
            } catch (Exception e) {
                ui.post(() -> {
                    busy = false;
                    busyText = "";
                    redraw();
                    new AlertDialog.Builder(act).setTitle("自动创建失败")
                            .setMessage(String.valueOf(e.getMessage()) + "\n\n可以试试点「新建」手动选择这个镜像。")
                            .setPositiveButton("知道了", null).show();
                });
            }
        }, "vezfim-smart").start();
    }

    static String baseName(String fileName) {
        String n = fileName.replaceAll("\\.(tar\\.gz|tgz|tar|iso|img|qcow2|raw)$", "");
        n = n.replaceAll("[^A-Za-z0-9._\\u4e00-\\u9fff -]", "_").trim();
        return n.isEmpty() ? "我的虚拟机" : n;
    }

    static String labelOf(String fileName) {
        String n = fileName.toLowerCase(java.util.Locale.US);
        if (n.contains("alpine")) return "Alpine Linux";
        if (n.contains("debian")) return "Debian";
        if (n.contains("ubuntu")) return "Ubuntu";
        if (n.contains("android") || n.contains("bliss")) return "Android x86";
        if (n.contains("windows") || n.contains("win10") || n.contains("win11")) return "Windows";
        return n.endsWith(".iso") ? "ISO 光盘系统" : "自定义系统";
    }

    @Override public String title() { return "首页"; }
}
