package com.vezfim.sy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BootPage extends Page {

    private static final int REQ_IMPORT = 1001;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout listBox;

    public BootPage(Activity act) {
        super(act);
    }

    @Override
    public String title() {
        return "启动";
    }

    @Override
    public View build() {
        boolean dark = dark();
        LinearLayout col = Ui.vbox(act);
        col.addView(Ui.pageTitle(act, "启动", dark));
        col.addView(Ui.pageSub(act, "选择本地镜像即可进入运行界面，支持 .iso / .img / .qcow2 / .raw。", dark));

        LinearLayout actions = Ui.hbox(act);
        LinearLayout.LayoutParams alp = Ui.fill();
        alp.topMargin = Ui.dp(act, 14);
        actions.setLayoutParams(alp);
        TextView imp = Ui.primaryButton(act, "导入镜像", dark);
        imp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startImport();
            }
        });
        actions.addView(imp);
        TextView where = Ui.ghostButton(act, "存储位置", dark);
        where.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(act, new MirrorStore(act).dir().getAbsolutePath(), Toast.LENGTH_LONG).show();
            }
        });
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.leftMargin = Ui.dp(act, 8);
        actions.addView(where, wlp);
        col.addView(actions);

        listBox = Ui.vbox(act);
        col.addView(listBox);
        renderList();
        return col;
    }

    public void refresh() {
        if (listBox != null) {
            renderList();
        }
    }

    private void renderList() {
        boolean dark = dark();
        listBox.removeAllViews();
        List<File> files = new MirrorStore(act).list();
        listBox.addView(Ui.sectionHeader(act, "本地镜像 · " + files.size() + " 个", dark));
        if (files.isEmpty()) {
            LinearLayout card = Ui.card(act, dark);
            card.addView(Ui.rowTitle(act, "还没有镜像", dark));
            card.addView(Ui.rowSub(act, "先到「下载」页下载，或用上方「导入镜像」从手机里选一个镜像文件。", dark));
            listBox.addView(card);
            return;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA);
        for (int i = 0; i < files.size(); i++) {
            final File f = files.get(i);
            LinearLayout card = Ui.card(act, dark);
            LinearLayout top = Ui.hbox(act);
            LinearLayout left = Ui.vbox(act);
            left.setLayoutParams(Ui.weight(1f));
            left.addView(Ui.rowTitle(act, f.getName(), dark));
            left.addView(Ui.rowSub(act, Ui.humanSize(f.length()) + " · " + fmt.format(new Date(f.lastModified())), dark));
            top.addView(left);

            TextView run = Ui.primaryButton(act, "启动", dark);
            run.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boot(f);
                }
            });
            top.addView(run);
            card.addView(top);

            LinearLayout ops = Ui.hbox(act);
            LinearLayout.LayoutParams olp = Ui.fill();
            olp.topMargin = Ui.dp(act, 10);
            ops.setLayoutParams(olp);
            TextView del = Ui.dangerButton(act, "删除", dark);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(f);
                }
            });
            ops.addView(del);
            card.addView(ops);
            listBox.addView(card);
        }
    }

    private void boot(File f) {
        Intent it = new Intent(act, LaunchActivity.class);
        it.putExtra("path", f.getAbsolutePath());
        act.startActivity(it);
    }

    private void confirmDelete(final File f) {
        new AlertDialog.Builder(act)
                .setTitle("删除镜像")
                .setMessage("将从本机删除 " + f.getName() + "（" + Ui.humanSize(f.length()) + "），此操作不可恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (new MirrorStore(act).delete(f)) {
                            Toast.makeText(act, "已删除", Toast.LENGTH_SHORT).show();
                            renderList();
                        } else {
                            Toast.makeText(act, "删除失败", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .show();
    }

    private void startImport() {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("*/*");
        try {
            act.startActivityForResult(it, REQ_IMPORT);
        } catch (Exception e) {
            Toast.makeText(act, "无法打开文件选择器", Toast.LENGTH_SHORT).show();
        }
    }

    public void onResult(int request, int result, Intent data) {
        if (request != REQ_IMPORT || result != Activity.RESULT_OK || data == null) {
            return;
        }
        final android.net.Uri uri = data.getData();
        if (uri == null) {
            return;
        }
        Toast.makeText(act, "正在导入…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    InputStream in = act.getContentResolver().openInputStream(uri);
                    if (in == null) {
                        throw new IllegalStateException("无法读取文件");
                    }
                    final File dest = new MirrorStore(act).importFrom(in, displayName(uri));
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(act, "已导入 " + dest.getName(), Toast.LENGTH_SHORT).show();
                            renderList();
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(act, "导入失败：" + (e.getMessage() == null ? e.toString() : e.getMessage()),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }, "vezfim-import").start();
    }

    private String displayName(android.net.Uri uri) {
        ContentResolver cr = act.getContentResolver();
        Cursor c = null;
        try {
            c = cr.query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String n = c.getString(idx);
                    if (n != null && n.length() > 0) {
                        return n;
                    }
                }
            }
        } catch (Exception ignored) {
            // 部分 provider 不支持查询，退回路径名
        } finally {
            if (c != null) {
                c.close();
            }
        }
        String last = uri.getLastPathSegment();
        return last == null ? "image.img" : last;
    }
}