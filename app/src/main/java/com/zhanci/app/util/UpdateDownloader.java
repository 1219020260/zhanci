package com.zhanci.app.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;

/** 从 GitHub Release 下载 APK：固定主机 + 大小上限 + SHA-256 校验 + 可取消。 */
public final class UpdateDownloader {

    private static final long MAX_BYTES = 100L * 1024L * 1024L;
    private static final String FILE_PREFIX = "ciya-update-";

    public interface Callback {
        void onProgress(int percent);

        void onSuccess(File apk);

        void onFailure(String message);
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean cancelled;
    private volatile HttpURLConnection connection;

    public void cancel() {
        cancelled = true;
        HttpURLConnection c = connection;
        if (c != null) {
            try {
                c.disconnect();
            } catch (Exception ignored) {
            }
        }
    }

    public void download(final Context context, final String url, final String expectedSha256,
                         final long expectedSize, final Callback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                File part = null;
                try {
                    boolean gitee = url != null && url.startsWith("https://gitee.com/shen-zixiang999/zhanci/raw/main/dist/");
                    boolean github = url != null && url.startsWith("https://github.com/1219020260/zhanci/releases/download/");
                    if (!gitee && !github) {
                        throw new IllegalStateException("下载地址不受信任");
                    }
                    if (expectedSha256 == null || expectedSha256.length() != 64) {
                        throw new IllegalStateException("缺少安装包校验值");
                    }
                    URL parsed = new URL(url);
                    if (!"https".equalsIgnoreCase(parsed.getProtocol())
                            || (!"github.com".equalsIgnoreCase(parsed.getHost())
                            && !"gitee.com".equalsIgnoreCase(parsed.getHost()))) {
                        throw new IllegalStateException("下载地址不受信任");
                    }
                    File dir = new File(context.getCacheDir(), "update");
                    if (!dir.exists() && !dir.mkdirs()) {
                        throw new IllegalStateException("无法创建下载目录");
                    }
                    String fileName = FILE_PREFIX + System.currentTimeMillis() + ".apk";
                    File target = new File(dir, fileName);
                    part = new File(dir, fileName + ".part");
                    if (part.exists() && !part.delete()) {
                        throw new IllegalStateException("无法清理旧下载");
                    }
                    connection = (HttpURLConnection) parsed.openConnection();
                    connection.setConnectTimeout(10000);
                    connection.setReadTimeout(15000);
                    connection.setInstanceFollowRedirects(true);
                    connection.setRequestProperty("User-Agent", "Ciya-Android");
                    connection.setRequestProperty("Accept", "application/octet-stream");
                    int code = connection.getResponseCode();
                    if (code != 200) {
                        throw new IllegalStateException("下载失败 HTTP " + code);
                    }
                    URL finalUrl = connection.getURL();
                    String finalHost = finalUrl == null ? "" : finalUrl.getHost();
                    if (!"https".equalsIgnoreCase(finalUrl == null ? "" : finalUrl.getProtocol())
                            || !("github.com".equalsIgnoreCase(finalHost)
                            || "gitee.com".equalsIgnoreCase(finalHost)
                            || finalHost.toLowerCase(Locale.US).endsWith(".githubusercontent.com")
                            || finalHost.toLowerCase(Locale.US).endsWith(".giteeusercontent.com"))) {
                        throw new IllegalStateException("下载被重定向到不受信任的主机");
                    }
                    // getContentLengthLong() 需 API 24，minSdk 23 用 getContentLength() 兜底。
                    long total = connection.getContentLength();
                    if (total <= 0L) {
                        total = expectedSize;
                    }
                    if (total > MAX_BYTES || (expectedSize > 0L && total > expectedSize + 2L * 1024L * 1024L)) {
                        throw new IllegalStateException("安装包大小异常");
                    }
                    MessageDigest digest = MessageDigest.getInstance("SHA-256");
                    FileOutputStream out = new FileOutputStream(part);
                    InputStream in = connection.getInputStream();
                    byte[] buf = new byte[8192];
                    long done = 0L;
                    int lastPercent = -1;
                    int read;
                    while ((read = in.read(buf)) > 0) {
                        if (cancelled) {
                            throw new IllegalStateException("已取消");
                        }
                        done += read;
                        if (done > MAX_BYTES
                                || (expectedSize > 0L && done > expectedSize + 2L * 1024L * 1024L)) {
                            throw new IllegalStateException("安装包大小异常");
                        }
                        out.write(buf, 0, read);
                        digest.update(buf, 0, read);
                        int percent = total > 0L ? (int) Math.min(99L, done * 100L / total) : 0;
                        if (percent != lastPercent) {
                            lastPercent = percent;
                            postProgress(callback, percent);
                        }
                    }
                    out.flush();
                    out.close();
                    in.close();
                    if (cancelled) {
                        throw new IllegalStateException("已取消");
                    }
                    StringBuilder hex = new StringBuilder(64);
                    for (byte b : digest.digest()) {
                        hex.append(String.format(Locale.US, "%02x", b));
                    }
                    if (!hex.toString().equalsIgnoreCase(expectedSha256)) {
                        throw new IllegalStateException("安装包校验失败，已阻止安装");
                    }
                    if (target.exists() && !target.delete()) {
                        throw new IllegalStateException("无法替换旧安装包");
                    }
                    if (!part.renameTo(target)) {
                        throw new IllegalStateException("无法保存安装包");
                    }
                    postProgress(callback, 100);
                    final File doneFile = target;
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onSuccess(doneFile);
                        }
                    });
                } catch (Throwable e) {
                    if (part != null && part.exists()) {
                        part.delete();
                    }
                    final String message = e.getMessage() == null ? "下载失败" : e.getMessage();
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onFailure(message);
                        }
                    });
                } finally {
                    HttpURLConnection c = connection;
                    if (c != null) {
                        c.disconnect();
                    }
                    connection = null;
                }
            }
        }, "ciya-update-download").start();
    }

    private void postProgress(final Callback callback, final int percent) {
        main.post(new Runnable() {
            @Override
            public void run() {
                callback.onProgress(percent);
            }
        });
    }
}