package com.vezfim.sy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class ProgressLine extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress;

    public ProgressLine(Context c, int trackColor, int fillColor) {
        super(c);
        track.setColor(trackColor);
        fill.setColor(fillColor);
    }

    public void setProgress(float p) {
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float r = getHeight() / 2f;
        canvas.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), r, r, track);
        if (progress > 0) canvas.drawRoundRect(new RectF(0, 0, getWidth() * progress, getHeight()), r, r, fill);
    }
}
