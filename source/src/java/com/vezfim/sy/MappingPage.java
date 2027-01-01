package com.vezfim.sy;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class MappingPage extends Page {
    private static final String[] DESCRIPTIONS = {
            "宿主真实使用手机摄像头，虚拟数据提供测试画面",
            "宿主真实使用手机麦克风，虚拟数据提供静音音源",
            "宿主真实使用设备定位，虚拟数据提供固定坐标",
            "映射 Wi-Fi 扫描结果与连接状态；宿主模式需相应权限",
            "映射蓝牙扫描与设备状态；宿主模式需蓝牙权限",
            "映射基站与网络状态信息；宿主模式需定位权限",
            "宿主真实透传标准传感器，虚拟数据返回固定值",
            "宿主真实触发手机震动，虚拟数据忽略震动请求",
            "宿主真实透传电量与充电状态，虚拟数据返回固定电量"
    };
    private static final int[] ICONS = {
            IconView.CHIP, IconView.ADB, IconView.MAPPING, IconView.LINK,
            IconView.LINK, IconView.LINK, IconView.CHIP, IconView.VIBRATE, IconView.CHIP
    };
    private String vmId = "";

    public MappingPage(Activity act) { super(act); }

    @Override
    public View build() {
        if (act instanceof MainActivity) ((MainActivity) act).requestDevicePermissions();
        LinearLayout root = Ui.vbox(act);
        root.addView(Ui.pageTitle(act, "设备映射", dark()));
        root.addView(Ui.pageSub(act, "九项设备能力分别配置，每台虚拟机独立保存。宿主真实、虚拟数据或禁用，按需授权。", dark()));

        List<VmStore.Vm> vms = new VmStore(act).list();
        if (!vms.isEmpty()) {
            boolean found = false;
            String active = VezfimPrefs.activeVm(act);
            for (VmStore.Vm vm : vms) if (vm.id.equals(active)) found = true;
            if (!found) vmId = vms.get(0).id;
            else vmId = active;
            final String[] names = new String[vms.size()];
            for (int i = 0; i < vms.size(); i++) names[i] = vms.get(i).name;
            final int[] sel = {0};
            for (int i = 0; i < vms.size(); i++) if (vms.get(i).id.equals(vmId)) sel[0] = i;
            LinearLayout picker = Ui.card(act, dark());
            LinearLayout row = Ui.hbox(act);
            row.addView(Ui.rowSub(act, "配置实例", dark()));
            TextView pick = Ui.quietButton(act, vms.get(sel[0]).name);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.leftMargin = Ui.dp(act, 10);
            row.addView(pick, p);
            row.addView(new View(act), Ui.weight());
            picker.addView(row);
            pick.setOnClickListener(v -> new android.app.AlertDialog.Builder(act).setTitle("选择虚拟机")
                    .setSingleChoiceItems(names, sel[0], (d, which) -> sel[0] = which)
                    .setNegativeButton("取消", null)
                    .setPositiveButton("确定", (d, w) -> {
                        vmId = vms.get(sel[0]).id;
                        VezfimPrefs.setActiveVm(act, vmId);
                        redraw();
                    }).show());
            root.addView(picker);
        }

        root.addView(Ui.sectionHeader(act, "九项能力 · 每项独立配置", dark()));
        for (int i = 0; i < VezfimPrefs.DEVICES.length; i++) {
            final String device = VezfimPrefs.DEVICES[i];
            final String mode = vmId.isEmpty() ? VezfimPrefs.device(act, device)
                    : VezfimPrefs.deviceFor(act, vmId, device);
            LinearLayout card = Ui.card(act, dark());
            LinearLayout row = Ui.hbox(act);
            LinearLayout badge = Ui.hbox(act);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(Ui.round(Ui.soft(act), 9, act));
            badge.addView(icon(ICONS[i], Ui.accent(act), 18));
            row.addView(badge);
            LinearLayout box = Ui.vbox(act);
            box.setLayoutParams(Ui.weight());
            box.addView(Ui.rowTitle(act, device, dark()));
            box.addView(Ui.rowSub(act, DESCRIPTIONS[i], dark()));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
            bp.leftMargin = Ui.dp(act, 10);
            row.addView(box, bp);
            int color = "宿主真实".equals(mode) ? Ui.accent(act) : ("禁用".equals(mode) ? Ui.DANGER : Ui.OK);
            row.addView(Ui.pill(act, mode, color, Ui.soft(act)));
            card.addView(row);
            card.setOnClickListener(v -> new android.app.AlertDialog.Builder(act)
                    .setTitle(device + " · 映射模式")
                    .setSingleChoiceItems(VezfimPrefs.MODES, java.util.Arrays.asList(VezfimPrefs.MODES).indexOf(mode), (d, which) -> {
                        String chosen = VezfimPrefs.MODES[which];
                        if (vmId.isEmpty()) VezfimPrefs.setDevice(act, device, chosen);
                        else VezfimPrefs.setDeviceFor(act, vmId, device, chosen);
                        toast(device + "：" + chosen);
                        redraw();
                    })
                    .setNegativeButton("取消", null)
                    .setPositiveButton("确定", (d, w) -> redraw()).show());
            card.setClickable(true);
            root.addView(card);
        }

        root.addView(Ui.sectionHeader(act, "自定义虚拟数据", dark()));
        root.addView(customCard("Wi-Fi 列表（每行一个：SSID|安全类型|信号强度）", VezfimPrefs.KEY_CUSTOM_WIFI));
        root.addView(customCard("蓝牙设备（每行一个：名称|MAC|类型）", VezfimPrefs.KEY_CUSTOM_BT));
        root.addView(customCard("基站信息（每行一个：MCC|MNC|小区 ID）", VezfimPrefs.KEY_CUSTOM_CELL));

        LinearLayout reset = Ui.card(act, dark());
        TextView btn = Ui.quietButton(act, "恢复默认映射");
        btn.setOnClickListener(v -> {
            if (!vmId.isEmpty()) VezfimPrefs.resetDevices(act, vmId);
            for (String d : VezfimPrefs.DEVICES) VezfimPrefs.setDevice(act, d, "虚拟数据");
            toast("已恢复默认映射");
            redraw();
        });
        reset.addView(btn);
        root.addView(reset);
        return root;
    }

    private View customCard(final String title, final String key) {
        LinearLayout card = Ui.card(act, dark());
        card.addView(Ui.rowTitle(act, title, dark()));
        String current = VezfimPrefs.custom(act, key);
        card.addView(Ui.rowSub(act, current.isEmpty() ? "未设置，使用内置默认虚拟数据" : current.split("\n").length + " 条自定义记录", dark()));
        TextView edit = Ui.quietButton(act, "编辑");
        edit.setOnClickListener(v -> {
            final EditText input = new EditText(act);
            input.setText(current);
            input.setHint(title);
            input.setMinLines(3);
            input.setGravity(Gravity.TOP | Gravity.START);
            int pad = Ui.dp(act, 14);
            input.setPadding(pad, pad, pad, pad);
            new android.app.AlertDialog.Builder(act).setTitle(title).setView(input)
                    .setNegativeButton("取消", null)
                    .setPositiveButton("保存", (d, w) -> {
                        VezfimPrefs.setCustom(act, key, input.getText().toString().trim());
                        toast("已保存自定义数据");
                        redraw();
                    }).show();
        });
        LinearLayout.LayoutParams p = Ui.fill();
        p.topMargin = Ui.dp(act, 10);
        edit.setLayoutParams(p);
        card.addView(edit);
        return card;
    }

    private IconView icon(int kind, int color, int sizeDp) {
        IconView iv = new IconView(act, kind, color);
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(act, sizeDp), Ui.dp(act, sizeDp)));
        return iv;
    }

    @Override public String title() { return "设备映射"; }
}
