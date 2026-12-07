package com.zhanci.app.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

/**
 * 词芽「词汇森林」：每 10 个学过的词长成一棵树，树冠会随风轻摆；
 * 已掌握的词会变成金色果实。纯 Canvas 绘制，无图片资源。
 */
public class ForestView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private ValueAnimator swayAnimator;
    private ValueAnimator growAnimator;
    private float phase;
    private float growth = 1f;
    private int learned;
    private int mastered;

    private int brand;
    private int brandDark;
    private int brandSoft;
    private int accent;
    private int yellow;

    public ForestView(Context context) {
        this(context, null);
    }

    public ForestView(Context context, AttributeSet attrs) {
        super(context, attrs);
        brand = Ui.color(context, R.color.brand);
        brandDark = Ui.color(context, R.color.brand_dark);
        brandSoft = Ui.color(context, R.color.brand_soft);
        accent = Ui.color(context, R.color.accent);
        yellow = Ui.color(context, R.color.yellow);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setData(int learned, int mastered) {
        boolean changed = this.learned != learned || this.mastered != mastered;
        this.learned = Math.max(0, learned);
        this.mastered = Math.max(0, mastered);
        setContentDescription("词汇森林，累计学习 " + this.learned + " 个词，已掌握 "
                + this.mastered + " 个词");
        if (changed) {
            if (!Anim.isEnabled(getContext())) {
                growth = 1f;
                invalidate();
            } else {
                if (growAnimator != null) {
                    growAnimator.cancel();
                }
                growAnimator = ValueAnimator.ofFloat(0.78f, 1f);
                growAnimator.setDuration(760L);
                growAnimator.setInterpolator(new android.view.animation.OvershootInterpolator(1.15f));
                growAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        growth = (float) animation.getAnimatedValue();
                        invalidate();
                    }
                });
                growAnimator.start();
            }
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!Anim.isEnabled(getContext()) || swayAnimator != null) {
            return;
        }
        swayAnimator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
        swayAnimator.setDuration(12000L);
        swayAnimator.setRepeatCount(ValueAnimator.INFINITE);
        swayAnimator.setInterpolator(new LinearInterpolator());
        swayAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                phase = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        swayAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (swayAnimator != null) {
            swayAnimator.cancel();
            swayAnimator = null;
        }
        if (growAnimator != null) {
            growAnimator.cancel();
            growAnimator = null;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float horizon = h * 0.76f;
        float unit = h / 150f;

        // 天空/阳光
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(w * 0.82f, h * 0.18f, w * 0.34f,
                new int[]{withAlpha(yellow, 62), withAlpha(yellow, 0)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h * 0.7f, paint);
        paint.setShader(null);

        // 远山
        path.reset();
        path.moveTo(0, horizon);
        path.cubicTo(w * 0.16f, horizon - h * 0.12f, w * 0.30f, horizon - h * 0.02f,
                w * 0.48f, horizon);
        path.cubicTo(w * 0.64f, horizon - h * 0.10f, w * 0.82f, horizon - h * 0.10f,
                w, horizon);
        path.lineTo(w, h);
        path.lineTo(0, h);
        path.close();
        paint.setShader(new LinearGradient(0, horizon - h * 0.14f, 0, h,
                new int[]{withAlpha(brandSoft, 115), withAlpha(brandSoft, 40)},
                null, Shader.TileMode.CLAMP));
        canvas.drawPath(path, paint);
        paint.setShader(null);

        // 远景森林剪影，让空草地也有层次
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 8; i++) {
            float x = w * (0.06f + i * 0.125f);
            float y = horizon + h * (0.01f + (i % 2) * 0.012f);
            float s = (0.45f + (i % 3) * 0.12f) * unit;
            paint.setColor(withAlpha(brandDark, 26 + (i % 3) * 8));
            path.reset();
            path.moveTo(x, y);
            path.lineTo(x - 18f * s, y);
            path.lineTo(x, y - 46f * s);
            path.lineTo(x + 18f * s, y);
            path.close();
            canvas.drawPath(path, paint);
            canvas.drawRect(x - 1.5f * s, y, x + 1.5f * s, y + 8f * s, paint);
        }
        // 柔和的日光
        paint.setColor(withAlpha(yellow, 30));
        canvas.drawCircle(w * 0.84f, h * 0.20f, 24f * unit, paint);

        // 地面
        path.reset();
        path.moveTo(0, horizon + h * 0.05f);
        path.cubicTo(w * 0.28f, horizon - h * 0.02f, w * 0.62f, horizon + h * 0.12f,
                w, horizon + h * 0.02f);
        path.lineTo(w, h);
        path.lineTo(0, h);
        path.close();
        paint.setColor(withAlpha(brand, 30));
        canvas.drawPath(path, paint);

        int trees = Math.max(1, Math.min(12, learned / 10));
        boolean sapling = learned < 10;
        if (sapling) {
            float baseY = horizon + h * 0.12f;
            drawSapling(canvas, w * 0.5f, baseY, Math.min(1.55f, 0.90f + growth * 0.12f) * unit);
        } else {
            int n = trees;
            for (int i = 0; i < n; i++) {
                float t = n == 1 ? 0.5f : (i + 0.5f) / n;
                float x = w * (0.12f + t * 0.76f);
                float baseY = horizon + h * (0.06f + (i % 3) * 0.025f);
                float scale = Math.min(2.2f, 0.78f + (i % 4) * 0.13f + Math.min(0.3f, n * 0.025f)) * unit;
                drawTree(canvas, x, baseY, scale, i);
            }
        }

        // 草
        paint.setColor(withAlpha(brandDark, 70));
        paint.setStrokeWidth(Ui.dp(getContext(), 1.2f));
        for (int i = 0; i < 16; i++) {
            float x = w * (i + 0.4f) / 16f;
            float y = h * 0.88f + (i % 3) * h * 0.017f;
            canvas.drawLine(x, y, x + (i % 2 == 0 ? 4 : -4), y - Ui.dp(getContext(), 7), paint);
        }
    }

    private void drawSapling(Canvas canvas, float cx, float baseY, float scale) {
        float sway = (float) Math.sin(phase) * 2.4f;
        float top = baseY - 74f * scale;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f * scale);
        paint.setColor(brandDark);
        path.reset();
        path.moveTo(cx, baseY);
        path.quadTo(cx + sway, baseY - 38f * scale, cx + sway, top);
        canvas.drawPath(path, paint);

        paint.setStyle(Paint.Style.FILL);
        drawLeaf(canvas, cx + sway - 12f * scale, baseY - 44f * scale, 42f * scale, 22f * scale, -28f);
        drawLeaf(canvas, cx + sway + 13f * scale, baseY - 58f * scale, 46f * scale, 24f * scale, 26f);
        paint.setColor(withAlpha(yellow, 220));
        canvas.drawCircle(cx + sway + 4f * scale, top - 2f * scale, 3.5f * scale, paint);
        paint.setColor(withAlpha(brandDark, 80));
        canvas.drawOval(cx - 24f * scale, baseY - 2f * scale,
                cx + 24f * scale, baseY + 4f * scale, paint);
    }

    private void drawTree(Canvas canvas, float x, float baseY, float scale, int index) {
        float sway = (float) Math.sin(phase + index * 0.85f) * 4f * scale;
        float trunkTop = baseY - 62f * scale;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5.5f * scale);
        paint.setColor(brandDark);
        path.reset();
        path.moveTo(x, baseY);
        path.cubicTo(x - 2f * scale, baseY - 22f * scale,
                x + sway * 0.4f, trunkTop + 18f * scale, x + sway, trunkTop);
        canvas.drawPath(path, paint);

        paint.setStyle(Paint.Style.FILL);
        drawLeaf(canvas, x + sway - 22f * scale, trunkTop - 4f * scale,
                54f * scale, 28f * scale, -30f);
        drawLeaf(canvas, x + sway + 22f * scale, trunkTop - 18f * scale,
                58f * scale, 30f * scale, 30f);
        paint.setColor(withAlpha(brand, 220));
        canvas.drawCircle(x + sway, trunkTop - 18f * scale, 18f * scale, paint);
        paint.setColor(withAlpha(brandDark, 120));
        canvas.drawCircle(x + sway + 12f * scale, trunkTop - 8f * scale, 12f * scale, paint);

        // 已掌握的果实
        int fruits = Math.min(4, mastered / Math.max(1, treesFor(learned)));
        for (int i = 0; i < fruits; i++) {
            float fx = x + sway + (i - 1.5f) * 12f * scale;
            float fy = trunkTop - (10 + (i % 2) * 8) * scale;
            paint.setColor(withAlpha(yellow, 235));
            canvas.drawCircle(fx, fy, 3.2f * scale, paint);
        }
        paint.setColor(withAlpha(brandDark, 75));
        canvas.drawOval(x - 30f * scale, baseY - 2f * scale,
                x + 30f * scale, baseY + 5f * scale, paint);
    }

    private int treesFor(int learned) {
        return Math.max(1, learned / 10);
    }

    private void drawLeaf(Canvas canvas, float cx, float cy, float w, float h, float angle) {
        canvas.save();
        canvas.rotate(angle, cx, cy);
        paint.setColor(withAlpha(brand, 185));
        canvas.drawOval(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f, paint);
        paint.setColor(withAlpha(brandDark, 90));
        canvas.drawOval(cx - w * 0.38f, cy - h * 0.30f,
                cx + w * 0.28f, cy + h * 0.12f, paint);
        canvas.restore();
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }
}