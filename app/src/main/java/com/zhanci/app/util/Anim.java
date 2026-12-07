package com.zhanci.app.util;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.zhanci.app.R;

import java.util.Locale;
import java.util.WeakHashMap;

/**
 * 词芽 · 动效工具箱（OPPO ColorOS 17「流体设计」语言）。
 *
 * <p>设计原则：
 * <ul>
 *   <li>轻：位移 12~24dp、缩放 0.96~1.05，不做夸张翻转；</li>
 *   <li>流体：300~460ms，ease-out/spring 曲线，起步有生命感、收尾干净；</li>
 *   <li>层次：同一组元素按 35~65ms 错峰依次入场，节奏统一；</li>
 *   <li>克制：数值未变化不重播、回到前台不重播；</li>
 *   <li>守规：全部基于原生 ViewPropertyAnimator / ObjectAnimator / AnimatorSet /
 *       ValueAnimator，并遵循系统「动画时长缩放」与「减少动态效果」设置。</li>
 * </ul>
 *
 * <p>当系统动画缩放为 0（开发者选项关动画 / 无障碍减少动态效果）时，所有方法都直接
 * 落到终态，不产生中间帧，也不影响可见性与布局。
 */
public final class Anim {

    private Anim() {
    }

    /* --------------------------------------------------------------------- */
    /* 曲线与时长 token                                                       */
    /* --------------------------------------------------------------------- */

    /** 标准 ease-out：起步快、收尾缓，ColorOS 的轻盈感来源。 */
    private static final TimeInterpolator EASE_OUT =
            new PathInterpolator(0.22f, 1f, 0.36f, 1f);
    /** 退出曲线：稍快、略收。 */
    private static final TimeInterpolator EASE_IN =
            new PathInterpolator(0.30f, 0f, 0.70f, 1f);
    /** 弹入：轻微回弹（约 8%）。 */
    private static final TimeInterpolator POP =
            new OvershootInterpolator(1.35f);
    private static final TimeInterpolator LINEAR = new LinearInterpolator();

    private static final long DUR_FAST = 150L;
    private static final long DUR_BASE = 300L;
    private static final long DUR_SLOW = 380L;
    private static final long DUR_POP = 460L;

    private static final float RISE_DP = 22f;
    private static final float RISE_TAB_DP = 16f;
    private static final float RISE_ITEM_DP = 24f;

    /* --------------------------------------------------------------------- */
    /* 系统动画设置（时长缩放 / 减少动态效果）                                  */
    /* --------------------------------------------------------------------- */

    private static float cachedAnimatorScale = 1f;
    private static float cachedTransitionScale = 1f;
    private static long cachedScaleAt = -100000L;

    private static void refreshSystemScales(Context context) {
        long now = SystemClock.uptimeMillis();
        if (now - cachedScaleAt < 1000L) {
            return;
        }
        cachedAnimatorScale = readScale(context, Settings.Global.ANIMATOR_DURATION_SCALE);
        cachedTransitionScale = readScale(context, Settings.Global.TRANSITION_ANIMATION_SCALE);
        cachedScaleAt = now;
    }

    private static float readScale(Context context, String key) {
        try {
            float value = Settings.Global.getFloat(context.getContentResolver(), key, 1f);
            return value < 0f ? 0f : value;
        } catch (Throwable ignored) {
            return 1f;
        }
    }

    /** 系统 animator duration scale（0 表示关闭动画）。 */
    public static float durationScale(Context context) {
        if (context == null) {
            return 1f;
        }
        refreshSystemScales(context);
        return cachedAnimatorScale;
    }

    /** 动画是否开启（关闭时直接落到终态）。 */
    public static boolean isEnabled(Context context) {
        return durationScale(context) > 0f;
    }

    /** 页面转场是否开启（同时尊重「过渡动画缩放」）。 */
    public static boolean transitionsEnabled(Context context) {
        if (context == null) {
            return false;
        }
        refreshSystemScales(context);
        return cachedAnimatorScale > 0f && cachedTransitionScale > 0f;
    }

    private static long scaledDuration(Context context, long base) {
        float scale = durationScale(context);
        long value = Math.round(base * scale);
        return value < 1L ? 1L : value;
    }

