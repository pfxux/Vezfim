package com.vezfim.sy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.List;

/** 首页：小白三步流程 + 一键智能配置 + 快速恢复 + 每日贴士 + 工具箱入口。 */
public class HomePage extends Page {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean busy;
    private String busyText = "";

    public HomePage(Activity act) { super(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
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
        card.setBackground(Ui.gradient(Ui.accent(act), Ui.accentSoft(act), 20, act));
        LinearLayout.LayoutParams cp = Ui.fill();
        cp.bottomMargin = Ui.dp(act, 12);
        card.setLayoutParams(cp);

        TextView title = Ui.text(act, "你好，这里是 Vezfim", 18, android.graphics.Color.WHITE);
        title.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        card.addView(title);
        TextView sub = Ui.text(act, "下载一个系统镜像，就能在手机里体验 Linux / Android / Windows。不用 Root，跟着三步走就行。", 12, 0xE6FFFFFF);
        sub.setLineSpacing(Ui.dp(act, 2), 1f);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = Ui.dp(act, 8);
        card.addView(sub, sp);

        // 快速恢复：上次用过的虚拟机
        String activeId = VezfimPrefs.activeVm(act);
        VmStore.Vm activeFound = null;
        if (!activeId.isEmpty()) {
            for (VmStore.Vm vm : new VmStore(act).list()) if (vm.id.equals(activeId)) { activeFound = vm; break; }
        }
        final VmStore.Vm active = activeFound;
        if (active != null && active.bootable()) {
            TextView resume = Ui.text(act, "▶ 继续上次：「" + active.name + "」 · 点击一键开机", 12, android.graphics.Color.WHITE);
            resume.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
            resume.setGravity(Gravity.CENTER);
            resume.setPadding(Ui.dp(act, 12), Ui.dp(act, 10), Ui.dp(act, 12), Ui.dp(act, 10));
            resume.setBackground(Ui.press(Ui.round(0x33FFFFFF, 12, act)));
            resume.setOnClickListener(v -> {
                VezfimPrefs.setActiveVm(act, active.id);
                Intent i = new Intent(act, LaunchActivity.class);
                File t = active.launchTarget();
                if (t != null) i.putExtra("path", t.getAbsolutePath());
                act.startActivity(i);
            });
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.topMargin = Ui.dp(act, 14);
            card.addView(resume, rp);
        }

        LinearLayout buttons = Ui.hbox(act);
        TextView smart = Ui.text(act, new VmStore(act).list().isEmpty() ? "一键智能配置（推荐）" : "打开我的虚拟机", 13, Ui.accent(act));
        smart.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        smart.setGravity(Gravity.CENTER);
        smart.setPadding(Ui.dp(act, 12), Ui.dp(act, 10), Ui.dp(act, 12), Ui.dp(act, 10));
        smart.setBackground(Ui.press(Ui.round(android.graphics.Color.WHITE, 12, act)));
        smart.setOnClickListener(v -> smartSetup());
        buttons.addView(smart, Ui.weight());
        TextView guide = Ui.text(act, "新手引导", 13, android.graphics.Color.WHITE);
        guide.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        guide.setGravity(Gravity.CENTER);
        guide.setPadding(Ui.dp(act, 12), Ui.dp(act, 10), Ui.dp(act, 12), Ui.dp(act, 10));
        guide.setBackground(Ui.press(Ui.round(0x33FFFFFF, 12, act)));
        guide.setOnClickListener(v -> showTips());
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, -2, 1);
        gp.leftMargin = Ui.dp(act, 10);
        buttons.addView(guide, gp);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = Ui.dp(act, active != null ? 10 : 14);
        card.addView(buttons, bp);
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

        TextView stats = Ui.text(act, UsageStats.summary(act), 11, Ui.subColor(act));
        stats.setPadding(0, Ui.dp(act, 10), 0, 0);
        card.addView(stats);
        return card;
    }

