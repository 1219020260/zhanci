package com.zhanci.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

/**
 * 统一的 OPPO 风格居中弹窗（替代系统 AlertDialog）。
 *
 * <p>视觉：大圆角白卡片 + 品牌绿 pill 主按钮 + 文字次按钮；入场 0.9→1 轻弹 + 淡入，
 * 退场缩到 0.94 后淡出。所有按钮宽度、圆角、配色与本 App 的 OPPO 视觉一致。
 */
public final class OppoDialog {

    public interface OnAction {
        void onAction();
    }

    public interface OnInput {
        void onInput(String text);
    }

    private OppoDialog() {
    }

    /** 只有一个「知道了」按钮的提示弹窗。 */
    public static void message(Activity activity, CharSequence title, CharSequence message) {
        new Builder(activity)
                .title(title)
                .message(message)
                .positive(activity.getString(R.string.ok), false, null)
                .show();
    }

    /** 确认弹窗（取消 / 确定），danger=true 时确定按钮为红色。 */
    public static void confirm(Activity activity, CharSequence title, CharSequence message,
                               CharSequence positiveText, boolean danger, OnAction onPositive) {
        confirmWithCancel(activity, title, message,
                activity.getString(R.string.cancel), positiveText, danger, onPositive);
    }

    /** 确认弹窗（自定义取消文案）。 */
    public static void confirmWithCancel(Activity activity, CharSequence title, CharSequence message,
                                         CharSequence negativeText, CharSequence positiveText,
                                         boolean danger, OnAction onPositive) {
        new Builder(activity)
                .title(title)
                .message(message)
                .negative(negativeText, null)
                .positive(positiveText, danger, onPositive)
                .show();
    }

    /** 三操作弹窗：中间为文字链接（如「查看全文」）。 */
    public static void neutral(Activity activity, CharSequence title, CharSequence message,
                               CharSequence neutralText, OnAction onNeutral,
                               CharSequence negativeText, CharSequence positiveText,
                               boolean danger, OnAction onPositive) {
        new Builder(activity)
                .title(title)
                .message(message)
                .neutral(neutralText, onNeutral)
                .negative(negativeText, null)
                .positive(positiveText, danger, onPositive)
                .show();
    }

    /** 单行文本输入弹窗（昵称）。 */
    public static void input(Activity activity, CharSequence title, CharSequence hint,
                             String initial, final OnInput onInput) {
        Builder builder = new Builder(activity);
        final EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(initial == null ? "" : initial);
        if (initial != null && !initial.isEmpty()) {
            input.setSelection(input.getText().length());
        }
        if (hint != null) {
            input.setHint(hint);
        }
        input.setBackgroundResource(R.drawable.bg_oppo_input);
        input.setPadding(Ui.dp(activity, 16), Ui.dp(activity, 13),
                Ui.dp(activity, 16), Ui.dp(activity, 13));
        input.setTextSize(16f);
        input.setTextColor(Ui.color(activity, R.color.text_primary));
        input.setHintTextColor(Ui.color(activity, R.color.text_tertiary));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        builder.content(input, params);
        builder.title(title);
        builder.negative(activity.getString(R.string.cancel), null);
        builder.positive(activity.getString(R.string.save), false, new OnAction() {
            @Override
            public void onAction() {
                onInput.onInput(input.getText().toString());
            }
        });
        builder.showInput(input);
    }

    private static final class Builder {

        private final Activity activity;
        private final Dialog dialog;
        private final View card;
        private final TextView titleView;
        private final TextView messageView;
        private final TextView neutralView;
        private final TextView negativeView;
        private final TextView positiveView;
        private final LinearLayout contentView;
        private boolean closing;

