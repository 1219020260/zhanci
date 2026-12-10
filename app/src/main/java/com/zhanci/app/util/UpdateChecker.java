package com.zhanci.app.util;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/**
 * 检查更新：优先国内 Gitee 更新源，失败时回退 GitHub Releases。
 * 只获取版本元数据，不上传学习数据；APK 下载与安装仍由 UpdateDownloader/UpdateInstaller 校验。
 */
public final class UpdateChecker {

    private static final String TAG = "UpdateChecker";
    private static final String GITEE_MANIFEST =
            "https://gitee.com/api/v5/repos/shen-zixiang999/zhanci/contents/dist/update.json?ref=main";
    private static final String GITEE_REPO =
            "https://gitee.com/shen-zixiang999/zhanci";
    private static final String GITEE_APK_PREFIX =
            "https://gitee.com/shen-zixiang999/zhanci/raw/main/dist/";

    private static final String GITHUB_API =
            "https://api.github.com/repos/1219020260/zhanci/releases?per_page=30";
    private static final String GITHUB_RELEASES =
            "https://github.com/1219020260/zhanci/releases";
    private static final String GITHUB_DOWNLOAD_PREFIX =
            "https://github.com/1219020260/zhanci/releases/download/";

    public interface Callback {
        void onResult(Result result);
    }

    public static final class Result {
        public final boolean hasUpdate;
        public final int latestVersionCode;
        public final String latestTag;
        public final String latestUrl;
        public final String notes;
        public final String apkUrl;
        public final String apkSha256;
        public final long apkSize;
        public final String error;

