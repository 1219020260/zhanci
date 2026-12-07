package com.zhanci.app.update;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import java.io.File;
import java.security.MessageDigest;
import java.util.Locale;

/** 安装前强制校验：同包名、更高 versionCode、与当前安装包相同的签名证书。 */
public final class UpdateInstaller {

    public interface Callback {
        void onLaunched();

        void onFailure(String message);
    }

    private UpdateInstaller() {
    }

    public static void verifyAndOpen(Activity activity, File apk, Callback callback) {
        try {
            if (apk == null || !apk.isFile() || apk.length() <= 0L) {
                callback.onFailure("安装包不存在");
                return;
            }
            PackageManager pm = activity.getPackageManager();
            int flags = Build.VERSION.SDK_INT >= 28
                    ? PackageManager.GET_SIGNING_CERTIFICATES
                    : PackageManager.GET_SIGNATURES;
            PackageInfo installed = pm.getPackageInfo(activity.getPackageName(), flags);
            PackageInfo archive = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
            if (archive == null || archive.applicationInfo == null) {
                callback.onFailure("安装包无法解析");
                return;
            }
            archive.applicationInfo.sourceDir = apk.getAbsolutePath();
            archive.applicationInfo.publicSourceDir = apk.getAbsolutePath();
            if (!activity.getPackageName().equals(archive.packageName)) {
                callback.onFailure("安装包包名不匹配");
                return;
            }
            if (archive.versionCode <= installed.versionCode) {
                callback.onFailure("安装包版本不高于当前版本");
                return;
            }
            String currentSigner = signerDigest(installed);
            String updateSigner = signerDigest(archive);
            if (currentSigner == null || updateSigner == null
                    || !currentSigner.equalsIgnoreCase(updateSigner)) {
                callback.onFailure("安装包签名校验失败，已阻止安装");
                return;
            }
            if (Build.VERSION.SDK_INT >= 26 && !pm.canRequestPackageInstalls()) {
                try {
                    Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + activity.getPackageName()));
                    activity.startActivity(settings);
                } catch (Exception ignored) {
                }
                callback.onFailure("请先允许「词芽」安装未知应用，再返回重试");
                return;
            }
            Uri uri = Uri.parse("content://" + UpdateFileProvider.AUTHORITY + "/"
                    + UpdateFileProvider.APK_NAME);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.setClipData(ClipData.newRawUri("apk", uri));
            activity.startActivity(intent);
            callback.onLaunched();
        } catch (Throwable e) {
            callback.onFailure(e.getMessage() == null ? "打开安装器失败" : e.getMessage());
        }
    }

    private static String signerDigest(PackageInfo info) {
        try {
            Signature[] signatures;
            if (Build.VERSION.SDK_INT >= 28) {
                SigningInfo signingInfo = info.signingInfo;
                signatures = signingInfo == null ? null : signingInfo.getApkContentsSigners();
                if (signatures == null || signatures.length == 0) {
                    signatures = info.signatures;
                }
            } else {
                signatures = info.signatures;
            }
            if (signatures == null || signatures.length == 0) {
                return null;
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(signatures[0].toByteArray());
            StringBuilder out = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                out.append(String.format(Locale.US, "%02x", b));
            }
            return out.toString();
        } catch (Throwable e) {
            return null;
        }
    }
}
