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
import java.util.Locale;

/**
 * 通过 GitHub Releases 检查更新（仅联网获取版本信息，不上传任何学习数据）。
 *
 * <p>统一包（v1.10.0 起）：同时接受正式 tag（{@code vX.Y.Z}）与历史版别 tag
 * （{@code vX.Y.Z-hyperos}），按语义版本取最高；同版本优先正式 tag。
 * 这样旧的小米版用户能收到统一包更新，统一包用户也只会在有更高版本时被提示。</p>
 *
 * <p>{@code /releases} 列表包含 prerelease（小米版按发布方案使用 pre-release），
 * 这里按版本号取最高的匹配 Release；下载阶段仍由 {@link UpdateDownloader}
 * 校验 SHA-256、包名、versionCode 与签名证书。</p>
 */
public final class UpdateChecker {

    private static final String TAG = "UpdateChecker";
    private static final String API =
            "https://api.github.com/repos/1219020260/zhanci/releases?per_page=30";
    private static final String RELEASES_PAGE =
            "https://github.com/1219020260/zhanci/releases";
    private static final String DOWNLOAD_PREFIX =
            "https://github.com/1219020260/zhanci/releases/download/";
    private static final String APK_PREFIX = "ciya-";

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
                    JSONArray releases = new JSONArray(body.toString());
                    JSONObject best = null;
                    String bestTag = null;
                    // 统一包：正式 tag 与历史 -hyperos tag 都可参与，取版本最高的一条。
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
                        // 还没有本版别的 Release（或刚建仓尚未发布）：不提示更新，引导去 Release 页。
                        result = new Result(false, current, RELEASES_PAGE, null,
                                null, null, 0L, null);
                    } else {
                        String pageUrl = best.optString("html_url", RELEASES_PAGE);
                        if (!pageUrl.startsWith("https://github.com/1219020260/zhanci/releases/")) {
                            pageUrl = RELEASES_PAGE;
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
                                if (!name.startsWith(APK_PREFIX)
                                        || !name.endsWith(".apk")
                                        || !assetUrl.startsWith(DOWNLOAD_PREFIX)
                                        || !digest.toLowerCase(Locale.US).startsWith("sha256:")
                                        || size <= 0L || size > 100L * 1024L * 1024L) {
                                    continue;
                                }
                                // 同一 Release 可能同时挂统一包与历史 -hyperos 包：优先版本号精确匹配的正式包
                                int score = 0;
                                if (!tagVersion.isEmpty() && name.equals("ciya-" + tagVersion + ".apk")) {
                                    score = 3;
                                } else if (!tagVersion.isEmpty()
                                        && name.startsWith("ciya-" + tagVersion)) {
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
                        result = new Result(compare(bestTag, current) > 0, bestTag, pageUrl,
                                notes, apkUrl, apkSha, apkSize, null);
                    }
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

    /** 是否是可用于更新的 tag：v1.9.4 或历史 v1.9.4-hyperos。 */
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

    /** v1.9.4 / v1.9.4-hyperos → 1.9.4；无法解析时返回空串。 */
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
