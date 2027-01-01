package com.vezfim.sy;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 悬浮提示式新手引导（替代整页教程）：
 * 以悬浮卡片形式浮在界面底部，先讲「常用功能」，再讲「不同点」，可随时跳过。
 */
public final class FloatingTips {
    private static class Step {
        final String tag;
        final String title;
        final String body;
        Step(String tag, String title, String body) { this.tag = tag; this.title = title; this.body = body; }
    }

    private static final Step[] STEPS = {
            // ---------- 常用功能 ----------
            new Step("常用功能", "第 1 步 · 下载一个系统",
                    "点底部「下载」：每个系统都标好了体积和引擎。\n"
                    + "新手推荐第一个 Alpine Linux（4 MB），几秒就能下完。"),
            new Step("常用功能", "第 2 步 · 选线路更快",
                    "每个系统自带多条下载线路（官方 / 清华 / 南大 / 华为云）。\n"
                    + "点卡片上的「线路」可以自己挑；点「测速」让 App 帮你挑最快的。"),
            new Step("常用功能", "第 3 步 · 下载完自动创建",
                    "下载完成会自动弹窗问你要不要创建虚拟机，点「创建并开机」就行，不用手动操作。"),
            new Step("常用功能", "第 4 步 · 开机使用",
                    "在「虚拟机」页点「开机」，启动页走完进度就进入画面。\n"
                    + "手指点一下 = 鼠标左键；顶部有键盘、返回主页等按钮。"),
            new Step("常用功能", "第 5 步 · 常用入口",
                    "「首页」可一键体检、快速开机；「工具箱」里有诊断、清理和统计；「映射」控制 9 项虚拟设备。"),
            // ---------- 不同点 ----------
            new Step("不同点", "RootFS 压缩包 → proot 引擎",
                    "文件是 .tar / .tar.gz / .tgz 压缩包时，用 proot 引擎启动：\n"
                    + "启动快、省内存，适合跑 Linux 命令行和小服务。"),
            new Step("不同点", "ISO / qcow2 镜像 → QEMU 引擎",
                    "文件是 .iso / .img / .qcow2 时，用内置 QEMU 引擎：\n"
                    + "像一台完整的电脑，能装系统、进桌面；首次启动会自动解压引擎（约 100 MB），软件模拟速度较慢属正常现象。"),
            new Step("不同点", "QEMU 与 proot 怎么选？",
                    "不用纠结，创建时 Vezfim 会自动按文件类型选引擎。\n"
                    + "想快 → 下 RootFS 压缩包；想要完整系统 → 下 ISO。"),
            new Step("不同点", "进阶与保障",
                    "虚拟机详情页有暂停 / 快照 / ADB / 悬浮窗 / 日志；\n"
                    + "下载失败或很慢？点「线路」换一条，或打开「设置 → 仅 Wi-Fi」。"),
    };

    private FloatingTips() {}

    public static void show(final MainActivity main) {
        show(main, 0);
    }

