package com.vezfim.sy;

import android.app.Activity;
import android.view.View;

public abstract class Page {
    protected final Activity act;
    public Page(Activity act) { this.act = act; }
    public abstract View build();
    public void onShow() {}
    public void onHide() {}
    public void onStateChanged() {}
    public abstract String title();
    protected boolean dark() { return Theme.dark(act); }
    protected void redraw() {
        if (act instanceof MainActivity) ((MainActivity) act).render();
    }
}
