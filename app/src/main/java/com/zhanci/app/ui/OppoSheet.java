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
        show(activity, dialog, root, content);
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
        show(activity, dialog, root, null);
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

    private static void show(Activity activity, Dialog dialog, View root,
                             LinearLayout staggerContent) {
        styleWindow(dialog);
        try {
            dialog.show();
        } catch (Throwable ignored) {
            return;
        }
        styleWindow(dialog);
        View scroll = root.findViewById(R.id.sheet_scroll);
        if (scroll != null && staggerContent != null) {
            int maxHeight = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.56f);
            if (staggerContent.getHeight() > maxHeight) {
                scroll.getLayoutParams().height = maxHeight;
                scroll.requestLayout();
            }
        }
        Anim.sheetIn(root);
        if (staggerContent != null && staggerContent.getChildCount() > 0) {
            Anim.staggerOptions(staggerContent);
        }
    }

    private static void styleWindow(Dialog dialog) {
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
        params.gravity = Gravity.BOTTOM;
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        window.setAttributes(params);
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT);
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