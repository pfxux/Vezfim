package com.vezfim.sy;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DownloadPage extends Page {

    private static final String ALL = "全部";

    private static String busyKey;
    private static float busyProgress;
    private static long busySpeed;
    private static String busyStage = "";
    private static boolean busyRunning;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<Object[]> cards = new ArrayList<Object[]>();
    private LinearLayout listBox;
    private String filter = ALL;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            syncBusy();
            if (busyRunning) {
                ui.postDelayed(this, 700);
            }
        }
    };

    public DownloadPage(Activity act) {
        super(act);
    }

    @Override
    public String title() {
        return "下载镜像";
    }

    @Override
    public View build() {
        boolean dark = dark();
        LinearLayout col = Ui.vbox(act);
        col.addView(Ui.pageTitle(act, "下载镜像", dark));
        col.addView(Ui.pageSub(act, "多线路自动测速、分块并发下载、断点续传；Android 与 Windows 走官方页跳转。", dark));
        col.addView(filterRow(dark));
        listBox = Ui.vbox(act);
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.topMargin = Ui.dp(act, 2);
        col.addView(listBox, lp);
        renderList();
        return col;
    }

    @Override
    public void onShow() {
        syncBusy();
        ui.removeCallbacks(ticker);
        if (busyRunning) {
            ui.post(ticker);
        }
    }

    private View filterRow(boolean dark) {
        LinearLayout row = Ui.hbox(act);
        LinearLayout.LayoutParams rlp = Ui.fill();
        rlp.topMargin = Ui.dp(act, 12);
        rlp.bottomMargin = Ui.dp(act, 12);
        row.setLayoutParams(rlp);
        String[] items = {ALL, MirrorCatalog.CAT_ANDROID, MirrorCatalog.CAT_LINUX, MirrorCatalog.CAT_WINDOWS};
        for (int i = 0; i < items.length; i++) {
            final String f = items[i];
            boolean on = f.equals(filter);
            TextView t = Ui.text(act, f, 12f, on ? Ui.ACCENT : Theme.sub(act));
            t.setTypeface(Typeface.DEFAULT, on ? Typeface.BOLD : Typeface.NORMAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(act, 12), Ui.dp(act, 7), Ui.dp(act, 12), Ui.dp(act, 7));
            if (on) {
                t.setBackground(Ui.round(Theme.soft(act), Ui.dp(act, 10)));
            }
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    filter = f;
                    redraw();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(act, 7);
            row.addView(t, lp);
        }
        return row;
    }

    private void redraw() {
        if (act instanceof MainActivity) {
            ((MainActivity) act).render();
        }
    }

    private void renderList() {
        boolean dark = dark();
        listBox.removeAllViews();
        cards.clear();
        List<MirrorCatalog.Mirror> items = ALL.equals(filter)
                ? MirrorCatalog.all() : MirrorCatalog.byCategory(filter);
        MirrorStore store = new MirrorStore(act);
        for (int i = 0; i < items.size(); i++) {
            final MirrorCatalog.Mirror m = items.get(i);
            LinearLayout card = Ui.card(act, dark);

            LinearLayout top = Ui.hbox(act);
            LinearLayout left = Ui.vbox(act);
            left.setLayoutParams(Ui.weight(1f));
            left.addView(Ui.rowTitle(act, m.title(), dark));
            top.addView(left);
            int tagFg = m.direct ? Ui.OK : Ui.WARN;
            int tagBg = m.direct
                    ? (dark ? 0xFF16281F : 0xFFE7F6EF)
                    : (dark ? 0xFF2A2418 : 0xFFFBF2DE);
            top.addView(Ui.pill(act, m.direct ? m.urls.size() + " 条线路" : "官方页", tagFg, tagBg));
            card.addView(top);
            card.addView(Ui.rowSub(act, m.note, dark));

            LinearLayout metaRow = Ui.hbox(act);
            LinearLayout.LayoutParams mlp = Ui.fill();
            mlp.topMargin = Ui.dp(act, 8);
            metaRow.setLayoutParams(mlp);
            metaRow.addView(Ui.text(act, "体积 " + m.sizeText(), 11.5f, Theme.sub(act)));
            File local = store.fileFor(MirrorCatalog.fileNameOf(m));
            if (local.exists() && local.length() > 0) {
                TextView had = Ui.text(act, "  ·  已下载 " + Ui.humanSize(local.length()), 11.5f, Ui.OK);
                had.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                metaRow.addView(had);
            }
            card.addView(metaRow);

            LinearLayout actions = Ui.hbox(act);
            LinearLayout.LayoutParams alp = Ui.fill();
            alp.topMargin = Ui.dp(act, 11);
            actions.setLayoutParams(alp);
            if (m.direct) {
                TextView btn = Ui.primaryButton(act, "下载", dark);
                btn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startDownload(m);
                    }
                });
                actions.addView(btn);
                actions.addView(Ui.text(act, "  自动选最快线路 · 断点续传", 11.5f, Theme.sub(act)));
            } else {
                TextView btn = Ui.ghostButton(act, "打开官方页", dark);
                btn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        open(m.url);
                    }
                });
                actions.addView(btn);
                actions.addView(Ui.text(act, "  页面内自行选择镜像", 11.5f, Theme.sub(act)));
            }
            card.addView(actions);

            if (m.direct && m.title().equals(busyKey)) {
                ProgressLine bar = new ProgressLine(act,
                        dark ? Ui.STROKE_DARK : Ui.DIVIDER_LIGHT, Ui.ACCENT);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 6));
                blp.topMargin = Ui.dp(act, 12);
                card.addView(bar, blp);
                TextView status = Ui.text(act, "", 11.5f, Theme.sub(act));
                status.setPadding(0, Ui.dp(act, 7), 0, 0);
                card.addView(status);
                cards.add(new Object[]{m.title(), bar, status});
            }
            listBox.addView(card);
        }
        syncBusy();
    }

    private void syncBusy() {
        for (int i = 0; i < cards.size(); i++) {
            Object[] c = cards.get(i);
            if (!String.valueOf(c[0]).equals(busyKey)) {
                continue;
            }
            ProgressLine bar = (ProgressLine) c[1];
            TextView st = (TextView) c[2];
            bar.setProgress(busyProgress);
            String speed = busySpeed > 0 ? "  ·  " + Ui.humanSpeed(busySpeed) : "";
            st.setText(busyStage + speed);
        }
    }

    private void open(String url) {
        try {
            Intent it = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(it);
        } catch (Exception e) {
            Toast.makeText(act, "没有可用浏览器", Toast.LENGTH_SHORT).show();
        }
    }

    private void startDownload(final MirrorCatalog.Mirror m) {
        if (busyRunning) {
            Toast.makeText(act, "已有任务进行中，请等待完成", Toast.LENGTH_SHORT).show();
            return;
        }
        final File dest = new MirrorStore(act).fileFor(MirrorCatalog.fileNameOf(m));
        busyKey = m.title();
        busyProgress = 0f;
        busySpeed = 0;
        busyStage = "准备中…";
        busyRunning = true;
        redraw();
        ui.removeCallbacks(ticker);
        ui.post(ticker);

        Downloader dl = new Downloader();
        dl.download(m.urls, dest, new Downloader.Listener() {
            @Override
            public void onStage(final String text) {
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        busyStage = text;
                        syncBusy();
                    }
                });
            }

            @Override
            public void onProgress(final long done, final long total, final long bps) {
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        busyProgress = total > 0 ? (float) ((double) done / (double) total) : 0f;
                        busySpeed = bps;
                        busyStage = Ui.humanSize(done) + " / "
                                + (total > 0 ? Ui.humanSize(total) : "未知")
                                + "  " + Math.round(busyProgress * 100) + "%";
                        syncBusy();
                    }
                });
            }

            @Override
            public void onDone(final File file) {
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        busyRunning = false;
                        busySpeed = 0;
                        busyProgress = 1f;
                        busyStage = "已保存 " + file.getName();
                        syncBusy();
                        Toast.makeText(act, "下载完成，到「启动」页即可运行", Toast.LENGTH_LONG).show();
                        ui.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                redraw();
                            }
                        }, 500);
                    }
                });
            }

            @Override
            public void onError(final String message) {
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        busyRunning = false;
                        busySpeed = 0;
                        busyStage = "失败：" + message;
                        syncBusy();
                        Toast.makeText(act, "下载失败：" + message, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }
}