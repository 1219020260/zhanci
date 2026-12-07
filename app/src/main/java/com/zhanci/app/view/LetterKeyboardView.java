package com.zhanci.app.view;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.Ui;

/**
 * 自绘拼写键盘：从底部弹升时三排按键依次浮出；按键按下有 0.9 的按压反馈。
 */
public class LetterKeyboardView extends LinearLayout {

    public interface KeyListener {
        void onLetter(char letter);

        void onDelete();
    }

    private KeyListener keyListener;

    public LetterKeyboardView(Context context) {
        super(context);
        init();
    }

    public LetterKeyboardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public void setKeyListener(KeyListener listener) {
        keyListener = listener;
    }

    /** 键盘出现时：三排按键自下而上错峰浮出。 */
    public void animateIn() {
        for (int i = 0; i < getChildCount(); i++) {
            Anim.riseIn(getChildAt(i), i * 45L);
        }
    }

    private void init() {
        setOrientation(VERTICAL);
        setPadding(Ui.dp(getContext(), 7), Ui.dp(getContext(), 8),
                Ui.dp(getContext(), 7), Ui.dp(getContext(), 10));
        String[] rows = {"QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"};
        for (int r = 0; r < rows.length; r++) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            LayoutParams rowParams = new LayoutParams(LayoutParams.MATCH_PARENT,
                    LayoutParams.WRAP_CONTENT);
            rowParams.bottomMargin = Ui.dp(getContext(), 6);
            addView(row, rowParams);
            String letters = rows[r];
            for (int i = 0; i < letters.length(); i++) {
                final char letter = letters.charAt(i);
                TextView key = makeKey(String.valueOf(letter), false);
                key.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Haptics.tick();
                        if (keyListener != null) {
                            keyListener.onLetter(Character.toLowerCase(letter));
                        }
                    }
                });
                row.addView(key);
            }
            if (r == 2) {
                TextView del = makeKey("⌫", true);
                del.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Haptics.tick();
                        if (keyListener != null) {
                            keyListener.onDelete();
                        }
                    }
                });
                row.addView(del);
            }
        }
    }

    private TextView makeKey(String text, boolean special) {
        TextView key = new TextView(getContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                Ui.dp(getContext(), 42), 1f);
        params.leftMargin = Ui.dp(getContext(), 2);
        params.rightMargin = Ui.dp(getContext(), 2);
        key.setLayoutParams(params);
        key.setBackgroundResource(R.drawable.bg_key);
        key.setText(text);
        key.setTextColor(Ui.color(getContext(), special ? R.color.text_secondary : R.color.key_text));
        key.setTextSize(17);
        key.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        key.setGravity(Gravity.CENTER);
        key.setClickable(true);
        key.setFocusable(true);
        if (special) {
            key.setContentDescription(getContext().getString(R.string.learn_delete));
        }
        Anim.pressFeedback(0.90f, key);
        return key;
    }
}
