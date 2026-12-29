package com.vezfim.sy;

import android.app.Activity;
import android.view.View;

public abstract class Page {

    protected final Activity act;

    protected Page(Activity act) {
        this.act = act;
    }

    public abstract String title();

    public abstract View build();

    public void onShow() {
    }

    protected boolean dark() {
        return Theme.dark(act);
    }

    protected int bg() {
        return dark() ? Ui.BG_DARK : Ui.BG_LIGHT;
    }
}
