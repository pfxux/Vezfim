package com.vezfim.sy;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 萌新教程：用最直白的话讲清楚 Vezfim 怎么用。 */
public class GuidePage extends Page {
    public GuidePage(Activity act) { super(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        LinearLayout hero = Ui.vbox(act);
        hero.setPadding(Ui.dp(act, 18), Ui.dp(act, 18), Ui.dp(act, 18), Ui.dp(act, 18));
        hero.setBackground(Ui.round(Ui.ACCENT, 18, act));
        LinearLayout.LayoutParams hp = Ui.fill();
        hp.bottomMargin = Ui.dp(act, 12);
        hero.setLayoutParams(hp);
        TextView h = Ui.text(act, "新手教程 · 3 分钟学会", 19, android.graphics.Color.WHITE);
        h.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        hero.addView(h);
        TextView hs = Ui.text(act, "Vezfim 就是装在手机里的「电脑模拟器」。不用 Root，也不用懂命令行，照着 1-2-3 步点就行。", 13, 0xFFDCE6FF);
        hs.setLineSpacing(Ui.dp(act, 2), 1f);
        LinearLayout.LayoutParams hsp = new LinearLayout.LayoutParams(-1, -2);
        hsp.topMargin = Ui.dp(act, 8);
        hero.addView(hs, hsp);
        root.addView(hero);

        root.addView(stepCard(1, IconView.ROM, "先搞懂：Vezfim 能干什么？",
                "它可以运行三种「系统」：\n"
                + "• Linux（Alpine、Debian、Ubuntu）—— 最轻，推荐新手先玩这个\n"
                + "• Android x86 —— 在手机里再开一个安卓桌面\n"
                + "• Windows —— 可以下载官方 ISO 试着装（手机会比较烫、比较慢）\n\n"
                + "你只需要准备一个「镜像文件」，剩下的交给 Vezfim。"));

        root.addView(engineCard());

        root.addView(stepCard(2, IconView.DOWNLOAD, "第一步：准备系统镜像",
                "镜像就是系统的「安装盘」，有两种来源：\n\n"
                + "① 让 Vezfim 帮你下：点底部「下载」，选 Alpine Linux（只有 64 MB，最快），点「下载」。\n"
                + "② 用你自己的文件：把 .iso / .img / .qcow2 / .tar.gz 放到手机里，在「下载」页点「导入本地镜像」。\n\n"
                + "小提示：第一次用，强烈建议先下 Alpine，几十秒就能下完。"));

        root.addView(stepCard(3, IconView.VM, "第二步：创建虚拟机",
                "镜像准备好后，点底部「虚拟机」，再点最大的按钮「一键创建（推荐）」。\n\n"
                + "Vezfim 会自动做三件事：\n"
                + "• 认出这是光盘镜像（.iso/.img）还是压缩包（.tar.gz）\n"
                + "• 自动选择 QEMU 或 proot 引擎\n"
                + "• 根据你手机的内存和 CPU，自动分配最合适的配置\n\n"
                + "你只要点一下确认，就创建好了。"));

        root.addView(stepCard(4, IconView.PLAY, "第三步：开机并操作",
                "回到「虚拟机」列表，点实例上的「开机」。\n\n"
                + "• 会先看到一个只有底部进度条的启动页，进度走完就进入画面\n"
                + "• QEMU 虚拟机会自动打开内置画面：手指点一下 = 鼠标左键，滑动 = 移动鼠标\n"
                + "• 想打字：点画面上方的「键盘」按钮，输入文字发送\n"
                + "• proot 虚拟机在后台运行，可在「运行日志」或悬浮窗里查看状态\n\n"
                + "关机：在画面工具栏点「停止」，或在列表里点「管理 → 停止引擎」。"));

        root.addView(stepCard(5, IconView.SNAPSHOT, "进阶功能（了解即可）",
                "• 快照：给虚拟机「存档」，玩坏了可以一键读档（仅 proot 实例）\n"
                + "• 设备映射：决定虚拟机里的摄像头、定位、Wi-Fi 等用真实数据还是虚拟数据\n"
                + "• ADB 直连：让电脑通过 ADB 连接虚拟机里的系统\n"
                + "• 共享目录：把手机里的文件夹挂进虚拟机\n"
                + "• 刷机与 OTA：给 RootFS 打补丁、装 Magisk 等（高级功能，新手可先不管）\n"
                + "• 悬浮窗：把虚拟机控制按钮悬浮在别的应用上面"));

        root.addView(stepCard(6, IconView.BULB, "常见问题（遇到问题先看这里）",
                "问：点开机后提示「启动失败」？\n"
                + "答：先去「设置 → 运行日志」看最后几行。最常见原因是镜像没下完整，或者手机剩余空间不足。\n\n"
                + "问：QEMU 开机一直黑屏/很卡？\n"
                + "答：QEMU 是纯软件模拟，比真机慢很多，第一次启动系统要等 1~3 分钟很正常；给虚拟机少分点内存、用 Alpine 这类轻量系统会顺畅很多。\n\n"
                + "问：proot 和 QEMU 到底选哪个？\n"
                + "答：不用选，Vezfim 会按你的文件自动判断。\n\n"
                + "问：下载很慢或失败？\n"
                + "答：换条线路重试，或打开「设置 → 仅 Wi-Fi 下载」避免流量不够。"));

        TextView done = Ui.button(act, "我知道啦，开始使用", true);
        done.setOnClickListener(v -> {
            VezfimPrefs.setTutorialDone(act, true);
            closeSub();
        });
        LinearLayout.LayoutParams dp = Ui.fill();
        dp.topMargin = Ui.dp(act, 6);
        dp.bottomMargin = Ui.dp(act, 8);
        root.addView(done, dp);
        TextView hint = Ui.text(act, "之后随时可以在「首页 → 重新看教程」再次打开", 11, Ui.subColor(act));
        hint.setGravity(Gravity.CENTER);
        root.addView(hint);
        return root;
    }

    private View engineCard() {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.sectionHeader(act, "两种启动引擎，自动帮你选", dark()));
        card.addView(compareRow("QEMU 引擎", "像一台完整电脑", "运行 .iso / .img / .qcow2 / .raw，能装系统、能进桌面；速度慢一些，占用大一些。", Ui.ACCENT));
        card.addView(divider());
        card.addView(compareRow("proot 引擎", "像轻量容器", "运行 .tar.gz / .tar RootFS，启动快、省内存，适合跑 Linux 命令行和小工具。", Ui.OK));
        TextView note = Ui.text(act, "不知道怎么选？不用管，创建时 Vezfim 会自动识别文件类型并选择引擎。", 11, Ui.subColor(act));
        note.setLineSpacing(Ui.dp(act, 2), 1f);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = Ui.dp(act, 10);
        card.addView(note, p);
        return card;
    }

