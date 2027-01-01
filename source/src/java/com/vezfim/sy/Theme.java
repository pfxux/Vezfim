package com.vezfim.sy;

import android.content.Context;

public final class Theme {
    private Theme() {}
    public static boolean dark(Context c) {
        String mode = Prefs.theme(c);
        if ("dark".equals(mode)) return true;
        if ("light".equals(mode)) return false;
        return (c.getResources().getConfiguration().uiMode & 48) == 32;
    }
}