        Result(boolean hasUpdate, int latestVersionCode, String latestTag, String latestUrl, String notes,
               String apkUrl, String apkSha256, long apkSize, String error) {
            this.hasUpdate = hasUpdate;
            this.latestVersionCode = latestVersionCode;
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
                Result result = null;
                try {
                    result = checkGitee(context);
                } catch (Throwable e) {
                    Log.w(TAG, "gitee check failed", e);
                }
                if (result == null) {
                    result = checkGithub(context);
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

    /** 国内主源：Gitee 仓库中的静态 update.json。 */
    private static Result checkGitee(Context context) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(GITEE_MANIFEST);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(6000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent", "Ciya-Android");
            if (connection.getResponseCode() != 200) {
                return null;
            }
            String body = readBody(connection, 128 * 1024);
            JSONObject api = new JSONObject(body);
            String encoded = api.optString("content", "");
            if (encoded.isEmpty()) {
                return null;
            }
            String manifestJson = new String(
                    Base64.decode(encoded, Base64.DEFAULT), "UTF-8");
            JSONObject json = new JSONObject(manifestJson);
            String versionName = json.optString("versionName", "").trim();
            int versionCode = json.optInt("versionCode", 0);
            String tag = json.optString("latestTag", "").trim();
            if (versionName.isEmpty()) {
                return null;
            }
            if (tag.isEmpty()) {
                tag = "v" + versionName;
            }
            String pageUrl = json.optString("latestUrl", GITEE_REPO);
            if (!pageUrl.startsWith("https://gitee.com/shen-zixiang999/zhanci")) {
                pageUrl = GITEE_REPO;
            }
            String apkUrl = json.optString("apkUrl", "").trim();
            String sha = json.optString("sha256", "").trim().toLowerCase(Locale.US);
            long size = json.optLong("size", 0L);
            if (!apkUrl.startsWith(GITEE_APK_PREFIX) || !apkUrl.endsWith(".apk")
                    || sha.length() != 64 || !sha.matches("[0-9a-f]{64}")
                    || size <= 0L || size > 100L * 1024L * 1024L) {
                return null;
            }
            String notes = json.optString("notes", "");
            if (notes.length() > 1000) {
                notes = notes.substring(0, 1000);
            }
            String current = currentVersion(context);
            int currentCode = currentVersionCode(context);
            int cmp = compare(versionName, current);
            if (cmp < 0) {
                return null; // 国内源比当前旧时回退 GitHub，避免误报
            }
            // 硬门槛：清单的 versionCode 必须高于已安装版本，防止旧缓存/旧 APK 再次触发安装。
            if (versionCode <= 0 || versionCode < currentCode) {
                return null; // 清单比当前版本旧：回退 GitHub，避免把旧包当成更新
            }
            if (versionCode == currentCode) {
                return new Result(false, versionCode, tag, pageUrl, notes,
                        null, null, 0L, null);
            }
            return new Result(cmp > 0 || versionCode > currentCode, versionCode,
                    tag, pageUrl, notes, apkUrl, sha, size, null);
        } catch (Throwable e) {
            Log.w(TAG, "gitee manifest failed", e);
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** 备用源：GitHub Releases（保留历史 -hyperos tag 兼容）。 */
    private static Result checkGithub(Context context) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(GITHUB_API);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty("User-Agent", "Ciya-Android");
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            if (connection.getResponseCode() != 200) {
                throw new IllegalStateException("http " + connection.getResponseCode());
            }
            String body = readBody(connection, 512 * 1024);
            JSONArray releases = new JSONArray(body);
            JSONObject best = null;
            String bestTag = null;
            for (int i = 0; i < releases.length(); i++) {
                JSONObject release = releases.optJSONObject(i);
                if (release == null || release.optBoolean("draft", false)) {
                    continue;
                }
                String tag = release.optString("tag_name", "");
                if (!isEditionTag(tag)) {
                    continue;
                }
                int cmp = best == null ? 1 : compare(tag, bestTag);
                if (cmp > 0 || (cmp == 0 && isStableTag(tag) && !isStableTag(bestTag))) {
                    best = release;
                    bestTag = tag;
                }
            }
            String current = currentVersion(context);
            if (best == null) {
                return new Result(false, 0, current, GITHUB_RELEASES, null,
                        null, null, 0L, null);
            }
            String pageUrl = best.optString("html_url", GITHUB_RELEASES);
            if (!pageUrl.startsWith("https://github.com/1219020260/zhanci/releases/")) {
                pageUrl = GITHUB_RELEASES;
            }
            String notes = best.optString("body", "");
            if (notes.length() > 1000) {
                notes = notes.substring(0, 1000);
            }
            String apkUrl = null;
            String apkSha = null;
            long apkSize = 0L;
            String tagVersion = tagVersion(bestTag);
            int bestScore = -1;
            JSONArray assets = best.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null) {
                        continue;
                    }
                    String name = asset.optString("name", "").toLowerCase(Locale.US);
                    String assetUrl = asset.optString("browser_download_url", "");
                    String digest = asset.optString("digest", "");
                    long size = asset.optLong("size", 0L);
                    if (!name.startsWith("ciya-") || !name.endsWith(".apk")
                            || !assetUrl.startsWith(GITHUB_DOWNLOAD_PREFIX)
                            || !digest.toLowerCase(Locale.US).startsWith("sha256:")
                            || size <= 0L || size > 100L * 1024L * 1024L) {
                        continue;
                    }
                    int score = 0;
                    if (!tagVersion.isEmpty() && name.equals("ciya-" + tagVersion + ".apk")) {
                        score = 3;
                    } else if (!tagVersion.isEmpty() && name.startsWith("ciya-" + tagVersion)) {
                        score = 2;
                    } else if (!name.contains("-hyperos")) {
                        score = 1;
                    }
                    if (score > bestScore) {
                        bestScore = score;
                        apkUrl = assetUrl;
                        apkSha = digest.substring("sha256:".length()).trim();
                        apkSize = size;
                    }
                }
            }
            return new Result(compare(bestTag, current) > 0, 0, bestTag, pageUrl,
                    notes, apkUrl, apkSha, apkSize, null);
        } catch (Throwable e) {
            Log.w(TAG, "github check failed", e);
            return new Result(false, 0, null, null, null, null, null, 0L, e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readBody(HttpURLConnection connection, int max) throws Exception {
        StringBuilder body = new StringBuilder();
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), "UTF-8"));
        char[] buf = new char[4096];
        int read;
        while ((read = reader.read(buf)) > 0) {
            if (body.length() + read > max) {
                throw new IllegalStateException("response too large");
            }
            body.append(buf, 0, read);
        }
        reader.close();
        return body.toString();
    }

    private static boolean isEditionTag(String tag) {
        if (tag == null) {
            return false;
        }
        String clean = tag.trim().toLowerCase(Locale.US);
        if (clean.startsWith("v")) {
            clean = clean.substring(1);
        }
        if (clean.endsWith("-hyperos")) {
            clean = clean.substring(0, clean.length() - "-hyperos".length());
        }
        return clean.matches("\\d+(\\.\\d+){1,2}");
    }

    private static String tagVersion(String tag) {
        if (tag == null) {
            return "";
        }
        String clean = tag.trim().toLowerCase(Locale.US);
        if (clean.startsWith("v")) {
            clean = clean.substring(1);
        }
        if (clean.endsWith("-hyperos")) {
            clean = clean.substring(0, clean.length() - "-hyperos".length());
        }
        return clean;
    }

    private static boolean isStableTag(String tag) {
        return tag != null && !tag.toLowerCase(Locale.US).endsWith("-hyperos");
    }

    private static int currentVersionCode(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionCode;
        } catch (Throwable ignored) {
            return 0;
        }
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
