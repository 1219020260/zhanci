package com.zhanci.app.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

import java.util.Calendar;

/**
 * ColorOS 17「流体设计」氛围背景：极光/流体色块缓慢漂移。
 * 只负责装饰，不拦截触摸；系统关闭动画或减少动态效果时保持静态。
 */
public class FluidBackgroundView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private final RadialGradient[] shaders = new RadialGradient[3];
    private final float[] offsets = {0f, 2.05f, 4.15f};
    private ValueAnimator animator;
    private float phase;
    private int width;
    private int height;

    public FluidBackgroundView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        width = Math.max(1, w);
        height = Math.max(1, h);
        int[] colors = {
                Ui.color(getContext(), R.color.aurora_teal),
                Ui.color(getContext(), R.color.aurora_blue),
                Ui.color(getContext(), R.color.aurora_violet)
        };
        // 本地「灵感主题」：色相随日期轻微偏移，每天有细微变化，不依赖云端 AI。
        int day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        float hueShift = ((day % 5) - 2) * 4.5f;
        float[] hsv = new float[3];
        for (int i = 0; i < colors.length; i++) {
            Color.colorToHSV(colors[i], hsv);
            hsv[0] = (hsv[0] + hueShift + 360f) % 360f;
            colors[i] = Color.HSVToColor(Color.alpha(colors[i]), hsv);
        }
        float radius = Math.max(width, height) * 0.72f;
        for (int i = 0; i < shaders.length; i++) {
            int center = colors[i];
            int edge = Color.argb(0, Color.red(center), Color.green(center), Color.blue(center));
            shaders[i] = new RadialGradient(width * 0.5f, height * 0.5f, radius,
                    new int[]{center, edge}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (shaders[0] == null) {
            return;
        }
        for (int i = 0; i < shaders.length; i++) {
            float x = (float) (Math.sin(phase + offsets[i]) * width * 0.18f);
            float y = (float) (Math.cos(phase * 0.82f + offsets[i]) * height * 0.13f);
            matrix.reset();
            matrix.setTranslate(x, y);
            shaders[i].setLocalMatrix(matrix);
            paint.setShader(shaders[i]);
            canvas.drawPaint(paint);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!Anim.isEnabled(getContext())) {
            return;
        }
        animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
        animator.setDuration(18000L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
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
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        super.onDetachedFromWindow();
    }
}