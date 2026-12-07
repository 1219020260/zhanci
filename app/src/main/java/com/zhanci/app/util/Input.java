package com.zhanci.app.util;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

/**
 * 键鼠 / 触控板等「基于光标的指点设备」与「基于焦点的非指向性设备」的基础体验。
 *
 * 对应小米澎湃OS大屏 UX 标准 L2：
 * - 支持基于焦点的交互：具备聚焦态、初始焦点清晰、走焦合理
 * - 支持基于光标的交互：具备悬停态、支持右键
 * - 同时保证触屏体验不被破坏（悬停态只在有光标来源时出现）
 */
public final class Input {

    private Input() {
    }

    /** 递归给可点击 / 可聚焦控件补上悬停与聚焦反馈。 */
    public static void enhance(View root) {
        if (root == null) {
            return;
        }
        decorate(root);
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                enhance(group.getChildAt(i));
            }
        }
    }

    private static void decorate(final View view) {
        final boolean interactive = view.isClickable() || view.isFocusable();
        if (!interactive) {
            return;
        }
        // 让可点击控件也能被键盘 / 遥控器 / 摇杆走焦到
        if (view.isClickable() && !view.isFocusable()) {
            view.setFocusable(true);
        }
        view.setOnHoverListener(new View.OnHoverListener() {
            @Override
            public boolean onHover(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_HOVER_ENTER:
                        lift(v, true);
                        break;
                    case MotionEvent.ACTION_HOVER_EXIT:
                        if (!v.isFocused()) {
                            lift(v, false);
                        }
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
        view.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                lift(v, hasFocus);
            }
        });
        // 鼠标 / 触摸板右键：与左键激活同一语义（本应用没有独立的上下文菜单）
        if (view.isClickable()) {
            view.setOnContextClickListener(new View.OnContextClickListener() {
                @Override
                public boolean onContextClick(View v) {
                    return v.performClick();
                }
            });
        }
    }

    private static void lift(View view, boolean active) {
        float scale = active ? 1.015f : 1f;
        float elevation = active ? Ui.dp(view.getContext(), 6) : 0f;
        view.animate().scaleX(scale).scaleY(scale).setDuration(120L).start();
        view.setElevation(elevation);
    }

    /** 首屏给非触屏用户一个明确的初始焦点。 */
    public static void focusFirst(View root) {
        if (root == null) {
            return;
        }
        View found = findFocusable(root);
        if (found != null) {
            found.requestFocus();
        }
    }

    private static View findFocusable(View view) {
        if (view.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (view.isFocusable() && view.isClickable()) {
            return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = findFocusable(group.getChildAt(i));
                if (child != null) {
                    return child;
                }
            }
        }
        return null;
    }

    /**
     * 触屏设备不主动抢焦点，避免软键盘 / 走焦高亮干扰；
     * 键盘、遥控器、鼠标等非触屏环境给一个明确的初始焦点。
     */
    public static boolean shouldTakeInitialFocus(Activity activity) {
        if (activity == null) {
            return false;
        }
        View decor = activity.getWindow().getDecorView();
        return decor != null && !decor.isInTouchMode();
    }
}
