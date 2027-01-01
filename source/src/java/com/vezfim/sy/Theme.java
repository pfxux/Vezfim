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

    /** 主题色盘（独家功能：6 种主题色，用户可自选）。 */
    public static final int[][] ACCENTS = {
            {0xFF3568E8, 0xFF6C8FF5},  // 经典蓝
            {0xFF0F9D8A, 0xFF3FBFAE},  // 清新青
            {0xFF7C4DFF, 0xFFA98CF5},  // 静谧紫
            {0xFFD84379, 0xFFF07CA8},  // 樱花粉
            {0xFFE8823B, 0xFFF3A96B},  // 活力橙
            {0xFF2E9E52, 0xFF63C287}   // 自然绿
    };
    public static final String[] ACCENT_NAMES = {"经典蓝", "清新青", "静谧紫", "樱花粉", "活力橙", "自然绿"};

    public static int accent(Context c) { return ACCENTS[clampIndex(c)][0]; }
    public static int accentSoft(Context c) { return ACCENTS[clampIndex(c)][1]; }

    private static int clampIndex(Context c) {
        int i = Prefs.accentIndex(c);
        return (i < 0 || i >= ACCENTS.length) ? 0 : i;
    }

    /** 字体缩放系数（小 0.9 / 标准 1.0 / 大 1.15 / 特大 1.3）。 */
    public static float fontScale(Context c) {
        String f = Prefs.font(c);
        if ("小".equals(f)) return 0.9f;
        if ("大".equals(f)) return 1.15f;
        if ("特大".equals(f)) return 1.3f;
        return 1f;
    }
}
