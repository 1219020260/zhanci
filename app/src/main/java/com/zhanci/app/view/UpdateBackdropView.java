package com.zhanci.app.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/** “词语夜航”背景：深蓝夜空、极光、星点与层叠山脊，纯 Canvas 绘制。 */
public class UpdateBackdropView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random(20261211L);
    private Bitmap cache;
    private int cacheWidth;
    private int cacheHeight;

    public UpdateBackdropView(Context context) {
        this(context, null);
    }

    public UpdateBackdropView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (cache == null || cacheWidth != w || cacheHeight != h) {
            cache = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            cacheWidth = w;
            cacheHeight = h;
            drawScene(new Canvas(cache), w, h);
        }
        canvas.drawBitmap(cache, 0, 0, null);
    }

    private void drawScene(Canvas canvas, int w, int h) {
        paint.setShader(new LinearGradient(0, 0, w * 0.4f, h,
                new int[]{0xFF050914, 0xFF081625, 0xFF0D2530, 0xFF132D32},
                new float[]{0f, 0.42f, 0.74f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        glow(canvas, w * 0.82f, h * 0.20f, w * 0.46f, 0x664BE8C4);
        glow(canvas, w * 0.08f, h * 0.45f, w * 0.48f, 0x4437A7C7);
        glow(canvas, w * 0.58f, h * 0.88f, w * 0.60f, 0x38FFD08A);

        // 星点，固定种子保证每次绘制稳定
        random.setSeed(20261211L);
        starPaint.setColor(Color.WHITE);
        for (int i = 0; i < 74; i++) {
            float x = random.nextFloat() * w;
            float y = random.nextFloat() * h * 0.72f;
            float r = 0.6f + random.nextFloat() * 1.4f;
            starPaint.setAlpha(35 + random.nextInt(100));
            canvas.drawCircle(x, y, r, starPaint);
        }

        // 极光带
        drawRibbon(canvas, w, h, 0.18f, 0.46f, 0x3357E3C4, 0.0f);
        drawRibbon(canvas, w, h, 0.27f, 0.57f, 0x2220C4D8, 0.7f);
        drawRibbon(canvas, w, h, 0.36f, 0.66f, 0x1AFFD08A, 1.3f);

        // 细轨道
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(0.8f));
        paint.setColor(0x22EFFFFF);
        canvas.drawCircle(w * 0.84f, h * 0.22f, w * 0.27f, paint);
        paint.setColor(0x16FFFFFF);
        canvas.drawCircle(w * 0.84f, h * 0.22f, w * 0.36f, paint);
        paint.setStyle(Paint.Style.FILL);

        // 层叠山脊
        drawRidge(canvas, w, h, h * 0.78f, 0x66102F36, 0.00f);
        drawRidge(canvas, w, h, h * 0.86f, 0xAA0C242B, 0.35f);
        drawRidge(canvas, w, h, h * 0.94f, 0xFF08171D, 0.70f);
    }

    private void drawRibbon(Canvas canvas, int w, int h, float y0, float y1, int color, float offset) {
        Path path = new Path();
        path.moveTo(-w * 0.1f, h * y0);
        path.cubicTo(w * 0.25f, h * (y0 - 0.09f) + offset * dp(20),
                w * 0.55f, h * (y1 - 0.10f), w * 1.1f, h * y1);
        path.lineTo(w * 1.1f, h * (y1 + 0.16f));
        path.cubicTo(w * 0.58f, h * (y1 + 0.06f),
                w * 0.22f, h * (y0 + 0.10f), -w * 0.1f, h * (y0 + 0.10f));
        path.close();
        paint.setShader(new LinearGradient(0, h * y0, w, h * y1,
                new int[]{0x00FFFFFF, color, color, 0x00FFFFFF},
                new float[]{0f, 0.28f, 0.66f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(path, paint);
        paint.setShader(null);
    }

    private void drawRidge(Canvas canvas, int w, int h, float baseY, int color, float phase) {
        Path path = new Path();
        path.moveTo(0, h);
        path.lineTo(0, baseY);
        for (int i = 1; i <= 5; i++) {
            float x = w * i / 5f;
            float peak = baseY - dp(12 + (i % 3) * 10) + (float) Math.sin(i * 1.7 + phase) * dp(18);
            float prevX = w * (i - 1) / 5f;
            path.quadTo((prevX + x) / 2f, peak - dp(18), x, peak);
        }
        path.lineTo(w, h);
        path.close();
        paint.setColor(color);
        canvas.drawPath(path, paint);
    }

    private void glow(Canvas canvas, float cx, float cy, float radius, int color) {
        int transparent = color & 0x00FFFFFF;
        paint.setShader(new RadialGradient(cx, cy, radius,
                new int[]{color, transparent}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setShader(null);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cache = null;
    }

    @Override
    protected void onDetachedFromWindow() {
        if (cache != null && !cache.isRecycled()) {
            cache.recycle();
            cache = null;
        }
        super.onDetachedFromWindow();
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
