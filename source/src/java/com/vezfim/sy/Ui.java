package com.vezfim.sy;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {

    public static final int BG_LIGHT = Color.parseColor("#F1F3F7");
    public static final int BG_DARK = Color.parseColor("#0E1014");
    public static final int CARD_LIGHT = Color.WHITE;
    public static final int CARD_DARK = Color.parseColor("#181B21");
    public static final int NAV_LIGHT = Color.WHITE;
    public static final int NAV_DARK = Color.parseColor("#12151A");
    public static final int TEXT_LIGHT = Color.parseColor("#13151A");
    public static final int TEXT_DARK = Color.parseColor("#F3F5F9");
    public static final int SUB_LIGHT = Color.parseColor("#69707C");
    public static final int SUB_DARK = Color.parseColor("#98A1AE");
    public static final int ACCENT = Color.parseColor("#2F6BFF");
    public static final int SOFT_LIGHT = Color.parseColor("#E9EFFF");
    public static final int SOFT_DARK = Color.parseColor("#1B2740");
    public static final int DIVIDER_LIGHT = Color.parseColor("#EBEEF3");
    public static final int DIVIDER_DARK = Color.parseColor("#252A33");
    public static final int STROKE_LIGHT = Color.parseColor("#E5E9F0");
    public static final int STROKE_DARK = Color.parseColor("#262B34");
    public static final int OK = Color.parseColor("#0FA36E");
    public static final int WARN = Color.parseColor("#C98A00");
    public static final int DANGER = Color.parseColor("#D6483C");

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    public static GradientDrawable roundStroke(int color, int radius, int strokeColor, int w) {
        GradientDrawable d = round(color, radius);
        if (w > 0) {
            d.setStroke(w, strokeColor);
        }
        return d;
    }

    public static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView pageTitle(Context c, String s, boolean dark) {
        TextView t = text(c, s, 21f, dark ? TEXT_DARK : TEXT_LIGHT);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    public static TextView pageSub(Context c, String s, boolean dark) {
        TextView t = text(c, s, 12f, dark ? SUB_DARK : SUB_LIGHT);
        t.setLineSpacing(dp(c, 3), 1f);
        return t;
    }

    public static TextView sectionHeader(Context c, String s, boolean dark) {
        TextView t = text(c, s, 11.5f, dark ? SUB_DARK : SUB_LIGHT);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setLetterSpacing(0.1f);
        t.setPadding(dp(c, 4), dp(c, 14), dp(c, 4), dp(c, 7));
        return t;
    }

    public static TextView rowTitle(Context c, String s, boolean dark) {
        TextView t = text(c, s, 15.5f, dark ? TEXT_DARK : TEXT_LIGHT);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    public static TextView rowSub(Context c, String s, boolean dark) {
        TextView t = text(c, s, 12f, dark ? SUB_DARK : SUB_LIGHT);
        t.setLineSpacing(dp(c, 2.5f), 1f);
        t.setPadding(0, dp(c, 3), 0, 0);
        return t;
    }

    public static TextView meta(Context c, String s, boolean dark) {
        TextView t = text(c, s, 11f, dark ? SUB_DARK : SUB_LIGHT);
        t.setPadding(0, dp(c, 4), 0, 0);
        return t;
    }

    public static View divider(Context c, boolean dark) {
        View v = new View(c);
        v.setBackgroundColor(dark ? DIVIDER_DARK : DIVIDER_LIGHT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f)));
        lp.topMargin = dp(c, 10);
        lp.bottomMargin = dp(c, 10);
        v.setLayoutParams(lp);
        return v;
    }

    public static TextView button(Context c, String s, int bg, int fg, int padH, int padV) {
        TextView t = text(c, s, 13.5f, fg);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, padH), dp(c, padV), dp(c, padH), dp(c, padV));
        t.setBackground(round(bg, dp(c, 11)));
        return t;
    }

    public static TextView primaryButton(Context c, String s, boolean dark) {
        TextView t = button(c, s, ACCENT, Color.WHITE, 18, 9);
        return t;
    }

    public static TextView ghostButton(Context c, String s, boolean dark) {
        TextView t = button(c, s, dark ? SOFT_DARK : SOFT_LIGHT, ACCENT, 16, 8);
        return t;
    }

    public static TextView dangerButton(Context c, String s, boolean dark) {
        TextView t = text(c, s, 13.5f, DANGER);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8));
        t.setBackground(round(dark ? Color.parseColor("#2A1C1B") : Color.parseColor("#FCECEA"), dp(c, 11)));
        return t;
    }

    public static TextView pill(Context c, String s, int fg, int bg) {
        TextView t = text(c, s, 10.5f, fg);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 8), dp(c, 3), dp(c, 8), dp(c, 3));
        t.setBackground(round(bg, dp(c, 8)));
        return t;
    }

    public static LinearLayout card(Context c, boolean dark) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, 15), dp(c, 14), dp(c, 15), dp(c, 14));
        l.setBackground(roundStroke(dark ? CARD_DARK : CARD_LIGHT, dp(c, 18),
                1, dark ? STROKE_DARK : STROKE_LIGHT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, 11);
        l.setLayoutParams(lp);
        return l;
    }

    public static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams fill() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, w);
    }

    public static View spacer(Context c, float h) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, h)));
        return v;
    }

    public static String humanSize(long bytes) {
        if (bytes < 0) {
            return "未知";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return trim(kb) + " KB";
        }
        double mb = kb / 1024.0;
        if (mb < 1024) {
            return trim(mb) + " MB";
        }
        return trim(mb / 1024.0) + " GB";
    }

    public static String humanSpeed(long bps) {
        if (bps <= 0) {
            return "0 KB/s";
        }
        return humanSize(bps) + "/s";
    }

    private static String trim(double v) {
        if (v >= 100) {
            return String.valueOf(Math.round(v));
        }
        return String.valueOf(Math.round(v * 10) / 10.0);
    }
}