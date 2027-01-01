package com.vezfim.sy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 工具箱（独家功能聚合）：
 * 诊断中心 / 使用统计 / 存储清理 / SHA-256 校验 / 导出报告。
 */
public class ToolboxPage extends Page {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout diagBox;
    private TextView statText;
    private TextView cleanText;
    private static final int REQ_SHARE_REPORT = 1501;

    public ToolboxPage(Activity act) { super(act); }

    @Override
    public View build() {
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "工具箱", dark()));
        root.addView(Ui.pageSub(act, "一键体检手机能不能跑虚拟机，清理垃圾文件，校验镜像完整性，还能导出诊断报告发给别人帮忙看。", dark()));

        root.addView(healthCard());
        root.addView(statsCard());
        root.addView(cleanCard());
        root.addView(hashCard());
        root.addView(reportCard());
        return root;
    }

    // ================= 诊断中心 =================

    private View healthCard() {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        head.addView(Ui.iconBadge(act, IconView.MEDIC, Ui.accent(act), Ui.tintSoft(Ui.accent(act), dark()), 34, 16));
        LinearLayout hb = Ui.vbox(act);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
        hp.leftMargin = Ui.dp(act, 10);
        hb.setLayoutParams(hp);
        hb.addView(Ui.rowTitle(act, "诊断中心", dark()));
        hb.addView(Ui.rowSub(act, "检查存储、引擎、网络、权限，出现异常会告诉你怎么修。", dark()));
        head.addView(hb);
        card.addView(head);

        TextView run = Ui.button(act, "立即体检", true);
        run.setOnClickListener(v -> runDiagnostics());
        LinearLayout.LayoutParams rp = Ui.fill();
        rp.topMargin = Ui.dp(act, 12);
        card.addView(run, rp);
        diagBox = Ui.vbox(act);
        card.addView(diagBox);
        return card;
    }

    private void runDiagnostics() {
        if (diagBox == null) return;
        diagBox.removeAllViews();
        TextView waiting = Ui.rowSub(act, "正在体检，请稍候…", dark());
        diagBox.addView(waiting);
        new Thread(() -> {
            List<Object[]> results = new ArrayList<>();
            // 1. 存储
            long free = DeviceProfile.freeStorageMb(act);
            results.add(new Object[]{"可用存储 " + free + " MB", free >= 2048 ? 1 : (free >= 512 ? 2 : 0),
                    free >= 2048 ? "空间充足" : "不足 2 GB 时下载大镜像或解压引擎可能失败"});
            // 2. 内存
            long ram = DeviceProfile.totalRamMb(act);
            results.add(new Object[]{"运行内存 " + ram + " MB", ram >= 4096 ? 1 : (ram >= 2048 ? 2 : 0),
                    ram >= 4096 ? "足够跑 QEMU" : "建议虚拟机内存不超过 " + DeviceProfile.recommendedMemoryMb(act) + " MB"});
            // 3. proot 引擎
            results.add(new Object[]{"proot 引擎", Engine.present(act) ? 1 : 0,
                    Engine.present(act) ? "文件完整" : "原生库缺失，重装 App 可修复"});
            // 4. QEMU 引擎
            boolean qemu = QemuEngine.installed(act);
            results.add(new Object[]{"QEMU 引擎", qemu ? 1 : 2,
                    qemu ? "已安装（" + Ui.humanSize(QemuEngine.installedSize(act)) + "）" : "尚未安装，首次运行 QEMU 虚拟机会自动解压"});
            // 5. 网络
            boolean net = netOk();
            results.add(new Object[]{"网络连通", net ? 1 : 0, net ? "可访问镜像源" : "无法访问 dl-cdn.alpinelinux.org，检查网络或代理"});
            // 6. 通知权限
            boolean notify = notifyEnabled();
            results.add(new Object[]{"通知权限", notify ? 1 : 2,
                    notify ? "已开启（下载进度可见）" : "未开启，收不到下载进度与引擎通知"});
            // 7. 悬浮窗权限
            boolean overlay = android.provider.Settings.canDrawOverlays(act);
            results.add(new Object[]{"悬浮窗权限", overlay ? 1 : 2,
                    overlay ? "已开启" : "未开启，悬浮窗功能需要它（可选）"});
            ui.post(() -> renderDiagnostics(results));
        }, "vezfim-diag").start();
    }

    private void renderDiagnostics(List<Object[]> results) {
        if (diagBox == null) return;
        diagBox.removeAllViews();
        int ok = 0;
        for (Object[] r : results) {
            int state = (int) r[1];
            if (state == 1) ok++;
            LinearLayout row = Ui.hbox(act);
            row.setPadding(0, Ui.dp(act, 7), 0, Ui.dp(act, 7));
            TextView name = Ui.text(act, String.valueOf(r[0]), 13, Ui.textColor(act));
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1);
            row.addView(name, np);
            String[] labels = {"异常", "正常", "提示"};
            int[] colors = {Ui.DANGER, Ui.OK, Ui.WARN};
            row.addView(Ui.pill(act, labels[state], colors[state],
                    Ui.tintSoft(colors[state], dark())));
            diagBox.addView(row);
            TextView note = Ui.rowSub(act, String.valueOf(r[2]), dark());
            note.setPadding(0, 0, 0, Ui.dp(act, 2));
            diagBox.addView(note);
        }
        TextView summary = Ui.rowSub(act, "体检完成：" + ok + "/" + results.size() + " 项正常。带「提示」的项不影响基本使用。", dark());
        LinearLayout.LayoutParams sp = Ui.fill();
        sp.topMargin = Ui.dp(act, 8);
        diagBox.addView(summary, sp);
    }

    private boolean netOk() {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection)
                    new java.net.URL("https://dl-cdn.alpinelinux.org/alpine/").openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestMethod("HEAD");
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Vezfim/0.4.0");
            int code = c.getResponseCode();
            c.disconnect();
            return code >= 200 && code < 400;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean notifyEnabled() {
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) act.getSystemService(Activity.NOTIFICATION_SERVICE);
            if (nm == null) return true;
            if (Build.VERSION.SDK_INT >= 24) return nm.areNotificationsEnabled();
            return true;
        } catch (Exception e) { return true; }
    }

    // ================= 使用统计 =================

    private View statsCard() {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        head.addView(Ui.iconBadge(act, IconView.CHART, Ui.accent(act), Ui.tintSoft(Ui.accent(act), dark()), 34, 16));
        LinearLayout hb = Ui.vbox(act);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
        hp.leftMargin = Ui.dp(act, 10);
        hb.setLayoutParams(hp);
        hb.addView(Ui.rowTitle(act, "使用统计", dark()));
        hb.addView(Ui.rowSub(act, "帮你了解这台手机的使用情况。", dark()));
        head.addView(hb);
        card.addView(head);
        statText = Ui.rowSub(act, statsText(), dark());
        statText.setLineSpacing(Ui.dp(act, 3), 1f);
        LinearLayout.LayoutParams sp = Ui.fill();
        sp.topMargin = Ui.dp(act, 10);
        card.addView(statText, sp);
        return card;
    }

    private String statsText() {
        long used = new MirrorStore(act).totalSize();
        long qemu = QemuEngine.installedSize(act);
        return "已下载镜像 " + UsageStats.downloads(act) + " 次（约 " + Ui.humanSize(UsageStats.downloadBytes(act)) + "）\n"
                + "开机 " + UsageStats.boots(act) + " 次 · 累计运行约 " + UsageStats.runMinutes(act) + " 分钟\n"
                + "上次开机：" + (UsageStats.lastBoot(act) == 0 ? "还没有开过机"
                        : new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA).format(new java.util.Date(UsageStats.lastBoot(act))))
                + "\n镜像占用 " + Ui.humanSize(used) + " · 引擎占用 " + Ui.humanSize(qemu);
    }

    // ================= 存储清理 =================

    private View cleanCard() {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        head.addView(Ui.iconBadge(act, IconView.BROOM, Ui.accent(act), Ui.tintSoft(Ui.accent(act), dark()), 34, 16));
        LinearLayout hb = Ui.vbox(act);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
        hp.leftMargin = Ui.dp(act, 10);
        hb.setLayoutParams(hp);
        hb.addView(Ui.rowTitle(act, "存储清理", dark()));
        hb.addView(Ui.rowSub(act, "清理下载断点、临时文件和缓存，不会动你的镜像和虚拟机。", dark()));
        head.addView(hb);
        card.addView(head);
        long junk = junkSize();
        cleanText = Ui.rowSub(act, "发现可清理文件约 " + Ui.humanSize(junk) + "。", dark());
        LinearLayout.LayoutParams cp = Ui.fill();
        cp.topMargin = Ui.dp(act, 10);
        card.addView(cleanText, cp);
        TextView clean = Ui.button(act, "一键清理", true);
        clean.setOnClickListener(v -> doClean());
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.topMargin = Ui.dp(act, 10);
        card.addView(clean, lp);
        return card;
    }

    private long junkSize() {
        long total = 0;
        File mirrors = new MirrorStore(act).dir();
        File[] files = mirrors.listFiles();
        if (files != null) for (File f : files) {
            String n = f.getName();
            if (n.endsWith(".part") || n.endsWith(".pos") || n.endsWith(".import")) total += f.length();
        }
        File cache = act.getCacheDir();
        File[] cached = cache.listFiles();
        if (cached != null) for (File f : cached) total += dirSize(f);
        return total;
    }

    private long dirSize(File f) {
        if (f.isFile()) return f.length();
        long t = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) t += dirSize(k);
        return t;
    }

    private void doClean() {
        long freed = 0;
        File mirrors = new MirrorStore(act).dir();
        File[] files = mirrors.listFiles();
        if (files != null) for (File f : files) {
            String n = f.getName();
            if (n.endsWith(".part") || n.endsWith(".pos") || n.endsWith(".import")) {
                freed += f.length();
                f.delete();
            }
        }
        File cache = act.getCacheDir();
        File[] cached = cache.listFiles();
        if (cached != null) for (File f : cached) {
            freed += dirSize(f);
            deleteRecursive(f);
        }
        if (cleanText != null) {
            cleanText.setText("已清理 " + Ui.humanSize(freed) + "，当前可清理约 " + Ui.humanSize(junkSize()) + "。");
        }
        toast("已清理 " + Ui.humanSize(freed));
    }

    private void deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursive(k);
        }
        f.delete();
    }

    // ================= SHA-256 校验 =================

    private View hashCard() {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        head.addView(Ui.iconBadge(act, IconView.CHECK, Ui.accent(act), Ui.tintSoft(Ui.accent(act), dark()), 34, 16));
        LinearLayout hb = Ui.vbox(act);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
        hp.leftMargin = Ui.dp(act, 10);
        hb.setLayoutParams(hp);
        hb.addView(Ui.rowTitle(act, "镜像校验器", dark()));
        hb.addView(Ui.rowSub(act, "算出镜像文件的 SHA-256，和官方值自动比对，确认下载完整。", dark()));
        head.addView(hb);
        card.addView(head);
        TextView pick = Ui.button(act, "选择镜像文件校验", true);
        pick.setOnClickListener(v -> pickHash());
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.topMargin = Ui.dp(act, 12);
        card.addView(pick, lp);
        return card;
    }

    private void pickHash() {
        List<File> media = new MirrorStore(act).listMedia();
        if (media.isEmpty()) { toast("还没有本地镜像文件"); return; }
        String[] names = new String[media.size()];
        for (int i = 0; i < media.size(); i++) names[i] = media.get(i).getName() + "（" + Ui.humanSize(media.get(i).length()) + "）";
        new AlertDialog.Builder(act)
                .setTitle("选择要校验的镜像")
                .setItems(names, (d, w) -> runHash(media.get(w)))
                .setNegativeButton("取消", null)
                .show();
    }

    private void runHash(File file) {
        toast("正在计算 " + file.getName() + " 的 SHA-256…");
        new Thread(() -> {
            String hash = sha256(file);
            ui.post(() -> showHashResult(file, hash));
        }, "vezfim-hash").start();
    }

    private void showHashResult(File file, String hash) {
        Mirror known = MirrorCatalog.byFileName(file.getName());
        boolean match = known != null && known.sha256 != null && known.sha256.equalsIgnoreCase(hash);
        String msg;
        if (hash == null) {
            msg = "计算失败，文件可能被占用。";
        } else if (known == null) {
            msg = "SHA-256：\n" + hash + "\n\n该文件不在官方目录里（可能是导入的镜像），无法自动比对，可自行核对官网值。";
        } else if (match) {
            msg = "SHA-256：\n" + hash + "\n\n✅ 与官方值一致，镜像完整可用。";
        } else {
            msg = "SHA-256：\n" + hash + "\n\n⚠️ 与官方值不一致！文件可能损坏，建议删除后重新下载。";
        }
        new AlertDialog.Builder(act)
                .setTitle("校验结果 · " + file.getName())
                .setMessage(msg)
                .setPositiveButton("复制哈希", (d, w) -> copy(hash))
                .setNegativeButton("关闭", null)
                .show();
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

    private void copy(String s) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) act.getSystemService(Activity.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("SHA-256", s == null ? "" : s));
            toast("已复制");
        } catch (Exception ignored) {}
    }

    // ================= 导出诊断报告 =================

    private View reportCard() {
        LinearLayout card = Ui.card(act, dark());
        LinearLayout head = Ui.hbox(act);
        head.addView(Ui.iconBadge(act, IconView.EXPORT, Ui.accent(act), Ui.tintSoft(Ui.accent(act), dark()), 34, 16));
        LinearLayout hb = Ui.vbox(act);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
        hp.leftMargin = Ui.dp(act, 10);
        hb.setLayoutParams(hp);
        hb.addView(Ui.rowTitle(act, "诊断报告", dark()));
        hb.addView(Ui.rowSub(act, "一键生成文字报告（设备信息 + 体检结果 + 最近日志），可分享给朋友或开发者帮忙分析。", dark()));
        head.addView(hb);
        card.addView(head);
        TextView gen = Ui.button(act, "生成并分享报告", true);
        gen.setOnClickListener(v -> exportReport());
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.topMargin = Ui.dp(act, 12);
        card.addView(gen, lp);
        return card;
    }

    private void exportReport() {
        new Thread(() -> {
            try {
                StringBuilder sb = new StringBuilder();
                sb.append("==== Vezfim 诊断报告 ====\n生成时间：")
                        .append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA).format(new java.util.Date()))
                        .append("\n\n-- 设备 --\n")
                        .append(DeviceProfile.summary(act)).append('\n')
                        .append("Android ").append(Build.VERSION.RELEASE).append("（API ").append(Build.VERSION.SDK_INT).append("）\n\n")
                        .append("-- 使用 --\n").append(statsText()).append("\n\n")
                        .append("-- 引擎 --\n")
                        .append("proot: ").append(Engine.present(act) ? "完整" : "缺失").append('\n')
                        .append("QEMU: ").append(QemuEngine.installed(act) ? "已安装 " + Ui.humanSize(QemuEngine.installedSize(act)) : "未安装").append('\n')
                        .append(Engine.selfTest(act)).append("\n\n")
                        .append("-- 最近日志 --\n");
                String log = EngineRuntime.tailLog(8000);
                if (log != null) {
                    String[] lines = log.split("\n");
                    for (int i = Math.max(0, lines.length - 40); i < lines.length; i++) sb.append(lines[i]).append('\n');
                }
                File dir = act.getExternalFilesDir("reports");
                if (dir == null) dir = new File(act.getFilesDir(), "reports");
                dir.mkdirs();
                File out = new File(dir, "vezfim-report-" + System.currentTimeMillis() + ".txt");
                java.io.FileOutputStream fo = new java.io.FileOutputStream(out);
                fo.write(sb.toString().getBytes("UTF-8"));
                fo.close();
                ui.post(() -> {
                    toast("报告已生成：" + out.getName());
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("text/plain");
                    share.putExtra(Intent.EXTRA_SUBJECT, "Vezfim 诊断报告");
                    share.putExtra(Intent.EXTRA_TEXT, sb.toString());
                    try { act.startActivity(Intent.createChooser(share, "分享诊断报告")); } catch (Exception ignored) {}
                });
            } catch (Exception e) {
                ui.post(() -> toast("生成失败：" + e.getMessage()));
            }
        }, "vezfim-report").start();
    }

    public void onResult(int requestCode, int resultCode, Intent data) { /* 预留 */ }

    @Override public String title() { return "工具箱"; }
}
