package com.vezfim.sy;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class SettingsPage extends Page {

    private interface Picker {
        void pick(String value);
    }

    private interface Toggle {
        void flip();
    }

    private interface Setter {
        void set(int value);
    }

    public SettingsPage(Activity act) {
        super(act);
    }

    @Override
    public String title() {
        return "设置";
    }

    @Override
    public View build() {
        boolean dark = dark();
        LinearLayout col = Ui.vbox(act);
        col.addView(Ui.pageTitle(act, "设置", dark));
        col.addView(Ui.pageSub(act, "外观、显示与操作偏好，改动即时保存。", dark));

        col.addView(Ui.sectionHeader(act, "外观", dark));
        col.addView(chipCard("主题", "跟随系统或其他外观", new String[]{"跟随系统", "浅色", "深色"},
                themeLabel(Prefs.theme(act)), new Picker() {
                    @Override
                    public void pick(String v) {
                        Prefs.setTheme(act, themeValue(v));
                        redraw();
                    }
                }, dark));

        col.addView(Ui.sectionHeader(act, "显示", dark));
        col.addView(chipCard("屏幕分辨率", "运行界面使用的显示尺寸", new String[]{"1280x720", "1920x1080", "2560x1440"},
                Prefs.resolution(act), new Picker() {
                    @Override
                    public void pick(String v) {
                        Prefs.setResolution(act, v);
                        redraw();
                    }
                }, dark));
        col.addView(chipCard("内存", "分配给运行实例的内存", new String[]{"1024 MB", "2048 MB", "4096 MB"},
                Prefs.memoryMb(act) + " MB", new Picker() {
                    @Override
                    public void pick(String v) {
                        Prefs.setMemoryMb(act, Integer.parseInt(v.replace(" MB", "")));
                        redraw();
                    }
                }, dark));
        col.addView(chipCard("CPU 核心", "虚拟处理器数量", new String[]{"1 核", "2 核", "4 核"},
                Prefs.cpuCores(act) + " 核", new Picker() {
                    @Override
                    public void pick(String v) {
                        Prefs.setCpuCores(act, Integer.parseInt(v.replace(" 核", "")));
                        redraw();
                    }
                }, dark));
        col.addView(chipCard("显示链路", "运行界面的输出方式", new String[]{"内置显示", "VNC", "外接显示"},
                Prefs.displayLink(act), new Picker() {
                    @Override
                    public void pick(String v) {
                        Prefs.setDisplayLink(act, v);
                        redraw();
                    }
                }, dark));

        col.addView(Ui.sectionHeader(act, "操作", dark));
        col.addView(chipCard("操作模式", "默认输入方式", new String[]{"触摸", "按键", "外接鼠标"},
                opLabel(Prefs.opMode(act)), new Picker() {
                    @Override
                    public void pick(String v) {
                        Prefs.setOpMode(act, opValue(v));
                        redraw();
                    }
                }, dark));
        col.addView(toggleCard("悬浮球", "启动后显示可拖动悬浮球，点按呼出操作栏", Prefs.ballEnabled(act),
                new Toggle() {
                    @Override
                    public void flip() {
                        Prefs.setBallEnabled(act, !Prefs.ballEnabled(act));
                        redraw();
                    }
                }, dark));
        col.addView(sliderCard("悬浮球透明度", "数值越小越通透", Prefs.ballAlpha(act), new Setter() {
            @Override
            public void set(int value) {
                Prefs.setBallAlpha(act, value);
            }
        }, dark));
        col.addView(toggleCard("增强模式", "提升渲染与滚动流畅度", Prefs.enhance(act), new Toggle() {
            @Override
            public void flip() {
                Prefs.setEnhance(act, !Prefs.enhance(act));
                redraw();
            }
        }, dark));

        col.addView(Ui.sectionHeader(act, "关于", dark));
        LinearLayout about = Ui.card(act, dark);
        about.addView(Ui.rowTitle(act, "Vezfim 0.0.2", dark));
        about.addView(Ui.rowSub(act, "镜像下载与本地管理工具。当前版本提供下载、导入、选择与运行界面演示，"
                + "未内置 QEMU、VNC 等虚拟化引擎。", dark));
        col.addView(about);
        return col;
    }

    private void redraw() {
        if (act instanceof MainActivity) {
            ((MainActivity) act).render();
        }
    }

    private String themeLabel(String v) {
        if (Prefs.THEME_LIGHT.equals(v)) {
            return "浅色";
        }
        if (Prefs.THEME_DARK.equals(v)) {
            return "深色";
        }
        return "跟随系统";
    }

    private String themeValue(String label) {
        if ("浅色".equals(label)) {
            return Prefs.THEME_LIGHT;
        }
        if ("深色".equals(label)) {
            return Prefs.THEME_DARK;
        }
        return Prefs.THEME_SYSTEM;
    }

    private String opLabel(String v) {
        if ("key".equals(v)) {
            return "按键";
        }
        if ("mouse".equals(v)) {
            return "外接鼠标";
        }
        return "触摸";
    }

    private String opValue(String label) {
        if ("按键".equals(label)) {
            return "key";
        }
        if ("外接鼠标".equals(label)) {
            return "mouse";
        }
        return "touch";
    }

    private View chipCard(String title, String sub, String[] options, String current,
                          final Picker picker, boolean dark) {
        LinearLayout card = Ui.card(act, dark);
        card.addView(Ui.rowTitle(act, title, dark));
        card.addView(Ui.rowSub(act, sub, dark));
        LinearLayout row = Ui.hbox(act);
        LinearLayout.LayoutParams rlp = Ui.fill();
        rlp.topMargin = Ui.dp(act, 10);
        row.setLayoutParams(rlp);
        for (int i = 0; i < options.length; i++) {
            final String o = options[i];
            boolean on = o.equals(current);
            TextView t = Ui.text(act, o, 11.5f, on ? Ui.ACCENT : Theme.sub(act));
            t.setTypeface(Typeface.DEFAULT, on ? Typeface.BOLD : Typeface.NORMAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(act, 11), Ui.dp(act, 7), Ui.dp(act, 11), Ui.dp(act, 7));
            if (on) {
                t.setBackground(Ui.round(Theme.soft(act), Ui.dp(act, 10)));
            } else {
                t.setBackground(Ui.roundStroke(dark ? Ui.CARD_DARK : Ui.CARD_LIGHT, Ui.dp(act, 10),
                        dark ? Ui.STROKE_DARK : Ui.STROKE_LIGHT, 1));
            }
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    picker.pick(o);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(act, 6);
            row.addView(t, lp);
        }
        card.addView(row);
        return card;
    }

    private View toggleCard(String title, String sub, boolean on, final Toggle toggle, boolean dark) {
        LinearLayout card = Ui.card(act, dark);
        LinearLayout row = Ui.hbox(act);
        LinearLayout left = Ui.vbox(act);
        left.setLayoutParams(Ui.weight(1f));
        left.addView(Ui.rowTitle(act, title, dark));
        left.addView(Ui.rowSub(act, sub, dark));
        row.addView(left);
        row.addView(Ui.pill(act, on ? "已开启" : "已关闭", on ? Ui.OK : Theme.sub(act),
                on ? (dark ? 0xFF16281F : 0xFFE7F6EF) : (dark ? Ui.SOFT_DARK : Ui.SOFT_LIGHT)));
        card.addView(row);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggle.flip();
            }
        });
        return card;
    }

    private View sliderCard(String title, String sub, int value, final Setter setter, boolean dark) {
        LinearLayout card = Ui.card(act, dark);
        LinearLayout head = Ui.hbox(act);
        LinearLayout left = Ui.vbox(act);
        left.setLayoutParams(Ui.weight(1f));
        left.addView(Ui.rowTitle(act, title, dark));
        left.addView(Ui.rowSub(act, sub, dark));
        head.addView(left);
        final TextView val = Ui.text(act, String.valueOf(value), 11.5f, Theme.sub(act));
        head.addView(val);
        card.addView(head);

        SeekBar bar = new SeekBar(act);
        bar.setMax(155);
        bar.setProgress(Math.max(0, Math.min(155, value - 100)));
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.topMargin = Ui.dp(act, 6);
        bar.setLayoutParams(lp);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                val.setText(String.valueOf(100 + progress));
                if (fromUser) {
                    setter.set(100 + progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        card.addView(bar);
        return card;
    }
}