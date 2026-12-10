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

import com.zhanci.app.util.UpdateDiagnostics;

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

    public static void verifyAndOpen(Activity activity, File apk, String expectedSha256,
                                      long expectedSize, Callback callback) {
        try {
            if (apk == null || !apk.isFile() || apk.length() <= 0L) {
                UpdateDiagnostics.log(activity, "hash check FAIL apk missing");
                callback.onFailure("安装包不存在");
                return;
            }
            if (expectedSha256 == null || expectedSha256.length() != 64) {
                UpdateDiagnostics.log(activity, "hash check FAIL expected hash missing");
                callback.onFailure("缺少安装包 SHA-256 校验值，已阻止安装");
                return;
            }
            if (expectedSize > 0L && apk.length() != expectedSize) {
                UpdateDiagnostics.log(activity, "hash check FAIL size actual=" + apk.length() + " expected=" + expectedSize);
                callback.onFailure("安装包大小与清单不一致，已阻止安装");
                return;
            }
            String actualSha = sha256File(apk);
            UpdateDiagnostics.log(activity, "hash check actual=" + actualSha + " expected=" + expectedSha256);
            if (actualSha == null || !actualSha.equalsIgnoreCase(expectedSha256)) {
                apk.delete();
                UpdateDiagnostics.log(activity, "hash check FAIL hash mismatch");
                callback.onFailure("安装包 SHA-256 校验失败，已阻止安装");
                return;
            }
            PackageManager pm = activity.getPackageManager();
            int flags = Build.VERSION.SDK_INT >= 28
                    ? PackageManager.GET_SIGNING_CERTIFICATES
                    : PackageManager.GET_SIGNATURES;
            UpdateDiagnostics.log(activity, "preflight start " + UpdateDiagnostics.describeInstalled(activity));
            PackageInfo installed = pm.getPackageInfo(activity.getPackageName(), flags);
            PackageInfo archive = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
            UpdateDiagnostics.log(activity, "preflight " + UpdateDiagnostics.describeApk(activity, apk));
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
                UpdateDiagnostics.log(activity, "preflight FAIL version installed=" + installed.versionCode + " archive=" + archive.versionCode);
                callback.onFailure("安装包版本不高于当前版本");
                return;
            }
            String currentSigner = signerDigest(installed);
            String updateSigner = signerDigest(archive);
            if (currentSigner == null || updateSigner == null
                    || !currentSigner.equalsIgnoreCase(updateSigner)) {
                UpdateDiagnostics.log(activity, "preflight FAIL signature");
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
                    + apk.getName());
            UpdateDiagnostics.log(activity, "preflight PASS, launching installer uri=" + uri
                    + " installed=" + installed.versionCode + " target=" + archive.versionCode);
            Intent intent = new Intent(Intent.ACTION_INSTALL_PACKAGE);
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

    private static String sha256File(File file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            java.io.FileInputStream in = new java.io.FileInputStream(file);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
            in.close();
            byte[] hash = digest.digest();
            StringBuilder out = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                out.append(String.format(Locale.US, "%02x", b));
            }
            return out.toString();
        } catch (Throwable e) {
            return null;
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