        Builder(Activity activity) {
            this.activity = activity;
            dialog = new Dialog(activity);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setCanceledOnTouchOutside(true);
            View root = LayoutInflater.from(activity).inflate(R.layout.dialog_oppo, null);
            dialog.setContentView(root);
            card = root.findViewById(R.id.dialog_card);
            titleView = root.findViewById(R.id.tv_dialog_title);
            messageView = root.findViewById(R.id.tv_dialog_message);
            contentView = root.findViewById(R.id.dialog_content);
            neutralView = root.findViewById(R.id.btn_dialog_neutral);
            negativeView = root.findViewById(R.id.btn_dialog_negative);
            positiveView = root.findViewById(R.id.btn_dialog_positive);
            setupWindow();
            dialog.setOnKeyListener(new DialogInterface.OnKeyListener() {
                @Override
                public boolean onKey(DialogInterface d, int keyCode, KeyEvent event) {
                    if (keyCode == KeyEvent.KEYCODE_BACK
                            && event.getAction() == KeyEvent.ACTION_UP) {
                        dismissWithAnimation(null);
                        return true;
                    }
                    return false;
                }
            });
        }

        private void setupWindow() {
            Window window = dialog.getWindow();
            if (window == null) {
                return;
            }
            // 审计 L-4：Dialog 窗口同样过滤「被不可信悬浮窗遮挡时的触摸」，防止点击劫持。
            // View.setFilterTouchesWhenObscured 自 API 9 起可用（minSdk 23 无兼容问题），不改变视觉。
            window.getDecorView().setFilterTouchesWhenObscured(true);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            Ui.enableWindowBlur(window);
            window.setWindowAnimations(0);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            WindowManager.LayoutParams params = window.getAttributes();
            params.dimAmount = 0.45f;
            params.gravity = Gravity.CENTER;
            params.width = WindowManager.LayoutParams.MATCH_PARENT;
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            window.setAttributes(params);
        }

        Builder title(CharSequence text) {
            titleView.setText(text);
            return this;
        }

        Builder message(CharSequence text) {
            if (text == null || text.length() == 0) {
                messageView.setVisibility(View.GONE);
            } else {
                messageView.setText(text);
                messageView.setVisibility(View.VISIBLE);
            }
            return this;
        }

        Builder content(View view, LinearLayout.LayoutParams params) {
            contentView.setVisibility(View.VISIBLE);
            contentView.addView(view, params);
            return this;
        }

        Builder neutral(CharSequence text, final OnAction action) {
            if (text == null) {
                neutralView.setVisibility(View.GONE);
                return this;
            }
            neutralView.setText(text);
            neutralView.setVisibility(View.VISIBLE);
            neutralView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismissWithAnimation(action);
                }
            });
            return this;
        }

        Builder negative(CharSequence text, final OnAction action) {
            if (text == null) {
                negativeView.setVisibility(View.GONE);
                return this;
            }
            negativeView.setText(text);
            negativeView.setVisibility(View.VISIBLE);
            negativeView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismissWithAnimation(action);
                }
            });
            return this;
        }

        Builder positive(CharSequence text, boolean danger, final OnAction action) {
            if (text == null) {
                positiveView.setVisibility(View.GONE);
                return this;
            }
            positiveView.setText(text);
            if (danger) {
                positiveView.setBackgroundResource(R.drawable.bg_btn_danger);
            }
            positiveView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismissWithAnimation(action);
                }
            });
            return this;
        }

        void show() {
            try {
                dialog.show();
            } catch (Throwable ignored) {
                return;
            }
            Window window = dialog.getWindow();
            if (window != null) {
                window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.WRAP_CONTENT);
            }
            Anim.dialogIn(card);
            Anim.pressFeedback(positiveView, negativeView);
        }

        /** 输入弹窗：显示后立即聚焦并拉起系统键盘。 */
        void showInput(final EditText input) {
            show();
            input.requestFocus();
            input.postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        InputMethodManager imm = (InputMethodManager)
                                activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (imm != null) {
                            imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }, 200L);
        }

        void dismissWithAnimation(final OnAction action) {
            if (closing) {
                return;
            }
            closing = true;
            Anim.dialogOut(card, new Runnable() {
                @Override
                public void run() {
                    try {
                        dialog.dismiss();
                    } catch (Throwable ignored) {
                    }
                    if (action != null) {
                        action.onAction();
                    }
                }
            });
        }
    }
}