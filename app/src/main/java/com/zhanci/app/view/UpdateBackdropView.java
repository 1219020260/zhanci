package com.zhanci.app.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** 软件更新页的深色极光背景，纯 Canvas 绘制，不依赖图片。 */
public class UpdateBackdropView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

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
        paint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{0xFF080A17, 0xFF101127, 0xFF241535, 0xFF3A1D3D},
                new float[]{0f, 0.38f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);

        glow(canvas, w * 0.08f, h * 0.78f, w * 0.62f, 0x99FF7A3D);
        glow(canvas, w * 0.94f, h * 0.72f, w * 0.56f, 0x88B45CFF);
        glow(canvas, w * 0.55f, h * 0.92f, w * 0.65f, 0x55FFB36B);
        glow(canvas, w * 0.82f, h * 0.18f, w * 0.42f, 0x443E6BFF);

        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.2f));
        paint.setColor(0x22FFFFFF);
        canvas.drawCircle(w * 0.88f, h * 0.70f, w * 0.42f, paint);
        paint.setColor(0x18FFFFFF);
        canvas.drawCircle(w * 0.10f, h * 0.82f, w * 0.34f, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void glow(Canvas canvas, float cx, float cy, float radius, int color) {
        int transparent = color & 0x00FFFFFF;
        paint.setShader(new RadialGradient(cx, cy, radius,
                new int[]{color, transparent}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setShader(null);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