    private View stepRow(int index, String title, String desc, boolean done, Runnable onClick) {
        LinearLayout row = Ui.hbox(act);
        row.setPadding(0, Ui.dp(act, 7), 0, Ui.dp(act, 7));
        LinearLayout badge;
        if (done) {
            badge = Ui.iconBadge(act, IconView.CHECK, Ui.OK, Ui.tintSoft(Ui.OK, dark()), 26, 14);
        } else {
            badge = Ui.vbox(act);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(Ui.round(Ui.soft(act), 13, act));
            TextView num = Ui.text(act, String.valueOf(index), 12, Ui.accent(act));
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
                Ui.tintSoft(done ? Ui.OK : Ui.WARN, dark())));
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
        TextView toolbox = Ui.quietButton(act, "进入工具箱");
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, -2, 1);
        gp.leftMargin = Ui.dp(act, 8);
        toolbox.setOnClickListener(v -> openSub(new ToolboxPage(act)));
        row.addView(toolbox, gp);
        card.addView(row);
        return card;
    }

    private View quickCard() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.sectionHeader(act, "常用入口", dark()));
        int[] icons = {IconView.DOWNLOAD, IconView.VM, IconView.MAPPING, IconView.MEDIC, IconView.LOG, IconView.BULB};
        String[] labels = {"下载系统", "我的虚拟机", "设备映射", "工具箱", "运行日志", "新手引导"};
        Runnable[] actions = {
                () -> selectTab(1),
                () -> selectTab(2),
                () -> selectTab(3),
                () -> openSub(new ToolboxPage(act)),
                () -> openSub(new LogPage(act)),
                this::showTips
        };
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = Ui.hbox(act);
            for (int j = 0; j < 3; j++) {
                int i = rowIdx * 3 + j;
                LinearLayout cell = Ui.vbox(act);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(Ui.dp(act, 4), Ui.dp(act, 10), Ui.dp(act, 4), Ui.dp(act, 10));
                cell.setBackground(Ui.press(Ui.round(Ui.soft(act), 12, act)));
                cell.addView(icon(icons[i], Ui.accent(act), 21));
                TextView label = Ui.text(act, labels[i], 10, Ui.textColor(act));
                label.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.topMargin = Ui.dp(act, 6);
                cell.addView(label, lp);
                cell.setOnClickListener(v -> actions[i].run());
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
                if (j < 2) cp.rightMargin = Ui.dp(act, 6);
                row.addView(cell, cp);
            }
            LinearLayout.LayoutParams rp = Ui.fill();
            rp.topMargin = rowIdx == 0 ? 0 : Ui.dp(act, 6);
            card.addView(row, rp);
        }
        return card;
    }

    /** 独家功能：每日小贴士（按日期轮换）。 */
    private View tipsCard() {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        head.addView(Ui.iconBadge(act, IconView.BULB, Ui.accent(act), Ui.tintSoft(Ui.accent(act), dark()), 34, 16));
        LinearLayout hb = Ui.vbox(act);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
        hp.leftMargin = Ui.dp(act, 10);
        hb.setLayoutParams(hp);
        hb.addView(Ui.rowTitle(act, "每日小贴士", dark()));
        hb.addView(Ui.rowSub(act, "每天换一条，帮你越用越熟。", dark()));
        head.addView(hb);
        card.addView(head);
        String[] tips = {
                "下载卡在 0%？点「线路」换一条，国内网络用「清华源」通常最快。",
                "QEMU 首次启动要解压约 100 MB 引擎，之后就直接秒开。",
                "ISO 是「安装盘」，RootFS 压缩包是「解压即用」，创建时会自动识别。",
                "想给虚拟机「存档」？在虚拟机详情页用「快照」，玩坏了能一键读档。",
                "下载大文件前，先到「工具箱 → 诊断中心」体检一下存储和网络。",
                "「仅 Wi-Fi 下载」在设置里打开，出门就不怕偷跑流量了。",
                "用「从链接下载」可以下任何直链镜像，粘贴地址就能用。",
        };
        int day = (int) (System.currentTimeMillis() / 86400000L);
        String tip = tips[Math.abs(day) % tips.length];
        TextView body = Ui.rowSub(act, tip, dark());
        body.setLineSpacing(Ui.dp(act, 3), 1f);
        LinearLayout.LayoutParams bp = Ui.fill();
        bp.topMargin = Ui.dp(act, 8);
        card.addView(body, bp);
        TextView next = Ui.quietButton(act, "换一条");
        next.setOnClickListener(v -> { body.setText(tips[Math.abs((day + (int) (System.currentTimeMillis() / 1000)) % tips.length)]); });
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-2, -2);
        np.topMargin = Ui.dp(act, 8);
        card.addView(next, np);
        return card;
    }

    private void showTips() {
        if (act instanceof MainActivity) ((MainActivity) act).showFloatingTips();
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
                    .setMessage("要先去下载一个推荐系统吗？\n\n推荐 Alpine Linux（约 4 MB）：体积最小、下载最快，最适合第一次体验。")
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
        String n = fileName.replaceAll("\\.(tar\\.gz|tgz|tar\\.xz|tar|iso|img|qcow2|raw)$", "");
        n = n.replaceAll("[^A-Za-z0-9._\\u4e00-\\u9fff -]", "_").trim();
        return n.isEmpty() ? "我的虚拟机" : n;
    }

    static String labelOf(String fileName) {
        String n = fileName.toLowerCase(java.util.Locale.US);
        if (n.contains("alpine")) return "Alpine Linux";
        if (n.contains("debian")) return "Debian";
        if (n.contains("ubuntu")) return "Ubuntu";
        if (n.contains("arch")) return "Arch Linux";
        if (n.contains("void")) return "Void Linux";
        if (n.contains("fedora")) return "Fedora";
        if (n.contains("tinycore")) return "Tiny Core";
        if (n.contains("android") || n.contains("bliss")) return "Android x86";
        if (n.contains("windows") || n.contains("win10") || n.contains("win11")) return "Windows";
        return n.endsWith(".iso") ? "ISO 光盘系统" : "自定义系统";
    }

    @Override public String title() { return "首页"; }
}
