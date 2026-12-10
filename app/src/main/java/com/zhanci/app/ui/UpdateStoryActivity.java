package com.zhanci.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsetsController;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.UpdateChecker;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/** 软件更新二级页：大版本号、当前版本卡片与最新一次更新的故事。 */
public class UpdateStoryActivity extends android.app.Activity {

    private Store store;
    private String latestVersion = "";
    private String storyTitle = "";
    private String pendingDownloadUrl = null;
    private TextView status;
    private TextView checkButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = App.get(this).store();
        Ui.edgeToEdge(this);
        forceLightBars();
        setContentView(R.layout.activity_update_story);
        Ui.padTop(findViewById(R.id.update_top_bar));
        Ui.padBottom(findViewById(R.id.update_content));

        status = findViewById(R.id.tv_update_status);
        checkButton = findViewById(R.id.btn_update_check);
        TextView version = findViewById(R.id.tv_update_version);
        TextView versionSub = findViewById(R.id.tv_update_version_sub);
        TextView device = findViewById(R.id.tv_update_device);

        loadStory();
        version.setText(latestVersion.isEmpty() ? currentVersion() : latestVersion);
        device.setText(deviceName());
        versionSub.setText("当前版本 " + currentVersion() + " · 词芽 WordSprout");
        status.setText(compare(latestVersion, currentVersion()) > 0 ? "发现新版本" : "已是最新版本");

        TextView storyTitleView = findViewById(R.id.tv_update_story_title);
        TextView storyBody = findViewById(R.id.tv_update_story);
        storyTitleView.setText(storyTitle);
        storyBody.setText(storyText);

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
                OppoSheet.choice(UpdateStoryActivity.this, "更新来源", "选择查看或手动下载的入口",
                        new CharSequence[]{"访问 Gitee 更新页", "访问 GitHub Releases"}, -1,
                        new OppoSheet.OnChoice() {
                            @Override
                            public void onChoice(int index) {
                                openUrl(index == 0
                                        ? "https://gitee.com/shen-zixiang999/zhanci"
                                        : "https://github.com/1219020260/zhanci/releases");
                            }
                        });
            }
        });
        checkButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pendingDownloadUrl != null) {
                    openUrl(pendingDownloadUrl);
                    return;
                }
                checkForUpdate();
            }
        });
    }

    private String storyText = "";

    private void loadStory() {
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    getAssets().open("update_story.txt"), "UTF-8"));
            String line;
            StringBuilder body = new StringBuilder();
            boolean inBody = false;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("version=")) {
                    latestVersion = line.substring("version=".length()).trim();
                } else if (line.startsWith("title=")) {
                    storyTitle = line.substring("title=".length()).trim();
                } else if (line.startsWith("body=")) {
                    inBody = true;
                    body.append(line.substring("body=".length()));
                } else if (inBody) {
                    body.append('\n').append(line);
                }
            }
            reader.close();
            storyText = body.toString().trim();
        } catch (Throwable ignored) {
        }
        if (latestVersion.isEmpty()) {
            latestVersion = currentVersion();
        }
        if (storyTitle.isEmpty()) {
            storyTitle = "本次更新";
        }
        if (storyText.isEmpty()) {
            storyText = "这次更新没有留下文字，但小词还在词芽森林里等你。";
        }
    }

    private void checkForUpdate() {
        if (store.isGuest()) {
            Ui.toast(this, "访客模式不联网，请先同意隐私政策");
            return;
        }
        pendingDownloadUrl = null;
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
                } else {
                    pendingDownloadUrl = result.latestUrl;
                    status.setText("发现新版本 " + result.latestTag);
                    checkButton.setText("去下载");
                }
            }
        });
    }

    private void finishPage() {
        finish();
        Ui.slideBack(this);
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
