package com.zhanci.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.WindowSize;

/**
 * 统一的 OPPO 风格居中弹窗（替代系统 AlertDialog）。
 *
 * <p>视觉：大圆角白卡片 + 品牌绿 pill 主按钮 + 文字次按钮；入场 0.9→1 轻弹 + 淡入，
 * 退场缩到 0.94 后淡出。所有按钮宽度、圆角、配色与本 App 的 OPPO 视觉一致。
 *
 * <p>大屏适配（《大屏应用UX设计指南》弹层规则 / 澎湃OS 组件适配 L2）：
 * 卡片宽度取 {@code min(窗口宽 - 2*24dp, 480dp)}（≥840dp 窗口放宽到 520dp）并水平居中，
 * 高度不超过窗口高度 78%，超出时内容区内部滚动；分屏/小窗（窗口高 &lt; 480dp）收窄上下留白；
 * 窗口尺寸变化（旋转、分屏、小窗）后重算；键盘弹起时让出 IME 高度。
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
        private final View root;
        private final View card;
        private final TextView titleView;
        private final TextView messageView;
        private final TextView neutralView;
        private final TextView negativeView;
        private final TextView positiveView;
        private final LinearLayout contentView;
        private boolean closing;
        /** 上下留白（px），随窗口高度档位变化。 */
        private int verticalMarginPx;

        Builder(Activity activity) {
            this.activity = activity;
            dialog = new Dialog(activity);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setCanceledOnTouchOutside(true);
            root = LayoutInflater.from(activity).inflate(R.layout.dialog_oppo, null);
            dialog.setContentView(root);
            card = root.findViewById(R.id.dialog_card);
            titleView = root.findViewById(R.id.tv_dialog_title);
            messageView = root.findViewById(R.id.tv_dialog_message);
            contentView = root.findViewById(R.id.dialog_content);
            neutralView = root.findViewById(R.id.btn_dialog_neutral);
            negativeView = root.findViewById(R.id.btn_dialog_negative);
            positiveView = root.findViewById(R.id.btn_dialog_positive);
            setupWindow();
            setupImeInsets();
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
            // 键盘弹起时窗口随 IME 收缩，避免输入框与按钮被遮挡。
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED);
            WindowManager.LayoutParams params = window.getAttributes();
            params.dimAmount = 0.45f;
            params.gravity = Gravity.CENTER;
            // 宽度最终由 applySize() 按「当前窗口」尺寸计算，这里只给一个安全初值。
            params.width = WindowManager.LayoutParams.MATCH_PARENT;
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            window.setAttributes(params);
        }

        /**
         * 键盘让位：API 30+ 在 insets 里让出 IME 高度；更低版本依赖 SOFT_INPUT_ADJUST_RESIZE。
         * 底部只加「留白 + IME」，不叠加导航栏 inset（Dialog 窗口本身不 edge-to-edge）。
         */
        private void setupImeInsets() {
            if (Build.VERSION.SDK_INT < 30) {
                return;
            }
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    int ime = insets.getInsets(WindowInsets.Type.ime()).bottom;
                    int bottom = verticalMarginPx + ime;
                    if (v.getPaddingBottom() != bottom) {
                        v.setPadding(v.getPaddingLeft(), verticalMarginPx,
                                v.getPaddingRight(), bottom);
                    }
                    return insets;
                }
            });
        }

        /**
         * 按当前窗口重新计算宽度与上下留白：窗口宽变窄（分屏/小窗）时卡片同步收窄，
         * 旋转或调整窗口大小后不会出现「全屏」或偏移。
         */
        private void applySize() {
            Window window = dialog.getWindow();
            if (window == null) {
                return;
            }
            verticalMarginPx = DialogFit.verticalMarginPx(activity);
            DialogFit.applyCentered(activity, window, root, card, verticalMarginPx);
            root.requestApplyInsets();
        }

        /** 可滚动的内容区域：输入框优先，其次正文。 */
        private View scrollableTarget() {
            if (contentView.getVisibility() == View.VISIBLE) {
                return contentView;
            }
            if (messageView.getVisibility() == View.VISIBLE) {
                return messageView;
            }
            return null;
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
            applySize();
            // 高度超过窗口 78% 时把内容区改为内部滚动，按钮始终留在可视范围内。
            DialogFit.limitHeight(activity, dialog, root, scrollableTarget());
            // 旋转 / 分屏 / 小窗尺寸变化后重算宽度与留白。
            DialogFit.watchWindowResize(activity, dialog, new Runnable() {
                @Override
                public void run() {
                    applySize();
                    DialogFit.limitHeight(activity, dialog, root, scrollableTarget());
                }
            });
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

/**
 * 弹层（居中弹窗 / 底部 Sheet / 时间选择器 / 更新说明）共用的尺寸适配工具。
 *
 * <p>全部以「当前窗口」为准（{@link com.zhanci.app.util.WindowSize}，API 30+ 用
 * WindowMetrics，低版本回退 {@code Display.getMetrics}），因此在分屏、小窗、
 * 平行视界的窄窗口下同样成立。放在本文件内是为了把改动集中在本次允许修改的 4 个 UI 文件里。
 *
 * <p>限宽公式：{@code min(窗口宽 - 2*24dp, 480dp)}，窗口宽 ≥840dp 时上限放宽到 520dp；
 * 限高公式：{@code min(窗口高 * 0.78, 窗口高 - 2*上下留白)}。
 */
final class DialogFit {

    /** 卡片最大宽（常规 / 大屏）。 */
    private static final int MAX_CARD_W_DP = 480;
    private static final int MAX_CARD_W_LARGE_DP = 520;
    /** 页面左右安全边距，保证弹层不横向铺满大屏。 */
    private static final int PAGE_MARGIN_DP = 24;
    /** 上下留白：常规 24dp，分屏/小窗（窗口高 < 480dp）收到 8dp。 */
    private static final int V_MARGIN_DP = 24;
    private static final int V_MARGIN_COMPACT_DP = 8;
    /** 内容最大高度占窗口高度比例。 */
    private static final float MAX_HEIGHT_RATIO = 0.78f;
    /** 底部 Sheet 限宽阈值：≥600dp 的窗口才限宽居中。 */
    private static final int WIDE_DP = 600;
    /** 卡片投影预留（px/2 侧），避免限宽后阴影被窗口边界裁掉。 */
    private static final int SHADOW_PAD_DP = 8;

    private DialogFit() {
    }

    static boolean isWide(Activity activity) {
        return WindowSize.widthDp(activity) >= WIDE_DP;
    }

    static boolean isCompactHeight(Activity activity) {
        return WindowSize.heightDp(activity) < 480;
    }

    static int verticalMarginPx(Activity activity) {
        return Ui.dp(activity, isCompactHeight(activity) ? V_MARGIN_COMPACT_DP : V_MARGIN_DP);
    }

    /** 卡片目标宽度：{@code min(窗口宽 - 2*24dp, 480dp/520dp)}。 */
    static int cardWidthPx(Activity activity) {
        int win = WindowSize.widthPx(activity);
        int cap = Ui.dp(activity,
                WindowSize.widthDp(activity) >= 840 ? MAX_CARD_W_LARGE_DP : MAX_CARD_W_DP);
        if (win <= 0) {
            return cap;
        }
        return Math.max(Ui.dp(activity, 200),
                Math.min(win - 2 * Ui.dp(activity, PAGE_MARGIN_DP), cap));
    }

    /**
     * 窗口（含弹层根布局上下留白）的最大高度：{@code min(窗口高 * 0.78, 窗口高 - 2*留白)}。
     * 窗口尺寸未知时返回 WRAP_CONTENT。
     */
    static int maxWindowHeightPx(Activity activity) {
        int win = WindowSize.heightPx(activity);
        if (win <= 0) {
            return WindowManager.LayoutParams.WRAP_CONTENT;
        }
        int ratio = (int) (win * MAX_HEIGHT_RATIO);
        return Math.max(Ui.dp(activity, 120),
                Math.min(ratio, win - 2 * verticalMarginPx(activity)));
    }

    /**
     * 居中弹窗：窗口宽 = 卡片宽 + 投影预留，根布局水平 padding 归零、垂直留白自适应，
     * 卡片在窗口内垂直居中（高度受限时也不会贴顶）。
     */
    static void applyCentered(Activity activity, Window window, View root, View card,
                              int verticalMarginPx) {
        if (window == null || root == null) {
            return;
        }
        int shadowPad = Ui.dp(activity, SHADOW_PAD_DP);
        root.setPadding(shadowPad, verticalMarginPx, shadowPad, verticalMarginPx);
        if (card != null && card.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) card.getLayoutParams();
            if (lp.gravity != Gravity.CENTER) {
                lp.gravity = Gravity.CENTER;
                card.setLayoutParams(lp);
            }
        }
        int width = cardWidthPx(activity) + 2 * shadowPad;
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = width;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        window.setAttributes(params);
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
    }

    /**
     * 底部 Sheet：窗口宽 &lt; 600dp 时保持铺满；≥600dp 时限宽并水平居中，
     * 底部圆角与把手不变（圆角来自 root 背景，窗口收窄不影响）。
     *
     * @param baseTopDp    布局原本的顶部内边距（dp），用于恢复正常档位
     * @param baseBottomDp 布局原本的底部内边距（dp）
     */
    static void applyBottomSheet(Activity activity, Window window, View root,
                                 int baseTopDp, int baseBottomDp) {
        if (window == null) {
            return;
        }
        boolean wide = isWide(activity);
        int width = wide ? cardWidthPx(activity)
                : WindowManager.LayoutParams.MATCH_PARENT;
        WindowManager.LayoutParams params = window.getAttributes();
        params.gravity = wide
                ? (Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL) : Gravity.BOTTOM;
        params.width = width;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        window.setAttributes(params);
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);

        if (root != null) {
            // 分屏 / 小窗（高度 < 480dp）：压缩 Sheet 自身上下留白，给内容腾空间，
            // 保证底部取消/确认按钮不会被挤出屏幕；窗口变高后恢复原留白。
            boolean compact = isCompactHeight(activity);
            int top = Ui.dp(activity, compact ? 6 : baseTopDp);
            int bottom = Ui.dp(activity, compact ? 10 : baseBottomDp);
            if (root.getPaddingTop() != top || root.getPaddingBottom() != bottom) {
                root.setPadding(root.getPaddingLeft(), top, root.getPaddingRight(), bottom);
            }
        }
    }

    /**
     * 高度适配：首次布局完成后若总高超过上限，把 {@code content} 压进内部滚动容器，
     * 并把窗口高度收到上限，保证底部的取消/确认按钮始终可达、不被裁切。
     * 布局里本来就是 ScrollView 的情况会被识别并跳过（不重复包裹）。
     */
    static void limitHeight(final Activity activity, final Dialog dialog, final View root,
                            final View content) {
        if (root == null) {
            return;
        }
        whenLaidOut(root, new Runnable() {
            @Override
            public void run() {
                Window window = dialog.getWindow();
                if (window == null) {
                    return;
                }
                int maxH = maxWindowHeightPx(activity);
                if (maxH <= 0) {
                    return;
                }
                int rootH = root.getHeight();
                if (rootH <= maxH) {
                    return;
                }
                int width = window.getAttributes().width;
                if (content == null || content.getHeight() <= 0) {
                    // 没有可滚动的内容区：直接压窗口高度，避免整块被裁。
                    window.setLayout(width, maxH);
                    root.requestLayout();
                    return;
                }
                int overhead = Math.max(0, rootH - content.getHeight());
                int allowed = Math.max(Ui.dp(activity, 96), maxH - overhead);
                if (allowed >= content.getHeight()) {
                    window.setLayout(width, maxH);
                    root.requestLayout();
                    return;
                }
                if (content instanceof TextView) {
                    TextView text = (TextView) content;
                    text.setMaxHeight(allowed);
                    if (!(text.getMovementMethod() instanceof ScrollingMovementMethod)) {
                        text.setMovementMethod(new ScrollingMovementMethod());
                    }
                    text.setVerticalScrollBarEnabled(true);
                    text.setOverScrollMode(View.OVER_SCROLL_NEVER);
                } else {
                    wrapInScroll(activity, content, allowed);
                }
                window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
                root.requestLayout();
            }
        });
    }

    /** 把单个视图包进固定高度的 ScrollView（保留外边距），内容改为内部滚动。 */
    static void wrapInScroll(Activity activity, View content, int maxHeightPx) {
        if (!(content.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup parent = (ViewGroup) content.getParent();
        if (parent instanceof ScrollView) {
            ViewGroup.LayoutParams lp = parent.getLayoutParams();
            if (lp != null) {
                lp.height = maxHeightPx;
                parent.setLayoutParams(lp);
            }
            return;
        }
        int index = parent.indexOfChild(content);
        ViewGroup.LayoutParams old = content.getLayoutParams();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, maxHeightPx);
        if (old instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams src = (LinearLayout.LayoutParams) old;
            lp.width = src.width;
            lp.topMargin = src.topMargin;
            lp.bottomMargin = src.bottomMargin;
            lp.leftMargin = src.leftMargin;
            lp.rightMargin = src.rightMargin;
            lp.gravity = src.gravity;
        } else if (old != null && old.width > 0) {
            lp.width = old.width;
        }
        parent.removeView(content);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        parent.addView(scroll, index, lp);
    }

    /**
     * 把纵向容器的 [fromIndex, toIndexExclusive) 子视图移入带 weight 的 ScrollView，
     * 让底部按钮组固定在弹层底部不被滚走（时间选择器等固定按钮的 Sheet 用）。
     */
    static void scrollMiddle(final Activity activity, final LinearLayout column,
                             int fromIndex, int toIndexExclusive) {
        if (column == null || toIndexExclusive <= fromIndex) {
            return;
        }
        int count = Math.min(toIndexExclusive, column.getChildCount()) - fromIndex;
        if (count <= 0) {
            return;
        }
        LinearLayout inner = new LinearLayout(activity);
        inner.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < count; i++) {
            View child = column.getChildAt(fromIndex);
            if (child == null) {
                break;
            }
            column.removeViewAt(fromIndex);
            inner.addView(child);
        }
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(inner, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        lp.weight = 1f;
        column.addView(scroll, fromIndex, lp);
    }

    /** 布局完成一次后执行（也兼容已经完成布局的情况）。 */
    static void whenLaidOut(final View view, final Runnable action) {
        if (view == null) {
            return;
        }
        if (view.getHeight() > 0) {
            view.post(action);
            return;
        }
        view.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (v.getHeight() <= 0) {
                    return;
                }
                v.removeOnLayoutChangeListener(this);
                action.run();
            }
        });
    }

    /**
     * 监听窗口自身尺寸变化（旋转、分屏、小窗拖拽、折叠展开），变化后回调重新计算。
     * Dialog 自身的窗口宽度是固定像素，Activity 窗口变化时它不会跟着变，
     * 因此同时监听宿主窗口；弹窗关闭（decor detach）时自动摘掉监听，避免泄漏。
     * 只在宽或高真的变了时触发，避免重算导致的布局抖动。
     */
    static void watchWindowResize(final Activity activity, final Dialog dialog,
                                  final Runnable reapply) {
        Window window = dialog == null ? null : dialog.getWindow();
        if (window == null) {
            return;
        }
        final View decor = window.getDecorView();
        decor.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (right - left == oldRight - oldLeft && bottom - top == oldBottom - oldTop) {
                    return;
                }
                reapply.run();
            }
        });
        if (activity == null || activity.getWindow() == null) {
            return;
        }
        final View activityDecor = activity.getWindow().getDecorView();
        if (activityDecor == null) {
            return;
        }
        final View.OnLayoutChangeListener hostListener = new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (right - left == oldRight - oldLeft && bottom - top == oldBottom - oldTop) {
                    return;
                }
                reapply.run();
            }
        };
        activityDecor.addOnLayoutChangeListener(hostListener);
        decor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                v.removeOnAttachStateChangeListener(this);
                activityDecor.removeOnLayoutChangeListener(hostListener);
            }
        });
    }
}