    public static void show(final MainActivity main, final int index) {
        if (main == null || main.isFinishing()) return;
        final FrameLayout layer = main.tipLayer();
        if (layer == null) return;
        layer.removeAllViews();
        layer.setVisibility(View.VISIBLE);
        if (index >= STEPS.length) {
            dismiss(main);
            return;
        }
        boolean dark = Theme.dark(main);
        int accent = Ui.accent(main);

        LinearLayout card = Ui.vbox(main);
        card.setPadding(Ui.dp(main, 16), Ui.dp(main, 14), Ui.dp(main, 16), Ui.dp(main, 14));
        card.setBackground(Ui.roundStroke(dark ? 0xFF1D2634 : 0xFFFFFFFF, 18,
                dark ? Ui.STROKE_DARK : Ui.STROKE_LIGHT, main));
        card.setElevation(Ui.dp(main, 8));

        LinearLayout head = Ui.hbox(main);
        TextView tag = Ui.pill(main, STEPS[index].tag, accent, Ui.tintSoft(accent, dark));
        head.addView(tag);
        TextView counter = Ui.text(main, (index + 1) + " / " + STEPS.length, 11, Ui.subColor(main));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
        cp.gravity = Gravity.CENTER_VERTICAL;
        counter.setGravity(Gravity.CENTER);
        head.addView(counter, cp);
        TextView skip = Ui.text(main, "跳过", 12, Ui.subColor(main));
        skip.setPadding(Ui.dp(main, 8), Ui.dp(main, 4), Ui.dp(main, 2), Ui.dp(main, 4));
        skip.setOnClickListener(v -> dismiss(main));
        head.addView(skip);
        card.addView(head);

        TextView title = Ui.text(main, STEPS[index].title, 15, Ui.textColor(main));
        title.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams tp = Ui.fill();
        tp.topMargin = Ui.dp(main, 10);
        card.addView(title, tp);

        TextView body = Ui.text(main, STEPS[index].body, 12, Ui.subColor(main));
        body.setLineSpacing(Ui.dp(main, 3), 1f);
        LinearLayout.LayoutParams bp = Ui.fill();
        bp.topMargin = Ui.dp(main, 7);
        card.addView(body, bp);

        // 进度点
        LinearLayout dots = Ui.hbox(main);
        for (int i = 0; i < STEPS.length; i++) {
            View dot = new View(main);
            boolean active = i == index;
            dot.setBackground(Ui.round(active ? accent : (dark ? 0xFF39414E : 0xFFD7DCE5), 3, main));
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(Ui.dp(main, active ? 14 : 6), Ui.dp(main, 6));
            if (i < STEPS.length - 1) dp.rightMargin = Ui.dp(main, 4);
            dots.addView(dot, dp);
        }
        LinearLayout.LayoutParams dtp = Ui.fill();
        dtp.topMargin = Ui.dp(main, 12);
        card.addView(dots, dtp);

        LinearLayout buttons = Ui.hbox(main);
        TextView next = Ui.button(main, index == STEPS.length - 1 ? "开始使用" : "下一步", true);
        next.setOnClickListener(v -> {
            if (index + 1 >= STEPS.length) {
                VezfimPrefs.setTutorialDone(main, true);
                dismiss(main);
            } else {
                show(main, index + 1);
            }
        });
        buttons.addView(next, Ui.weight());
        if (index + 1 < STEPS.length) {
            TextView go = Ui.quietButton(main, "查看对应页面");
            go.setOnClickListener(v -> {
                VezfimPrefs.setTutorialDone(main, true);
                dismiss(main);
                main.select(jumpTarget(index));
            });
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, -2);
            gp.leftMargin = Ui.dp(main, 8);
            buttons.addView(go, gp);
        }
        LinearLayout.LayoutParams butp = Ui.fill();
        butp.topMargin = Ui.dp(main, 12);
        card.addView(buttons, butp);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        cardLp.leftMargin = Ui.dp(main, 14);
        cardLp.rightMargin = Ui.dp(main, 14);
        cardLp.bottomMargin = Ui.dp(main, 70);
        cardLp.gravity = Gravity.BOTTOM;
        layer.addView(card, cardLp);

        // 点卡片外的空白处不关闭，避免误触；长按卡片可关闭
        card.setOnLongClickListener(v -> { dismiss(main); return true; });
    }

    private static int jumpTarget(int index) {
        switch (index) {
            case 0: case 1: case 2: return 1;   // 下载
            case 3: case 4: return 2;           // 虚拟机 / 首页入口
            default: return 2;
        }
    }

    public static void dismiss(MainActivity main) {
        if (main == null) return;
        FrameLayout layer = main.tipLayer();
        if (layer != null) {
            layer.removeAllViews();
            layer.setVisibility(View.GONE);
        }
        VezfimPrefs.setTutorialDone(main, true);
    }
}
