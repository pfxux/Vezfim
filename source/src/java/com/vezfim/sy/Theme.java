package com.vezfim.sy;

import android.content.Context;
import android.content.res.Configuration;

public final class Theme {

    private Theme() {
    }

    public static boolean dark(Context c) {
        String t = Prefs.theme(c);
        if (Prefs.THEME_LIGHT.equals(t)) {
            return false;
        }
        if (Prefs.THEME_DARK.equals(t)) {
            return true;
        }
        int mode = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static int bg(Context c) {
        return dark(c) ? Ui.BG_DARK : Ui.BG_LIGHT;
    }

    public static int card(Context c) {
        return dark(c) ? Ui.CARD_DARK : Ui.CARD_LIGHT;
    }

    public static int text(Context c) {
        return dark(c) ? Ui.TEXT_DARK : Ui.TEXT_LIGHT;
    }

    public static int sub(Context c) {
        return dark(c) ? Ui.SUB_DARK : Ui.SUB_LIGHT;
    }

    public static int divider(Context c) {
        return dark(c) ? Ui.DIVIDER_DARK : Ui.DIVIDER_LIGHT;
    }

    public static int soft(Context c) {
        return dark(c) ? Ui.SOFT_DARK : Ui.SOFT_LIGHT;
    }
}