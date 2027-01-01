package com.vezfim.sy;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private String[] tabs = {"下载", "本地镜像", "设置"};
    private String[] marks = {"↓", "▣", "⚙"};
    private Page[] pages;
    private int index = 0;
    private LinearLayout root;
    private LinearLayout contentHost;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getIntent() != null) index = Math.max(0, Math.min(2, getIntent().getIntExtra("tab", 0)));
        if (savedInstanceState != null) index = savedInstanceState.getInt("tab", index);
        pages = new Page[]{new DownloadPage(this), new BootPage(this), new SettingsPage(this)};
        root = Ui.vbox(this);
        root.setBackgroundColor(Ui.BG_LIGHT);
        setContentView(root);
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tab", index);
    }

    public void render() {
        if (pages != null && index >= 0 && index < pages.length) pages[index].onHide();
        boolean dark = Theme.dark(this);
        Window w = getWindow();
        w.setStatusBarColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        w.setNavigationBarColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        w.getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        root.setBackgroundColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        root.removeAllViews();
        root.addView(header(dark));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        contentHost = Ui.vbox(this);
        contentHost.setPadding(Ui.dp(this, 18), Ui.dp(this, 6), Ui.dp(this, 18), Ui.dp(this, 20));
        contentHost.addView(pages[index].build());
        scroll.addView(contentHost);
        root.addView(scroll);
        root.addView(navBar(dark));
        pages[index].onShow();
    }

    private View header(boolean dark) {
        LinearLayout row = Ui.hbox(this);
        row.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 12));
        LinearLayout left = Ui.vbox(this);
        left.setLayoutParams(Ui.weight());
        LinearLayout brand = Ui.hbox(this);
        TextView logo = Ui.text(this, "V", 20, Color.WHITE);
        logo.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(Ui.round(Ui.ACCENT, 12, this));
        logo.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        brand.addView(logo);
        TextView name = Ui.text(this, "Vezfim", 21, dark ? Ui.TEXT_DARK : Ui.TEXT_LIGHT);
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-2, -2);
        np.leftMargin = Ui.dp(this, 10);
        brand.addView(name, np);
        left.addView(brand);
        TextView sub = Ui.text(this, "镜像下载与本地管理", 11, dark ? Ui.SUB_DARK : Ui.SUB_LIGHT);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
        sp.topMargin = Ui.dp(this, 4);
        left.addView(sub, sp);
        row.addView(left);
        TextView version = Ui.pill(this, "0.1.0", Ui.ACCENT, Ui.soft(this));
        row.addView(version);
        TextView theme = Ui.quietButton(this, dark ? "☀" : "☾");
        theme.setOnClickListener(v -> {
            Prefs.set(this, Prefs.KEY_THEME, dark ? "light" : "dark");
            render();
        });
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.leftMargin = Ui.dp(this, 8);
        row.addView(theme, tp);
        return row;
    }

    private View navBar(boolean dark) {
        LinearLayout wrap = Ui.vbox(this);
        android.view.View line = new android.view.View(this);
        line.setBackgroundColor(Ui.divider(this));
        line.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 0.5f))));
        wrap.addView(line);
        LinearLayout nav = Ui.hbox(this);
        nav.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 12));
        nav.setBackgroundColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        for (int i = 0; i < tabs.length; i++) {
            final int pos = i;
            boolean selected = i == index;
            LinearLayout item = Ui.vbox(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(Ui.dp(this, 6), Ui.dp(this, 5), Ui.dp(this, 6), Ui.dp(this, 5));
            if (selected) item.setBackground(Ui.round(Ui.soft(this), 15, this));
            TextView mark = Ui.text(this, marks[i], 18, selected ? Ui.ACCENT : (dark ? Ui.SUB_DARK : Ui.SUB_LIGHT));
            mark.setGravity(Gravity.CENTER);
            item.addView(mark);
            TextView label = Ui.text(this, tabs[i], 11, selected ? Ui.ACCENT : (dark ? Ui.SUB_DARK : Ui.SUB_LIGHT));
            label.setTypeface(Typeface.DEFAULT, selected ? Typeface.BOLD : Typeface.NORMAL);
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = Ui.dp(this, 2);
            item.addView(label, lp);
            item.setOnClickListener(v -> select(pos));
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
        wrap.addView(nav);
        return wrap;
    }

    public void select(int pos) {
        if (pos < 0 || pos >= pages.length || pos == index) return;
        pages[index].onHide();
        index = pos;
        render();
    }

    @Override
    protected void onDestroy() {
        if (pages != null && index >= 0 && index < pages.length) pages[index].onHide();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (index != 0) select(0);
        else super.onBackPressed();
    }

    public void openLocalImages() { select(1); }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        for (Page page : pages) {
            if (page instanceof BootPage) ((BootPage) page).onResult(requestCode, resultCode, data);
        }
    }
}
