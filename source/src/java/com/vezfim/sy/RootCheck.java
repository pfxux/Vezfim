package com.vezfim.sy;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public final class RootCheck {
    public static final class Result {
        public final String line;
        public final String detail;
        public final boolean positive;
        Result(String line, String detail, boolean positive) {
            this.line = line; this.detail = detail; this.positive = positive;
        }
    }

    private RootCheck() {}

    public static Result detect() {
        String[] paths = {"/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/data/local/bin/su", "/data/local/su", "/data/local/xbin/su"};
        String found = null;
        for (String p : paths) if (new java.io.File(p).exists()) { found = p; break; }
        if (found != null) {
            try {
                Process p = new ProcessBuilder(found, "-c", "id").redirectErrorStream(true).start();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String out = r.readLine();
                p.waitFor();
                if (out != null && out.contains("uid=0")) return new Result("已 Root", "已获得 root 授权，可执行高权限操作。", true);
                return new Result("疑似 Root", "检测到 su，但未获得授权或授权已失效。", false);
            } catch (Exception e) {
                return new Result("疑似 Root", "检测到 su：" + found, false);
            }
        }
        try {
            Process p = new ProcessBuilder("/system/bin/sh", "-c", "id").redirectErrorStream(true).start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String out = r.readLine();
            p.waitFor();
            if (out != null && out.contains("uid=0")) return new Result("当前为 Root", "当前进程身份即为 uid=0。", true);
        } catch (Exception ignored) {}
        return new Result("未 Root", "常规权限运行，核心下载与管理功能不受影响。", true);
    }
}
