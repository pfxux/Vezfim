package com.vezfim.sy;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {
    public static final int ACCENT = Color.parseColor("#3568E8");
    public static final int ACCENT_2 = Color.parseColor("#6C8FF5");
    public static final int BG_LIGHT = Color.parseColor("#F4F6FA");
    public static final int BG_DARK = Color.parseColor("#0C0F14");
    public static final int CARD_DARK = Color.parseColor("#171C24");
    public static final int TEXT_LIGHT = Color.parseColor("#121722");
    public static final int TEXT_DARK = Color.parseColor("#F2F5FA");
    public static final int SUB_LIGHT = Color.parseColor("#697386");
    public static final int SUB_DARK = Color.parseColor("#99A4B5");
    public static final int SOFT_LIGHT = Color.parseColor("#E9EFFF");
    public static final int SOFT_DARK = Color.parseColor("#1D2942");
    public static final int STROKE_LIGHT = Color.parseColor("#E4E8F0");
    public static final int STROKE_DARK = Color.parseColor("#29313D");
    public static final int DIVIDER_LIGHT = Color.parseColor("#EDF0F5");
    public static final int DIVIDER_DARK = Color.parseColor("#252D38");
    public static final int OK = Color.parseColor("#159A6E");
    public static final int WARN = Color.parseColor("#C88712");
    public static final int DANGER = Color.parseColor("#D94B45");

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static int textColor(Context c) { return Theme.dark(c) ? TEXT_DARK : TEXT_LIGHT; }
    public static int subColor(Context c) { return Theme.dark(c) ? SUB_DARK : SUB_LIGHT; }
    public static int soft(Context c) { return Theme.dark(c) ? SOFT_DARK : SOFT_LIGHT; }
    public static int stroke(Context c) { return Theme.dark(c) ? STROKE_DARK : STROKE_LIGHT; }
    public static int divider(Context c) { return Theme.dark(c) ? DIVIDER_DARK : DIVIDER_LIGHT; }
    public static int cardColor(Context c) { return Theme.dark(c) ? CARD_DARK : Color.WHITE; }

    public static GradientDrawable round(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable roundStroke(int color, float radiusDp, int stroke, Context c) {
        GradientDrawable d = round(color, radiusDp, c);
        if (stroke != 0) d.setStroke(Math.max(1, dp(c, 1)), stroke);
        return d;
    }

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static TextView text(Context c, String value, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView title(Context c, String value) {
        TextView t = text(c, value, 24, textColor(c));
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setLetterSpacing(-0.025f);
        return t;
    }

    public static TextView pageTitle(Context c, String value, boolean dark) {
        return text(c, value, 22, dark ? TEXT_DARK : TEXT_LIGHT);
    }

    public static TextView pageSub(Context c, String value, boolean dark) {
        TextView t = text(c, value, 13, dark ? SUB_DARK : SUB_LIGHT);
        t.setLineSpacing(dp(c, 3), 1f);
        return t;
    }

    public static TextView rowTitle(Context c, String value, boolean dark) {
        TextView t = text(c, value, 15, dark ? TEXT_DARK : TEXT_LIGHT);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    public static TextView rowSub(Context c, String value, boolean dark) {
        TextView t = text(c, value, 12, dark ? SUB_DARK : SUB_LIGHT);
        t.setLineSpacing(dp(c, 2), 1f);
        return t;
    }

    public static TextView sectionHeader(Context c, String value, boolean dark) {
        TextView t = text(c, value, 12, dark ? SUB_DARK : SUB_LIGHT);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setLetterSpacing(0.06f);
        t.setPadding(dp(c, 2), dp(c, 12), dp(c, 2), dp(c, 8));
        return t;
    }

    public static TextView pill(Context c, String value, int fg, int bg) {
        TextView t = text(c, value, 11, fg);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 9), dp(c, 5), dp(c, 9), dp(c, 5));
        t.setBackground(round(bg, 9, c));
        return t;
    }

    public static TextView button(Context c, String value, boolean primary) {
        int bg = primary ? ACCENT : soft(c);
        int fg = primary ? Color.WHITE : ACCENT;
        TextView t = text(c, value, 13, fg);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
        t.setBackground(round(bg, 12, c));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView quietButton(Context c, String value) {
        TextView t = text(c, value, 12, subColor(c));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8));
        t.setBackground(roundStroke(cardColor(c), 11, stroke(c), c));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView dangerButton(Context c, String value) {
        TextView t = text(c, value, 12, DANGER);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
        t.setBackground(round(Theme.dark(c) ? Color.parseColor("#321D20") : Color.parseColor("#FCECEB"), 11, c));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static LinearLayout card(Context c, boolean dark) {
        LinearLayout l = vbox(c);
        l.setPadding(dp(c, 16), dp(c, 15), dp(c, 16), dp(c, 15));
        l.setBackground(roundStroke(dark ? CARD_DARK : Color.WHITE, 18, dark ? STROKE_DARK : STROKE_LIGHT, c));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(c, 12);
        l.setLayoutParams(p);
        return l;
    }

    public static LinearLayout.LayoutParams fill() { return new LinearLayout.LayoutParams(-1, -2); }
    public static LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, -2, 1); }

    public static String humanSize(long bytes) {
        if (bytes < 0) return "未知";
        if (bytes < 1024) return bytes + " B";
        double v = bytes;
        String[] units = {"KB", "MB", "GB", "TB"};
        int u = -1;
        do { v /= 1024.0; u++; } while (v >= 1024 && u < units.length - 1);
        return String.format(java.util.Locale.CHINA, v >= 10 ? "%.0f %s" : "%.1f %s", v, units[u]);
    }

    public static String humanSpeed(long bps) { return bps <= 0 ? "0 KB/s" : humanSize(bps) + "/s"; }
}
