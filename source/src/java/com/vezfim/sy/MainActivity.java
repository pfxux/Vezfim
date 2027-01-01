package com.vezfim.sy;

import android.app.Activity;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String[] TABS = {"首页", "下载", "虚拟机", "映射", "设置"};
    private static final int[] ICONS = {IconView.HOME, IconView.DOWNLOAD, IconView.VM, IconView.MAPPING, IconView.SETTINGS};
    private static final int LAST_CLIP_MAX = 64 * 1024;

    private Page[] pages;
    private Page subPage;
    private int index = 0;
    private FrameLayout rootWrap;
    private LinearLayout contentRoot;
    private FrameLayout tipLayer;
    private boolean locked;
    private boolean clipboardAsked;
    private String lastClipboard = "";
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getIntent() != null) index = Math.max(0, Math.min(TABS.length - 1, getIntent().getIntExtra("tab", 0)));
        if (savedInstanceState != null) index = savedInstanceState.getInt("tab", index);
        pages = new Page[]{new HomePage(this), new DownloadPage(this), new VmPage(this), new MappingPage(this), new SettingsPage(this)};
        locked = VezfimPrefs.lockEnabled(this);
        rootWrap = new FrameLayout(this);
        contentRoot = Ui.vbox(this);
        rootWrap.addView(contentRoot, new FrameLayout.LayoutParams(-1, -1));
        tipLayer = new FrameLayout(this);
        tipLayer.setVisibility(View.GONE);
        rootWrap.addView(tipLayer, new FrameLayout.LayoutParams(-1, -1));
        setContentView(rootWrap);
        contentRoot.setBackgroundColor(Ui.BG_LIGHT);
        render();
        String vm = getIntent() == null ? null : getIntent().getStringExtra("vm");
        if (vm != null) VezfimPrefs.setActiveVm(this, vm);
        if (!VezfimPrefs.tutorialDone(this)) {
            // 悬浮提示：稍等界面渲染完成后浮现
            ui.postDelayed(() -> { if (!locked && !isFinishing()) FloatingTips.show(this); }, 600);
        }
    }

    /** 悬浮提示层（FloatingTips 用）。 */
    public FrameLayout tipLayer() { return tipLayer; }

    public void showFloatingTips() { FloatingTips.show(this, 0); }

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

    // ================= 应用锁（独家功能） =================

    private View lockView(boolean dark) {
        LinearLayout screen = Ui.vbox(this);
        screen.setGravity(Gravity.CENTER);
        screen.setBackgroundColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        LinearLayout card = Ui.vbox(this);
        card.setPadding(Ui.dp(this, 26), Ui.dp(this, 26), Ui.dp(this, 26), Ui.dp(this, 26));
        card.setBackground(Ui.roundStroke(Ui.cardColor(this), 20, Ui.stroke(this), this));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(Ui.dp(this, 280), -2);
        card.setLayoutParams(cp);
        LinearLayout badge = Ui.iconBadge(this, IconView.LOCK, Ui.accent(this), Ui.tintSoft(Ui.accent(this), dark), 52, 22);
        badge.setGravity(Gravity.CENTER);
        card.addView(badge, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.gravity = Gravity.CENTER_HORIZONTAL;
        bp.topMargin = Ui.dp(this, 12);
        card.addView(titleText(), bp);
        TextView hint = Ui.text(this, "输入 4 位数字解锁 Vezfim", 12, Ui.subColor(this));
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp = Ui.fill();
        hp.topMargin = Ui.dp(this, 6);
        card.addView(hint, hp);
        TextView dots = Ui.text(this, "◇ ◇ ◇ ◇", 20, Ui.accent(this));
        dots.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dtp = Ui.fill();
        dtp.topMargin = Ui.dp(this, 16);
        card.addView(dots, dtp);
        EditText[] inputBox = new EditText[1];
        TextView state = Ui.text(this, "", 12, Ui.DANGER);
        state.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = Ui.fill();
        sp.topMargin = Ui.dp(this, 8);
        card.addView(state, sp);
        TextView unlock = Ui.button(this, "解锁", true);
        unlock.setOnClickListener(v -> {
            String in = inputBox[0] == null ? "" : inputBox[0].getText().toString().trim();
            if (in.equals(VezfimPrefs.pin(this))) {
                locked = false;
                render();
            } else {
                state.setText("密码不对，再试一次");
            }
        });
        LinearLayout.LayoutParams up = Ui.fill();
        up.topMargin = Ui.dp(this, 14);
        card.addView(unlock, up);
        inputBox[0] = hiddenInput(dots, state, unlock);
        LinearLayout.LayoutParams ip = Ui.fill();
        ip.topMargin = Ui.dp(this, 10);
        card.addView(inputBox[0], ip);
        screen.addView(card);
        return screen;
    }

    private TextView titleText() {
        TextView t = Ui.text(this, "Vezfim 已锁定", 16, Ui.textColor(this));
        t.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private EditText hiddenInput(TextView dots, TextView state, TextView unlock) {
        EditText input = new EditText(this);
        input.setTextSize(16 * Theme.fontScale(this));
        input.setTextColor(Ui.textColor(this));
        input.setHint("请输入 4 位 PIN");
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setBackground(Ui.roundStroke(Ui.cardColor(this), 12, Ui.stroke(this), this));
        input.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        input.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                int n = s.length();
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 4; i++) sb.append(i < n ? "●" : "◇").append(" ");
                dots.setText(sb.toString());
                if (n == 4) {
                    if (s.toString().equals(VezfimPrefs.pin(MainActivity.this))) {
                        locked = false;
                        render();
                    } else {
                        state.setText("密码不对，再试一次");
                        input.setText("");
                    }
                }
            }
        });
        return input;
    }

    // ================= 剪贴板智能识别（独家功能） =================

    @Override
    protected void onResume() {
        super.onResume();
        if (locked) return;
        if (clipboardAsked) return;
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null || cm.getPrimaryClip() == null || cm.getPrimaryClip().getItemCount() == 0) return;
            CharSequence text = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            if (text == null) return;
            String s = text.toString().trim();
            if (s.isEmpty() || s.length() > 512 || s.equals(lastClipboard)) return;
            String lower = s.toLowerCase(java.util.Locale.US);
            boolean media = false;
            for (String ext : new String[]{".iso", ".img", ".qcow2", ".raw", ".tar.gz", ".tgz", ".tar.xz", ".tar"}) {
                if (lower.contains("://") && lower.endsWith(ext)) { media = true; break; }
            }
            if (!media) return;
            clipboardAsked = true;
            lastClipboard = s;
            promptClipboardDownload(s);
        } catch (Exception ignored) {}
    }

    private void promptClipboardDownload(String url) {
        String name = url.substring(url.lastIndexOf('/') + 1);
        if (name.isEmpty()) name = "download.img";
        final String fileName = MirrorStore.sanitize(name);
        new android.app.AlertDialog.Builder(this)
                .setTitle("发现剪贴板里有镜像链接")
                .setMessage(fileName + "\n" + url + "\n\n要下载这个镜像吗？")
                .setNegativeButton("不用了", (d, w) -> clipboardAsked = true)
                .setPositiveButton("下载", (d, w) -> DownloadManager.startUrl(this, url, fileName))
                .show();
    }

    // ================= 页面渲染 =================

    public void render() {
        if (locked) {
            boolean dark = Theme.dark(this);
            Window w = getWindow();
            w.setStatusBarColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
            contentRoot.removeAllViews();
            contentRoot.setBackgroundColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
            contentRoot.addView(lockView(dark));
            FloatingTips.dismiss(this);
            return;
        }
        if (pages != null && index >= 0 && index < pages.length) pages[index].onHide();
        boolean dark = Theme.dark(this);
        Window w = getWindow();
        w.setStatusBarColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        w.setNavigationBarColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        w.getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        contentRoot.setBackgroundColor(dark ? Ui.BG_DARK : Ui.BG_LIGHT);
        contentRoot.removeAllViews();
        if (subPage != null) contentRoot.addView(header(dark));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout contentHost = Ui.vbox(this);
        int top = subPage != null ? Ui.dp(this, 2) : Ui.dp(this, 14);
        contentHost.setPadding(Ui.dp(this, 16), top, Ui.dp(this, 16), Ui.dp(this, 18));
        contentHost.addView(subPage != null ? subPage.build() : pages[index].build());
        scroll.addView(contentHost);
        contentRoot.addView(scroll);
        contentRoot.addView(navBar(dark));
        if (subPage != null) subPage.onShow(); else pages[index].onShow();
    }

    private View header(boolean dark) {
        LinearLayout row = Ui.hbox(this);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 6));
        LinearLayout back = Ui.hbox(this);
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        back.setBackground(Ui.press(Ui.round(Ui.soft(this), 10, this)));
        back.addView(icon(IconView.BACK, Ui.accent(this), 19));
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
        theme.setBackground(Ui.press(Ui.roundStroke(Ui.cardColor(this), 10, Ui.stroke(this), this)));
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
            int color = selected ? Ui.accent(this) : (dark ? Ui.SUB_DARK : Ui.SUB_LIGHT);
            LinearLayout item = Ui.vbox(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(Ui.dp(this, 2), Ui.dp(this, 5), Ui.dp(this, 2), Ui.dp(this, 5));
            if (selected) item.setBackground(Ui.round(Ui.tintSoft(Ui.accent(this), dark), 11, this));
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
        if (locked) { super.onBackPressed(); return; }
        if (tipLayer != null && tipLayer.getVisibility() == View.VISIBLE) { FloatingTips.dismiss(this); return; }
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
        else if (active instanceof ToolboxPage) ((ToolboxPage) active).onResult(requestCode, resultCode, data);
    }
}
