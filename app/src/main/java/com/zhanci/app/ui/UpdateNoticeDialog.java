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
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

/**
 * 每次版本更新后必须阅读并同意的安全/隐私与更新说明。
 *
 * <p>大屏适配：卡片宽度取 {@code min(窗口宽 - 2*24dp, 480dp)}（≥840dp 窗口放宽到 520dp）并居中，
 * 不再横向铺满；总高不超过窗口 78%，正文 ScrollView 按剩余空间收缩，同意/拒绝按钮始终可见；
 * 旋转、分屏、小窗尺寸变化后重算。
 */
public final class UpdateNoticeDialog {

    public interface Listener {
        void onAgree();

        void onDecline();

        void onPrivacy();
    }

    /** 正文区默认高度（dp），与 dialog_update_notice.xml 中的初始高度一致。 */
    private static final int BODY_HEIGHT_DP = 300;
    /** 正文区最小高度（dp）：保证小窗下仍能读几行。 */
    private static final int BODY_MIN_DP = 96;
    /** 卡片左右外边距（dp），与布局里的 layout_marginLeft/Right 一致（留给阴影）。 */
    private static final int CARD_SIDE_MARGIN_DP = 18;

    private final Activity activity;
    private final String version;
    private final Listener listener;
    private Dialog dialog;
    private View root;
    private ScrollView bodyScroll;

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
        bodyScroll = findScrollView(root);
        // 卡片左右各有 18dp 外边距（留给阴影），限宽后需要水平居中，否则会整体偏左。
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
            // 审计 L-4：安全提示弹窗过滤「被不可信悬浮窗遮挡时的触摸」，防止点击劫持。
            window.getDecorView().setFilterTouchesWhenObscured(true);
            applyWidth(window);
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

    /**
     * 宽度：卡片宽 {@code min(窗口宽 - 2*24dp, 480dp/520dp)}，窗口宽 = 卡片宽 + 左右各 18dp
     * （布局外边距，留给阴影），窗口居中，弹窗不再横向铺满大屏。
     */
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

    /**
     * 高度：正文区（ScrollView）按「窗口 78% - 固定区高度」收缩，超出部分在正文内部滚动，
     * 底部同意/拒绝按钮不被裁切；窗口本身不超过 78%。
     */
    private void fitBodyHeight() {
        if (root == null) {
            return;
        }
        DialogFit.whenLaidOut(root, new Runnable() {
            @Override
            public void run() {
                Window window = dialog == null ? null : dialog.getWindow();
                if (window == null || root == null) {
                    return;
                }
                int maxH = DialogFit.maxWindowHeightPx(activity);
                if (maxH <= 0) {
                    return;
                }
                int width = window.getAttributes().width;
                if (bodyScroll == null) {
                    if (root.getHeight() > maxH) {
                        window.setLayout(width, maxH);
                    }
                    return;
                }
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

    private static ScrollView findScrollView(View view) {
        if (view instanceof ScrollView) {
            return (ScrollView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ScrollView found = findScrollView(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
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
