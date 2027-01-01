package com.vezfim.sy;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String[] TABS = {"首页", "下载", "虚拟机", "映射", "设置"};
    private static final int[] ICONS = {IconView.HOME, IconView.DOWNLOAD, IconView.VM, IconView.MAPPING, IconView.SETTINGS};
    private Page[] pages;
    private Page subPage;
    private int index = 0;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getIntent() != null) index = Math.max(0, Math.min(TABS.length - 1, getIntent().getIntExtra("tab", 0)));
        if (savedInstanceState != null) index = savedInstanceState.getInt("tab", index);
        pages = new Page[]{new HomePage(this), new DownloadPage(this), new VmPage(this), new MappingPage(this), new SettingsPage(this)};
        root = Ui.vbox(this);
        root.setBackgroundColor(Ui.BG_LIGHT);
        setContentView(root);
        render();
        String vm = getIntent() == null ? null : getIntent().getStringExtra("vm");
        if (vm != null) VezfimPrefs.setActiveVm(this, vm);
        if (!VezfimPrefs.tutorialDone(this)) {
            openSub(new GuidePage(this));
        }
    }

    /** 设备映射等高级功能真正用到时，再向用户申请对应权限。 */
    public void requestDevicePermissions() {
        if (android.os.Build.VERSION.SDK_INT < 23) return;
        java.util.List<String> missing = new java.util.ArrayList<>();
        String[] need = {
                "android.permission.CAMERA",
                "android.permission.RECORD_AUDIO",
                "android.permission.ACCESS_FINE_LOCATION"
        };
        for (String p : need) {
            if (checkSelfPermission(p) != 0) missing.add(p);
        }
        if (!missing.isEmpty()) {
            try { requestPermissions(missing.toArray(new String[0]), 302); } catch (Exception ignored) {}
        }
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
        if (subPage != null) root.addView(header(dark));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout contentHost = Ui.vbox(this);
        int top = subPage != null ? Ui.dp(this, 2) : Ui.dp(this, 14);
        contentHost.setPadding(Ui.dp(this, 16), top, Ui.dp(this, 16), Ui.dp(this, 18));
        contentHost.addView(subPage != null ? subPage.build() : pages[index].build());
        scroll.addView(contentHost);
        root.addView(scroll);
        root.addView(navBar(dark));
        if (subPage != null) subPage.onShow(); else pages[index].onShow();
    }

    private View header(boolean dark) {
        LinearLayout row = Ui.hbox(this);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 6));
        LinearLayout back = Ui.hbox(this);
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        back.setBackground(Ui.round(Ui.soft(this), 10, this));
        back.addView(icon(IconView.BACK, Ui.ACCENT, 19));
        back.setOnClickListener(v -> closeSub());
        row.addView(back);
        TextView title = Ui.text(this, subPage != null ? subPage.title() : "", 17, dark ? Ui.TEXT_DARK : Ui.TEXT_LIGHT);
        title.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.leftMargin = Ui.dp(this, 10);
        row.addView(title, tp);
        LinearLayout theme = Ui.hbox(this);
        theme.setGravity(Gravity.CENTER);
        theme.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        theme.setBackground(Ui.roundStroke(Ui.cardColor(this), 10, Ui.stroke(this), this));
        theme.addView(icon(dark ? IconView.SUN : IconView.MOON, dark ? Ui.SUB_DARK : Ui.SUB_LIGHT, 18));
        theme.setOnClickListener(v -> {
            Prefs.set(this, Prefs.KEY_THEME, dark ? "light" : "dark");
            render();
        });
        row.addView(theme);
        return row;
    }

    private IconView icon(int kind, int color, int sizeDp) {
        IconView iv = new IconView(this, kind, color);
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, sizeDp), Ui.dp(this, sizeDp)));
        return iv;
    }

    private View navBar(boolean dark) {
        LinearLayout wrap = Ui.vbox(this);
        View line = new View(this);
        line.setBackgroundColor(Ui.divider(this));
        line.setLayoutParams(new LinearLayout.LayoutParams(-1, 1));
        wrap.addView(line);
        LinearLayout nav = Ui.hbox(this);
        nav.setPadding(Ui.dp(this, 6), Ui.dp(this, 5), Ui.dp(this, 6), Ui.dp(this, 6));
        nav.setBackgroundColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        for (int i = 0; i < TABS.length; i++) {
            final int pos = i;
            boolean selected = subPage == null && i == index;
            int color = selected ? Ui.ACCENT : (dark ? Ui.SUB_DARK : Ui.SUB_LIGHT);
            LinearLayout item = Ui.vbox(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(Ui.dp(this, 2), Ui.dp(this, 5), Ui.dp(this, 2), Ui.dp(this, 5));
            if (selected) item.setBackground(Ui.round(Ui.soft(this), 11, this));
            item.addView(icon(ICONS[i], color, 19));
            TextView label = Ui.text(this, TABS[i], 10, color);
            label.setTypeface(android.graphics.Typeface.DEFAULT, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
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

    public void openSub(Page p) {
        subPage = p;
        render();
    }

    public void closeSub() {
        if (subPage instanceof GuidePage) VezfimPrefs.setTutorialDone(this, true);
        subPage = null;
        render();
    }

    public void select(int pos) {
        if (pos < 0 || pos >= pages.length) return;
        subPage = null;
        if (pos == index) { render(); return; }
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
        if (subPage != null) closeSub();
        else if (index != 0) select(0);
        else super.onBackPressed();
    }

    /** 兼容旧入口：打开「我的虚拟机」页。 */
    public void openLocalImages() { select(2); }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Page active = subPage != null ? subPage : (pages != null ? pages[index] : null);
        if (active instanceof VmPage) ((VmPage) active).onResult(requestCode, resultCode, data);
        else if (active instanceof DownloadPage) ((DownloadPage) active).onResult(requestCode, resultCode, data);
        else if (active instanceof FlashPage) ((FlashPage) active).onResult(requestCode, resultCode, data);
        else if (active instanceof SettingsPage) ((SettingsPage) active).onResult(requestCode, resultCode, data);
    }
}