    private static long scaledDelay(Context context, long base) {
        float scale = durationScale(context);
        long value = Math.round(base * scale);
        return value < 0L ? 0L : value;
    }

    /* --------------------------------------------------------------------- */
    /* 基础工具                                                               */
    /* --------------------------------------------------------------------- */

    private static float dp(Context context, float value) {
        return Ui.dp(context, value);
    }

    /** 取消某个 View 上未完成的属性动画（避免快速切换时旧动画覆盖新状态）。 */
    public static void cancel(View view) {
        if (view != null) {
            view.animate().cancel();
        }
    }

    /** 把属性恢复到静止态（不动画）。 */
    public static void reset(View view) {
        if (view == null) {
            return;
        }
        view.animate().cancel();
        view.setAlpha(1f);
        view.setTranslationX(0f);
        view.setTranslationY(0f);
        view.setScaleX(1f);
        view.setScaleY(1f);
        view.setRotation(0f);
    }

    /* --------------------------------------------------------------------- */
    /* 入场                                                                   */
    /* --------------------------------------------------------------------- */

    /** 页面 / 卡片入场：淡入 + 轻微上浮 + 0.985→1 的「呼吸」缩放。 */
    public static void in(View view) {
        riseIn(view, 0L, RISE_DP, DUR_SLOW);
    }

    /** 标签页内容入场（比 in 更轻）。 */
    public static void tabIn(View view) {
        riseIn(view, 0L, RISE_TAB_DP, DUR_BASE);
    }

    /** 上浮淡入，默认 18dp / 300ms。 */
    public static void riseIn(View view, long delayMs) {
        riseIn(view, delayMs, RISE_DP, DUR_SLOW);
    }

