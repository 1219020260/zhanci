package com.zhanci.app.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.PathInterpolator;

import com.zhanci.app.util.Anim;

/**
 * 今日进度环：数值变化时用 ease-out 曲线平滑扫过，首次进入从 0 开始生长。
 *
 * <p>动效细节：
 * <ul>
 *   <li>缓动：短距离变化用更短的时长，长距离变化略长（380~820ms），起步快、收尾缓，
 *       数值连续变化时从当前帧继续扫，不会先跳回起点；</li>
 *   <li>端点：弧线头部有一枚白色柔光小点，每次落点后做两次很轻的呼吸脉冲；</li>
 *   <li>克制：脉冲是一次性 Animator（repeatCount = 1，非无限循环），结束后不再重绘；
 *       onDetachedFromWindow 取消全部动画，避免泄漏。</li>
 * </ul>
 *
 * <p>所有绘制对象（Paint / RectF / Matrix / Shader）都在构造期一次创建，onDraw 内零 new。
 * 三种构造器与 {@link #setProgress(float)} / {@link #setProgress(float, boolean)} 签名保持不变；
 * 遵循系统动画缩放，关闭动画时直接落到目标值。
 */
public class RingView extends View {

    private static final long BASE_DURATION = 620L;
    private static final long MIN_DURATION = 380L;
    private static final long MAX_DURATION = 820L;
    private static final long PULSE_DURATION = 420L;
    private static final float START_ANGLE = -90f;
    private static final float SWEEP_FULL = 360f;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Matrix glowMatrix = new Matrix();
    private final PathInterpolator ease = new PathInterpolator(0.22f, 1f, 0.36f, 1f);
    private final PathInterpolator pulseEase = new PathInterpolator(0.33f, 0f, 0.67f, 1f);

    private float glowRadius;
    private float capRadius;
    private RadialGradient glowShader;

    private float shownProgress;
    private float glowPulse;
    private ValueAnimator animator;
    private ValueAnimator pulseAnimator;

    public RingView(Context context) {
        super(context);
        init();
    }

    public RingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        float stroke = density * 7f;
        glowRadius = density * 11f;
        capRadius = density * 2.6f;

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(stroke);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(Color.argb(64, 255, 255, 255));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(stroke);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(Color.WHITE);

        // 白色柔光：中心亮、边缘透明，绘制时只平移 local matrix，不重建 Shader。
        glowShader = new RadialGradient(0f, 0f, glowRadius,
                new int[]{0xE8FFFFFF, 0x7AFFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP);
        glowPaint.setStyle(Paint.Style.FILL);
        glowPaint.setShader(glowShader);

        capPaint.setStyle(Paint.Style.FILL);
        capPaint.setColor(Color.WHITE);
    }

    public void setProgress(float value) {
        setProgress(value, true);
    }

    public void setProgress(float value, boolean animate) {
        float target = Math.max(0f, Math.min(1f, value));
        cancelAnimator();
        cancelPulseAnimator();
        if (!animate || !Anim.isEnabled(getContext())) {
            shownProgress = target;
            glowPulse = 0f;
            invalidate();
            return;
        }
        float delta = Math.abs(target - shownProgress);
        if (delta < 0.001f) {
            invalidate();
            return;
        }
        final float end = target;
        long duration = Math.round(BASE_DURATION * (0.55f + 0.45f * delta));
        duration = Math.max(MIN_DURATION, Math.min(MAX_DURATION, duration));
        final ValueAnimator valueAnimator = ValueAnimator.ofFloat(shownProgress, target);
        valueAnimator.setDuration(scaledDuration(duration));
        valueAnimator.setInterpolator(ease);
        valueAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                if (animation == animator) {
                    shownProgress = (float) animation.getAnimatedValue();
                    invalidate();
                }
            }
        });
        valueAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animation == animator) {
                    animator = null;
                    shownProgress = end;
                    invalidate();
                    startCapPulse();
                }
            }
        });
        animator = valueAnimator;
        valueAnimator.start();
    }

    /** 落点后的两次轻微呼吸：有限时长，不产生无限 invalidate。 */
    private void startCapPulse() {
        if (!Anim.isEnabled(getContext())) {
            return;
        }
        cancelPulseAnimator();
        final ValueAnimator pulse = ValueAnimator.ofFloat(0f, 1f);
        pulse.setDuration(scaledDuration(PULSE_DURATION));
        pulse.setRepeatCount(1);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setInterpolator(pulseEase);
        pulse.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                if (animation == pulseAnimator) {
                    glowPulse = (float) animation.getAnimatedValue();
                    invalidate();
                }
            }
        });
        pulse.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animation == pulseAnimator) {
                    pulseAnimator = null;
                    glowPulse = 0f;
                    invalidate();
                }
            }
        });
        pulseAnimator = pulse;
        pulse.start();
    }

    private long scaledDuration(long base) {
        long value = Math.round(base * Anim.durationScale(getContext()));
        return value < 1L ? 1L : value;
    }

    private void cancelAnimator() {
        if (animator != null) {
            ValueAnimator old = animator;
            animator = null;
            old.cancel();
        }
    }

    private void cancelPulseAnimator() {
        if (pulseAnimator != null) {
            ValueAnimator old = pulseAnimator;
            pulseAnimator = null;
            old.cancel();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        layoutRing(w, h);
    }

    /** 计算圆环外接矩形；只在尺寸变化时执行，onDraw 不再重算。 */
    private void layoutRing(int w, int h) {
        float size = Math.min(w, h);
        float stroke = progressPaint.getStrokeWidth();
        float left = (w - size) / 2f + stroke / 2f + 1f;
        float top = (h - size) / 2f + stroke / 2f + 1f;
        rect.set(left, top, left + size - stroke - 2f, top + size - stroke - 2f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (rect.width() <= 0f) {
            return;
        }
        canvas.drawArc(rect, START_ANGLE, SWEEP_FULL, false, trackPaint);
        float sweep = SWEEP_FULL * shownProgress;
        if (sweep <= 0.5f) {
            return;
        }
        canvas.drawArc(rect, START_ANGLE, sweep, false, progressPaint);
        drawCap(canvas, START_ANGLE + sweep);
    }

    /** 弧线端点柔光 + 白色光点；脉冲只改半径/透明度，不重建对象。 */
    private void drawCap(Canvas canvas, float endAngle) {
        double radians = Math.toRadians(endAngle);
        float radius = rect.width() / 2f;
        float cx = rect.centerX() + radius * (float) Math.cos(radians);
        float cy = rect.centerY() + radius * (float) Math.sin(radians);

        float pulse = glowPulse;
        glowMatrix.setTranslate(cx, cy);
        glowShader.setLocalMatrix(glowMatrix);
        glowPaint.setAlpha((int) (255f * (0.52f + 0.48f * pulse)));
        canvas.drawCircle(cx, cy, glowRadius * (1f + 0.25f * pulse), glowPaint);

        capPaint.setAlpha((int) (255f * (0.86f + 0.14f * pulse)));
        canvas.drawCircle(cx, cy, capRadius * (1f + 0.15f * pulse), capPaint);
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAnimator();
        cancelPulseAnimator();
        glowPulse = 0f;
        super.onDetachedFromWindow();
    }
}
