package com.zhanci.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.drawable.ColorDrawable;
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
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.Ui;

import java.util.Locale;

/**
 * OPPO 风格学习提醒时间选择（替代系统 TimePickerDialog）：
 * 大号时间 + 时/分加减按钮 + 常用时间 chips，底部弹层滑入。
 */
public final class OppoTimePicker {

    public interface OnTimePicked {
        void onTimePicked(int hour, int minute);
    }

    private static final int[][] QUICK = {
            {7, 0}, {8, 0}, {12, 30}, {18, 30}, {20, 0}, {21, 30}, {22, 0}
    };

    private OppoTimePicker() {
    }

    public static void show(final Activity activity, int hour, int minute,
                            final OnTimePicked listener) {
        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        final View root = LayoutInflater.from(activity).inflate(R.layout.sheet_time_picker, null);
        dialog.setContentView(root);

        final TextView hourView = root.findViewById(R.id.tv_time_hour);
        final TextView minuteView = root.findViewById(R.id.tv_time_minute);
        final LinearLayout chips = root.findViewById(R.id.chips_container);
        final int[] state = {
                Math.max(0, Math.min(23, hour)),
                Math.max(0, Math.min(59, minute))
        };
        final Runnable render = new Runnable() {
            @Override
            public void run() {
                hourView.setText(String.format(Locale.US, "%02d", state[0]));
                minuteView.setText(String.format(Locale.US, "%02d", state[1]));
                for (int i = 0; i < chips.getChildCount(); i++) {
                    View chip = chips.getChildAt(i);
                    Object tag = chip.getTag();
                    if (tag instanceof int[]) {
                        int[] quick = (int[]) tag;
                        chip.setSelected(quick[0] == state[0] && quick[1] == state[1]);
                    }
                }
            }
        };

        View hourPlus = root.findViewById(R.id.btn_hour_plus);
        View hourMinus = root.findViewById(R.id.btn_hour_minus);
        View minutePlus = root.findViewById(R.id.btn_minute_plus);
        View minuteMinus = root.findViewById(R.id.btn_minute_minus);
        hourPlus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                state[0] = (state[0] + 1) % 24;
                Haptics.tick();
                Anim.pulse(v);
                render.run();
            }
        });
        hourMinus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                state[0] = (state[0] + 23) % 24;
                Haptics.tick();
                Anim.pulse(v);
                render.run();
            }
        });
        minutePlus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                state[1] = (state[1] + 5) % 60;
                Haptics.tick();
                Anim.pulse(v);
                render.run();
            }
        });
        minuteMinus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                state[1] = (state[1] + 55) % 60;
                Haptics.tick();
                Anim.pulse(v);
                render.run();
            }
        });
        Anim.pressFeedback(0.92f, hourPlus, hourMinus, minutePlus, minuteMinus);

        for (final int[] quick : QUICK) {
            final TextView chip = new TextView(activity);
            chip.setText(String.format(Locale.US, "%02d:%02d", quick[0], quick[1]));
            chip.setTextSize(13f);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(activity, 15), Ui.dp(activity, 9),
                    Ui.dp(activity, 15), Ui.dp(activity, 9));
            chip.setBackgroundResource(R.drawable.bg_chip);
            chip.setTextColor(activity.getColorStateList(R.color.chip_text));
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setTag(quick);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.rightMargin = Ui.dp(activity, 8);
            chip.setLayoutParams(params);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    state[0] = quick[0];
                    state[1] = quick[1];
                    Haptics.tick();
                    Anim.pulse(chip);
                    render.run();
                }
            });
            chips.addView(chip);
        }

        View cancel = root.findViewById(R.id.btn_time_cancel);
        View save = root.findViewById(R.id.btn_time_save);
        Anim.pressFeedback(cancel, save);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                close(dialog, root, null);
            }
        });
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final int pickedHour = state[0];
                final int pickedMinute = state[1];
                close(dialog, root, new Runnable() {
                    @Override
                    public void run() {
                        if (listener != null) {
                            listener.onTimePicked(pickedHour, pickedMinute);
                        }
                    }
                });
            }
        });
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

        styleWindow(dialog);
        try {
            dialog.show();
        } catch (Throwable ignored) {
            return;
        }
        styleWindow(dialog);
        render.run();
        Anim.sheetIn(root);
    }

    private static void styleWindow(Dialog dialog) {
        Window window = dialog.getWindow();
        if (window == null) {
            return;
        }
        // 审计 L-4：时间选择弹层同样过滤「被不可信悬浮窗遮挡时的触摸」，防止点击劫持。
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