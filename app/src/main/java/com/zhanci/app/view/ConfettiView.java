package com.zhanci.app.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

import java.util.Random;

/**
 * 结果页彩带：支持 1~3 波错峰绽放，目标达成时更盛大。
 *
 * <p>比初版更丰富的地方：
 * <ul>
 *   <li>三种纸屑形状：缎带（长条）、方块、圆点；</li>
 *   <li>每片纸屑除自转外还有绕自身竖轴的「翻面」（cos 缩放），叠加左右飘摆，落得更自然；</li>
 *   <li>颜色取自 App 绿色主题（主绿 / 深绿 / 青绿 / 薄荷 + 暖黄 + 淡蓝），冷暖搭配但不跳脱；</li>
 *   <li>前 72% 行程不透明，最后 28% 才淡出，收尾更干净。</li>
 * </ul>
 *
 * <p>性能与边界：
 * <ul>
 *   <li>粒子对象在构造时一次性分配，burst 只重写字段，绘制期间零 new；</li>
 *   <li>整个演出 2~3 秒（1~3 波，单波 2.4s 落完），结束即停止 postInvalidateOnAnimation；</li>
 *   <li>不可点击 / 不聚焦 / 无障碍忽略，不拦截下层按钮点击；</li>
 *   <li>关闭系统动画时静默不绘制；detach 或窗口不可见时停止，避免后台空转。</li>
 * </ul>
 */
public class ConfettiView extends View {

    private static final int COUNT = 72;
    private static final int MAX_WAVES = 3;
    private static final float FALL_SECONDS = 2.4f;
    private static final long WAVE_DELAY = 230L;

    private static final int SHAPE_RIBBON = 0;
    private static final int SHAPE_SQUARE = 1;
    private static final int SHAPE_CIRCLE = 2;
    private static final int SHAPE_COUNT = 3;

    private final Particle[] particles = new Particle[COUNT * MAX_WAVES];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final int[] colors = new int[6];
    private float density;

    private int activeCount;
    private long startTime;
    private long totalDuration;
    private boolean started;

    private static class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float size;
        float rotation;
        float spin;
        float flipSpeed;
        float flipPhase;
        float flutterAmp;
        float flutterFreq;
        float flutterPhase;
        int color;
        int shape;
        long startAt;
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
        density = getResources().getDisplayMetrics().density;
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 0; i < particles.length; i++) {
            particles[i] = new Particle();
        }
        colors[0] = Ui.color(getContext(), R.color.brand);
        colors[1] = Ui.color(getContext(), R.color.hero_start);
        colors[2] = Ui.color(getContext(), R.color.accent);
        colors[3] = Ui.color(getContext(), R.color.yellow);
        colors[4] = Color.parseColor("#FF8FB3F8");
        colors[5] = Ui.color(getContext(), R.color.brand_dark);
    }

    public void burst() {
        burst(1);
    }

    /**
     * 绽放彩带。
     *
     * @param waves 波数（1~3），结果页目标达成时可用 2 波
     */
    public void burst(int waves) {
        if (!Anim.isEnabled(getContext())) {
            started = false;
            return;
        }
        int waveCount = Math.max(1, Math.min(MAX_WAVES, waves));
        int width = Math.max(getWidth(), Ui.dp(getContext(), 320));
        float dp200 = density * 200f;
        float dp10 = density * 10f;
        float dp150 = density * 150f;
        float dp120 = density * 120f;
        float dp240 = density * 240f;
        started = true;
        startTime = SystemClock.uptimeMillis();
        totalDuration = 0L;
        int index = 0;
        for (int wave = 0; wave < waveCount; wave++) {
            long waveDelay = wave * WAVE_DELAY;
            totalDuration = Math.max(totalDuration,
                    waveDelay + (long) (FALL_SECONDS * 1000f));
            for (int i = 0; i < COUNT; i++) {
                Particle particle = particles[index++];
                particle.x = random.nextFloat() * width;
                particle.y = -random.nextFloat() * dp200 - dp10;
                particle.vx = (random.nextFloat() - 0.5f) * dp150;
                particle.vy = dp120 + random.nextFloat() * dp240;
                particle.size = density * (5f + random.nextFloat() * 7f);
                particle.rotation = random.nextFloat() * 360f;
                particle.spin = (random.nextFloat() - 0.5f) * 720f;
                particle.flipSpeed = 220f + random.nextFloat() * 320f;
                particle.flipPhase = random.nextFloat() * 360f;
                particle.flutterAmp = density * (5f + random.nextFloat() * 16f);
                particle.flutterFreq = 2.2f + random.nextFloat() * 2.6f;
                particle.flutterPhase = random.nextFloat() * 6.2831855f;
                particle.color = colors[random.nextInt(colors.length)];
                particle.shape = random.nextInt(SHAPE_COUNT);
                particle.startAt = waveDelay;
            }
        }
        activeCount = index;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!started) {
            return;
        }
        long elapsed = SystemClock.uptimeMillis() - startTime;
        if (elapsed > totalDuration) {
            started = false;
            return;
        }
        float seconds = elapsed / 1000f;
        float gravity = 240f * density;
        float bottomLimit = getHeight() + 40f * density;
        for (int i = 0; i < activeCount; i++) {
            Particle particle = particles[i];
            float t = seconds - particle.startAt / 1000f;
            if (t < 0f || t > FALL_SECONDS) {
                continue;
            }
            float percent = t / FALL_SECONDS;
            float x = particle.x + particle.vx * t
                    + (float) Math.sin(t * particle.flutterFreq + particle.flutterPhase)
                    * particle.flutterAmp;
            float y = particle.y + particle.vy * t + 0.5f * gravity * t * t;
            if (y > bottomLimit) {
                continue;
            }
            float alpha = percent < 0.72f ? 1f : (1f - percent) / 0.28f;
            float flip = (float) Math.cos(Math.toRadians(t * particle.flipSpeed
                    + particle.flipPhase));
            if (flip > -0.16f && flip < 0.16f) {
                flip = flip >= 0f ? 0.16f : -0.16f;
            }
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(particle.rotation + particle.spin * t);
            canvas.scale(flip, 1f);
            paint.setColor(particle.color);
            paint.setAlpha((int) (255f * alpha));
            float half = particle.size / 2f;
            switch (particle.shape) {
                case SHAPE_RIBBON:
                    canvas.drawRect(-half, -particle.size * 0.16f,
                            half, particle.size * 0.16f, paint);
                    break;
                case SHAPE_SQUARE:
                    canvas.drawRect(-half * 0.72f, -half * 0.72f,
                            half * 0.72f, half * 0.72f, paint);
                    break;
                default:
                    canvas.drawCircle(0f, 0f, particle.size * 0.36f, paint);
                    break;
            }
            canvas.restore();
        }
        paint.setAlpha(255);
        postInvalidateOnAnimation();
    }

    /** 页面销毁/切页时停止绘制。 */
    public void cancel() {
        started = false;
        invalidate();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility != View.VISIBLE) {
            started = false;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        started = false;
        super.onDetachedFromWindow();
    }
}
