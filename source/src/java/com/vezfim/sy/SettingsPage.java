package com.vezfim.sy;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class SettingsPage extends Page {
    public SettingsPage(Activity act) { super(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "设置", dark()));
        root.addView(Ui.pageSub(act, "外观、下载与运行偏好会自动保存，并立即生效。", dark()));

        root.addView(Ui.sectionHeader(act, "外观", dark()));
        root.addView(chipCard("主题", "跟随系统，或固定使用浅色 / 深色外观",
                new String[]{"跟随系统", "浅色", "深色"}, themeLabel(), value -> {
                    Prefs.set(act, Prefs.KEY_THEME, "浅色".equals(value) ? "light" : "深色".equals(value) ? "dark" : "system");
                    redraw();
                }));
        root.addView(accentCard());
        root.addView(chipCard("字体大小", "全局界面文字大小，适合视力不同的用户",
                new String[]{"小", "标准", "大", "特大"}, Prefs.font(act),
                value -> { Prefs.set(act, Prefs.KEY_FONT, value); redraw(); }));

        root.addView(Ui.sectionHeader(act, "下载", dark()));
        root.addView(chipCard("默认排序", "下载页资源的默认排列方式",
                new String[]{"推荐排序", "体积优先", "名称排序"}, downloadSortLabel(), value ->
                        Prefs.set(act, Prefs.KEY_SORT, "体积优先".equals(value) ? "size" : "名称排序".equals(value) ? "name" : "recommended")));
        root.addView(toggleCard("仅 Wi-Fi 下载", "使用移动网络时暂停发起新下载", Prefs.wifiOnly(act),
                () -> { Prefs.set(act, Prefs.KEY_WIFI_ONLY, !Prefs.wifiOnly(act)); redraw(); }));
        root.addView(chipCard("下载限速", "限制下载速度，避免占满网络（0 = 不限速）",
                new String[]{"不限速", "512 KB/s", "1 MB/s", "4 MB/s", "8 MB/s"}, speedLimitLabel(),
                value -> {
                    long v = "不限速".equals(value) ? 0
                            : value.startsWith("512") ? 512 * 1024L
                            : value.startsWith("1 ") ? 1024 * 1024L
                            : value.startsWith("4 ") ? 4 * 1024 * 1024L : 8 * 1024 * 1024L;
                    Prefs.set(act, Prefs.KEY_LIMIT, v);
                    Downloader.limitBytesPerSec = v;
                    redraw();
                }));
        root.addView(chipCard("下载分块", "并发分块数，越多越快但更吃网络（1 = 单线程）",
                new String[]{"1 块", "2 块", "4 块", "8 块"}, Prefs.chunks(act) + " 块",
                value -> {
                    Prefs.set(act, Prefs.KEY_CHUNKS, Integer.parseInt(value.replace(" 块", "")));
                    redraw();
                }));

        root.addView(Ui.sectionHeader(act, "显示与资源", dark()));
        root.addView(chipCard("屏幕分辨率", "运行界面使用的显示尺寸",
                new String[]{"1280x720", "1920x1080", "2560x1440"}, Prefs.resolution(act),
                value -> Prefs.set(act, Prefs.KEY_RESOLUTION, value)));
        root.addView(chipCard("内存", "分配给运行实例的内存",
                new String[]{"1024 MB", "2048 MB", "4096 MB"}, Prefs.memoryMb(act) + " MB", value -> {
                    Prefs.set(act, Prefs.KEY_MEMORY, Integer.parseInt(value.replace(" MB", "")));
                    redraw();
                }));
        root.addView(chipCard("CPU 核心", "虚拟处理器数量",
                new String[]{"1 核", "2 核", "4 核"}, Prefs.cpuCores(act) + " 核", value -> {
                    Prefs.set(act, Prefs.KEY_CPU, Integer.parseInt(value.replace(" 核", "")));
                    redraw();
                }));
        root.addView(chipCard("显示链路", "运行界面的输出方式",
                new String[]{"内置显示", "VNC", "外接显示"}, Prefs.displayLink(act),
                value -> { Prefs.set(act, Prefs.KEY_DISPLAY, value); redraw(); }));

        root.addView(Ui.sectionHeader(act, "操作", dark()));
        root.addView(chipCard("操作模式", "默认输入方式",
                new String[]{"触摸", "按键", "外接鼠标"}, opLabel(), value ->
                        Prefs.set(act, Prefs.KEY_OP, "按键".equals(value) ? "key" : "外接鼠标".equals(value) ? "mouse" : "touch")));
        root.addView(toggleCard("悬浮球", "运行界面显示可拖动悬浮球", Prefs.ballEnabled(act),
                () -> { Prefs.set(act, Prefs.KEY_BALL, !Prefs.ballEnabled(act)); redraw(); }));
        root.addView(sliderCard("悬浮球透明度", "数值越小越通透", Prefs.ballAlpha(act),
                value -> Prefs.set(act, Prefs.KEY_ALPHA, value)));
        root.addView(toggleCard("增强模式", "提升渲染与滚动流畅度", Prefs.enhance(act),
                () -> { Prefs.set(act, Prefs.KEY_ENHANCE, !Prefs.enhance(act)); redraw(); }));

        root.addView(Ui.sectionHeader(act, "安全", dark()));
        LinearLayout lockCard = Ui.card(act, dark());
        LinearLayout lockRow = Ui.hbox(act);
        LinearLayout lockBox = Ui.vbox(act);
        lockBox.setLayoutParams(Ui.weight());
        lockBox.addView(Ui.rowTitle(act, "应用锁", dark()));
        lockBox.addView(Ui.rowSub(act, VezfimPrefs.lockEnabled(act)
                ? "已开启，每次打开 App 需要 4 位 PIN 解锁。" : "设置 4 位 PIN，防止别人乱动你的虚拟机。", dark()));
        lockRow.addView(lockBox);
        TextView lockBtn = Ui.quietButton(act, VezfimPrefs.lockEnabled(act) ? "修改 / 关闭" : "开启");
        lockBtn.setOnClickListener(v -> editPin());
        lockRow.addView(lockBtn);
        lockCard.addView(lockRow);
        root.addView(lockCard);

        root.addView(Ui.sectionHeader(act, "引擎", dark()));
        root.addView(chipCard("定时关机", "虚拟机运行指定时长后自动停止，防止忘记关机耗电",
                new String[]{"不关机", "15 分钟", "30 分钟", "60 分钟", "120 分钟"}, autoOffLabel(),
                value -> {
                    Prefs.set(act, Prefs.KEY_AUTO_OFF,
                            "不关机".equals(value) ? 0 : Integer.parseInt(value.replace(" 分钟", "")));
                    redraw();
                }));
        root.addView(toggleCard("画面常亮", "打开虚拟机画面时不自动锁屏", Prefs.keepScreenOn(act),
                () -> { Prefs.set(act, Prefs.KEY_KEEP_ON, !Prefs.keepScreenOn(act)); redraw(); }));

        root.addView(Ui.sectionHeader(act, "新手与设备", dark()));
        LinearLayout guideCard = Ui.card(act, dark());
        LinearLayout guideRow = Ui.hbox(act);
        LinearLayout guideBox = Ui.vbox(act);
        guideBox.setLayoutParams(Ui.weight());
        guideBox.addView(Ui.rowTitle(act, "新手引导", dark()));
        guideBox.addView(Ui.rowSub(act, "悬浮提示一步步讲：先说常用功能，再说不同点。", dark()));
        guideRow.addView(guideBox);
        TextView guideBtn = Ui.quietButton(act, "打开引导");
        guideBtn.setOnClickListener(v -> {
            if (act instanceof MainActivity) ((MainActivity) act).showFloatingTips();
        });
        guideRow.addView(guideBtn);
        guideCard.addView(guideRow);
        root.addView(guideCard);

        LinearLayout devCard = Ui.card(act, dark());
        devCard.addView(Ui.rowTitle(act, DeviceProfile.recommendText(act), dark()));
        devCard.addView(Ui.rowSub(act, DeviceProfile.summary(act), dark()));
        LinearLayout devRow = Ui.hbox(act);
        LinearLayout.LayoutParams drp = Ui.fill();
        drp.topMargin = Ui.dp(act, 12);
        devRow.setLayoutParams(drp);
        TextView apply = Ui.button(act, "应用推荐配置", true);
        apply.setOnClickListener(v -> {
            DeviceProfile.applyRecommended(act);
            toast("已应用推荐配置");
            redraw();
        });
        devRow.addView(apply, Ui.weight());
        TextView test = Ui.quietButton(act, "检测引擎");
        LinearLayout.LayoutParams tp2 = new LinearLayout.LayoutParams(0, -2, 1);
        tp2.leftMargin = Ui.dp(act, 8);
        test.setOnClickListener(v -> checkEngines());
        devRow.addView(test, tp2);
        devCard.addView(devRow);
        root.addView(devCard);

        root.addView(Ui.sectionHeader(act, "启动引擎", dark()));
        LinearLayout qemuCard = Ui.card(act, dark());
        qemuCard.addView(Ui.rowTitle(act, "QEMU 引擎 " + QemuEngine.BUNDLE_VERSION + "（完整电脑模拟）", dark()));
        boolean qInstalled = QemuEngine.installed(act);
        qemuCard.addView(Ui.rowSub(act, qInstalled
                ? "已安装，占用 " + Ui.humanSize(QemuEngine.installedSize(act)) + "。支持 .iso / .img / .qcow2 / .raw，内置 VNC 画面。"
                : "尚未解压（首次启动 QEMU 虚拟机会自动解压，约 100 MB）。支持 x86_64 与 arm64 两种架构。", dark()));
        TextView qBtn = Ui.quietButton(act, qInstalled ? "校验 QEMU 引擎" : "立即安装 QEMU 引擎");
        qBtn.setOnClickListener(v -> installQemu());
        LinearLayout.LayoutParams qp = Ui.fill();
        qp.topMargin = Ui.dp(act, 11);
        qemuCard.addView(qBtn, qp);
        root.addView(qemuCard);

        LinearLayout prootCard = Ui.card(act, dark());
        prootCard.addView(Ui.rowTitle(act, "proot 引擎（轻量 RootFS）", dark()));
        prootCard.addView(Ui.rowSub(act, "直接运行 .tar / .tar.gz / .tgz 解包的 Linux RootFS，占用小、启动快。", dark()));
        prootCard.addView(Ui.rowSub(act, Engine.describe(act), dark()));
        root.addView(prootCard);

        root.addView(toggleCard("独立内核", "为新实例分配独立内核参数（需宿主内核支持）", VezfimPrefs.independentKernel(act),
                () -> { VezfimPrefs.setIndependentKernel(act, !VezfimPrefs.independentKernel(act)); redraw(); }));
        root.addView(toggleCard("Shizuku 增强", "使用 Shizuku 提供的系统级接口辅助引擎", VezfimPrefs.shizukuEnabled(act),
                () -> { VezfimPrefs.setShizukuEnabled(act, !VezfimPrefs.shizukuEnabled(act)); redraw(); }));
        root.addView(toggleCard("悬浮窗权限", "允许虚拟机悬浮窗显示在其他应用之上", OverlayService.permitted(act),
                () -> {
                    try {
                        act.startActivity(new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION",
                                android.net.Uri.parse("package:" + act.getPackageName())));
                    } catch (Exception ignored) {}
                }));
        root.addView(toggleCard("忽略电池优化", "防止后台引擎被系统强制停止",
                android.os.Build.VERSION.SDK_INT < 23 || isIgnoringBattery(),
                () -> {
                    try {
                        act.startActivity(new Intent("android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"));
                    } catch (Exception ignored) {}
                }));
        root.addView(chipCard("共享目录", "当前：" + (VezfimPrefs.shareDir(act).isEmpty() ? "未设置" : VezfimPrefs.shareDir(act)),
                new String[]{"选择目录", "清除"}, "选择目录", value -> {
                    if ("清除".equals(value)) { VezfimPrefs.setShareDir(act, ""); redraw(); }
                    else {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                        try { act.startActivityForResult(i, 1301); } catch (Exception ignored) {}
                    }
                }));
        root.addView(chipCard("启动命令", "在 proot RootFS 中执行的初始化命令",
                new String[]{"默认保活", "交互式 Shell", "自定义"}, "默认保活", value -> {
                    if ("交互式 Shell".equals(value)) VezfimPrefs.setBootCommand(act, "/bin/sh");
                    else if ("默认保活".equals(value)) VezfimPrefs.setBootCommand(act, "/bin/sh -c 'while true; do sleep 3600; done'");
                    else openBootCommandDialog();
                }));

        root.addView(Ui.sectionHeader(act, "维护", dark()));
        LinearLayout maintenance = Ui.card(act, dark());
        maintenance.addView(Ui.rowTitle(act, "重置所有设置", dark()));
        maintenance.addView(Ui.rowSub(act, "恢复默认主题、显示和下载偏好，不会删除已下载镜像。", dark()));
        TextView reset = Ui.dangerButton(act, "重置设置");
        reset.setOnClickListener(v -> new android.app.AlertDialog.Builder(act)
                .setTitle("重置所有设置").setMessage("此操作不会删除镜像文件，是否继续？")
                .setNegativeButton("取消", null)
                .setPositiveButton("重置", (d, w) -> { Prefs.reset(act); redraw(); }).show());
        LinearLayout.LayoutParams p = Ui.fill();
        p.topMargin = Ui.dp(act, 12);
        maintenance.addView(reset, p);
        root.addView(maintenance);

        root.addView(Ui.sectionHeader(act, "关于", dark()));
        LinearLayout about = Ui.card(act, dark());
        about.addView(Ui.rowTitle(act, "Vezfim 0.4.0", dark()));
        about.addView(Ui.rowSub(act, "下载系统全面修复加固：多线路自选、一键测速、断点重试、SHA-256 自动校验；系统目录扩充到 14 个可直下系统；新手教程改为悬浮提示；新增应用锁、主题色、字体大小、限速分块、定时关机、诊断中心、存储清理、下载历史等特色功能。", dark()));
        about.addView(Ui.rowSub(act, "启动引擎：QEMU 11.1.4（完整电脑模拟）+ 内置 proot（轻量 RootFS），均随应用内置，不依赖第三方引擎。", dark()));
        about.addView(Ui.rowSub(act, "设备：" + DeviceProfile.summary(act), dark()));
        root.addView(about);
        return root;
    }

    /** 独家功能：主题色自选（6 色）。 */
    private View accentCard() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.rowTitle(act, "主题色", dark()));
        card.addView(Ui.rowSub(act, "挑一个喜欢的颜色，整个 App 跟着换。", dark()));
        LinearLayout row = Ui.hbox(act);
        int current = Prefs.accentIndex(act);
        for (int i = 0; i < Theme.ACCENTS.length; i++) {
            final int idx = i;
            int color = Theme.ACCENTS[i][0];
            TextView swatch = Ui.text(act, current == i ? "✓" : "", 13, Color.WHITE);
            swatch.setGravity(Gravity.CENTER);
            swatch.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            swatch.setBackground(Ui.round(color, 15, act));
            swatch.setOnClickListener(v -> {
                Prefs.set(act, Prefs.KEY_ACCENT, idx);
                toast("主题色已切换：" + Theme.ACCENT_NAMES[idx]);
                redraw();
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(act, 30), Ui.dp(act, 30));
            p.weight = 1;
            row.addView(swatch, p);
        }
        LinearLayout.LayoutParams rp = Ui.fill();
        rp.topMargin = Ui.dp(act, 12);
        card.addView(row, rp);
        return card;
    }

    private String speedLimitLabel() {
        long v = Prefs.speedLimit(act);
        if (v <= 0) return "不限速";
        if (v >= 1024 * 1024) return (v / 1024 / 1024) + " MB/s";
        return "512 KB/s";
    }

    private String autoOffLabel() {
        int v = Prefs.autoShutdownMin(act);
        return v <= 0 ? "不关机" : v + " 分钟";
    }

    /** 独家功能：应用锁 PIN 设置 / 修改 / 关闭。 */
    private void editPin() {
        LinearLayout box = Ui.vbox(act);
        int pad = Ui.dp(act, 20);
        box.setPadding(pad, pad, pad, Ui.dp(act, 6));
        android.widget.EditText input = new android.widget.EditText(act);
        input.setHint(VezfimPrefs.lockEnabled(act) ? "输入新的 4 位 PIN" : "设置 4 位数字 PIN");
        input.setTextSize(14 * Theme.fontScale(act));
        input.setTextColor(Ui.textColor(act));
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setBackground(Ui.roundStroke(Ui.cardColor(act), 12, Ui.stroke(act), act));
        input.setPadding(Ui.dp(act, 12), Ui.dp(act, 10), Ui.dp(act, 12), Ui.dp(act, 10));
        box.addView(input);
        new android.app.AlertDialog.Builder(act)
                .setTitle("应用锁")
                .setView(box)
                .setNegativeButton("取消", null)
                .setNeutralButton("关闭应用锁", (d, w) -> {
                    VezfimPrefs.setPin(act, "");
                    toast("应用锁已关闭");
                    redraw();
                })
                .setPositiveButton("保存", (d, w) -> {
                    String v = input.getText().toString().trim();
                    if (v.length() == 4 && v.matches("[0-9]+")) {
                        VezfimPrefs.setPin(act, v);
                        toast("应用锁已开启，下次打开需要解锁");
                    } else {
                        toast("PIN 必须是 4 位数字");
                    }
                    redraw();
                })
                .show();
    }

    private View chipCard(String title, String subtitle, String[] values, String selected, java.util.function.Consumer<String> callback) {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.rowTitle(act, title, dark()));
        card.addView(Ui.rowSub(act, subtitle, dark()));
        HorizontalScrollView scroll = new HorizontalScrollView(act);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = Ui.hbox(act);
        for (String value : values) {
            boolean active = value.equals(selected);
            TextView chip = Ui.text(act, value, 12, active ? Ui.accent(act) : Ui.subColor(act));
            chip.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(act, 13), Ui.dp(act, 9), Ui.dp(act, 13), Ui.dp(act, 9));
            chip.setBackground(active ? Ui.round(Ui.soft(act), 11, act) : Ui.roundStroke(Ui.cardColor(act), 11, Ui.stroke(act), act));
            chip.setOnClickListener(v -> callback.accept(value));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = Ui.dp(act, 8);
            chips.addView(chip, p);
        }
        scroll.addView(chips);
        LinearLayout.LayoutParams p = Ui.fill();
        p.topMargin = Ui.dp(act, 12);
        card.addView(scroll, p);
        return card;
    }

    private View toggleCard(String title, String subtitle, boolean value, Runnable callback) {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout row = Ui.hbox(act);
        LinearLayout box = Ui.vbox(act);
        box.setLayoutParams(Ui.weight());
        box.addView(Ui.rowTitle(act, title, dark()));
        box.addView(Ui.rowSub(act, subtitle, dark()));
        row.addView(box);
        row.addView(Ui.pill(act, value ? "已开启" : "已关闭", value ? Ui.OK : Ui.subColor(act),
                value ? (dark() ? 0xFF123027 : 0xFFE7F6F0) : Ui.soft(act)));
        card.addView(row);
        card.setOnClickListener(v -> callback.run());
        card.setClickable(true);
        return card;
    }

    private View sliderCard(String title, String subtitle, int value, java.util.function.IntConsumer callback) {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout row = Ui.hbox(act);
        LinearLayout box = Ui.vbox(act);
        box.setLayoutParams(Ui.weight());
        box.addView(Ui.rowTitle(act, title, dark()));
        box.addView(Ui.rowSub(act, subtitle, dark()));
        row.addView(box);
        TextView label = Ui.text(act, value + "%", 12, Ui.accent(act));
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        row.addView(label);
        card.addView(row);
        SeekBar seek = new SeekBar(act);
        seek.setMax(255);
        seek.setProgress(value);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) { label.setText(p + "%"); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { callback.accept(s.getProgress()); }
        });
        LinearLayout.LayoutParams p = Ui.fill();
        p.topMargin = Ui.dp(act, 8);
        card.addView(seek, p);
        return card;
    }

    private void installQemu() {
        toast("正在检查 QEMU 引擎…");
        new Thread(() -> {
            try {
                QemuEngine.ensureInstalled(act, null);
                final String ver = QemuEngine.selfTest(act);
                act.runOnUiThread(() -> {
                    new android.app.AlertDialog.Builder(act).setTitle("QEMU 引擎状态")
                            .setMessage(ver + "\n\n已占用 " + Ui.humanSize(QemuEngine.installedSize(act)))
                            .setPositiveButton("知道了", null).show();
                    redraw();
                });
            } catch (Exception e) {
                act.runOnUiThread(() -> toast("安装失败：" + e.getMessage()));
            }
        }, "vezfim-qemu-install").start();
    }

    private void checkEngines() {
        toast("正在检测引擎…");
        new Thread(() -> {
            String proot = Engine.selfTest(act);
            String qemu = QemuEngine.installed(act) ? QemuEngine.selfTest(act) : "未安装（首次启动 QEMU 时自动安装）";
            act.runOnUiThread(() -> new android.app.AlertDialog.Builder(act).setTitle("引擎检测结果")
                    .setMessage("proot：" + proot + "\n\nQEMU：" + qemu + "\n\n设备：" + DeviceProfile.summary(act))
                    .setPositiveButton("知道了", null).show());
        }, "vezfim-engine-check").start();
    }

    private String themeLabel() {
        return "light".equals(Prefs.theme(act)) ? "浅色" : "dark".equals(Prefs.theme(act)) ? "深色" : "跟随系统";
    }

    private String downloadSortLabel() {
        return "size".equals(Prefs.downloadSort(act)) ? "体积优先" : "name".equals(Prefs.downloadSort(act)) ? "名称排序" : "推荐排序";
    }

    private String opLabel() {
        return "key".equals(Prefs.opMode(act)) ? "按键" : "mouse".equals(Prefs.opMode(act)) ? "外接鼠标" : "触摸";
    }

    private boolean isIgnoringBattery() {
        if (android.os.Build.VERSION.SDK_INT < 23) return true;
        android.os.PowerManager pm = (android.os.PowerManager) act.getSystemService(android.content.Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(act.getPackageName());
    }

    private void openBootCommandDialog() {
        android.widget.EditText input = new android.widget.EditText(act);
        input.setText(VezfimPrefs.bootCommand(act));
        int pad = Ui.dp(act, 14);
        input.setPadding(pad, pad, pad, pad);
        new android.app.AlertDialog.Builder(act).setTitle("自定义启动命令").setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    String v = input.getText().toString().trim();
                    if (!v.isEmpty()) VezfimPrefs.setBootCommand(act, v);
                    toast("启动命令已保存");
                }).show();
    }

    public void onResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != 1301 || resultCode != android.app.Activity.RESULT_OK || data == null || data.getData() == null) return;
        VezfimPrefs.setShareDir(act, data.getData().toString());
        toast("已设置共享目录（RootFS 内挂载至 /sdcard/Vezfim Share）");
        redraw();
    }

    @Override public String title() { return "设置"; }
}
