package com.zhanci.app.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.TimeInterpolator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.CheckBox;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.WindowSize;

import java.util.ArrayList;

/**
 * 引导页：OPPO ColorOS 风格的弹性入场 + 轻量交互反馈。
 *
 * <p>动效原则：logo / 标题轻弹入场，功能卡、词库卡、目标 chips、隐私勾选、开始按钮
 * 自上而下错峰浮入（单段 260~340ms，总时长约 1s 内收尾）；chips 选中回弹、
 * 按钮按压微缩。动画只改 alpha / translation / scale，不改布局与可点区域，
 * 首屏始终可操作；系统关闭动画（animator duration scale = 0）时直接落到终态。
 */
public class OnboardingActivity extends Activity {

    /** ColorOS 轻盈 ease-out：起步快、收尾缓。 */
    private static final TimeInterpolator EASE_OUT = new PathInterpolator(0.16f, 1f, 0.30f, 1f);
    /** 轻微回弹：用于 logo / 标题的「轻弹」与松手回弹。 */
    private static final TimeInterpolator SPRING = new OvershootInterpolator(1.35f);

    private final int[] goals = {10, 20, 30, 50};
    private final int[] chipIds = {R.id.chip_10, R.id.chip_20, R.id.chip_30, R.id.chip_50};
    private int selectedGoal = 20;
    private CheckBox privacyBox;
    private TextView startButton;
    private Store store;

    /** 参与入场动画的 View，Activity 销毁时统一取消，避免动画持有已销毁的视图。 */
    private final ArrayList<View> animatedViews = new ArrayList<>();
    /** 交互动画（chips 回弹）记录，销毁时一并取消。 */
    private final ArrayList<Animator> runningAnimators = new ArrayList<>();
    private View entryRoot;
    private ViewTreeObserver.OnPreDrawListener entryPreDraw;
    private float animatorScale = 1f;
    private boolean animationsEnabled = true;
    /** 开始按钮的入场动画是否结束（期间隐私勾选变化直接落到目标透明度，避免抢占）。 */
    private boolean startEntryDone;
    private float startRestAlpha = 0.5f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        Ui.edgeToEdge(this);
        readAnimatorScale();
        View content = findViewById(R.id.onboard_content);
        Ui.padVertical(content);
        WindowSize.applyOrientation(this, getResources().getConfiguration());
        Ui.adaptiveContentWidth(this, content, 600);
        App app = App.get(this);
        store = app.store();
        Deck deck = app.deck();

        TextView emoji = findViewById(R.id.tv_onboard_emoji);
        TextView name = findViewById(R.id.tv_onboard_book);
        TextView meta = findViewById(R.id.tv_onboard_meta);
        emoji.setText(deck.emoji);
        name.setText(deck.name);
        meta.setText(getString(R.string.onboarding_book_meta, deck.pageCount(), deck.words.size()));

