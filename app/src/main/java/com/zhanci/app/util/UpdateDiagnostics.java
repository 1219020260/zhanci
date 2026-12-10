package com.zhanci.app.util;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 本地更新诊断记录：只记录版本、设备与校验结果，不包含学习数据，不上传。 */
public final class UpdateDiagnostics {

    private static final String FILE = "update-diagnostics.txt";
    private static final int MAX_BYTES = 96 * 1024;

    private UpdateDiagnostics() {
    }

    public static synchronized void reset(Context context) {
        try {
            new File(context.getFilesDir(), FILE).delete();
        } catch (Throwable ignored) {
        }
    }

    public static synchronized void log(Context context, String event) {
        if (context == null || event == null) {
            return;
        }
        try {
            String time = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(new Date());
            String line = time + "  " + event + "\n";
            File file = new File(context.getFilesDir(), FILE);
            if (file.exists() && file.length() > MAX_BYTES) {
                file.delete();
            }
            FileOutputStream out = new FileOutputStream(file, true);
            out.write(line.getBytes("UTF-8"));
            out.close();
        } catch (Throwable ignored) {
        }
    }

    public static synchronized String read(Context context) {
        StringBuilder sb = new StringBuilder();
        try {
            File file = new File(context.getFilesDir(), FILE);
            if (!file.exists()) {
                return "";
            }
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            reader.close();
        } catch (Throwable ignored) {
        }
        return sb.toString();
    }

    public static String describeInstalled(Context context) {
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return "installed=" + info.versionName + "(" + info.versionCode + ")";
        } catch (Throwable e) {
            return "installed=unknown";
        }
    }

    public static String describeApk(Context context, File apk) {
        if (apk == null) {
            return "apk=null";
        }
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo archive = pm.getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            if (archive == null) {
                return "apk=" + apk.getName() + " size=" + apk.length() + " archive=unparsable";
            }
            return "apk=" + apk.getName() + " size=" + apk.length()
                    + " archive=" + archive.versionName + "(" + archive.versionCode + ")";
        } catch (Throwable e) {
            return "apk=" + apk.getName() + " size=" + apk.length() + " error=" + e.getClass().getSimpleName();
        }
    }

    public static String build(Context context) {
        StringBuilder sb = new StringBuilder();
        sb.append("词芽更新诊断\n");
        sb.append("时间：").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).append('\n');
        sb.append("设备：").append(android.os.Build.MANUFACTURER).append(' ')
                .append(android.os.Build.MODEL).append(" / Android ")
                .append(android.os.Build.VERSION.RELEASE).append('\n');
        sb.append("包名：").append(context.getPackageName()).append('\n');
        sb.append(describeInstalled(context)).append('\n');
        sb.append("\n最近更新记录：\n");
        String log = read(context);
        sb.append(log.isEmpty() ? "（暂无记录）\n" : log);
        sb.append("\n说明：本文件仅包含版本、设备和更新校验信息，不含词书/学习记录。\n");
        return sb.toString();
    }
}
