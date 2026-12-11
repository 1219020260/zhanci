package com.zhanci.app.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

/** 更新说明顶部的动态标志：嫩芽 / 盾牌，带呼吸光晕。 */
public class NoticeIconView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int mode = 0;
    private float phase = 0f;
    private ValueAnimator animator;

    public NoticeIconView(Context context) {
        this(context, null);
    }

    public NoticeIconView(Context context, AttributeSet attrs) {
        super(context, attrs);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setStrokeWidth(dp(2.4f));
    }

    public void setMode(int value) {
        mode = value;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startPulse();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        super.onDetachedFromWindow();
    }

    private void startPulse() {
        if (animator != null) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1800L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                phase = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float cx = w / 2f;
        float cy = h / 2f;
        float radius = Math.min(w, h) * 0.46f;
        int accent = mode == 0 ? 0xFF4EE3D2 : 0xFFB89BFF;

        paint.setShader(new RadialGradient(cx, cy, radius * 1.35f,
                new int[]{accent & 0x33FFFFFF, accent & 0x00FFFFFF},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius * 1.3f, paint);
        paint.setShader(null);
        paint.setColor(0x1FFFFFFF);
        canvas.drawCircle(cx, cy, radius, paint);

        canvas.save();
        float bounce = 1f + phase * 0.045f;
        canvas.scale(bounce, bounce, cx, cy);
        if (mode == 0) {
            drawLeaf(canvas, cx, cy, radius, accent);
        } else {
            drawShield(canvas, cx, cy, radius, accent);
        }
        canvas.restore();
    }

    private void drawLeaf(Canvas canvas, float cx, float cy, float r, int accent) {
        paint.setColor(accent);
        Path leaf = new Path();
        leaf.moveTo(cx, cy + r * 0.56f);
        leaf.cubicTo(cx - r * 0.72f, cy + r * 0.10f,
                cx - r * 0.52f, cy - r * 0.58f,
                cx, cy - r * 0.64f);
        leaf.cubicTo(cx + r * 0.52f, cy - r * 0.52f,
                cx + r * 0.72f, cy + r * 0.12f,
                cx, cy + r * 0.56f);
        canvas.drawPath(leaf, paint);
        line.setColor(0xFF0E2B2A);
        canvas.drawLine(cx, cy + r * 0.40f, cx, cy - r * 0.44f, line);
        canvas.drawLine(cx, cy - r * 0.10f, cx + r * 0.24f, cy - r * 0.32f, line);
        canvas.drawLine(cx, cy + r * 0.04f, cx - r * 0.22f, cy - r * 0.18f, line);
    }

    private void drawShield(Canvas canvas, float cx, float cy, float r, int accent) {
        paint.setColor(accent);
        Path shield = new Path();
        shield.moveTo(cx, cy - r * 0.62f);
        shield.cubicTo(cx + r * 0.38f, cy - r * 0.46f,
                cx + r * 0.60f, cy - r * 0.38f,
                cx + r * 0.60f, cy - r * 0.06f);
        shield.cubicTo(cx + r * 0.60f, cy + r * 0.34f,
                cx + r * 0.26f, cy + r * 0.52f,
                cx, cy + r * 0.64f);
        shield.cubicTo(cx - r * 0.26f, cy + r * 0.52f,
                cx - r * 0.60f, cy + r * 0.34f,
                cx - r * 0.60f, cy - r * 0.06f);
        shield.cubicTo(cx - r * 0.60f, cy - r * 0.38f,
                cx - r * 0.38f, cy - r * 0.46f,
                cx, cy - r * 0.62f);
        canvas.drawPath(shield, paint);
        line.setColor(0xFF201A32);
        canvas.drawLine(cx - r * 0.20f, cy + r * 0.02f, cx - r * 0.02f, cy + r * 0.20f, line);
        canvas.drawLine(cx - r * 0.02f, cy + r * 0.20f, cx + r * 0.28f, cy - r * 0.22f, line);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