        for (int i = 0; i < chipIds.length; i++) {
            final int goal = goals[i];
            TextView chip = findViewById(chipIds[i]);
            chip.setSelected(goal == selectedGoal);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedGoal = goal;
                    updateChips();
                }
            });
        }

        privacyBox = findViewById(R.id.cb_privacy);
        startButton = findViewById(R.id.btn_start);
        setupPrivacyText(privacyBox);
        findViewById(R.id.tv_refuse).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.startGuestMode();
                store.setNoticeVersion(getString(R.string.app_version));
                startActivity(new Intent(OnboardingActivity.this, MainActivity.class));
                finish();
            }
        });
        privacyBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateStartButton();
            }
        });
        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!privacyBox.isChecked()) {
                    Ui.toast(OnboardingActivity.this, getString(R.string.onboarding_agree_first));
                    return;
                }
                store.completeOnboarding(selectedGoal, true);
                store.setNoticeVersion(getString(R.string.app_version));
                Intent intent = new Intent(OnboardingActivity.this, MainActivity.class);
                startActivity(intent);
                Anim.slideForward(OnboardingActivity.this);
                finish();
            }
        });
        updateStartButton();
        attachPressFeedback(privacyBox, 0.985f);
        attachPressFeedback(startButton, 0.96f);
        attachPressFeedback(findViewById(R.id.tv_refuse), 0.97f);
        entryRoot = content;
        setupEntryAnimations();
    }

    /* ------------------------------------------------------------------ */
    /* 入场动画                                                            */
    /* ------------------------------------------------------------------ */

    /**
     * 在首帧绘制前挂一个 OnPreDrawListener：此时布局已完成，先把各 View 摆到入场起点，
     * 再统一启动错峰动画，避免先闪一下终态。
     */
    private void setupEntryAnimations() {
        startEntryDone = false;
        if (entryRoot == null) {
            startEntryDone = true;
            return;
        }
        entryPreDraw = new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (entryRoot != null) {
                    ViewTreeObserver observer = entryRoot.getViewTreeObserver();
                    if (observer.isAlive() && entryPreDraw != null) {
                        observer.removeOnPreDrawListener(entryPreDraw);
                    }
                }
                entryPreDraw = null;
                runEntrySequence();
                return true;
            }
        };
        entryRoot.getViewTreeObserver().addOnPreDrawListener(entryPreDraw);
    }

    private void runEntrySequence() {
        if (isFinishing()) {
            return;
        }
        View logo = findViewById(R.id.iv_onboard_logo);
        View titles = findViewById(R.id.ll_onboard_titles);
        View headline = findViewById(R.id.tv_onboard_title);
        View desc = findViewById(R.id.tv_onboard_desc);
        View bookCard = findViewById(R.id.card_onboard_book);
        View featuresCard = findViewById(R.id.card_onboard_features);
        View goal = findViewById(R.id.tv_onboard_goal);
        View goalHint = findViewById(R.id.tv_onboard_goal_hint);
        View chips = findViewById(R.id.ll_onboard_chips);
        View privacy = findViewById(R.id.cb_privacy);
        View refuse = findViewById(R.id.tv_refuse);
        View footer = findViewById(R.id.tv_onboard_footer);

        // 0ms：logo 轻弹；随后标题行 / 大标题渐入
        popIn(logo, 0L, 340L, 0.86f, 10);
        popIn(titles, 60L, 300L, 0.94f, 12);
        riseIn(headline, 110L, 14, 300L, 1f);
        riseIn(desc, 160L, 14, 300L, 1f);
        // 词库卡 / 功能说明卡
        riseIn(bookCard, 215L, 16, 320L, 1f);
        riseIn(featuresCard, 260L, 16, 320L, 1f);
        // 每日目标标题 + chips 逐个入场
        riseIn(goal, 310L, 12, 280L, 1f);
        riseIn(goalHint, 340L, 12, 280L, 1f);
        if (chips instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) chips;
            for (int i = 0; i < group.getChildCount(); i++) {
                popIn(group.getChildAt(i), 385L + i * 45L, 260L, 0.90f, 8);
            }
        }
        // 隐私勾选、开始按钮、次要入口
        riseIn(privacy, 600L, 12, 280L, 1f);
        riseInStartButton(650L);
        riseIn(refuse, 690L, 10, 280L, 1f);
        riseIn(footer, 725L, 8, 260L, 1f);
    }

    /** 淡入 + 上浮 + 缩放回弹（logo / chips 这类小元素）。 */
    private void popIn(View view, long delayMs, long baseDuration, float fromScale, int riseDp) {
        if (view == null) {
            return;
        }
        animatedViews.add(view);
        view.animate().cancel();
        if (!animationsEnabled) {
            resetToRest(view, 1f);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(Ui.dp(this, riseDp));
        view.setScaleX(fromScale);
        view.setScaleY(fromScale);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(scaledDelay(delayMs))
                .setDuration(scaledDuration(baseDuration))
                .setInterpolator(SPRING)
                .start();
    }

    /** 淡入 + 上浮（卡片 / 文本块）。 */
    private void riseIn(View view, long delayMs, int riseDp, long baseDuration, float targetAlpha) {
        if (view == null) {
            return;
        }
        animatedViews.add(view);
        view.animate().cancel();
        if (!animationsEnabled) {
            resetToRest(view, targetAlpha);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(Ui.dp(this, riseDp));
        view.setScaleX(1f);
        view.setScaleY(1f);
        view.animate()
                .alpha(targetAlpha)
                .translationY(0f)
                .setStartDelay(scaledDelay(delayMs))
                .setDuration(scaledDuration(baseDuration))
                .setInterpolator(EASE_OUT)
                .start();
    }

    /** 开始按钮单独处理：终态透明度跟随隐私勾选（0.5 / 1），并在结束后解除「入场中」标记。 */
    private void riseInStartButton(long delayMs) {
        if (startButton == null) {
            return;
        }
        animatedViews.add(startButton);
        startButton.animate().cancel();
        if (!animationsEnabled) {
            resetToRest(startButton, startRestAlpha);
            startEntryDone = true;
            return;
        }
        startButton.setAlpha(0f);
        startButton.setTranslationY(Ui.dp(this, 14));
        startButton.setScaleX(1f);
        startButton.setScaleY(1f);
        startButton.animate()
                .alpha(startRestAlpha)
                .translationY(0f)
                .setStartDelay(scaledDelay(delayMs))
                .setDuration(scaledDuration(300L))
                .setInterpolator(EASE_OUT)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        startEntryDone = true;
                        startButton.setTranslationY(0f);
                        startButton.setScaleX(1f);
                        startButton.setScaleY(1f);
                    }
                })
                .start();
    }

    /* ------------------------------------------------------------------ */
    /* 交互动效                                                            */
    /* ------------------------------------------------------------------ */

    private void updateChips() {
        for (int i = 0; i < chipIds.length; i++) {
            TextView chip = findViewById(chipIds[i]);
            boolean selected = goals[i] == selectedGoal;
            chip.setSelected(selected);
            settle(chip);
            if (selected && animationsEnabled) {
                chipBounce(chip);
            }
        }
    }

    /** chips 选中：1 → 0.94 → 1.03 → 1，轻微回弹，不改变选中逻辑。 */
    private void chipBounce(View chip) {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(chip, "scaleX", 1f, 0.94f, 1.03f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(chip, "scaleY", 1f, 0.94f, 1.03f, 1f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY);
        set.setDuration(scaledDuration(280L));
        set.setInterpolator(EASE_OUT);
        track(set);
        set.start();
    }

    /** 按钮 / 勾选行按压反馈：按下微缩、松手带回弹；返回 false，不拦截点击。 */
    private void attachPressFeedback(final View view, final float pressedScale) {
        if (view == null) {
            return;
        }
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        settleInteractive(v);
                        if (animationsEnabled) {
                            v.animate()
                                    .scaleX(pressedScale)
                                    .scaleY(pressedScale)
                                    .setDuration(scaledDuration(90L))
                                    .setInterpolator(EASE_OUT)
                                    .start();
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (animationsEnabled) {
                            v.animate()
                                    .scaleX(1f)
                                    .scaleY(1f)
                                    .setDuration(scaledDuration(200L))
                                    .setInterpolator(SPRING)
                                    .start();
                        } else {
                            v.setScaleX(1f);
                            v.setScaleY(1f);
                        }
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
    }

    /** 用户触碰时，若该 View 还在入场动画中，先把它稳定到静止态再响应，避免半透明误触。 */
    private void settleInteractive(View view) {
        view.animate().cancel();
        view.setTranslationX(0f);
        view.setTranslationY(0f);
        view.setScaleX(1f);
        view.setScaleY(1f);
        if (view == startButton) {
            startEntryDone = true;
            view.setAlpha(startRestAlpha);
        } else {
            view.setAlpha(1f);
        }
    }

    private void settle(View view) {
        if (view == null) {
            return;
        }
        view.animate().cancel();
        view.setAlpha(1f);
        view.setTranslationX(0f);
        view.setTranslationY(0f);
        view.setScaleX(1f);
        view.setScaleY(1f);
    }

    private void updateStartButton() {
        if (privacyBox == null || startButton == null) {
            return;
        }
        startRestAlpha = privacyBox.isChecked() ? 1f : 0.5f;
        startButton.animate().cancel();
        if (!startEntryDone || !animationsEnabled) {
            // 还没轮到开始按钮入场（或系统关了动画）：直接落到静止态，后续勾选再走过渡
            startEntryDone = true;
            startButton.setAlpha(startRestAlpha);
            startButton.setTranslationY(0f);
            startButton.setScaleX(1f);
            startButton.setScaleY(1f);
            return;
        }
        startButton.animate()
                .alpha(startRestAlpha)
                .setDuration(scaledDuration(200L))
                .setInterpolator(EASE_OUT)
                .start();
    }

    /* ------------------------------------------------------------------ */
    /* 系统动画设置 / 生命周期                                             */
    /* ------------------------------------------------------------------ */

    private void readAnimatorScale() {
        try {
            animatorScale = Settings.Global.getFloat(getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        } catch (Throwable ignored) {
            animatorScale = 1f;
        }
        if (animatorScale < 0f) {
            animatorScale = 0f;
        }
        animationsEnabled = animatorScale > 0f;
    }

    private long scaledDuration(long base) {
        if (!animationsEnabled) {
            return 0L;
        }
        long value = Math.round(base * animatorScale);
        return value < 1L ? 1L : value;
    }

    private long scaledDelay(long base) {
        if (!animationsEnabled) {
            return 0L;
        }
        long value = Math.round(base * animatorScale);
        return value < 0L ? 0L : value;
    }

    private void resetToRest(View view, float alpha) {
        view.animate().cancel();
        view.setAlpha(alpha);
        view.setTranslationX(0f);
        view.setTranslationY(0f);
        view.setScaleX(1f);
        view.setScaleY(1f);
    }

    private void track(final Animator animator) {
        runningAnimators.add(animator);
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                runningAnimators.remove(animator);
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (entryPreDraw != null && entryRoot != null) {
            ViewTreeObserver observer = entryRoot.getViewTreeObserver();
            if (observer.isAlive()) {
                observer.removeOnPreDrawListener(entryPreDraw);
            }
            entryPreDraw = null;
        }
        ArrayList<View> views = new ArrayList<>(animatedViews);
        animatedViews.clear();
        for (int i = 0; i < views.size(); i++) {
            views.get(i).animate().cancel();
        }
        ArrayList<Animator> animators = new ArrayList<>(runningAnimators);
        runningAnimators.clear();
        for (int i = 0; i < animators.size(); i++) {
            animators.get(i).cancel();
        }
        super.onDestroy();
    }

    /* ------------------------------------------------------------------ */
    /* 原有隐私勾选 / 文案逻辑（保持不变）                                  */
    /* ------------------------------------------------------------------ */

    private void setupPrivacyText(CheckBox box) {
        String prefix = getString(R.string.onboarding_privacy_prefix);
        String link = getString(R.string.onboarding_privacy_link);
        SpannableString text = new SpannableString(prefix + link);
        int start = prefix.length();
        int end = text.length();
        ClickableSpan clickable = new ClickableSpan() {
            @Override
            public void onClick(View widget) {
                startActivity(new Intent(OnboardingActivity.this, PrivacyActivity.class));
            }

            @Override
            public void updateDrawState(TextPaint ds) {
                ds.setColor(Ui.color(OnboardingActivity.this, R.color.brand));
                ds.setUnderlineText(false);
            }
        };
        text.setSpan(clickable, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new ForegroundColorSpan(Ui.color(this, R.color.brand)),
                start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        box.setText(text);
        box.setMovementMethod(LinkMovementMethod.getInstance());
        box.setHighlightColor(Color.TRANSPARENT);
    }
}