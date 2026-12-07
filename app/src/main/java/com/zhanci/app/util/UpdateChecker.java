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
 * <p>版别过滤（应用内更新安全）：本构建是小米澎湃OS（HyperOS）大屏版，
 * 只查询 tag 以 {@code -hyperos} 结尾、且资产名以 {@code -hyperos.apk} 结尾的 Release，
 * 因此不会把 OPPO/ColorOS 版当成更新下载下来；OPPO 版也不会选中小米版。</p>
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
    private static final String TAG_SUFFIX = Edition.TAG_SUFFIX;
    private static final String APK_SUFFIX = Edition.APK_SUFFIX;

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
                    // 只考虑本版别（-hyperos）的 release，并取版本号最高的一条。
                    for (int i = 0; i < releases.length(); i++) {
                        JSONObject release = releases.optJSONObject(i);
                        if (release == null || release.optBoolean("draft", false)) {
                            continue;
                        }
                        String tag = release.optString("tag_name", "");
                        if (!isEditionTag(tag)) {
                            continue;
                        }
                        if (best == null || compare(tag, bestTag) > 0) {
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
                                if (!name.endsWith(APK_SUFFIX)
                                        || !assetUrl.startsWith(DOWNLOAD_PREFIX)
                                        || !digest.toLowerCase(Locale.US).startsWith("sha256:")
                                        || size <= 0L || size > 100L * 1024L * 1024L) {
                                    continue;
                                }
                                apkUrl = assetUrl;
                                apkSha = digest.substring("sha256:".length()).trim();
                                apkSize = size;
                                break;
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

    /** tag 是否属于当前版别（例如 v1.9.2-hyperos）。 */
    private static boolean isEditionTag(String tag) {
        return tag != null && tag.toLowerCase(Locale.US).endsWith(TAG_SUFFIX);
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
