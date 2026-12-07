package com.zhanci.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

/** 每次版本更新后必须阅读并同意的安全/隐私与更新说明。 */
public final class UpdateNoticeDialog {

    public interface Listener {
        void onAgree();

        void onDecline();

        void onPrivacy();
    }

    private final Activity activity;
    private final String version;
    private final Listener listener;
    private Dialog dialog;

    public UpdateNoticeDialog(Activity activity, String version, Listener listener) {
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
        View root = LayoutInflater.from(activity).inflate(R.layout.dialog_update_notice, null);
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
        ((TextView) root.findViewById(R.id.tv_notice_sub))
                .setText(activity.getString(R.string.update_notice_sub, version));
        ((TextView) root.findViewById(R.id.tv_notice_update))
                .setText(R.string.update_notice_update_body);
        ((TextView) root.findViewById(R.id.tv_notice_privacy))
                .setText(R.string.update_notice_privacy_body);
        root.findViewById(R.id.btn_notice_policy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onPrivacy();
                }
            }
        });
        root.findViewById(R.id.btn_notice_decline).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
                if (listener != null) {
                    listener.onDecline();
                }
            }
        });
        root.findViewById(R.id.btn_notice_agree).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
                if (listener != null) {
                    listener.onAgree();
                }
            }
        });
        Anim.pressFeedback(root.findViewById(R.id.btn_notice_agree),
                root.findViewById(R.id.btn_notice_decline),
                root.findViewById(R.id.btn_notice_policy));
        dialog.show();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
        Anim.dialogIn(root);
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
