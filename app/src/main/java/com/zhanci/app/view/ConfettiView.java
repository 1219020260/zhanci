package com.zhanci.app.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.zhanci.app.R;
import com.zhanci.app.util.Ui;

import java.util.Random;

public class ConfettiView extends View {

    private static final int COUNT = 80;
    private final Particle[] particles = new Particle[COUNT];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long startTime;
    private final Random random = new Random();
    private boolean started;
    private final int[] colors = new int[5];

    private static class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float size;
        float rotation;
        float spin;
        int color;
    }

    public ConfettiView(Context context) {
        super(context);
        init();
    }

    public ConfettiView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        colors[0] = Ui.color(getContext(), R.color.brand);
        colors[1] = Ui.color(getContext(), R.color.yellow);
        colors[2] = Ui.color(getContext(), R.color.accent);
        colors[3] = Ui.color(getContext(), R.color.green);
        colors[4] = Color.parseColor("#FF8FB3F8");
    }

    public void burst() {
        started = true;
        startTime = System.currentTimeMillis();
        int w = Math.max(getWidth(), Ui.dp(getContext(), 320));
        for (int i = 0; i < COUNT; i++) {
            Particle p = new Particle();
            p.x = random.nextFloat() * w;
            p.y = -random.nextFloat() * Ui.dp(getContext(), 220) - Ui.dp(getContext(), 10);
            p.vx = (random.nextFloat() - 0.5f) * Ui.dp(getContext(), 140);
            p.vy = Ui.dp(getContext(), 120) + random.nextFloat() * Ui.dp(getContext(), 240);
            p.size = Ui.dp(getContext(), 5 + random.nextFloat() * 7);
            p.rotation = random.nextFloat() * 360f;
            p.spin = (random.nextFloat() - 0.5f) * 720f;
            p.color = colors[random.nextInt(colors.length)];
            particles[i] = p;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!started) {
            return;
        }
        long elapsed = System.currentTimeMillis() - startTime;
        if (elapsed > 2400L) {
            started = false;
            return;
        }
        float t = elapsed / 1000f;
        paint.setAlpha((int) (255 * Math.max(0f, 1f - elapsed / 2400f)));
        for (int i = 0; i < COUNT; i++) {
            Particle p = particles[i];
            if (p == null) {
                continue;
            }
            float x = p.x + p.vx * t;
            float y = p.y + p.vy * t + 0.5f * Ui.dp(getContext(), 260) * t * t;
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(p.rotation + p.spin * t);
            paint.setColor(p.color);
            canvas.drawRect(-p.size / 2f, -p.size / 4f, p.size / 2f, p.size / 4f, paint);
            canvas.restore();
        }
        postInvalidateOnAnimation();
    }
}
