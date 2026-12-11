package com.zhanci.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;
import com.zhanci.app.view.NoticeIconView;

/**
 * 每次版本更新后的必读确认：第一页更新日志，第二页安全与隐私。
 * 两页都看完并同意后才算完成。
 */
public final class UpdateNoticeDialog {

    public interface Listener {
        void onAgree();

        void onDecline();

        void onPrivacy();
    }

    private static final int BODY_HEIGHT_DP = 300;
    private static final int BODY_MIN_DP = 96;
    private static final int CARD_SIDE_MARGIN_DP = 18;

    private final Activity activity;
    private final String version;
    private final Listener listener;
    private Dialog dialog;
    private View root;
    private ScrollView bodyScroll;
    private NoticeIconView icon;
    private TextView title;
    private TextView sub;
    private TextView step;
    private TextView body;
    private TextView policy;
    private TextView back;
    private TextView primary;
    private int page = 0;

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
        root = LayoutInflater.from(activity).inflate(R.layout.dialog_update_notice, null);
        dialog.setContentView(root);
        bodyScroll = root.findViewById(R.id.notice_scroll);
        icon = root.findViewById(R.id.notice_icon);
        title = root.findViewById(R.id.tv_notice_title);
        sub = root.findViewById(R.id.tv_notice_sub);
        step = root.findViewById(R.id.tv_notice_step);
        body = root.findViewById(R.id.tv_notice_body);
        policy = root.findViewById(R.id.btn_notice_policy);
        back = root.findViewById(R.id.btn_notice_back);
        primary = root.findViewById(R.id.btn_notice_primary);

        sub.setText(activity.getString(R.string.update_notice_sub, version));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (page == 0) {
                    dismiss();
                    if (listener != null) {
                        listener.onDecline();
                    }
                } else {
                    showPage(0);
                }
            }
        });
        primary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (page == 0) {
                    showPage(1);
                } else {
                    dismiss();
                    if (listener != null) {
                        listener.onAgree();
                    }
                }
            }
        });
        policy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onPrivacy();
                }
            }
        });
        Anim.pressFeedback(primary, back, policy);
        showPage(0);

        ViewGroup.LayoutParams rootParams = root.getLayoutParams();
        if (rootParams instanceof FrameLayout.LayoutParams) {
            ((FrameLayout.LayoutParams) rootParams).gravity = Gravity.CENTER;
            root.setLayoutParams(rootParams);
        }
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setWindowAnimations(0);
            WindowManager.LayoutParams params = window.getAttributes();
            params.dimAmount = 0.55f;
            params.gravity = Gravity.CENTER;
            window.setAttributes(params);
            window.getDecorView().setFilterTouchesWhenObscured(true);
            applyWidth(window);
        }
        dialog.show();
        window = dialog.getWindow();
        if (window != null) {
            applyWidth(window);
            fitBodyHeight();
            DialogFit.watchWindowResize(activity, dialog, new Runnable() {
                @Override
                public void run() {
                    applySize();
                }
            });
        }
        Anim.dialogIn(root);
    }

    private void showPage(int target) {
        page = target;
        if (target == 0) {
            icon.setMode(0);
            title.setText(R.string.update_notice_update_title);
            body.setText(R.string.update_notice_update_body);
            step.setText("1 / 2");
            policy.setVisibility(View.GONE);
            back.setText(R.string.update_notice_decline);
            primary.setText(R.string.update_notice_next);
        } else {
            icon.setMode(1);
            title.setText(R.string.update_notice_title);
            body.setText(R.string.update_notice_privacy_body);
            step.setText("2 / 2");
            policy.setVisibility(View.VISIBLE);
            back.setText(R.string.update_notice_back);
            primary.setText(R.string.update_notice_agree);
        }
        if (bodyScroll != null) {
            bodyScroll.scrollTo(0, 0);
        }
        Anim.pop(icon);
        icon.animate().cancel();
        icon.setTranslationY(0f);
        icon.animate().translationY(-Ui.dp(activity, 4f))
                .setDuration(Anim.isEnabled(activity) ? 520L : 1L)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        icon.animate().translationY(0f)
                                .setDuration(Anim.isEnabled(activity) ? 620L : 1L)
                                .setInterpolator(new AccelerateDecelerateInterpolator())
                                .start();
                    }
                }).start();
    }

    private void applyWidth(Window window) {
        if (window == null) {
            return;
        }
        int width = DialogFit.cardWidthPx(activity) + 2 * Ui.dp(activity, CARD_SIDE_MARGIN_DP);
        WindowManager.LayoutParams params = window.getAttributes();
        params.gravity = Gravity.CENTER;
        params.width = width;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        window.setAttributes(params);
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
    }

    private void applySize() {
        Window window = dialog == null ? null : dialog.getWindow();
        if (window == null) {
            return;
        }
        applyWidth(window);
        fitBodyHeight();
    }

    private void fitBodyHeight() {
        if (root == null) {
            return;
        }
        DialogFit.whenLaidOut(root, new Runnable() {
            @Override
            public void run() {
                Window window = dialog == null ? null : dialog.getWindow();
                if (window == null || root == null || bodyScroll == null) {
                    return;
                }
                int maxH = DialogFit.maxWindowHeightPx(activity);
                if (maxH <= 0) {
                    return;
                }
                int width = window.getAttributes().width;
                int overhead = Math.max(0, root.getHeight() - bodyScroll.getHeight());
                int available = maxH - overhead;
                int target = Math.max(Ui.dp(activity, BODY_MIN_DP),
                        Math.min(Ui.dp(activity, BODY_HEIGHT_DP), available));
                ViewGroup.LayoutParams lp = bodyScroll.getLayoutParams();
                if (lp != null && lp.height != target) {
                    lp.height = target;
                    bodyScroll.setLayoutParams(lp);
                }
                boolean capped = overhead + target > maxH;
                window.setLayout(width, capped ? maxH : WindowManager.LayoutParams.WRAP_CONTENT);
                root.requestLayout();
            }
        });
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
