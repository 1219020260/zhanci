package com.zhanci.app.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

public class RingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float progress;
    private float shownProgress;
    private ValueAnimator animator;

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
        float width = getResources().getDisplayMetrics().density * 7f;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(width);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(Color.argb(64, 255, 255, 255));
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(width);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(Color.WHITE);
    }

    public void setProgress(float value) {
        setProgress(value, true);
    }

    public void setProgress(float value, boolean animate) {
        float target = Math.max(0f, Math.min(1f, value));
        if (animator != null) {
            animator.cancel();
        }
        if (!animate) {
            progress = target;
            shownProgress = target;
            invalidate();
            return;
        }
        progress = target;
        animator = ValueAnimator.ofFloat(shownProgress, target);
        animator.setDuration(420L);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                shownProgress = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float size = Math.min(getWidth(), getHeight());
        float stroke = progressPaint.getStrokeWidth();
        float left = (getWidth() - size) / 2f + stroke / 2f + 1f;
        float top = (getHeight() - size) / 2f + stroke / 2f + 1f;
        float right = left + size - stroke - 2f;
        float bottom = top + size - stroke - 2f;
        rect.set(left, top, right, bottom);
        canvas.drawArc(rect, -90f, 360f, false, trackPaint);
        canvas.drawArc(rect, -90f, 360f * shownProgress, false, progressPaint);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
        }
        super.onDetachedFromWindow();
    }
}
