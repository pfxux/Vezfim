package com.vezfim.sy;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final String[] TABS = {"下载", "启动", "设置"};

    private LinearLayout root;
    private Page[] pages;
    private int index;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        pages = new Page[]{new DownloadPage(this), new BootPage(this), new SettingsPage(this)};
        index = 0;
        root = Ui.vbox(this);
        setContentView(root);
        render();
    }

    public void select(int i) {
        if (i < 0 || i >= pages.length) {
            return;
        }
        index = i;
        render();
    }

    public int current() {
        return index;
    }

    public void toggleTheme() {
        boolean dark = Theme.dark(this);
        Prefs.setTheme(this, dark ? Prefs.THEME_LIGHT : Prefs.THEME_DARK);
        render();
    }

    public void render() {
        boolean dark = Theme.dark(this);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        }
        root.setBackgroundColor(Theme.bg(this));
        root.removeAllViews();
        root.addView(header(dark));

        ScrollView sc = new ScrollView(this);
        sc.setFillViewport(true);
        sc.setClipToPadding(false);
        sc.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        FrameLayout host = new FrameLayout(this);
        int pad = Ui.dp(this, 16);
        host.setPadding(pad, Ui.dp(this, 2), pad, Ui.dp(this, 20));
        host.addView(pages[index].build(), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        sc.addView(host);
        root.addView(sc);

        root.addView(navBar(dark));
        pages[index].onShow();
    }

    private View header(boolean dark) {
        LinearLayout bar = Ui.hbox(this);
        bar.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 10));

        LinearLayout box = Ui.vbox(this);
        box.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout line = Ui.hbox(this);
        TextView name = Ui.text(this, "Vezfim", 20f, Theme.text(this));
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        line.addView(name);
        TextView badge = Ui.pill(this, "v0.0.2", Ui.ACCENT, dark ? Ui.SOFT_DARK : Ui.SOFT_LIGHT);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bl.leftMargin = Ui.dp(this, 8);
        line.addView(badge, bl);
        box.addView(line);
        box.addView(Ui.meta(this, "镜像下载 · 本地管理 · 快速启动", dark));
        bar.addView(box);

        TextView theme = Ui.ghostButton(this, dark ? "浅色" : "深色", dark);
        theme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleTheme();
            }
        });
        bar.addView(theme);
        return bar;
    }

    private View navBar(boolean dark) {
        LinearLayout bar = Ui.hbox(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 12));
        bar.setBackgroundColor(dark ? Ui.NAV_DARK : Ui.NAV_LIGHT);
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            boolean active = i == index;
            TextView t = Ui.text(this, TABS[i], 12.5f, active ? Ui.ACCENT : Theme.sub(this));
            t.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            if (active) {
                t.setBackground(Ui.round(Theme.soft(this), Ui.dp(this, 12)));
            }
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    select(idx);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
            bar.addView(t, lp);
        }
        return bar;
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        for (int i = 0; i < pages.length; i++) {
            if (pages[i] instanceof BootPage) {
                ((BootPage) pages[i]).onResult(request, result, data);
            }
        }
    }
}