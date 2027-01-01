package com.vezfim.sy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

/** 下载系统页：多线路自选、测速、收藏、链接下载、下载完成自动校验。 */
public class DownloadPage extends Page implements DownloadManager.UiListener {
    private final MirrorStore store;
    private final List<Mirror> shown = new ArrayList<>();
    private String filter = "全部";
    private String query = "";
    private LinearLayout listBox;
    private final List<Object[]> progressRows = new ArrayList<>();
    private final Handler ui = new Handler(Looper.getMainLooper());

    public DownloadPage(Activity act) {
        super(act);
        store = new MirrorStore(act);
        DownloadManager.setDoneListener(file -> {
            if (file == null || !file.exists()) return;
            try {
                if (act.isFinishing() || act.isDestroyed()) return;
            } catch (Exception ignored) {}
            act.runOnUiThread(() -> {
                promptCreate(file);
                verifyInBackground(file);
            });
        });
    }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "下载系统", dark()));
        root.addView(Ui.pageSub(act, "选一个系统镜像下载，下完会直接问你要不要创建虚拟机。每条资源都有多条线路，可以自己挑，也可以一键测速。", dark()));
        root.addView(recommendCard());
        root.addView(dashboard());
        LinearLayout importRow = Ui.hbox(act);
        TextView importBtn = Ui.quietButton(act, "导入本地镜像 / RootFS");
        importBtn.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            try { act.startActivityForResult(i, 1401); } catch (Exception ignored) {}
        });
        importRow.addView(importBtn, Ui.weight());
        TextView urlBtn = Ui.quietButton(act, "从链接下载");
        urlBtn.setOnClickListener(v -> showUrlDialog());
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(-2, -2);
        up.leftMargin = Ui.dp(act, 8);
        importRow.addView(urlBtn, up);
        TextView historyBtn = Ui.quietButton(act, "历史");
        historyBtn.setOnClickListener(v -> openSub(new HistoryPage(act)));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-2, -2);
        hp.leftMargin = Ui.dp(act, 8);
        importRow.addView(historyBtn, hp);
        LinearLayout.LayoutParams ir = Ui.fill();
        ir.topMargin = Ui.dp(act, 8);
        importRow.setLayoutParams(ir);
        root.addView(importRow);
        root.addView(searchBox());
        root.addView(toolbar());
        listBox = Ui.vbox(act);
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.topMargin = Ui.dp(act, 4);
        root.addView(listBox, lp);
        renderList();
        return root;
    }

    private View recommendCard() {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        LinearLayout box = Ui.vbox(act);
        box.setLayoutParams(Ui.weight());
        box.addView(Ui.rowTitle(act, "第一次用？先试 Alpine Linux", dark()));
        box.addView(Ui.rowSub(act, "只有 4 MB，几秒下完；占用小、启动快，最适合练手。", dark()));
        head.addView(box);
        head.addView(Ui.pill(act, "推荐", Ui.OK, Ui.tintSoft(Ui.OK, dark())));
        card.addView(head);
        TextView go = Ui.button(act, DownloadManager.isRunning() ? "正在下载中…" : "一键下载 Alpine Linux（约 4 MB）", true);
        go.setAlpha(DownloadManager.isRunning() ? 0.45f : 1f);
        go.setOnClickListener(v -> {
            if (DownloadManager.isRunning()) { toast("已有下载任务在进行，请稍候"); return; }
            Mirror target = null;
            for (Mirror m : MirrorCatalog.all()) {
                if (m.direct && "Alpine Linux".equals(m.title) && "proot".equals(m.engine)) { target = m; break; }
            }
            if (target == null) { toast("未找到推荐资源"); return; }
            File file = store.fileFor(MirrorCatalog.fileNameOf(target));
            if (file.exists() && file.length() > 0) {
                promptCreate(file);
            } else {
                DownloadManager.start(act, target, file, lineIndexOf(target));
            }
        });
        LinearLayout.LayoutParams gp = Ui.fill();
        gp.topMargin = Ui.dp(act, 12);
        card.addView(go, gp);
        return card;
    }

    private void promptCreate(final File file) {
        boolean archive = RootFs.isArchive(file.getName());
        String type = archive ? "RootFS 压缩包 → 将用 proot 引擎启动" : "磁盘 / 光盘镜像 → 将用 QEMU 引擎启动";
        new AlertDialog.Builder(act)
                .setTitle("镜像下载完成！")
                .setMessage(file.getName() + "（" + Ui.humanSize(file.length()) + "）\n" + type
                        + "\n\n要现在创建虚拟机并开机吗？")
                .setNegativeButton("以后再说", (d, w) -> {
                    if (act instanceof MainActivity) ((MainActivity) act).select(2);
                })
                .setPositiveButton("创建并开机", (d, w) -> createAndBoot(file))
                .show();
    }

    /** 独家功能：下载完成后自动 SHA-256 校验，与官方值比对。 */
    private void verifyInBackground(File file) {
        final Mirror known = MirrorCatalog.byFileName(file.getName());
        if (known == null || known.sha256 == null) return;
        new Thread(() -> {
            String hash = sha256(file);
            if (hash == null) return;
            if (known.sha256.equalsIgnoreCase(hash)) {
                ui.post(() -> android.widget.Toast.makeText(act, "已自动校验：SHA-256 与官方一致 ✓", android.widget.Toast.LENGTH_SHORT).show());
            } else {
                ui.post(() -> new AlertDialog.Builder(act)
                        .setTitle("⚠️ 镜像校验失败")
                        .setMessage(file.getName() + " 的 SHA-256 与官方值不一致，文件可能已损坏。\n\n建议删除后重新下载（会自动续传重新完整下载）。")
                        .setNegativeButton("仍要使用", null)
                        .setPositiveButton("重新下载", (d, w) -> file.delete())
                        .show());
            }
        }, "vezfim-verify").start();
    }

    private String sha256(File file) {
        try (FileInputStream in = new FileInputStream(file)) {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[512 * 1024];
            int n;
            while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** 独家功能：粘贴任意链接直接下载镜像。 */
    private void showUrlDialog() {
        LinearLayout box = Ui.vbox(act);
        int pad = Ui.dp(act, 20);
        box.setPadding(pad, pad, pad, Ui.dp(act, 6));
        TextView hint = Ui.text(act, "粘贴镜像直链（以 .iso / .img / .qcow2 / .tar.gz 等结尾）：", 12, Ui.subColor(act));
        box.addView(hint);
        EditText url = new EditText(act);
        url.setTextSize(13 * Theme.fontScale(act));
        url.setTextColor(Ui.textColor(act));
        url.setHint("https://example.com/system.iso");
        url.setSingleLine(true);
        url.setPadding(Ui.dp(act, 12), Ui.dp(act, 10), Ui.dp(act, 12), Ui.dp(act, 10));
        url.setBackground(Ui.roundStroke(Ui.cardColor(act), 12, Ui.stroke(act), act));
        LinearLayout.LayoutParams up = Ui.fill();
        up.topMargin = Ui.dp(act, 10);
        url.setLayoutParams(up);
        box.addView(url);
        new AlertDialog.Builder(act)
                .setTitle("从链接下载")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("下载", (d, w) -> {
                    String u = url.getText().toString().trim();
                    if (!u.startsWith("http://") && !u.startsWith("https://")) {
                        toast("请输入 http(s) 开头的链接");
                        return;
                    }
                    String name = u.substring(u.lastIndexOf('/') + 1);
                    int q = name.indexOf('?');
                    if (q > 0) name = name.substring(0, q);
                    if (name.isEmpty()) name = "download.img";
                    DownloadManager.startUrl(act, u, MirrorStore.sanitize(name));
                })
                .show();
    }

    private void createAndBoot(final File file) {
        android.widget.Toast.makeText(act, "正在创建虚拟机…", android.widget.Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                VmStore.Vm vm;
                VmStore vs = new VmStore(act);
                if (RootFs.isArchive(file.getName())) {
                    vm = vs.create(HomePage.baseName(file.getName()), "Linux RootFS", file, null);
                } else {
                    vm = vs.createQemu(HomePage.baseName(file.getName()), HomePage.labelOf(file.getName()), file);
                }
                act.runOnUiThread(() -> {
                    VezfimPrefs.setActiveVm(act, vm.id);
                    android.content.Intent i = new android.content.Intent(act, LaunchActivity.class);
                    File target = vm.launchTarget();
                    if (target != null) i.putExtra("path", target.getAbsolutePath());
                    act.startActivity(i);
                });
            } catch (Exception e) {
                act.runOnUiThread(() -> android.widget.Toast.makeText(act, "创建失败：" + e.getMessage(), android.widget.Toast.LENGTH_LONG).show());
            }
        }, "vezfim-create-boot").start();
    }

    private View dashboard() {
        LinearLayout card = Ui.card(act, dark());
        List<File> files = store.list();
        long size = store.totalSize();
        LinearLayout row = Ui.hbox(act);
        addMetric(row, String.valueOf(files.size()), "已下载镜像");
        addMetric(row, Ui.humanSize(size), "占用空间");
        addMetric(row, String.valueOf(MirrorCatalog.all().size()), "可用资源");
        card.addView(row);
        TextView path = Ui.text(act, "存储位置  " + store.dir().getAbsolutePath(), 10, Ui.subColor(act));
        path.setPadding(0, Ui.dp(act, 12), 0, 0);
        card.addView(path);
        return card;
    }

    private void addMetric(LinearLayout row, String value, String label) {
        LinearLayout item = Ui.vbox(act);
        item.setGravity(Gravity.CENTER);
        item.setLayoutParams(Ui.weight());
        TextView v = Ui.text(act, value, 18, Ui.accent(act));
        v.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        v.setGravity(Gravity.CENTER);
        item.addView(v);
        TextView l = Ui.text(act, label, 10, Ui.subColor(act));
        l.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.topMargin = Ui.dp(act, 3);
        item.addView(l, p);
        row.addView(item);
    }

    private View searchBox() {
        EditText input = new EditText(act);
        input.setHint("搜索系统、版本或关键词");
        input.setText(query);
        input.setTextSize(13);
        input.setTextColor(Ui.textColor(act));
        input.setHintTextColor(Ui.subColor(act));
        input.setSingleLine(true);
        input.setPadding(Ui.dp(act, 14), Ui.dp(act, 11), Ui.dp(act, 14), Ui.dp(act, 11));
        input.setBackground(Ui.roundStroke(Ui.cardColor(act), 14, Ui.stroke(act), act));
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { query = s.toString(); renderList(); }
        });
        LinearLayout.LayoutParams p = Ui.fill();
        p.topMargin = Ui.dp(act, 4);
        input.setLayoutParams(p);
        return input;
    }

    private View toolbar() {
        LinearLayout row = Ui.hbox(act);
        HorizontalScrollView scroll = new HorizontalScrollView(act);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = Ui.hbox(act);
        for (String category : MirrorCatalog.categories()) {
            TextView chip = Ui.text(act, category, 12, filter.equals(category) ? Color.WHITE : Ui.subColor(act));
            chip.setTypeface(android.graphics.Typeface.DEFAULT, filter.equals(category) ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(act, 13), Ui.dp(act, 8), Ui.dp(act, 13), Ui.dp(act, 8));
            chip.setBackground(filter.equals(category)
                    ? Ui.press(Ui.round(Ui.accent(act), 11, act))
                    : Ui.press(Ui.roundStroke(Ui.cardColor(act), 11, Ui.stroke(act), act)));
            chip.setOnClickListener(v -> { filter = category; renderList(); buildToolbarRefresh(row); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = Ui.dp(act, 7);
            chips.addView(chip, p);
        }
        scroll.addView(chips);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, -2, 1);
        row.addView(scroll, sp);
        TextView sort = Ui.quietButton(act, sortLabel(Prefs.downloadSort(act)));
        sort.setOnClickListener(v -> {
            String old = Prefs.downloadSort(act);
            String next = "recommended".equals(old) ? "size" : "size".equals(old) ? "name" : "recommended";
            Prefs.set(act, Prefs.KEY_SORT, next);
            sort.setText(sortLabel(next));
            renderList();
        });
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.leftMargin = Ui.dp(act, 8);
        row.addView(sort, tp);
        LinearLayout.LayoutParams p = Ui.fill();
        p.topMargin = Ui.dp(act, 10);
        p.bottomMargin = Ui.dp(act, 8);
        row.setLayoutParams(p);
        return row;
    }

    private void buildToolbarRefresh(LinearLayout row) {
        row.removeAllViews();
        HorizontalScrollView scroll = new HorizontalScrollView(act);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = Ui.hbox(act);
        for (String category : MirrorCatalog.categories()) {
            TextView chip = Ui.text(act, category, 12, filter.equals(category) ? Color.WHITE : Ui.subColor(act));
            chip.setTypeface(android.graphics.Typeface.DEFAULT, filter.equals(category) ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(act, 13), Ui.dp(act, 8), Ui.dp(act, 13), Ui.dp(act, 8));
            chip.setBackground(filter.equals(category)
                    ? Ui.press(Ui.round(Ui.accent(act), 11, act))
                    : Ui.press(Ui.roundStroke(Ui.cardColor(act), 11, Ui.stroke(act), act)));
            chip.setOnClickListener(v -> { filter = category; buildToolbarRefresh(row); renderList(); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = Ui.dp(act, 7);
            chips.addView(chip, p);
        }
        scroll.addView(chips);
        row.addView(scroll, new LinearLayout.LayoutParams(0, -2, 1));
        TextView sort = Ui.quietButton(act, sortLabel(Prefs.downloadSort(act)));
        sort.setOnClickListener(v -> {
            String old = Prefs.downloadSort(act);
            String next = "recommended".equals(old) ? "size" : "size".equals(old) ? "name" : "recommended";
            Prefs.set(act, Prefs.KEY_SORT, next);
            buildToolbarRefresh(row);
            renderList();
        });
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.leftMargin = Ui.dp(act, 8);
        row.addView(sort, tp);
    }

    private String sortLabel(String mode) {
        return "recommended".equals(mode) ? "推荐排序" : "size".equals(mode) ? "体积从小到大" : "名称排序";
    }

    private void renderList() {
        if (listBox == null) return;
        shown.clear();
        List<Mirror> all = MirrorCatalog.all();
        for (Mirror m : all) {
            boolean categoryOk = "全部".equals(filter) || filter.equals(m.category);
            String hay = (m.title + " " + m.version + " " + m.note).toLowerCase(java.util.Locale.US);
            if (categoryOk && hay.contains(query.toLowerCase(java.util.Locale.US))) shown.add(m);
        }
        MirrorCatalog.sort(shown, Prefs.downloadSort(act));
        // 收藏置顶（独家功能）
        List<Mirror> favs = new ArrayList<>();
        List<Mirror> rest = new ArrayList<>();
        for (Mirror m : shown) {
            if (VezfimPrefs.isFavorite(act, m.id())) favs.add(m); else rest.add(m);
        }
        shown.clear();
        shown.addAll(favs);
        shown.addAll(rest);
        listBox.removeAllViews();
        progressRows.clear();
        if (shown.isEmpty()) {
            LinearLayout empty = Ui.card(act, dark());
            empty.addView(Ui.rowTitle(act, "没有找到匹配资源", dark()));
            empty.addView(Ui.rowSub(act, "试试其他关键词，或切换系统分类。", dark()));
            listBox.addView(empty);
            return;
        }
        for (Mirror m : shown) listBox.addView(mirrorCard(m));
        syncProgress();
    }

    /** 用户为该资源选定线路的下标；-1 = 自动。 */
    private int lineIndexOf(Mirror m) {
        String line = Prefs.lineFor(act, m.id());
        if (line == null || line.isEmpty()) return -1;
        for (int i = 0; i < m.lineNames.size(); i++) if (m.lineNames.get(i).equals(line)) return i;
        return -1;
    }

    private View mirrorCard(Mirror m) {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        LinearLayout titleBox = Ui.vbox(act);
        titleBox.setLayoutParams(Ui.weight());
        titleBox.addView(Ui.rowTitle(act, m.title, dark()));
        TextView version = Ui.text(act, m.version + "  ·  " + m.arch, 11, Ui.subColor(act));
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-2, -2);
        vp.topMargin = Ui.dp(act, 3);
        titleBox.addView(version, vp);
        head.addView(titleBox);
        TextView star = Ui.text(act, VezfimPrefs.isFavorite(act, m.id()) ? "★" : "☆", 18,
                VezfimPrefs.isFavorite(act, m.id()) ? Ui.accent(act) : Ui.subColor(act));
        star.setPadding(Ui.dp(act, 8), Ui.dp(act, 4), Ui.dp(act, 4), Ui.dp(act, 4));
        star.setOnClickListener(v -> {
            VezfimPrefs.toggleFavorite(act, m.id());
            toast(VezfimPrefs.isFavorite(act, m.id()) ? "已收藏，会排在最上面" : "已取消收藏");
            renderList();
        });
        head.addView(star);
        head.addView(Ui.pill(act, m.direct ? m.engineText() : "官网页", m.direct ? Ui.OK : Ui.WARN,
                m.direct ? Ui.tintSoft(Ui.OK, dark()) : Ui.tintSoft(Ui.WARN, dark())));
        card.addView(head);
        TextView note = Ui.rowSub(act, m.note, dark());
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-2, -2);
        np.topMargin = Ui.dp(act, 9);
        card.addView(note, np);

        File file = store.fileFor(MirrorCatalog.fileNameOf(m));
        boolean exists = file.exists() && file.length() > 0;
        LinearLayout info = Ui.hbox(act);
        TextView size = Ui.text(act, "体积  " + m.sizeText(), 11, Ui.subColor(act));
        info.addView(size);
        if (m.direct && m.sha256 != null) {
            TextView sha = Ui.pill(act, "SHA-256 已内置", Ui.accent(act), Ui.tintSoft(Ui.accent(act), dark()));
            LinearLayout.LayoutParams shp = new LinearLayout.LayoutParams(-2, -2);
            shp.leftMargin = Ui.dp(act, 8);
            info.addView(sha, shp);
        }
        if (exists) info.addView(Ui.pill(act, "已下载 " + Ui.humanSize(file.length()), Ui.OK, Ui.tintSoft(Ui.OK, dark())));
        else if (DownloadManager.hasPart(act, m)) info.addView(Ui.pill(act, "有断点", Ui.WARN, Ui.tintSoft(Ui.WARN, dark())));
        LinearLayout.LayoutParams ip = Ui.fill();
        ip.topMargin = Ui.dp(act, 11);
        info.setLayoutParams(ip);
        card.addView(info);

        LinearLayout actions = Ui.hbox(act);
        LinearLayout.LayoutParams ap = Ui.fill();
        ap.topMargin = Ui.dp(act, 13);
        actions.setLayoutParams(ap);
        if (!m.direct) {
            TextView open = Ui.button(act, "打开官方页", true);
            open.setOnClickListener(v -> openUrl(m.urls.get(0)));
            actions.addView(open);
            TextView hint = Ui.text(act, "在页面内选择镜像后导入", 11, Ui.subColor(act));
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
            hp.leftMargin = Ui.dp(act, 12);
            actions.addView(hint, hp);
        } else if (exists) {
            TextView open = Ui.button(act, "创建虚拟机", true);
            open.setOnClickListener(v -> promptCreate(file));
            actions.addView(open);
            TextView again = Ui.quietButton(act, "重新下载");
            again.setOnClickListener(v -> confirmDownload(m, file));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
            rp.leftMargin = Ui.dp(act, 8);
            actions.addView(again, rp);
        } else {
            TextView download = Ui.button(act, DownloadManager.hasPart(act, m) ? "继续下载" : "下载", true);
            download.setAlpha(DownloadManager.isRunning() ? 0.45f : 1f);
            download.setEnabled(!DownloadManager.isRunning());
            download.setOnClickListener(v -> DownloadManager.start(act, m, file, lineIndexOf(m)));
            actions.addView(download);
            TextView hint = Ui.text(act, lineHint(m), 11, Ui.subColor(act));
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
            hp.leftMargin = Ui.dp(act, 12);
            actions.addView(hint, hp);
        }
        card.addView(actions);

        if (m.direct && m.urls.size() > 1) {
            LinearLayout lineRow = Ui.hbox(act);
            TextView lineBtn = Ui.quietButton(act, "线路 · " + (lineIndexOf(m) < 0 ? "自动" : m.lineNames.get(lineIndexOf(m))));
            lineBtn.setOnClickListener(v -> showLineDialog(m));
            lineRow.addView(lineBtn);
            TextView speedBtn = Ui.quietButton(act, "测速");
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
            sp.leftMargin = Ui.dp(act, 8);
            speedBtn.setOnClickListener(v -> showSpeedTest(m));
            lineRow.addView(speedBtn, sp);
            LinearLayout.LayoutParams lr = Ui.fill();
            lr.topMargin = Ui.dp(act, 9);
            lineRow.setLayoutParams(lr);
            card.addView(lineRow);
        }

        if (DownloadManager.isRunning(m)) {
            ProgressLine bar = new ProgressLine(act, Ui.divider(act), Ui.accent(act));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, Ui.dp(act, 5));
            bp.topMargin = Ui.dp(act, 14);
            card.addView(bar, bp);
            TextView status = Ui.text(act, "", 11, Ui.subColor(act));
            status.setPadding(0, Ui.dp(act, 7), 0, 0);
            TextView cancel = Ui.dangerButton(act, "取消");
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.leftMargin = Ui.dp(act, 10);
            LinearLayout progressRow = Ui.hbox(act);
            progressRow.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
            progressRow.addView(cancel);
            card.addView(progressRow);
            cancel.setOnClickListener(v -> DownloadManager.cancel());
            progressRows.add(new Object[]{m.id(), bar, status});
        }
        return card;
    }

    private String lineHint(Mirror m) {
        int idx = lineIndexOf(m);
        if (idx < 0) return m.lineNames.size() > 1 ? "自动选最快线路" : m.lineNames.get(0);
        return "已选线路：" + m.lineNames.get(idx);
    }

    /** 独家功能：线路自选对话框。 */
    private void showLineDialog(Mirror m) {
        int current = lineIndexOf(m);
        List<String> options = new ArrayList<>();
        options.add("自动选最快");
        options.addAll(m.lineNames);
        String[] items = options.toArray(new String[0]);
        new AlertDialog.Builder(act)
                .setTitle("选择下载线路 · " + m.title)
                .setSingleChoiceItems(items, current + 1, (d, which) -> {
                    if (which == 0) {
                        Prefs.setLine(act, m.id(), "");
                        toast("已切换为自动选最快");
                    } else {
                        Prefs.setLine(act, m.id(), m.lineNames.get(which - 1));
                        toast("已选线路：" + m.lineNames.get(which - 1));
                    }
                    d.dismiss();
                    renderList();
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    /** 独家功能：一键测速对话框（逐线路实测吞吐，可直接应用最快）。 */
    private void showSpeedTest(Mirror m) {
        LinearLayout box = Ui.vbox(act);
        int pad = Ui.dp(act, 20);
        box.setPadding(pad, Ui.dp(act, 12), pad, Ui.dp(act, 4));
        TextView title = Ui.text(act, "对每条线路下载 256 KB 实测速度，需要几秒钟。", 12, Ui.subColor(act));
        box.addView(title);
        List<TextView> labels = new ArrayList<>();
        for (int i = 0; i < m.urls.size(); i++) {
            LinearLayout row = Ui.hbox(act);
            TextView name = Ui.text(act, m.lineNames.get(i), 13, Ui.textColor(act));
            row.addView(name, Ui.weight());
            TextView val = Ui.text(act, "等待中…", 12, Ui.subColor(act));
            row.addView(val);
            LinearLayout.LayoutParams rp = Ui.fill();
            rp.topMargin = Ui.dp(act, 8);
            box.addView(row, rp);
            labels.add(val);
        }
        TextView fastest = Ui.text(act, "", 12, Ui.OK);
        fastest.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams fp = Ui.fill();
        fp.topMargin = Ui.dp(act, 10);
        box.addView(fastest, fp);

        AlertDialog dialog = new AlertDialog.Builder(act)
                .setTitle("线路测速 · " + m.title)
                .setView(box)
                .setNegativeButton("关闭", null)
                .setPositiveButton("应用最快线路", (d, w) -> {
                    int best = bestIndex(labels, m.urls.size());
                    if (best >= 0) {
                        Prefs.setLine(act, m.id(), m.lineNames.get(best));
                        toast("已应用最快线路：" + m.lineNames.get(best));
                        renderList();
                    } else {
                        toast("测速都失败了，将使用自动模式");
                        Prefs.setLine(act, m.id(), "");
                        renderList();
                    }
                })
                .create();
        dialog.show();
        new Thread(() -> {
            long bestRate = -1;
            int bestIdx = -1;
            for (int i = 0; i < m.urls.size(); i++) {
                final int idx = i;
                ui.post(() -> labels.get(idx).setText("测速中…"));
                final long rate = Downloader.measure(m.urls.get(i));
                ui.post(() -> labels.get(idx).setText(rate < 0 ? "连接失败" : Ui.humanSpeed(rate)));
                if (rate > bestRate) { bestRate = rate; bestIdx = idx; }
            }
            final int bIdx = bestIdx;
            final long bRate = bestRate;
            ui.post(() -> {
                if (bIdx >= 0) fastest.setText("最快：" + m.lineNames.get(bIdx) + "（" + Ui.humanSpeed(bRate) + "）");
                else fastest.setText("所有线路都连接失败，请检查网络");
            });
        }, "vezfim-linetest").start();
    }

    private int bestIndex(List<TextView> labels, int count) {
        int best = -1;
        long bestRate = -1;
        for (int i = 0; i < count; i++) {
            String s = labels.get(i).getText().toString();
            if (s.contains("失败")) continue;
            long rate = parseSpeed(s);
            if (rate > bestRate) { bestRate = rate; best = i; }
        }
        return best;
    }

    private long parseSpeed(String text) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("([0-9.]+) ([KMG]?B)").matcher(text);
            if (!m.find()) return -1;
            double v = Double.parseDouble(m.group(1));
            String u = m.group(2);
            if (u.startsWith("MB")) return (long) (v * 1024 * 1024);
            if (u.startsWith("GB")) return (long) (v * 1024 * 1024 * 1024);
            if (u.startsWith("KB")) return (long) (v * 1024);
            return (long) v;
        } catch (Exception e) {
            return -1;
        }
    }

    private void confirmDownload(Mirror m, File file) {
        new AlertDialog.Builder(act)
                .setTitle("重新下载")
                .setMessage("将覆盖已下载的 " + file.getName() + "，是否继续？")
                .setNegativeButton("取消", null)
                .setPositiveButton("下载", (d, w) -> DownloadManager.start(act, m, file, lineIndexOf(m)))
                .show();
    }

    private void syncProgress() {
        for (Object[] row : progressRows) {
            if (!String.valueOf(row[0]).equals(DownloadManager.key())) continue;
            ((ProgressLine) row[1]).setProgress(DownloadManager.progress());
            String text = DownloadManager.stage();
            if (DownloadManager.total() > 0) text += "  ·  " + Math.round(DownloadManager.progress() * 100) + "%";
            if (DownloadManager.speed() > 0) text += "  ·  " + Ui.humanSpeed(DownloadManager.speed());
            ((TextView) row[2]).setText(text);
        }
    }

    private void openUrl(String url) {
        try { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { android.widget.Toast.makeText(act, "没有可用浏览器", android.widget.Toast.LENGTH_SHORT).show(); }
    }

    @Override public void onShow() { DownloadManager.observe(this); }
    @Override public void onHide() { DownloadManager.unobserve(this); }
    @Override public void onStateChanged() { syncProgress(); }

    public void onResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != 1401 || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        String name = uri.getLastPathSegment();
        try (android.database.Cursor c = act.getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex("_display_name");
                if (idx >= 0 && c.getString(idx) != null) name = c.getString(idx);
            }
        } catch (Exception ignored) {}
        final String fileName = MirrorStore.sanitize(name == null ? "rom.img" : name);
        if (!MirrorStore.isImage(fileName) && !RootFs.isArchive(fileName)) {
            android.widget.Toast.makeText(act, "支持 .iso / .img / .qcow2 / .raw / .tar / .tar.gz / .tgz", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        android.widget.Toast.makeText(act, "正在导入…", android.widget.Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try (java.io.InputStream in = act.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new Exception("无法读取文件");
                File f = store.importFrom(in, fileName);
                act.runOnUiThread(() -> {
                    redraw();
                    new AlertDialog.Builder(act)
                            .setTitle("导入成功")
                            .setMessage(f.getName() + "（" + Ui.humanSize(f.length()) + "）已保存。\n\n要现在创建虚拟机吗？")
                            .setNegativeButton("以后再说", null)
                            .setPositiveButton("创建并开机", (d, w) -> createAndBoot(f))
                            .show();
                });
            } catch (Exception e) {
                act.runOnUiThread(() -> android.widget.Toast.makeText(act, "导入失败：" + e.getMessage(), android.widget.Toast.LENGTH_LONG).show());
            }
        }, "vezfim-rom-import").start();
    }

    @Override public String title() { return "下载系统"; }
}
