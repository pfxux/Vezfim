package com.vezfim.sy;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

import java.io.DataInputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** 极简 RFB/VNC 客户端视图：只实现 Raw 编码，用来显示 QEMU 的本机画面并转发触摸/按键。 */
public class VncView extends View {
    public interface Listener {
        void onReady();
        void onError(String message);
    }

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Object writeLock = new Object();
    private volatile Bitmap bitmap;
    private volatile int fbW, fbH;
    private volatile boolean running;
    private Socket socket;
    private DataInputStream in;
    private OutputStream out;
    private Listener listener;
    private final Rect dst = new Rect();
    private long downTime;
    private boolean moved;
    private float lastX, lastY;

    public VncView(Context c) {
        super(c);
        setBackgroundColor(Color.BLACK);
        setFocusable(true);
        paint.setFilterBitmap(true);
    }

    public void setListener(Listener l) { listener = l; }

    public void connect(final String host, final int port) {
        disconnect();
        running = true;
        new Thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), 6000);
                s.setTcpNoDelay(true);
                socket = s;
                in = new DataInputStream(s.getInputStream());
                out = s.getOutputStream();

                byte[] ver = new byte[12];
                in.readFully(ver);
                write("RFB 003.008\n".getBytes(StandardCharsets.US_ASCII));

                int n = in.readUnsignedByte();
                if (n == 0) {
                    int len = in.readInt();
                    throw new Exception("服务器拒绝连接：" + readText(len));
                }
                byte[] types = new byte[n];
                in.readFully(types);
                boolean none = false;
                for (byte t : types) if (t == 1) none = true;
                if (!none) throw new Exception("需要 VNC 密码（当前不支持），请关闭 QEMU 的 VNC 密码");
                write(new byte[]{1});

                int result = in.readInt();
                if (result != 0) {
                    String reason = "";
                    try { reason = readText(in.readInt()); } catch (Exception ignored) {}
                    throw new Exception("VNC 认证失败" + (reason.isEmpty() ? "" : "：" + reason));
                }
                // ClientInit: shared = 1
                write(new byte[]{1});

                // ServerInit
                byte[] head = new byte[4];
                in.readFully(head);
                fbW = ((head[0] & 0xFF) << 8) | (head[1] & 0xFF);
                fbH = ((head[2] & 0xFF) << 8) | (head[3] & 0xFF);
                in.readFully(new byte[16]);
                int nameLen = in.readInt();
                if (nameLen > 0 && nameLen < 65536) in.readFully(new byte[nameLen]);
                if (fbW <= 0 || fbH <= 0) throw new Exception("画面尺寸无效");
                bitmap = Bitmap.createBitmap(fbW, fbH, Bitmap.Config.ARGB_8888);

                // SetPixelFormat: 32bpp, depth 24, little endian, true colour, RGB888
                byte[] pf = new byte[20];
                pf[0] = 0; // message type
                pf[4] = 32; // bits per pixel
                pf[5] = 24; // depth
                pf[6] = 0;  // big endian flag
                pf[7] = 1;  // true colour
                pf[8] = (byte) 255; pf[10] = (byte) 255; pf[12] = (byte) 255; // max r,g,b
                pf[14] = 16; // red shift
                pf[15] = 8;  // green shift
                pf[16] = 0;  // blue shift
                write(pf);

                // SetEncodings: only Raw (0)
                byte[] enc = {2, 0, 0, 1, 0, 0, 0, 0};
                write(enc);

                requestUpdate(false);

                if (listener != null) post(listener::onReady);
                loop();
            } catch (Exception e) {
                if (running && listener != null) {
                    final String msg = e.getMessage() == null ? e.toString() : e.getMessage();
                    post(() -> listener.onError(msg));
                }
            } finally {
                closeQuietly();
            }
        }, "vezfim-vnc").start();
    }

    private String readText(int len) throws Exception {
        byte[] b = new byte[Math.min(len, 4096)];
        if (b.length > 0) in.readFully(b);
        return new String(b, StandardCharsets.UTF_8);
    }

    private void loop() throws Exception {
        byte[] rectHead = new byte[12];
        while (running) {
            int type = in.readUnsignedByte();
            if (type == 0) {
                in.readUnsignedByte();
                int num = in.readUnsignedShort();
                for (int i = 0; i < num; i++) {
                    in.readFully(rectHead);
                    int x = ((rectHead[0] & 0xFF) << 8) | (rectHead[1] & 0xFF);
                    int y = ((rectHead[2] & 0xFF) << 8) | (rectHead[3] & 0xFF);
                    int w = ((rectHead[4] & 0xFF) << 8) | (rectHead[5] & 0xFF);
                    int h = ((rectHead[6] & 0xFF) << 8) | (rectHead[7] & 0xFF);
                    int encoding = ((rectHead[8] & 0xFF) << 24) | ((rectHead[9] & 0xFF) << 16)
                            | ((rectHead[10] & 0xFF) << 8) | (rectHead[11] & 0xFF);
                    if (encoding != 0) continue;
                    if (x + w > fbW) w = fbW - x;
                    if (y + h > fbH) h = fbH - y;
                    if (w <= 0 || h <= 0) continue;
                    byte[] data = new byte[w * h * 4];
                    in.readFully(data);
                    int[] pixels = new int[w * h];
                    for (int p = 0, o = 0; p < pixels.length; p++, o += 4) {
                        pixels[p] = 0xFF000000 | ((data[o + 2] & 0xFF) << 16) | ((data[o + 1] & 0xFF) << 8) | (data[o] & 0xFF);
                    }
                    Bitmap bmp = bitmap;
                    if (bmp != null) bmp.setPixels(pixels, 0, w, x, y, w, h);
                }
                postInvalidate();
                requestUpdate(true);
            } else if (type == 1) {
                in.readUnsignedByte();
                in.readUnsignedShort();
                int count = in.readUnsignedShort();
                in.readFully(new byte[count * 6]);
            } else if (type == 2) {
                // Bell
            } else if (type == 3) {
                in.readFully(new byte[3]);
                int len = in.readInt();
                if (len > 0) in.readFully(new byte[len]);
            } else {
                throw new Exception("不支持的 VNC 消息类型：" + type);
            }
        }
    }

    private void requestUpdate(boolean incremental) throws Exception {
        byte[] msg = {3, (byte) (incremental ? 1 : 0), 0, 0, 0, 0, (byte) ((fbW >> 8) & 0xFF), (byte) (fbW & 0xFF),
                (byte) ((fbH >> 8) & 0xFF), (byte) (fbH & 0xFF)};
        write(msg);
    }

    private void write(byte[] data) throws Exception {
        synchronized (writeLock) {
            if (out != null) { out.write(data); out.flush(); }
        }
    }

    public void sendChars(String text) {
        if (text == null || out == null) return;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            int keysym;
            if (ch == '\n' || ch == '\r') keysym = 0xFF0D;
            else if (ch == '\b') keysym = 0xFF08;
            else if (ch == '\t') keysym = 0xFF09;
            else if (ch < 128) keysym = ch;
            else keysym = 0x01000000 | ch;
            sendKey(keysym, true);
            sendKey(keysym, false);
        }
    }

    public void sendKey(int keysym, boolean down) {
        try {
            byte[] msg = {4, (byte) (down ? 1 : 0), 0, 0,
                    (byte) ((keysym >> 24) & 0xFF), (byte) ((keysym >> 16) & 0xFF),
                    (byte) ((keysym >> 8) & 0xFF), (byte) (keysym & 0xFF)};
            write(msg);
        } catch (Exception ignored) {}
    }

    private void sendPointer(int mask, int x, int y) {
        try {
            byte[] msg = {5, (byte) mask, (byte) ((x >> 8) & 0xFF), (byte) (x & 0xFF), (byte) ((y >> 8) & 0xFF), (byte) (y & 0xFF)};
            write(msg);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        Bitmap bmp = bitmap;
        if (bmp == null) return;
        float vw = getWidth(), vh = getHeight();
        if (vw <= 0 || vh <= 0) return;
        float scale = Math.min(vw / fbW, vh / fbH);
        int dw = Math.round(fbW * scale), dh = Math.round(fbH * scale);
        int left = Math.round((vw - dw) / 2f), top = Math.round((vh - dh) / 2f);
        dst.set(left, top, left + dw, top + dh);
        canvas.drawBitmap(bmp, null, dst, paint);
    }

    private int[] toFb(float x, float y) {
        int dw = Math.max(1, dst.width()), dh = Math.max(1, dst.height());
        int fx = (int) ((x - dst.left) * fbW / dw);
        int fy = (int) ((y - dst.top) * fbH / dh);
        fx = Math.max(0, Math.min(fbW - 1, fx));
        fy = Math.max(0, Math.min(fbH - 1, fy));
        return new int[]{fx, fy};
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (bitmap == null || dst.width() == 0) return true;
        int action = e.getActionMasked();
        int[] p = toFb(e.getX(), e.getY());
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                downTime = System.currentTimeMillis();
                moved = false;
                lastX = e.getX(); lastY = e.getY();
                sendPointer(1, p[0], p[1]);
                break;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(e.getX() - lastX) > 8 || Math.abs(e.getY() - lastY) > 8) moved = true;
                sendPointer(1, p[0], p[1]);
                break;
            case MotionEvent.ACTION_UP:
                sendPointer(0, p[0], p[1]);
                if (!moved && System.currentTimeMillis() - downTime > 650) {
                    // 长按 = 右键
                    sendPointer(4, p[0], p[1]);
                    sendPointer(0, p[0], p[1]);
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                sendPointer(0, p[0], p[1]);
                break;
            default:
                break;
        }
        return true;
    }

    public void disconnect() {
        running = false;
        closeQuietly();
    }

    private void closeQuietly() {
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        socket = null;
        in = null;
        out = null;
    }
}
