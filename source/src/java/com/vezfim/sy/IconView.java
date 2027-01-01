package com.vezfim.sy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

public class IconView extends View {
    public static final int DOWNLOAD = 1;
    public static final int LOCAL = 2;
    public static final int SETTINGS = 3;
    public static final int PLAY = 4;
    public static final int SNAPSHOT = 5;
    public static final int ADB = 6;
    public static final int RECOVERY = 7;
    public static final int MAGISK = 8;
    public static final int FLOAT = 9;
    public static final int CHIP = 10;
    public static final int DELETE = 11;
    public static final int IMPORT = 12;
    public static final int SEARCH = 13;
    public static final int ADD = 14;
    public static final int SUN = 15;
    public static final int MOON = 16;
    public static final int BACK = 17;
    public static final int STOP = 18;
    public static final int PAUSE = 19;
    public static final int CLONE = 20;
    public static final int EXPORT = 21;
    public static final int LOG = 22;
    public static final int FOLDER = 23;
    public static final int LINK = 24;
    public static final int SHARE = 25;
    public static final int CHECK = 26;
    public static final int CLOSE = 27;
    public static final int MAPPING = 28;
    public static final int VM = 29;
    public static final int ROM = 30;
    public static final int RESTART = 31;
    public static final int SHORTCUT = 32;
    public static final int TERMINAL = 33;
    public static final int VIBRATE = 34;
    public static final int HOME = 35;
    public static final int BULB = 36;
    // 0.4.0 新增
    public static final int STAR = 37;
    public static final int CLOCK = 38;
    public static final int BROOM = 39;
    public static final int MEDIC = 40;
    public static final int LOCK = 41;
    public static final int CHART = 42;
    public static final int SPEED = 43;
    public static final int HISTORY = 44;
    public static final int FONT = 45;
    public static final int PALETTE = 46;

    private final Paint stroke;
    private final Paint fill;
    private final int kind;

    public IconView(Context c, int kind, int color) {
        super(c);
        this.kind = kind;
        stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setColor(color);
        stroke.setStrokeWidth(Ui.dp(c, 1.8f));
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(color);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        float s = Math.min(w, h) / 24f;
        canvas.save();
        canvas.translate((w - 24 * s) / 2, (h - 24 * s) / 2);
        canvas.scale(s, s);
        drawGlyph(canvas);
        canvas.restore();
    }

