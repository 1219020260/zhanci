package com.zhanci.app.util;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** 通过 GitHub Releases 检查更新（仅联网获取版本信息，不上传任何学习数据）。 */
public final class UpdateChecker {

    private static final String TAG = "UpdateChecker";
    private static final String API = "https://api.github.com/repos/1219020260/zhanci/releases/latest";

    public interface Callback {
        void onResult(Result result);
    }

    public static final class Result {
        public final boolean hasUpdate;
        public final String latestTag;
        public final String latestUrl;
        public final String notes;
        public final String apkUrl;
        public final String apkSha256;
        public final long apkSize;
        public final String error;

        Result(boolean hasUpdate, String latestTag, String latestUrl, String notes,
               String apkUrl, String apkSha256, long apkSize, String error) {
            this.hasUpdate = hasUpdate;
            this.latestTag = latestTag;
            this.latestUrl = latestUrl;
            this.notes = notes;
            this.apkUrl = apkUrl;
            this.apkSha256 = apkSha256;
            this.apkSize = apkSize;
            this.error = error;
        }
    }

    private UpdateChecker() {
    }

    public static void check(final Context context, final Callback callback) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                Result result;
                HttpURLConnection connection = null;
                try {
                    URL url = new URL(API);
                    connection = (HttpURLConnection) url.openConnection();
                    connection.setConnectTimeout(8000);
                    connection.setReadTimeout(8000);
                    connection.setRequestProperty("User-Agent", "Ciya-Android");
                    connection.setRequestProperty("Accept", "application/vnd.github+json");
                    if (connection.getResponseCode() != 200) {
                        throw new IllegalStateException("http " + connection.getResponseCode());
                    }
                    StringBuilder body = new StringBuilder();
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(connection.getInputStream(), "UTF-8"));
                    char[] buf = new char[4096];
                    int read;
                    while ((read = reader.read(buf)) > 0) {
                        if (body.length() + read > 512 * 1024) {
                            throw new IllegalStateException("response too large");
                        }
                        body.append(buf, 0, read);
                    }
                    reader.close();
                    JSONObject json = new JSONObject(body.toString());
                    String tag = json.optString("tag_name", "");
                    String pageUrl = json.optString("html_url", "https://github.com/1219020260/zhanci/releases");
                    if (!pageUrl.startsWith("https://github.com/1219020260/zhanci/releases/")) {
                        pageUrl = "https://github.com/1219020260/zhanci/releases";
                    }
                    String notes = json.optString("body", "");
                    if (notes.length() > 1000) {
                        notes = notes.substring(0, 1000);
                    }
                    String apkUrl = null;
                    String apkSha = null;
                    long apkSize = 0L;
                    JSONArray assets = json.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject asset = assets.optJSONObject(i);
                            if (asset == null) {
                                continue;
                            }
                            String name = asset.optString("name", "");
                            String assetUrl = asset.optString("browser_download_url", "");
                            String digest = asset.optString("digest", "");
                            long size = asset.optLong("size", 0L);
                            if (!name.endsWith(".apk")
                                    || !assetUrl.startsWith("https://github.com/1219020260/zhanci/releases/download/")
                                    || !digest.toLowerCase().startsWith("sha256:")
                                    || size <= 0L || size > 100L * 1024L * 1024L) {
                                continue;
                            }
                            apkUrl = assetUrl;
                            apkSha = digest.substring("sha256:".length()).trim();
                            apkSize = size;
                            break;
                        }
                    }
                    String current = currentVersion(context);
                    result = new Result(compare(tag, current) > 0, tag, pageUrl, notes,
                            apkUrl, apkSha, apkSize, null);
                } catch (Throwable e) {
                    Log.w(TAG, "check failed", e);
                    result = new Result(false, null, null, null, null, null, 0L, e.getMessage());
                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
                final Result finalResult = result;
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.onResult(finalResult);
                    }
                });
            }
        }, "ciya-update-check").start();
    }

    private static String currentVersion(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return info.versionName == null ? "0" : info.versionName;
        } catch (Exception ignored) {
            return "0";
        }
    }

    private static int compare(String a, String b) {
        int[] aa = parse(a);
        int[] bb = parse(b);
        for (int i = 0; i < 3; i++) {
            if (aa[i] != bb[i]) {
                return aa[i] > bb[i] ? 1 : -1;
            }
        }
        return 0;
    }

    private static int[] parse(String version) {
        int[] out = new int[]{0, 0, 0};
        if (version == null) {
            return out;
        }
        String clean = version.trim();
        if (clean.startsWith("v") || clean.startsWith("V")) {
            clean = clean.substring(1);
        }
        int cut = clean.indexOf('-');
        if (cut >= 0) {
            clean = clean.substring(0, cut);
        }
        String[] parts = clean.split("\\.");
        for (int i = 0; i < 3 && i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i].replaceAll("[^0-9]", ""));
            } catch (Exception ignored) {
                out[i] = 0;
            }
        }
        return out;
    }
}