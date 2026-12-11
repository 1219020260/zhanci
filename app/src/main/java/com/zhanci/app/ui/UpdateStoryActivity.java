package com.zhanci.app.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsetsController;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.update.UpdateInstaller;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.UpdateChecker;
import com.zhanci.app.util.UpdateDiagnostics;
import com.zhanci.app.util.UpdateStoryContent;
import com.zhanci.app.util.UpdateDownloader;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;

/** 软件更新二级页：大版本号、当前版本卡片与最新一次更新的故事。 */
public class UpdateStoryActivity extends android.app.Activity {

    private Store store;
    private TextView status;
    private TextView checkButton;
    private UpdateDownloader downloader;
    private UpdateDownloadDialog downloadDialog;
    private UpdateStoryContent storyContent;
    private UpdateChecker.Result pendingUpdate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = App.get(this).store();
        Ui.edgeToEdge(this);
        forceLightBars();
        setContentView(R.layout.activity_update_story);
        applyGlassTopBar();
        Ui.padTop(findViewById(R.id.update_top_bar));
        Ui.padBottom(findViewById(R.id.update_content));

        status = findViewById(R.id.tv_update_status);
        checkButton = findViewById(R.id.btn_update_check);
        TextView version = findViewById(R.id.tv_update_version);
        TextView versionSub = findViewById(R.id.tv_update_version_sub);
        TextView device = findViewById(R.id.tv_update_device);

        version.setText(currentVersion());
        device.setText(deviceName());
        versionSub.setText("当前版本 " + currentVersion() + " · 词芽 WordSprout");
        storyContent = UpdateStoryContent.load(this);
        ((TextView) findViewById(R.id.tv_update_log)).setText(
                storyContent.log.isEmpty() ? "本次更新没有附带日志。" : storyContent.log);
        ((TextView) findViewById(R.id.tv_update_story_title)).setText(storyContent.title);
        ((TextView) findViewById(R.id.tv_update_story)).setText(storyContent.story);
        status.setText("当前版本");

