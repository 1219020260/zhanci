package com.zhanci.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

/**
 * 统一的 OPPO 风格底部弹层（替代系统单选/详情 AlertDialog）。
 *
 * <p>自底部滑入，顶部大圆角、把手、选项列表；选项按下有缩放反馈，点击后弹层下滑退出。
 *
 * <p>大屏适配：窗口宽 ≥600dp 时限宽为 {@code min(窗口宽 - 2*24dp, 480dp/520dp)} 并水平居中，
 * 顶部圆角与把手保留；高度不超过窗口 78%，超出时选项列表内部滚动、取消按钮固定可见；
 * 分屏/小窗（窗口高 &lt; 480dp）压缩上下留白；旋转/窗口尺寸变化后按新窗口重算。
 */
public final class OppoSheet {

    public interface OnChoice {
        void onChoice(int index);
    }

    private OppoSheet() {
    }

    /** 单选列表（每日目标等）。 */
    public static void choice(final Activity activity, CharSequence title, CharSequence subtitle,
                              CharSequence[] labels, int checkedIndex, final OnChoice onChoice) {
        final Dialog dialog = createDialog(activity);
        final View root = LayoutInflater.from(activity).inflate(R.layout.sheet_oppo, null);
        dialog.setContentView(root);
        bindCommon(dialog, root, title, subtitle);
        final LinearLayout content = root.findViewById(R.id.sheet_content);
        if (labels != null) {
            for (int i = 0; i < labels.length; i++) {
                final int index = i;
                final TextView row = makeOption(activity, labels[i], i == checkedIndex);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Anim.pulse(row);
                        close(dialog, root, new Runnable() {
                            @Override
                            public void run() {
                                if (onChoice != null) {
                                    onChoice.onChoice(index);
                                }
                            }
                        });
                    }
                });
                content.addView(row);
            }
        }
        root.findViewById(R.id.btn_sheet_cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                close(dialog, root, null);
            }
        });
        if (labels != null && labels.length > 8) {
            View scroll = root.findViewById(R.id.sheet_scroll);
            if (scroll != null) {
                int maxHeight = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.54f);
                scroll.getLayoutParams().height = maxHeight;
                scroll.requestLayout();
            }
        }
        show(activity, dialog, root, content, content);

    }

    /** 内容详情弹层（单词详情等）。 */
    public static void content(Activity activity, CharSequence title, CharSequence subtitle,
                               CharSequence body, CharSequence closeText) {
        final Dialog dialog = createDialog(activity);
        final View root = LayoutInflater.from(activity).inflate(R.layout.sheet_oppo, null);
        dialog.setContentView(root);
        bindCommon(dialog, root, title, subtitle);
        LinearLayout content = root.findViewById(R.id.sheet_content);
        TextView bodyView = new TextView(activity);
        bodyView.setText(body);
        bodyView.setTextSize(14f);
        bodyView.setTextColor(Ui.color(activity, R.color.text_secondary));
        bodyView.setLineSpacing(0f, 1.35f);
        bodyView.setMaxHeight(Ui.dp(activity, 340));
        bodyView.setMovementMethod(new ScrollingMovementMethod());
        content.addView(bodyView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        View cancel = root.findViewById(R.id.btn_sheet_cancel);
        if (cancel instanceof TextView) {
            TextView cancelText = (TextView) cancel;
            cancelText.setText(closeText == null ? activity.getString(R.string.ok) : closeText);
            cancelText.setTextColor(Ui.color(activity, R.color.brand));
            cancelText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                close(dialog, root, null);
            }
        });
        show(activity, dialog, root, null, bodyView);
    }

    private static Dialog createDialog(Activity activity) {
        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        return dialog;
    }

    private static void bindCommon(final Dialog dialog, final View root,
                                   CharSequence title, CharSequence subtitle) {
        ((TextView) root.findViewById(R.id.tv_sheet_title)).setText(title);
        TextView subView = root.findViewById(R.id.tv_sheet_sub);
        if (subtitle != null && subtitle.length() > 0) {
            subView.setText(subtitle);
            subView.setVisibility(View.VISIBLE);
        }
        dialog.setOnKeyListener(new DialogInterface.OnKeyListener() {
            @Override
            public boolean onKey(DialogInterface d, int keyCode, KeyEvent event) {
                if (keyCode == KeyEvent.KEYCODE_BACK
                        && event.getAction() == KeyEvent.ACTION_UP) {
                    close(dialog, root, null);
                    return true;
                }
                return false;
            }
        });
    }

    private static TextView makeOption(Activity activity, CharSequence label, boolean checked) {
        TextView row = new TextView(activity);
        row.setText(label);
        row.setTextSize(16f);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(checked ? R.drawable.bg_option_selected : R.drawable.bg_option);
        row.setTextColor(Ui.color(activity, checked ? R.color.brand : R.color.text_primary));
        row.setTypeface(Typeface.create("sans-serif-medium",
                checked ? Typeface.BOLD : Typeface.NORMAL));
        row.setPadding(Ui.dp(activity, 20), Ui.dp(activity, 15),
                Ui.dp(activity, 20), Ui.dp(activity, 15));
        row.setClickable(true);
        row.setFocusable(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(activity, 8);
        row.setLayoutParams(params);
        return row;
    }

    /**
     * @param staggerContent 逐条入场动画的容器
     * @param fitContent     高度超限时需要改为内部滚动的区域（选项列表，取消按钮不参与滚动）
     */
    private static void show(final Activity activity, final Dialog dialog, final View root,
                             LinearLayout staggerContent, final View fitContent) {
        styleWindow(activity, dialog, root);
        try {
            dialog.show();
        } catch (Throwable ignored) {
            return;
        }
        styleWindow(activity, dialog, root);
        DialogFit.limitHeight(activity, dialog, root, fitContent);
        DialogFit.watchWindowResize(activity, dialog, new Runnable() {
            @Override
            public void run() {
                styleWindow(activity, dialog, root);
                DialogFit.limitHeight(activity, dialog, root, fitContent);
            }
        });

        // v1.9.4：长列表（年份选择等）在部分屏幕上可能滚动不到底，
        // 再给滚动容器一个窗口占比高度作为兜底（DialogFit 已处理整体限高）。
        View sheetScroll = root.findViewById(R.id.sheet_scroll);
        if (sheetScroll != null && staggerContent != null && staggerContent.getHeight() > 0) {
            int maxHeight = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.56f);
            if (staggerContent.getHeight() > maxHeight) {
                sheetScroll.getLayoutParams().height = maxHeight;
                sheetScroll.requestLayout();
            }
        }
        Anim.sheetIn(root);
        if (staggerContent != null && staggerContent.getChildCount() > 0) {
            Anim.staggerOptions(staggerContent);
        }
    }

    private static void styleWindow(Activity activity, Dialog dialog, View root) {
        Window window = dialog.getWindow();
        if (window == null) {
            return;
        }
        // 审计 L-4：底部弹层同样过滤「被不可信悬浮窗遮挡时的触摸」，防止点击劫持。
        // View.setFilterTouchesWhenObscured 自 API 9 起可用（minSdk 23 无兼容问题），不改变视觉。
        window.getDecorView().setFilterTouchesWhenObscured(true);
        window.setBackgroundDrawable(new ColorDrawable(0));
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        Ui.enableWindowBlur(window);
        window.setWindowAnimations(0);
        WindowManager.LayoutParams params = window.getAttributes();
        params.dimAmount = 0.45f;
        window.setAttributes(params);
        // 手机（<600dp）保持铺满；大屏限宽居中，顶部圆角与把手不变。
        // 10/20 为 sheet_oppo.xml 的原始上下内边距（小窗时按档位压缩，可复原）。
        DialogFit.applyBottomSheet(activity, window, root, 10, 20);
    }

    private static void close(final Dialog dialog, final View sheet, final Runnable after) {
        if (sheet.getTag() != null) {
            return;
        }
        sheet.setTag(Boolean.TRUE);
        Anim.sheetOut(sheet, new Runnable() {
            @Override
            public void run() {
                try {
                    dialog.dismiss();
                } catch (Throwable ignored) {
                }
                if (after != null) {
                    after.run();
                }
            }
        });
    }
}