    private View compareRow(String name, String tag, String desc, int color) {
        LinearLayout box = Ui.vbox(act);
        LinearLayout head = Ui.hbox(act);
        TextView n = Ui.text(act, name, 14, Ui.textColor(act));
        n.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        head.addView(n);
        TextView t = Ui.pill(act, tag, color, Ui.soft(act));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.leftMargin = Ui.dp(act, 8);
        head.addView(t, tp);
        box.addView(head);
        TextView d = Ui.rowSub(act, desc, dark());
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-1, -2);
        dp.topMargin = Ui.dp(act, 5);
        box.addView(d, dp);
        return box;
    }

    private View divider() {
        View v = new View(act);
        v.setBackgroundColor(Ui.divider(act));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 1);
        p.topMargin = Ui.dp(act, 10);
        p.bottomMargin = Ui.dp(act, 10);
        v.setLayoutParams(p);
        return v;
    }

    private View stepCard(int index, int iconKind, String title, String body) {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        LinearLayout badge = Ui.hbox(act);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(Ui.soft(act), 11, act));
        IconView iv = new IconView(act, iconKind, Ui.ACCENT);
        badge.addView(iv, new LinearLayout.LayoutParams(Ui.dp(act, 20), Ui.dp(act, 20)));
        head.addView(badge, new LinearLayout.LayoutParams(Ui.dp(act, 38), Ui.dp(act, 38)));
        LinearLayout titleBox = Ui.vbox(act);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.leftMargin = Ui.dp(act, 11);
        titleBox.addView(Ui.text(act, "第 " + index + " 步", 11, Ui.ACCENT));
        titleBox.addView(Ui.rowTitle(act, title, dark()));
        head.addView(titleBox, tp);
        card.addView(head);
        TextView content = Ui.text(act, body, 12, Ui.subColor(act));
        content.setLineSpacing(Ui.dp(act, 3), 1f);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = Ui.dp(act, 11);
        card.addView(content, cp);
        return card;
    }

    @Override public String title() { return "新手教程"; }
}