    private void drawGlyph(Canvas c) {
        switch (kind) {
            case DOWNLOAD:
                c.drawLine(12, 4, 12, 15, stroke);
                c.drawLine(7.5f, 10.5f, 12, 15, stroke);
                c.drawLine(16.5f, 10.5f, 12, 15, stroke);
                c.drawLine(4, 19, 20, 19, stroke);
                break;
            case LOCAL:
            case FOLDER:
                c.drawRoundRect(new RectF(4, 5, 20, 19), 2.5f, 2.5f, stroke);
                c.drawLine(4, 10, 20, 10, stroke);
                c.drawCircle(8, 15, 1.3f, fill);
                c.drawLine(12, 15, 17, 15, stroke);
                break;
            case SETTINGS:
                c.drawCircle(12, 12, 3.2f, stroke);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    float x1 = 12 + (float) Math.cos(a) * 5.2f;
                    float y1 = 12 + (float) Math.sin(a) * 5.2f;
                    float x2 = 12 + (float) Math.cos(a) * 8.4f;
                    float y2 = 12 + (float) Math.sin(a) * 8.4f;
                    c.drawLine(x1, y1, x2, y2, stroke);
                }
                break;
            case PLAY:
                Path p = new Path();
                p.moveTo(8, 5);
                p.lineTo(19, 12);
                p.lineTo(8, 19);
                p.close();
                c.drawPath(p, fill);
                break;
            case SNAPSHOT:
                c.drawCircle(12, 12, 8, stroke);
                c.drawArc(new RectF(5, 5, 19, 19), 250, 80, false, stroke);
                c.drawLine(12, 12, 12, 7.5f, stroke);
                c.drawLine(12, 12, 15.5f, 14, stroke);
                break;
            case ADB:
            case TERMINAL:
                c.drawRoundRect(new RectF(6, 8, 18, 17), 2, 2, stroke);
                c.drawCircle(9.5f, 12.5f, 1, fill);
                c.drawCircle(14.5f, 12.5f, 1, fill);
                c.drawLine(9, 5, 9, 8, stroke);
                c.drawLine(15, 5, 15, 8, stroke);
                c.drawLine(9, 3.5f, 15, 3.5f, stroke);
                break;
            case RECOVERY:
            case RESTART:
                c.drawArc(new RectF(5, 5, 19, 19), 35, 290, false, stroke);
                float[] pts = {18.5f, 3.5f, 20.5f, 7.5f, 16.5f, 7.5f};
                c.drawLines(pts, stroke);
                c.drawLine(12, 9, 12, 15, stroke);
                c.drawLine(9, 12, 15, 12, stroke);
                break;
            case MAGISK:
                c.drawCircle(12, 9, 4, stroke);
                c.drawLine(12, 13, 6, 20, stroke);
                c.drawLine(12, 13, 18, 20, stroke);
                c.drawCircle(12, 9, 1.4f, fill);
                break;
            case FLOAT:
                c.drawRoundRect(new RectF(5, 3, 19, 18), 2.5f, 2.5f, stroke);
                c.drawCircle(16.5f, 16.5f, 3.5f, fill);
                break;
            case CHIP:
            case VM:
                c.drawRoundRect(new RectF(6, 6, 18, 18), 2, 2, stroke);
                c.drawRoundRect(new RectF(9, 9, 15, 15), 1, 1, stroke);
                c.drawLine(3, 10, 6, 10, stroke);
                c.drawLine(3, 14, 6, 14, stroke);
                c.drawLine(10, 3, 10, 6, stroke);
                c.drawLine(14, 3, 14, 6, stroke);
                break;
            case DELETE:
                c.drawLine(5, 7, 19, 7, stroke);
                c.drawLine(9, 7, 9, 4.5f, stroke);
                c.drawLine(15, 7, 15, 4.5f, stroke);
                c.drawLine(7, 7, 8, 19, stroke);
                c.drawLine(17, 7, 16, 19, stroke);
                c.drawLine(7, 19, 17, 19, stroke);
                break;
            case IMPORT:
                c.drawLine(12, 15, 12, 4, stroke);
                c.drawLine(7.5f, 8.5f, 12, 4, stroke);
                c.drawLine(16.5f, 8.5f, 12, 4, stroke);
                c.drawLine(4, 19, 20, 19, stroke);
                break;
            case EXPORT:
                c.drawLine(12, 4, 12, 15, stroke);
                c.drawLine(7.5f, 10.5f, 12, 15, stroke);
                c.drawLine(16.5f, 10.5f, 12, 15, stroke);
                c.drawLine(4, 19, 20, 19, stroke);
                c.drawRoundRect(new RectF(4, 3, 9, 7), 1, 1, stroke);
                break;
            case SEARCH:
                c.drawCircle(10.5f, 10.5f, 6, stroke);
                c.drawLine(15, 15, 20, 20, stroke);
                break;
            case ADD:
                c.drawLine(12, 5, 12, 19, stroke);
                c.drawLine(5, 12, 19, 12, stroke);
                break;
            case SUN:
                c.drawCircle(12, 12, 4, stroke);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    c.drawLine(12 + (float) Math.cos(a) * 6.5f, 12 + (float) Math.sin(a) * 6.5f,
                            12 + (float) Math.cos(a) * 9f, 12 + (float) Math.sin(a) * 9f, stroke);
                }
                break;
            case MOON:
                c.drawArc(new RectF(4, 4, 20, 20), 55, 255, false, stroke);
                c.drawArc(new RectF(9, 5, 21, 18), 200, 140, false, stroke);
                break;
            case BACK:
                c.drawLine(5, 12, 19, 12, stroke);
                c.drawLine(11, 6, 5, 12, stroke);
                c.drawLine(11, 18, 5, 12, stroke);
                break;
            case STOP:
                c.drawRoundRect(new RectF(6, 6, 18, 18), 2, 2, fill);
                break;
            case PAUSE:
                c.drawLine(9, 5, 9, 19, stroke);
                c.drawLine(15, 5, 15, 19, stroke);
                break;
            case CLONE:
                c.drawRoundRect(new RectF(3, 6, 14, 19), 2, 2, stroke);
                c.drawLine(8, 3, 20, 3, stroke);
                c.drawLine(20, 3, 20, 16, stroke);
                c.drawLine(20, 16, 17, 16, stroke);
                break;
            case LOG:
                c.drawRoundRect(new RectF(4, 4, 20, 20), 2, 2, stroke);
                c.drawLine(8, 9, 16, 9, stroke);
                c.drawLine(8, 12.5f, 16, 12.5f, stroke);
                c.drawLine(8, 16, 13, 16, stroke);
                break;
            case LINK:
                c.drawArc(new RectF(3, 8, 13, 16), 180, 180, false, stroke);
                c.drawArc(new RectF(11, 8, 21, 16), 0, 180, false, stroke);
                c.drawLine(8, 12, 16, 12, stroke);
                break;
            case SHARE:
                c.drawCircle(6, 12, 2.2f, stroke);
                c.drawCircle(18, 6, 2.2f, stroke);
                c.drawCircle(18, 18, 2.2f, stroke);
                c.drawLine(8, 11, 16, 7, stroke);
                c.drawLine(8, 13, 16, 17, stroke);
                break;
            case CHECK:
                c.drawLine(5, 12.5f, 10, 17.5f, stroke);
                c.drawLine(10, 17.5f, 19, 7, stroke);
                break;
            case CLOSE:
                c.drawLine(6, 6, 18, 18, stroke);
                c.drawLine(18, 6, 6, 18, stroke);
                break;
            case MAPPING:
                c.drawRoundRect(new RectF(4, 4, 8, 8), 1.5f, 1.5f, stroke);
                c.drawRoundRect(new RectF(16, 4, 20, 8), 1.5f, 1.5f, stroke);
                c.drawRoundRect(new RectF(4, 16, 8, 20), 1.5f, 1.5f, stroke);
                c.drawRoundRect(new RectF(16, 16, 20, 20), 1.5f, 1.5f, stroke);
                c.drawLine(8, 6, 16, 6, stroke);
                c.drawLine(6, 8, 6, 16, stroke);
                c.drawLine(18, 8, 18, 16, stroke);
                c.drawLine(8, 18, 16, 18, stroke);
                break;
            case ROM:
                c.drawCircle(12, 12, 8, stroke);
                c.drawLine(4, 12, 20, 12, stroke);
                c.drawArc(new RectF(8, 4, 16, 20), 90, 180, false, stroke);
                break;
            case VIBRATE:
                c.drawRoundRect(new RectF(9.5f, 4, 15.5f, 20), 2, 2, stroke);
                c.drawLine(5, 8, 5, 16, stroke);
                c.drawLine(2.5f, 10, 2.5f, 14, stroke);
                c.drawLine(19, 8, 19, 16, stroke);
                c.drawLine(21.5f, 10, 21.5f, 14, stroke);
                break;
            case SHORTCUT:
                c.drawRoundRect(new RectF(6, 3, 18, 21), 3, 3, stroke);
                c.drawCircle(12, 17.5f, 1, fill);
                c.drawLine(9, 8, 15, 8, stroke);
                c.drawLine(9, 11.5f, 15, 11.5f, stroke);
                break;
            case HOME:
                Path house = new Path();
                house.moveTo(3.5f, 11.5f);
                house.lineTo(12, 4);
                house.lineTo(20.5f, 11.5f);
                c.drawPath(house, stroke);
                c.drawRoundRect(new RectF(6, 11, 18, 20), 1.5f, 1.5f, stroke);
                c.drawRoundRect(new RectF(10.5f, 14.5f, 13.5f, 20), 1, 1, stroke);
                break;
            case BULB:
                c.drawCircle(12, 9.5f, 5, stroke);
                c.drawLine(9.5f, 15, 9.5f, 18.5f, stroke);
                c.drawLine(14.5f, 15, 14.5f, 18.5f, stroke);
                c.drawLine(9.5f, 20.5f, 14.5f, 20.5f, stroke);
                c.drawLine(12, 3.5f, 12, 5.5f, stroke);
                c.drawLine(4.8f, 6.2f, 6.2f, 7.6f, stroke);
                c.drawLine(19.2f, 6.2f, 17.8f, 7.6f, stroke);
                break;
            case STAR:
                Path star = new Path();
                star.moveTo(12, 3.5f);
                star.lineTo(14.4f, 9.2f);
                star.lineTo(20.5f, 9.8f);
                star.lineTo(15.9f, 13.9f);
                star.lineTo(17.3f, 19.9f);
                star.lineTo(12, 16.6f);
                star.lineTo(6.7f, 19.9f);
                star.lineTo(8.1f, 13.9f);
                star.lineTo(3.5f, 9.8f);
                star.lineTo(9.6f, 9.2f);
                star.close();
                c.drawPath(star, stroke);
                break;
            case CLOCK:
                c.drawCircle(12, 12, 8.5f, stroke);
                c.drawLine(12, 7, 12, 12.5f, stroke);
                c.drawLine(12, 12.5f, 16, 15, stroke);
                break;
            case BROOM:
                c.drawLine(14.5f, 3, 10, 12.5f, stroke);
                Path bristle = new Path();
                bristle.moveTo(10.6f, 10.8f);
                bristle.lineTo(13.4f, 12.2f);
                bristle.lineTo(11.8f, 21);
                bristle.lineTo(5.6f, 19.2f);
                bristle.close();
                c.drawPath(bristle, stroke);
                c.drawLine(7.2f, 16, 11.8f, 17.2f, stroke);
                break;
            case MEDIC:
                c.drawRoundRect(new RectF(9, 3.5f, 15, 20.5f), 2, 2, stroke);
                c.drawLine(12, 7.5f, 12, 16.5f, stroke);
                c.drawLine(7.5f, 12, 16.5f, 12, stroke);
                break;
            case LOCK:
                c.drawRoundRect(new RectF(5, 10.5f, 19, 20), 2.5f, 2.5f, stroke);
                Path shackle = new Path();
                shackle.moveTo(8, 10.5f);
                shackle.lineTo(8, 7.5f);
                shackle.addArc(new RectF(8, 4, 16, 12), 180, 180);
                shackle.lineTo(16, 10.5f);
                c.drawPath(shackle, stroke);
                c.drawCircle(12, 15.5f, 1.2f, fill);
                break;
            case CHART:
                c.drawLine(3.5f, 3.5f, 3.5f, 20.5f, stroke);
                c.drawLine(3.5f, 20.5f, 20.5f, 20.5f, stroke);
                c.drawLine(8, 17, 8, 13, stroke);
                c.drawLine(12.5f, 17, 12.5f, 9, stroke);
                c.drawLine(17, 17, 17, 11, stroke);
                break;
            case SPEED:
                c.drawArc(new RectF(3.5f, 5, 20.5f, 22), 170, 160, false, stroke);
                c.drawLine(12, 14, 16.5f, 8.5f, stroke);
                c.drawCircle(12, 14, 1.4f, fill);
                break;
            case HISTORY:
                c.drawCircle(12, 12, 8.5f, stroke);
                c.drawLine(12, 7, 12, 12.5f, stroke);
                c.drawLine(12, 12.5f, 15.5f, 14.5f, stroke);
                c.drawLine(3.5f, 5.5f, 5.2f, 7.2f, stroke);
                c.drawLine(20.5f, 5.5f, 18.8f, 7.2f, stroke);
                break;
            case FONT:
                Path a1 = new Path();
                a1.moveTo(5, 19);
                a1.lineTo(10, 5);
                a1.lineTo(15, 19);
                c.drawPath(a1, stroke);
                c.drawLine(6.6f, 14.5f, 13.4f, 14.5f, stroke);
                c.drawLine(17, 12, 17, 19, stroke);
                c.drawArc(new RectF(14.6f, 9.6f, 19.4f, 14.4f), 0, 360, false, stroke);
                break;
            case PALETTE:
                c.drawCircle(12, 12, 8.5f, stroke);
                c.drawArc(new RectF(3.5f, 3.5f, 20.5f, 20.5f), 90, 100, false, stroke);
                c.drawCircle(9, 9, 1.2f, fill);
                c.drawCircle(14.5f, 8, 1.2f, fill);
                c.drawCircle(8.5f, 14, 1.2f, fill);
                break;
            default:
                c.drawCircle(12, 12, 7, stroke);
        }
    }
}
