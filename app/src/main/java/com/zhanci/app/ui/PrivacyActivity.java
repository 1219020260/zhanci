package com.zhanci.app.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.TimeInterpolator;
import android.app.Activity;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.WindowSize;

import java.util.ArrayList;

/**
 * 隐私政策页：顶栏 / 正文淡入 + 轻微上浮，正文按段落错峰出现；
 * 向下滚动后顶栏抬升一点 elevation 以提示内容可继续滚动。
 *
 * <p>为了不动文案，正文仍由 R.string.privacy_body 提供，运行时按空行拆成独立
 * TextView（字号 / 颜色 / 行距与原 TextView 一致）；系统关闭动画时直接落到终态。
 */
public class PrivacyActivity extends Activity {

    /** ColorOS 轻盈 ease-out：起步快、收尾缓。 */
    private static final TimeInterpolator EASE_OUT = new PathInterpolator(0.16f, 1f, 0.30f, 1f);

    /** 参与入场动画的 View，Activity 销毁时统一取消。 */
    private final ArrayList<View> animatedViews = new ArrayList<>();
    /** 顶栏 elevation 过渡动画。 */
    private final ArrayList<Animator> runningAnimators = new ArrayList<>();
    /** 正文段落（运行时创建，文案来自 string 资源，不新增/不修改文案）。 */
    private final ArrayList<View> paragraphs = new ArrayList<>();

    private View entryRoot;
    private ViewTreeObserver.OnPreDrawListener entryPreDraw;
    private View topBar;
    private ObjectAnimator elevationAnimator;
    private float animatorScale = 1f;
    private boolean animationsEnabled = true;
    private boolean topBarElevated;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy);
        Ui.edgeToEdge(this);
        Ui.padVertical(findViewById(R.id.root));
        WindowSize.applyOrientation(this, getResources().getConfiguration());
        Ui.adaptiveContentWidth(this, findViewById(R.id.root), 720);
        readAnimatorScale();

        topBar = findViewById(R.id.top_bar);
        View updated = findViewById(R.id.tv_privacy_updated);
        buildParagraphs(findViewById(R.id.ll_privacy_body));
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 返回过渡沿用现有 Ui.slideBack
                Ui.slideBack(PrivacyActivity.this);
                finish();
            }
        });
        setupTopBarElevation(findViewById(R.id.sv_privacy));
        entryRoot = findViewById(R.id.root);
        setupEntryAnimations(updated);
    }

    /* ------------------------------------------------------------------ */
    /* 正文段落                                                             */
    /* ------------------------------------------------------------------ */

    private void buildParagraphs(LinearLayout container) {
        if (container == null) {
            return;
        }
        String text = getString(R.string.privacy_body);
        String[] parts = text.split("\n\n");
        int index = 0;
        for (int i = 0; i < parts.length; i++) {
            String paragraph = parts[i].trim();
            if (paragraph.length() == 0) {
                continue;
            }
            TextView view = new TextView(this);
            view.setText(paragraph);
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            view.setTextColor(Ui.color(this, R.color.text_primary));
            view.setLineSpacing(0f, 1.5f);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (index > 0) {
                // 近似原空行的高度，保证拆段后正文观感不变
                params.topMargin = Ui.sp(this, 20);
            }
            view.setLayoutParams(params);
            container.addView(view);
            paragraphs.add(view);
            index++;
        }
    }

    /* ------------------------------------------------------------------ */
    /* 入场动画                                                            */
    /* ------------------------------------------------------------------ */

    private void setupEntryAnimations(final View updated) {
        if (entryRoot == null) {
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
                runEntrySequence(updated);
                return true;
            }
        };
        entryRoot.getViewTreeObserver().addOnPreDrawListener(entryPreDraw);
    }

    private void runEntrySequence(View updated) {
        if (isFinishing()) {
            return;
        }
        riseIn(topBar, 0L, 10, 280L);
        riseIn(updated, 60L, 10, 260L);
        for (int i = 0; i < paragraphs.size(); i++) {
            // 前 9 段逐个错峰，之后的段落与第 9 段同拍（都在首屏之外，避免尾巴太长）
            long delay = 100L + Math.min(i, 8) * 40L;
            riseIn(paragraphs.get(i), delay, 12, 280L);
        }
    }

    /** 淡入 + 轻微上浮。 */
    private void riseIn(View view, long delayMs, int riseDp, long baseDuration) {
        if (view == null) {
            return;
        }
        animatedViews.add(view);
        view.animate().cancel();
        if (!animationsEnabled) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            view.setScaleX(1f);
            view.setScaleY(1f);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(Ui.dp(this, riseDp));
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(scaledDelay(delayMs))
                .setDuration(scaledDuration(baseDuration))
                .setInterpolator(EASE_OUT)
                .start();
    }

    /* ------------------------------------------------------------------ */
    /* 滚动时顶栏微微抬升                                                   */
    /* ------------------------------------------------------------------ */

    private void setupTopBarElevation(View scroll) {
        if (scroll == null || topBar == null) {
            return;
        }
        scroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override
            public void onScrollChange(View v, int scrollX, int scrollY, int oldScrollX, int oldScrollY) {
                boolean elevated = scrollY > Ui.dp(PrivacyActivity.this, 2);
                if (elevated == topBarElevated) {
                    return;
                }
                topBarElevated = elevated;
                animateTopBarElevation(elevated ? Ui.dp(PrivacyActivity.this, 6) : 0f);
            }
        });
    }

    private void animateTopBarElevation(float target) {
        if (elevationAnimator != null) {
            elevationAnimator.cancel();
            elevationAnimator = null;
        }
        if (!animationsEnabled) {
            topBar.setElevation(target);
            return;
        }
        elevationAnimator = ObjectAnimator.ofFloat(topBar, "elevation", topBar.getElevation(), target);
        elevationAnimator.setDuration(scaledDuration(200L));
        elevationAnimator.setInterpolator(EASE_OUT);
        elevationAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                elevationAnimator = null;
            }
        });
        elevationAnimator.start();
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

    /** 系统返回与顶栏返回都沿用 Ui.slideBack，保证过渡一致。 */
    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        Ui.slideBack(this);
        super.onBackPressed();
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
        if (elevationAnimator != null) {
            elevationAnimator.cancel();
            elevationAnimator = null;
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
}
