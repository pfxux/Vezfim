package com.vezfim.sy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class ProgressLine extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final int trackColor;
    private final int barColor;
    private float progress = 0f;

    public ProgressLine(Context c, int trackColor, int barColor) {
        super(c);
        this.trackColor = trackColor;
        this.barColor = barColor;
    }

    public void setProgress(float p) {
        if (p < 0f) {
            p = 0f;
        }
        if (p > 1f) {
            p = 1f;
        }
        progress = p;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        setMeasuredDimension(getMeasuredWidth(), Ui.dp(getContext(), 6));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float h = getHeight();
        float r = h / 2f;
        rect.set(0, 0, getWidth(), h);
        paint.setColor(trackColor);
        canvas.drawRoundRect(rect, r, r, paint);
        float w = getWidth() * progress;
        if (w > 0) {
            rect.set(0, 0, Math.max(h, w), h);
            paint.setColor(barColor);
            canvas.drawRoundRect(rect, r, r, paint);
        }
    }
}