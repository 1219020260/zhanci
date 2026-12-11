package com.zhanci.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.view.NoticeIconView;

/** 应用内下载更新 APK 的进度弹窗（不透明、不可点外部关闭）。 */
public final class UpdateDownloadDialog {

    public interface Listener {
        void onCancel();
    }

    private final Activity activity;
    private final String version;
    private final Listener listener;
    private Dialog dialog;
    private ProgressBar progress;
    private TextView status;

    public UpdateDownloadDialog(Activity activity, String version, Listener listener) {
        this.activity = activity;
        this.version = version;
        this.listener = listener;
    }

    public void show() {
        if (dialog != null && dialog.isShowing()) {
            return;
        }
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        View root = LayoutInflater.from(activity).inflate(R.layout.dialog_update_download, null);
        dialog.setContentView(root);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams params = window.getAttributes();
            params.dimAmount = 0.55f;
            window.setAttributes(params);
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
            window.getDecorView().setFilterTouchesWhenObscured(true);
        }
        ((TextView) root.findViewById(R.id.tv_download_title))
                .setText(activity.getString(R.string.update_download_title, version));
        ((NoticeIconView) root.findViewById(R.id.download_icon)).setMode(0);
        status = root.findViewById(R.id.tv_download_status);
        progress = root.findViewById(R.id.update_progress);
        status.setText(R.string.update_download_preparing);
        root.findViewById(R.id.btn_download_cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onCancel();
                }
                dismiss();
            }
        });
        dialog.show();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
        Anim.dialogIn(root);
    }

    public void setProgress(int percent) {
        if (progress != null) {
            progress.setProgress(Math.max(0, Math.min(100, percent)));
        }
        if (status != null) {
            status.setText(percent >= 100
                    ? activity.getString(R.string.update_download_verifying)
                    : activity.getString(R.string.update_download_progress, percent));
        }
    }

    public void setStatus(int stringRes) {
        if (status != null) {
            status.setText(stringRes);
        }
    }

    public boolean isShowing() {
        return dialog != null && dialog.isShowing();
    }

    public void dismiss() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
    }
}