    /**
     * 上浮淡入。
     *
     * @param delayMs 错峰延迟（内部会乘以系统动画缩放）
     */
    public static void riseIn(View view, long delayMs, float riseDp, long baseDuration) {
        if (view == null) {
            return;
        }
        Context context = view.getContext();
        view.animate().cancel();
        if (!isEnabled(context)) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            view.setScaleX(1f);
            view.setScaleY(1f);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(dp(context, riseDp));
        view.setScaleX(0.965f);
        view.setScaleY(0.965f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(scaledDelay(context, delayMs))
                .setDuration(scaledDuration(context, baseDuration))
                .setInterpolator(EASE_OUT)
                .start();
    }

    /** 一组 View 依次上浮淡入（默认间隔 50ms）。 */
    public static void staggerIn(View... views) {
        staggerIn(50L, views);
    }

    /** 一组 View 依次上浮淡入。 */
    public static void staggerIn(long stepMs, View... views) {
        if (views == null) {
            return;
        }
        long delay = 0L;
        for (View view : views) {
            if (view == null || view.getVisibility() == View.GONE) {
                continue;
            }
            riseIn(view, delay);
            delay += stepMs;
        }
    }

    /**
     * 容器内的可见子 View 依次上浮淡入；常用于底部导航切换后的卡片 / 列表。
     * 最多前 9 个元素参与错峰，之后的元素与第 9 个同时出现，避免长列表拖沓。
     */
    public static void enterChildren(ViewGroup group) {
        enterChildren(group, 45L);
    }

    /** 同上，可自定义错峰间隔。 */
    public static void enterChildren(ViewGroup group, long stepMs) {
        if (group == null) {
            return;
        }
        Context context = group.getContext();
        boolean enabled = isEnabled(context);
        int order = 0;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child == null || child.getVisibility() == View.GONE) {
                continue;
            }
            if (!enabled) {
                child.setAlpha(1f);
                child.setTranslationY(0f);
                child.setScaleX(1f);
                child.setScaleY(1f);
                continue;
            }
            child.animate().cancel();
            child.setAlpha(0f);
            child.setTranslationY(dp(context, RISE_TAB_DP));
            child.setScaleX(0.99f);
            child.setScaleY(0.99f);
            long delay = Math.min(order, 8) * stepMs;
            order++;
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setStartDelay(scaledDelay(context, delay))
                    .setDuration(scaledDuration(context, DUR_BASE))
                    .setInterpolator(EASE_OUT)
                    .start();
        }
    }

    /** 学习流程切页：内容自右侧轻微滑入 + 淡入。 */
    public static void phaseIn(View view) {
        if (view == null) {
            return;
        }
        Context context = view.getContext();
        view.animate().cancel();
        if (!isEnabled(context)) {
            view.setAlpha(1f);
            view.setTranslationX(0f);
            return;
        }
        view.setAlpha(0.25f);
        view.setTranslationX(dp(context, 22f));
        view.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(scaledDuration(context, DUR_SLOW))
                .setInterpolator(EASE_OUT)
                .start();
    }

    /* --------------------------------------------------------------------- */
    /* 弹入 / 脉冲 / 抖动                                                     */
    /* --------------------------------------------------------------------- */

    /** 弹入：emoji、结果图标等（0.45→1 + 轻微回弹）。 */
    public static void pop(View view) {
        pop(view, 0L);
    }

    /** 延迟弹入。 */
    public static void pop(View view, long delayMs) {
        if (view == null) {
            return;
        }
        Context context = view.getContext();
        view.animate().cancel();
        if (!isEnabled(context)) {
            reset(view);
            return;
        }
        view.setAlpha(0f);
        view.setScaleX(0.45f);
        view.setScaleY(0.45f);
        view.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(scaledDelay(context, delayMs))
                .setDuration(scaledDuration(context, DUR_POP))
                .setInterpolator(POP)
                .start();
    }

    /** 按压式脉冲：1 → 1.05 → 1，用于「答对」反馈。 */
    public static void pulse(final View view) {
        if (view == null) {
            return;
        }
        final Context context = view.getContext();
        view.animate().cancel();
        if (!isEnabled(context)) {
            view.setScaleX(1f);
            view.setScaleY(1f);
            return;
        }
        view.animate()
                .scaleX(1.05f)
                .scaleY(1.05f)
                .setDuration(scaledDuration(context, 110L))
                .setInterpolator(EASE_OUT)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        view.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(scaledDuration(context, 190L))
                                .setInterpolator(EASE_OUT)
                                .start();
                    }
                })
                .start();
    }

    /** 弹性缩放：1 → 0.82 → 1.14 → endScale，用于底部导航图标选中。 */
    public static void bounce(View view) {
        bounce(view, 1f);
    }

    /** 弹性缩放到指定终态。 */
    public static void bounce(final View view, final float endScale) {
        if (view == null) {
            return;
        }
        final Context context = view.getContext();
        view.animate().cancel();
        if (!isEnabled(context)) {
            view.setScaleX(endScale);
            view.setScaleY(endScale);
            return;
        }
        float from = view.getScaleX() <= 0f ? 1f : view.getScaleX();
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX",
                from, 0.84f, 1.12f, endScale);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY",
                from, 0.84f, 1.12f, endScale);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY);
        set.setDuration(scaledDuration(context, DUR_SLOW));
        set.setInterpolator(EASE_OUT);
        set.start();
    }

    /** 错误抖动：横向衰减抖动 + 极轻微旋转，比单纯的 translationX 更「肉」。 */
    public static void shake(final View view) {
        if (view == null) {
            return;
        }
        final Context context = view.getContext();
        view.animate().cancel();
        if (!isEnabled(context)) {
            view.setTranslationX(0f);
            view.setRotation(0f);
            return;
        }
        float d = dp(context, 10f);
        ObjectAnimator translate = ObjectAnimator.ofFloat(view, "translationX",
                0f, -d, d, -d * 0.72f, d * 0.5f, -d * 0.24f, 0f);
        ObjectAnimator rotate = ObjectAnimator.ofFloat(view, "rotation",
                0f, -1.1f, 1.1f, -0.7f, 0.45f, -0.2f, 0f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(translate, rotate);
        set.setDuration(scaledDuration(context, 380L));
        set.setInterpolator(LINEAR);
        set.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                view.setTranslationX(0f);
                view.setRotation(0f);
            }
        });
        set.start();
    }

    /* --------------------------------------------------------------------- */
    /* 列表 / 选项 / 键盘                                                     */
    /* --------------------------------------------------------------------- */

    /** 选项依次上浮淡入：用于 4 个答案、功能卡片等。 */
    public static void staggerOptions(ViewGroup group) {
        if (group == null) {
            return;
        }
        final Context context = group.getContext();
        boolean enabled = isEnabled(context);
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child == null) {
                continue;
            }
            child.animate().cancel();
            if (!enabled) {
                child.setAlpha(1f);
                child.setTranslationY(0f);
                child.setScaleX(1f);
                child.setScaleY(1f);
                continue;
            }
            child.setAlpha(0f);
            child.setTranslationY(dp(context, RISE_ITEM_DP));
            child.setScaleX(0.96f);
            child.setScaleY(0.96f);
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setStartDelay(scaledDelay(context, 55L * i))
                    .setDuration(scaledDuration(context, 300L))
                    .setInterpolator(EASE_OUT)
                    .start();
        }
    }

    /** 拼写键盘从底部弹升。 */
    public static void keyboardIn(View view) {
        if (view == null) {
            return;
        }
        Context context = view.getContext();
        view.animate().cancel();
        if (!isEnabled(context)) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(dp(context, 56f));
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(scaledDuration(context, 300L))
                .setInterpolator(EASE_OUT)
                .start();
    }

    /* --------------------------------------------------------------------- */
    /* 按压反馈                                                               */
    /* --------------------------------------------------------------------- */

    /** 给按钮 / 卡片挂上「按下微缩、抬起回弹」的触感（不拦截点击）。 */
    public static void pressFeedback(View... views) {
        pressFeedback(0.96f, views);
    }

    /** 同上，可指定按下时的缩放比例（键盘按键建议 0.90）。 */
    public static void pressFeedback(final float pressedScale, View... views) {
        if (views == null) {
            return;
        }
        for (final View view : views) {
            if (view == null) {
                continue;
            }
            view.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    Context context = v.getContext();
                    switch (event.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            v.animate().cancel();
                            if (isEnabled(context)) {
                                v.animate()
                                        .scaleX(pressedScale)
                                        .scaleY(pressedScale)
                                        .setDuration(scaledDuration(context, 90L))
                                        .setInterpolator(EASE_OUT)
                                        .start();
                            }
                            break;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            v.animate().cancel();
                            if (isEnabled(context)) {
                                v.animate()
                                        .scaleX(1f)
                                        .scaleY(1f)
                                        .setDuration(scaledDuration(context, 190L))
                                        .setInterpolator(EASE_OUT)
                                        .start();
                            }
                            break;
                        default:
                            break;
                    }
                    return false;
                }
            });
        }
    }

    /* --------------------------------------------------------------------- */
    /* 底部导航选中态                                                         */
    /* --------------------------------------------------------------------- */

    /** 选中：导航项与图标一起弹性放大（背景胶囊随之有轻微呼吸）。 */
    public static void navSelected(final View item, final View icon) {
        if (item == null) {
            return;
        }
        final Context context = item.getContext();
        item.animate().cancel();
        if (icon != null) {
            bounce(icon);
        }
        if (!isEnabled(context)) {
            item.setScaleX(1f);
            item.setScaleY(1f);
            return;
        }
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(item, "scaleX", 1f, 0.95f, 1.02f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(item, "scaleY", 1f, 0.95f, 1.02f, 1f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY);
        set.setDuration(scaledDuration(context, DUR_SLOW));
        set.setInterpolator(EASE_OUT);
        set.start();
    }

    /** 未选中：安静地回到原尺寸，不抢戏。 */
    public static void navUnselected(View item, View icon) {
        if (item != null) {
            item.animate().cancel();
            item.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(scaledDuration(item.getContext(), DUR_FAST))
                    .setInterpolator(EASE_OUT)
                    .start();
        }
        if (icon != null) {
            icon.animate().cancel();
            icon.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(scaledDuration(icon.getContext(), DUR_FAST))
                    .setInterpolator(EASE_OUT)
                    .start();
        }
    }

    /* --------------------------------------------------------------------- */
    /* 页面切换（底部导航）                                                    */
    /* --------------------------------------------------------------------- */

    /**
     * 底部导航面板切换：旧面板快速淡出并轻微收缩，新面板淡入 + 上浮；
     * 子元素由调用方配合 {@link #enterChildren(ViewGroup)} 错峰入场。
     */
    public static void switchPanels(final View oldView, final View newView) {
        if (newView == null) {
            return;
        }
        final Context context = newView.getContext();
        boolean enabled = isEnabled(context);
        if (oldView != null && oldView != newView) {
            oldView.animate().cancel();
        }
        newView.animate().cancel();
        if (!enabled) {
            if (oldView != null && oldView != newView) {
                oldView.setVisibility(View.GONE);
                oldView.setAlpha(1f);
                oldView.setScaleX(1f);
                oldView.setScaleY(1f);
            }
            newView.setVisibility(View.VISIBLE);
            newView.setAlpha(1f);
            newView.setTranslationY(0f);
            newView.setScaleX(1f);
            newView.setScaleY(1f);
            return;
        }
        if (oldView != null && oldView != newView) {
            oldView.setVisibility(View.VISIBLE);
            oldView.animate()
                    .alpha(0f)
                    .scaleX(0.985f)
                    .scaleY(0.985f)
                    .setDuration(scaledDuration(context, DUR_FAST))
                    .setInterpolator(EASE_IN)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            oldView.setVisibility(View.GONE);
                            oldView.setAlpha(1f);
                            oldView.setScaleX(1f);
                            oldView.setScaleY(1f);
                        }
                    })
                    .start();
        }
        newView.setVisibility(View.VISIBLE);
        newView.setAlpha(0f);
        newView.setTranslationY(dp(context, RISE_TAB_DP));
        newView.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(scaledDuration(context, 280L))
                .setInterpolator(EASE_OUT)
                .start();
    }

    /* --------------------------------------------------------------------- */
    /* 数字滚动 / 进度条                                                       */
    /* --------------------------------------------------------------------- */

    private static final WeakHashMap<View, ValueAnimator> NUMBER_ANIMATORS = new WeakHashMap<>();
    private static final WeakHashMap<ProgressBar, ValueAnimator> PROGRESS_ANIMATORS = new WeakHashMap<>();

    private static void cancelNumber(TextView view) {
        ValueAnimator animator = NUMBER_ANIMATORS.get(view);
        if (animator != null) {
            animator.cancel();
            NUMBER_ANIMATORS.remove(view);
        }
    }

    /** 数字滚动：from→to，format 用 {@link String#format}，例如 "%d" 或 "%d/20"。 */
    public static void countUp(TextView view, int from, int to, String format) {
        countUp(view, from, to, format, 0L);
    }

    /** 带延迟与统一时长的数字滚动。 */
    public static void countUp(final TextView view, final int from, final int to,
                               final String format, long delayMs) {
        if (view == null) {
            return;
        }
        final Context context = view.getContext();
        cancelNumber(view);
        if (!isEnabled(context) || from == to) {
            view.setText(String.format(Locale.US, format, to));
            return;
        }
        final ValueAnimator animator = ValueAnimator.ofInt(from, to);
        animator.setDuration(scaledDuration(context, 620L));
        animator.setStartDelay(scaledDelay(context, delayMs));
        animator.setInterpolator(EASE_OUT);
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                int value = (int) animation.getAnimatedValue();
                view.setText(String.format(Locale.US, format, value));
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                view.setText(String.format(Locale.US, format, to));
                if (NUMBER_ANIMATORS.get(view) == animation) {
                    NUMBER_ANIMATORS.remove(view);
                }
            }
        });
        animator.start();
        NUMBER_ANIMATORS.put(view, animator);
    }

    /** 进度条平滑过渡到目标值（失败/未开启动画时直接 setProgress）。 */
    public static void progressTo(final ProgressBar bar, final int to) {
        if (bar == null) {
            return;
        }
        final Context context = bar.getContext();
        ValueAnimator running = PROGRESS_ANIMATORS.get(bar);
        if (running != null) {
            running.cancel();
            PROGRESS_ANIMATORS.remove(bar);
        }
        final int from = bar.getProgress();
        if (!isEnabled(context) || from == to) {
            bar.setProgress(to);
            return;
        }
        final ValueAnimator animator = ValueAnimator.ofInt(from, to);
        animator.setDuration(scaledDuration(context, 560L));
        animator.setInterpolator(EASE_OUT);
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                bar.setProgress((int) animation.getAnimatedValue());
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                bar.setProgress(to);
                if (PROGRESS_ANIMATORS.get(bar) == animation) {
                    PROGRESS_ANIMATORS.remove(bar);
                }
            }
        });
        animator.start();
        PROGRESS_ANIMATORS.put(bar, animator);
    }

    /* --------------------------------------------------------------------- */
    /* 页面转场                                                               */
    /* --------------------------------------------------------------------- */

    /** 前进：新页面自右侧滑入 + 淡入；关闭动画时瞬时切换。 */
    public static void slideForward(Activity activity) {
        applyTransition(activity, R.anim.slide_in_right, R.anim.fade_out);
    }

    /** 返回：新页面自左侧轻微滑入 + 淡入；关闭动画时瞬时切换。 */
    public static void slideBack(Activity activity) {
        applyTransition(activity, R.anim.slide_in_left, R.anim.fade_in);
    }

    private static void applyTransition(Activity activity, int enterAnim, int exitAnim) {
        if (activity == null) {
            return;
        }
        try {
            if (transitionsEnabled(activity)) {
                activity.overridePendingTransition(enterAnim, exitAnim);
            } else {
                activity.overridePendingTransition(0, 0);
            }
        } catch (Throwable ignored) {
            // 部分 ROM 在 Activity 未 attach 时会抛异常，忽略即可。
        }
    }

    /* --------------------------------------------------------------------- */
    /* OPPO 自定义弹窗                                                        */
    /* --------------------------------------------------------------------- */

    /** 居中弹窗卡片入场：0.90→1 轻弹 + 淡入。 */
    public static void dialogIn(View card) {
        if (card == null) {
            return;
        }
        Context context = card.getContext();
        card.animate().cancel();
        if (!isEnabled(context)) {
            card.setAlpha(1f);
            card.setScaleX(1f);
            card.setScaleY(1f);
            return;
        }
        card.setAlpha(0f);
        card.setScaleX(0.90f);
        card.setScaleY(0.90f);
        card.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(scaledDuration(context, 280L))
                .setInterpolator(POP)
                .start();
    }

    /** 居中弹窗卡片退场：缩到 0.94 + 淡出，结束后执行 after。 */
    public static void dialogOut(final View card, final Runnable after) {
        if (card == null) {
            runSafely(after);
            return;
        }
        Context context = card.getContext();
        card.animate().cancel();
        if (!isEnabled(context)) {
            runSafely(after);
            return;
        }
        card.animate()
                .alpha(0f)
                .scaleX(0.94f)
                .scaleY(0.94f)
                .setDuration(scaledDuration(context, 150L))
                .setInterpolator(EASE_IN)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        runSafely(after);
                    }
                })
                .start();
    }

    /** 底部 Sheet 入场：自底部滑入 + 淡入。 */
    public static void sheetIn(View sheet) {
        if (sheet == null) {
            return;
        }
        Context context = sheet.getContext();
        sheet.animate().cancel();
        if (!isEnabled(context)) {
            sheet.setAlpha(1f);
            sheet.setTranslationY(0f);
            return;
        }
        sheet.setAlpha(0f);
        sheet.setTranslationY(dp(context, 120f));
        sheet.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(scaledDuration(context, 320L))
                .setInterpolator(EASE_OUT)
                .start();
    }

    /** 底部 Sheet 退场：下滑 + 淡出，结束后执行 after。 */
    public static void sheetOut(final View sheet, final Runnable after) {
        if (sheet == null) {
            runSafely(after);
            return;
        }
        Context context = sheet.getContext();
        sheet.animate().cancel();
        if (!isEnabled(context)) {
            runSafely(after);
            return;
        }
        sheet.animate()
                .alpha(0f)
                .translationY(sheet.getHeight() > 0 ? sheet.getHeight() : dp(context, 160f))
                .setDuration(scaledDuration(context, 180L))
                .setInterpolator(EASE_IN)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        runSafely(after);
                    }
                })
                .start();
    }

    private static void runSafely(Runnable runnable) {
        if (runnable != null) {
            runnable.run();
        }
    }
}