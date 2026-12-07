package com.zhanci.app.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * 拼写字母槽：
 * <ul>
 *   <li>整排槽位逐格「长出」（错峰缩放 + 淡入）；</li>
 *   <li>每输入一个字母，该槽位做一次轻微弹跳：字符 0.62→1（带一点过冲）、
 *       方框 1→1.07→1、浅绿高亮由亮到透明，三重反馈一起收尾；</li>
 *   <li>提示字母同样弹跳；</li>
 *   <li>答对/答错：描边由常态颜色淡入绿/红（300ms），之后定格；</li>
 *   <li>答错整排抖动：横向衰减 + 轻微旋转 + 极轻微竖向压扁回弹。</li>
 * </ul>
 *
 * <p>边界：所有动画只作用于 Canvas 绘制与 View 变换，不触发 requestLayout，
 * 不改变 {@link #onMeasure(int, int)} 的测量结果；字符与状态通过 contentDescription
 * 暴露给无障碍服务；遵循系统动画缩放，关闭动画时直接呈现终态。
 *
 * <p>公开方法签名（setWord / setTyped / setResult / animateIn / typed / word / shake）
 * 与两个构造器保持不变，拼写页调用方式无需改动。
 */
public class LetterSlotsView extends View {

    private final Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<RectF> slotRects = new ArrayList<>();
    private final PathInterpolator easeOut = new PathInterpolator(0.16f, 1f, 0.30f, 1f);
    private final LinearInterpolator linear = new LinearInterpolator();
    private String word = "";
    private String typed = "";
    /** typed 的 char 拷贝，onDraw 用 drawText(char[],...) 避免逐帧创建 String。 */
    private char[] typedChars = new char[0];
    private float cellWidth;
    private float cellHeight;
    private float gap;
    private float rowGap;
    private int measuredHeight;
    private float density;
    private float baseTextSize;
    private Boolean result;

    private int surfaceColor;
    private int strokeColor;
    private int brandColor;
    private int brandSoftColor;
    private int greenColor;
    private int redColor;
    private int textColor;

    private float reveal = 1f;
    private ValueAnimator revealAnimator;
    private float popProgress = 1f;
    private int popIndex = -1;
    private ValueAnimator popAnimator;
    private float resultProgress = 1f;
    private ValueAnimator resultAnimator;
    private AnimatorSet shakeAnimator;

    public LetterSlotsView(Context context) {
        super(context);
        init();
    }

    public LetterSlotsView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;
        surfaceColor = Ui.color(getContext(), R.color.surface);
        strokeColor = Ui.color(getContext(), R.color.stroke);
        brandColor = Ui.color(getContext(), R.color.brand);
        brandSoftColor = Ui.color(getContext(), R.color.brand_soft);
        greenColor = Ui.color(getContext(), R.color.green);
        redColor = Ui.color(getContext(), R.color.red);
        textColor = Ui.color(getContext(), R.color.text_primary);
        boxPaint.setColor(surfaceColor);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(density * 1.2f);
        borderPaint.setColor(strokeColor);
        textPaint.setColor(textColor);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        gap = density * 5f;
        rowGap = density * 8f;
        cellHeight = density * 44f;
        updateContentDescription();
    }

    public void setWord(String value) {
        word = value == null ? "" : value.toLowerCase();
        typed = "";
        typedChars = new char[word.length()];
        result = null;
        resultProgress = 1f;
        popIndex = -1;
        popProgress = 1f;
        cancelAnimators();
        reveal = 1f;
        buildLayout(getWidth());
        requestLayout();
        invalidate();
        updateContentDescription();
    }

    public void setTyped(String value) {
        String next = value == null ? "" : value;
        if (next.length() > word.length()) {
            next = next.substring(0, word.length());
        }
        int previousLength = typed.length();
        typed = next;
        int count = Math.min(next.length(), typedChars.length);
        for (int i = 0; i < count; i++) {
            typedChars[i] = next.charAt(i);
        }
        if (typed.length() > previousLength) {
            popChar(typed.length() - 1);
        }
        invalidate();
        updateContentDescription();
    }

    /** 答对/答错后描边淡入绿/红并定格；传 null 恢复常态。 */
    public void setResult(Boolean correct) {
        result = correct;
        cancelResultAnimator();
        if (correct == null || !Anim.isEnabled(getContext())) {
            resultProgress = 1f;
            invalidate();
            updateContentDescription();
            return;
        }
        resultProgress = 0f;
        final ValueAnimator valueAnimator = ValueAnimator.ofFloat(0f, 1f);
        valueAnimator.setDuration(scaledDuration(300L));
        valueAnimator.setInterpolator(easeOut);
        valueAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                if (animation == resultAnimator) {
                    resultProgress = (float) animation.getAnimatedValue();
                    invalidate();
                }
            }
        });
        valueAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animation == resultAnimator) {
                    resultAnimator = null;
                    resultProgress = 1f;
                    invalidate();
                }
            }
        });
        resultAnimator = valueAnimator;
        valueAnimator.start();
        invalidate();
        updateContentDescription();
    }

    /** 槽位逐格出现（切换拼写题时调用）。 */
    public void animateIn() {
        cancelAnimators();
        if (slotRects.isEmpty() || !Anim.isEnabled(getContext())) {
            reveal = 1f;
            invalidate();
            return;
        }
        reveal = 0f;
        final ValueAnimator valueAnimator = ValueAnimator.ofFloat(0f, 1f);
        valueAnimator.setDuration(scaledDuration(520L));
        valueAnimator.setInterpolator(easeOut);
        valueAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                if (animation == revealAnimator) {
                    reveal = (float) animation.getAnimatedValue();
                    invalidate();
                }
            }
        });
        valueAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animation == revealAnimator) {
                    revealAnimator = null;
                    reveal = 1f;
                    invalidate();
                }
            }
        });
        revealAnimator = valueAnimator;
        valueAnimator.start();
    }

    /**
     * 输入一个字母时的弹跳：时间轴保持线性，绘制时用 easeOutBack 计算过冲，
     * 这样高亮、方框、字符可以共享同一个进度，结尾精确落在 1，不会留下残影。
     */
    private void popChar(int index) {
        if (index < 0 || index >= word.length()) {
            return;
        }
        if (popAnimator != null) {
            ValueAnimator old = popAnimator;
            popAnimator = null;
            old.cancel();
        }
        popIndex = index;
        if (!Anim.isEnabled(getContext())) {
            popProgress = 1f;
            popIndex = -1;
            invalidate();
            return;
        }
        popProgress = 0f;
        final ValueAnimator valueAnimator = ValueAnimator.ofFloat(0f, 1f);
        valueAnimator.setDuration(scaledDuration(300L));
        valueAnimator.setInterpolator(linear);
        valueAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                if (animation == popAnimator) {
                    popProgress = (float) animation.getAnimatedValue();
                    invalidate();
                }
            }
        });
        valueAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animation == popAnimator) {
                    popAnimator = null;
                    popIndex = -1;
                    popProgress = 1f;
                    invalidate();
                }
            }
        });
        popAnimator = valueAnimator;
        valueAnimator.start();
    }

    public String typed() {
        return typed;
    }

    public String word() {
        return word;
    }

    private void buildLayout(int width) {
        slotRects.clear();
        int n = word.length();
        if (n == 0) {
            measuredHeight = (int) (cellHeight + density * 4);
            return;
        }
        int available = width > 0 ? width : (int) (density * 320);
        float maxCell = density * 34f;
        float minCell = density * 21f;
        float single = (available - gap * (n - 1)) / n;
        int rows;
        int perRow;
        float cell;
        if (single >= minCell) {
            rows = 1;
            perRow = n;
            cell = Math.min(maxCell, single);
        } else {
            rows = 2;
            perRow = (n + 1) / 2;
            cell = Math.min(maxCell, (available - gap * (perRow - 1)) / perRow);
            if (cell < density * 14f) {
                cell = Math.max(density * 12f, (available - gap * (perRow - 1)) / perRow);
            }
        }
        cellWidth = cell;
        measuredHeight = (int) (rows * cellHeight + (rows - 1) * rowGap + density * 4);
        for (int i = 0; i < n; i++) {
            int row = i / perRow;
            int col = i % perRow;
            int countInRow = Math.min(perRow, n - row * perRow);
            float rowW = countInRow * cell + (countInRow - 1) * gap;
            float left = (available - rowW) / 2f + col * (cell + gap);
            float top = row * (cellHeight + rowGap) + density * 2;
            slotRects.add(new RectF(left, top, left + cell, top + cellHeight));
        }
        baseTextSize = Math.min(density * 20f, cellHeight * 0.44f);
        textPaint.setTextSize(baseTextSize);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
            width = (int) (density * 320);
        }
        buildLayout(width);
        setMeasuredDimension(width, measuredHeight);
    }

    private long scaledDuration(long base) {
        long value = Math.round(base * Anim.durationScale(getContext()));
        return value < 1L ? 1L : value;
    }

    private static float clamp01(float value) {
        return value < 0f ? 0f : (value > 1f ? 1f : value);
    }

    private static float easeOutCubic(float t) {
        float inverse = 1f - t;
        return 1f - inverse * inverse * inverse;
    }

    /** 轻微回弹（约 8% 过冲），用于字符弹出。 */
    private static float easeOutBack(float t) {
        final float c1 = 1.35f;
        final float c3 = c1 + 1f;
        float p = t - 1f;
        return 1f + c3 * p * p * p + c1 * p * p;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        boolean entering = reveal < 1f || revealAnimator != null;
        boolean popping = popAnimator != null;
        int typedLength = typed.length();
        for (int i = 0; i < slotRects.size(); i++) {
            RectF base = slotRects.get(i);
            float enterScale = 1f;
            float enterAlpha = 1f;
            if (entering) {
                float local = clamp01((reveal - i * 0.045f) / 0.55f);
                float eased = easeOutCubic(local);
                enterScale = 0.4f + 0.6f * eased;
                enterAlpha = local;
            }
            boolean popActive = popping && popIndex == i;
            float pop = popActive ? popProgress : 1f;
            float popEase = popActive ? easeOutBack(pop) : 1f;
            float textScale = 0.62f + 0.38f * popEase;
            float boxBump = popActive ? 1f + 0.07f * (float) Math.sin(Math.PI * pop) : 1f;
            float highlight = popActive ? 1f - pop : 0f;
            float boxScale = enterScale * boxBump;

            float cx = base.centerX();
            float cy = base.centerY();
            float halfW = base.width() / 2f * boxScale;
            float halfH = base.height() / 2f * boxScale;
            float left = cx - halfW;
            float top = cy - halfH;
            float right = cx + halfW;
            float bottom = cy + halfH;
            float radius = density * 9f * boxScale;
            int alpha = (int) (255f * enterAlpha);

            boxPaint.setColor(surfaceColor);
            boxPaint.setAlpha(alpha);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, boxPaint);

            if (highlight > 0.001f) {
                // 输入瞬间的浅绿高亮：由亮到透明，和方框一起收尾。
                boxPaint.setColor(brandSoftColor);
                boxPaint.setAlpha((int) (alpha * 0.85f * highlight));
                canvas.drawRoundRect(left, top, right, bottom, radius, radius, boxPaint);
            }

            boolean filled = i < typedLength;
            boolean isNext = typedLength == i;
            int baseBorderColor;
            float baseBorderWidth;
            if (popActive) {
                baseBorderColor = brandColor;
                baseBorderWidth = density * (1.2f + 1.0f * highlight);
            } else if (isNext && result == null) {
                baseBorderColor = brandColor;
                baseBorderWidth = density * 2f;
            } else {
                baseBorderColor = strokeColor;
                baseBorderWidth = density * 1.2f;
            }
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setColor(baseBorderColor);
            borderPaint.setStrokeWidth(baseBorderWidth);
            borderPaint.setAlpha(alpha);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, borderPaint);

            if (result != null && filled) {
                // 对错描边从常态色淡入绿/红（resultProgress 1 时完全覆盖底色），避免颜色硬切。
                borderPaint.setColor(result ? greenColor : redColor);
                borderPaint.setStrokeWidth(density * 1.2f);
                borderPaint.setAlpha((int) (alpha * resultProgress));
                canvas.drawRoundRect(left, top, right, bottom, radius, radius, borderPaint);
            }

            if (filled) {
                textPaint.setTextSize(baseTextSize * textScale);
                textPaint.setColor(result != null
                        ? (result ? greenColor : redColor) : textColor);
                textPaint.setAlpha(alpha);
                float baseline = cy - (textPaint.ascent() + textPaint.descent()) / 2f;
                canvas.drawText(typedChars, i, 1, cx, baseline, textPaint);
            } else {
                borderPaint.setStyle(Paint.Style.FILL);
                borderPaint.setColor(strokeColor);
                borderPaint.setAlpha(alpha);
                canvas.drawCircle(cx, cy, density * 2f * enterScale, borderPaint);
            }
        }
        textPaint.setTextSize(baseTextSize);
        textPaint.setAlpha(255);
        boxPaint.setAlpha(255);
        borderPaint.setAlpha(255);
    }

    /** 答错时更明显的抖动（横向 + 轻微旋转 + 轻微压扁回弹）。 */
    public void shake() {
        if (shakeAnimator != null) {
            AnimatorSet old = shakeAnimator;
            shakeAnimator = null;
            old.cancel();
        }
        if (!Anim.isEnabled(getContext())) {
            setTranslationX(0f);
            setRotation(0f);
            setScaleY(1f);
            return;
        }
        float d = density * 10f;
        ObjectAnimator translate = ObjectAnimator.ofFloat(this, "translationX",
                0f, -d, d, -d * 0.62f, d * 0.38f, -d * 0.16f, 0f);
        ObjectAnimator rotate = ObjectAnimator.ofFloat(this, "rotation",
                0f, -1.4f, 1.4f, -0.85f, 0.45f, 0f);
        ObjectAnimator squash = ObjectAnimator.ofFloat(this, "scaleY",
                1f, 0.965f, 1.015f, 0.992f, 1f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(translate, rotate, squash);
        set.setDuration(scaledDuration(400L));
        set.setInterpolator(linear);
        set.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animation == shakeAnimator) {
                    shakeAnimator = null;
                }
                setTranslationX(0f);
                setRotation(0f);
                setScaleY(1f);
            }
        });
        shakeAnimator = set;
        set.start();
    }

    /** 动画不改变语义，但把当前输入进度暴露给读屏，便于无障碍用户了解状态。 */
    private void updateContentDescription() {
        StringBuilder builder = new StringBuilder("拼写字母框");
        if (!word.isEmpty()) {
            builder.append("，共").append(word.length()).append("个字母，已输入")
                    .append(typed.length()).append("个");
            if (result != null) {
                builder.append(result ? "，已答对" : "，答错了");
            }
        }
        setContentDescription(builder.toString());
    }

    private void cancelResultAnimator() {
        if (resultAnimator != null) {
            ValueAnimator old = resultAnimator;
            resultAnimator = null;
            old.cancel();
        }
    }

    private void cancelAnimators() {
        if (revealAnimator != null) {
            ValueAnimator old = revealAnimator;
            revealAnimator = null;
            old.cancel();
        }
        if (popAnimator != null) {
            ValueAnimator old = popAnimator;
            popAnimator = null;
            old.cancel();
        }
        if (resultAnimator != null) {
            ValueAnimator old = resultAnimator;
            resultAnimator = null;
            old.cancel();
        }
        if (shakeAnimator != null) {
            AnimatorSet old = shakeAnimator;
            shakeAnimator = null;
            old.cancel();
            setTranslationX(0f);
            setRotation(0f);
            setScaleY(1f);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAnimators();
        super.onDetachedFromWindow();
    }
}