        Anim.pressFeedback(0.94f,
                findViewById(R.id.btn_update_back),
                findViewById(R.id.tv_update_menu),
                findViewById(R.id.btn_update_close),
                findViewById(R.id.btn_update_check));
        findViewById(R.id.btn_update_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishPage();
            }
        });
        findViewById(R.id.btn_update_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishPage();
            }
        });
        findViewById(R.id.tv_update_menu).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                OppoSheet.choice(UpdateStoryActivity.this, "更新与诊断", "查看更新来源，或导出诊断信息",
                        new CharSequence[]{"访问 Gitee 更新页", "访问 GitHub Releases", "查看更新诊断", "分享更新诊断"}, -1,
                        new OppoSheet.OnChoice() {
                            @Override
                            public void onChoice(int index) {
                                if (index == 0) {
                                    openUrl("https://gitee.com/shen-zixiang999/zhanci");
                                } else if (index == 1) {
                                    openUrl("https://github.com/1219020260/zhanci/releases");
                                } else if (index == 2) {
                                    showDiagnostics();
                                } else {
                                    shareDiagnostics();
                                }
                            }
                        });
            }
        });
        checkButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pendingUpdate != null) {
                    showUpdateDetails(pendingUpdate);
                } else {
                    checkForUpdate();
                }
            }
        });
    }

    private void applyGlassTopBar() {
        final View top = findViewById(R.id.update_top_bar);
        final View backdrop = findViewById(R.id.update_backdrop);
        if (top == null || backdrop == null) {
            return;
        }
        top.post(new Runnable() {
            @Override
            public void run() {
                try {
                    int w = top.getWidth();
                    int h = top.getHeight();
                    if (w <= 0 || h <= 0) {
                        return;
                    }
                    final float scale = 0.10f;
                    int sw = Math.max(8, Math.round(w * scale));
                    int sh = Math.max(8, Math.round(h * scale));
                    Bitmap small = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
                    Canvas smallCanvas = new Canvas(small);
                    smallCanvas.scale(sw / (float) w, sh / (float) h);
                    backdrop.draw(smallCanvas);
                    Bitmap blurred = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                    Canvas out = new Canvas(blurred);
                    Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
                    out.drawBitmap(small, null, new Rect(0, 0, w, h), paint);
                    out.drawColor(0x4D070A14);
                    top.setBackground(new BitmapDrawable(getResources(), blurred));
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private void checkForUpdate() {
        if (store.isGuest()) {
            Ui.toast(this, "访客模式不联网，请先同意隐私政策");
            return;
        }
        checkButton.setClickable(false);
        checkButton.setText("检查中…");
        status.setText("正在检查更新…");
        UpdateChecker.check(this, new UpdateChecker.Callback() {
            @Override
            public void onResult(UpdateChecker.Result result) {
                checkButton.setClickable(true);
                if (result.error != null) {
                    status.setText("检查失败，请稍后再试");
                    checkButton.setText("再检查一次");
                } else if (!result.hasUpdate) {
                    status.setText("已是最新版本");
                    checkButton.setText("再检查一次");
                    OppoDialog.message(UpdateStoryActivity.this, "已是最新版本",
                            "当前版本 v" + currentVersion() + " 已经是最新版本了。");
                } else {
                    UpdateDiagnostics.log(UpdateStoryActivity.this,
                            "check update found manifest=" + result.latestTag
                                    + " code=" + result.latestVersionCode
                                    + " current=" + currentVersion());
                    pendingUpdate = result;
                    status.setText("发现新版本 " + result.latestTag);
                    checkButton.setText("查看更新详情");
                    showUpdateDetails(result);
                }
            }
        });
    }

    /** 先完整展示版本号、更新说明与安装提示，用户确认后才开始下载。 */
    private void showUpdateDetails(final UpdateChecker.Result result) {
        new UpdateDetailsDialog(this, result, storyContent, new UpdateDetailsDialog.Listener() {
            @Override
            public void onDownload() {
                pendingUpdate = null;
                checkButton.setClickable(false);
                checkButton.setText("下载中…");
                startDownload(result);
            }
        }).show();
    }

    /** 不跳浏览器：走现有下载器，下载完成后校验签名并调起系统安装器。 */
    private void startDownload(final UpdateChecker.Result result) {
        if (result == null || result.apkUrl == null || result.apkSha256 == null) {
            checkButton.setClickable(true);
            checkButton.setText("检查更新");
            OppoDialog.message(this, "更新失败", "这个版本没有可用的安装包");
            return;
        }
        if (downloader != null) {
            downloader.cancel();
        }
        if (downloadDialog != null && downloadDialog.isShowing()) {
            downloadDialog.dismiss();
        }
        checkButton.setClickable(false);
        downloadDialog = new UpdateDownloadDialog(this, result.latestTag,
                new UpdateDownloadDialog.Listener() {
                    @Override
                    public void onCancel() {
                        if (downloader != null) {
                            downloader.cancel();
                        }
                        checkButton.setClickable(true);
                        checkButton.setText("检查更新");
                        Ui.toast(UpdateStoryActivity.this, "已取消更新");
                    }
                });
        downloadDialog.show();
        UpdateDiagnostics.log(this, "download start url=" + result.apkUrl
                + " sha=" + result.apkSha256 + " size=" + result.apkSize
                + " target=" + result.latestTag);
        downloader = new UpdateDownloader();
        downloader.download(this, result.apkUrl, result.apkSha256, result.apkSize,
                new UpdateDownloader.Callback() {
                    @Override
                    public void onProgress(int percent) {
                        if (downloadDialog != null && downloadDialog.isShowing()) {
                            downloadDialog.setProgress(percent);
                        }
                    }

                    @Override
                    public void onSuccess(File apk) {
                        UpdateDiagnostics.log(UpdateStoryActivity.this,
                                "download done " + UpdateDiagnostics.describeApk(UpdateStoryActivity.this, apk));
                        if (downloadDialog != null) {
                            downloadDialog.setProgress(100);
                            downloadDialog.setStatus(R.string.update_download_verifying);
                            downloadDialog.dismiss();
                        }
                        UpdateInstaller.verifyAndOpen(UpdateStoryActivity.this, apk, result.apkSha256, result.apkSize,
                                new UpdateInstaller.Callback() {
                                    @Override
                                    public void onLaunched() {
                                    }

                                    @Override
                                    public void onFailure(String message) {
                                        UpdateDiagnostics.log(UpdateStoryActivity.this,
                                                "install preflight FAIL " + message);
                                        checkButton.setClickable(true);
                                        checkButton.setText("检查更新");
                                        OppoDialog.message(UpdateStoryActivity.this,
                                                getString(R.string.update_install_failed), message);
                                    }
                                });
                    }

                    @Override
                    public void onFailure(String message) {
                        UpdateDiagnostics.log(UpdateStoryActivity.this,
                                "download FAIL " + message);
                        if (downloadDialog != null) {
                            downloadDialog.dismiss();
                        }
                        checkButton.setClickable(true);
                        checkButton.setText("重新下载");
                        OppoDialog.message(UpdateStoryActivity.this,
                                getString(R.string.update_download_failed), message);
                    }
                });
    }

    private void finishPage() {
        if (downloader != null) {
            downloader.cancel();
        }
        if (downloadDialog != null) {
            downloadDialog.dismiss();
        }
        overridePendingTransition(R.anim.fade_in, R.anim.update_exit);
        finish();
    }

    @Override
    public void onBackPressed() {
        finishPage();
    }

    private void openUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable e) {
            Ui.toast(this, "无法打开浏览器");
        }
    }

    private void showDiagnostics() {
        String report = UpdateDiagnostics.build(this);
        OppoSheet.content(this, "更新诊断", "仅包含版本、设备与更新校验信息，不含学习数据",
                report, "关闭");
    }

    private void shareDiagnostics() {
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_SUBJECT, "词芽更新诊断");
            intent.putExtra(Intent.EXTRA_TEXT, UpdateDiagnostics.build(this));
            startActivity(Intent.createChooser(intent, "分享更新诊断"));
        } catch (Throwable e) {
            Ui.toast(this, "无法打开分享面板");
        }
    }

    private String currentVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable e) {
            return "1.0.0";
        }
    }

    private String deviceName() {
        String maker = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.trim();
        String model = Build.MODEL == null ? "" : Build.MODEL.trim();
        if (maker.isEmpty()) {
            return model;
        }
        if (model.toLowerCase().startsWith(maker.toLowerCase())) {
            return model;
        }
        return maker + " " + model;
    }

    private int compare(String a, String b) {
        String[] aa = a == null ? new String[0] : a.split("\\.");
        String[] bb = b == null ? new String[0] : b.split("\\.");
        for (int i = 0; i < 3; i++) {
            int x = i < aa.length ? parse(aa[i]) : 0;
            int y = i < bb.length ? parse(bb[i]) : 0;
            if (x != y) {
                return x > y ? 1 : -1;
            }
        }
        return 0;
    }

    private int parse(String value) {
        try {
            return Integer.parseInt(value.replaceAll("[^0-9]", ""));
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private void forceLightBars() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller = getWindow().getInsetsController();
                if (controller != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    controller.setSystemBarsAppearance(0, mask);
                }
            } else {
                int flags = getWindow().getDecorView().getSystemUiVisibility();
                flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                if (Build.VERSION.SDK_INT >= 26) {
                    flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
                }
                getWindow().getDecorView().setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {
        }
    }
}
