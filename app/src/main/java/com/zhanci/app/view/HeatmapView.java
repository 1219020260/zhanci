package com.zhanci.app.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.PathInterpolator;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

/**
 * 近五周学习热力图。
 *
 * <p>动效策略：
 * <ul>
 *   <li>首次拿到数据（且真正展示出来）时，按时间顺序（左上→右下）逐格缩放 + 淡入点亮，
 *       单趟 ValueAnimator 驱动 invalidate，约 880ms 结束；</li>
 *   <li>数据更新（后续 setCounts）时不再重播整段入场，只让数值变化的格子做一次很轻的
 *       缩放脉冲（约 320ms），避免每次切 tab 都重来一遍；</li>
 *   <li>数据不变时只 invalidate，不启动任何动画；动画结束即停，不会无限重绘；
 *       不可见 / 未布局时推迟到展示时由 {@link #revealIfPending()} 或 onSizeChanged 补播。</li>
 * </ul>
 *
 * <p>格子几何与主题色在尺寸变化时一次算好并缓存，onDraw 只做取数 + 绘制，无对象分配。
 * 构造器与 {@link #setCounts(int[])} / {@link #revealIfPending()} 签名保持不变。
 */
public class HeatmapView extends View {

    private static final int COLS = 7;
    private static final int ROWS = 5;
    private static final int TOTAL = COLS * ROWS;
    private static final long INTRO_DURATION = 880L;
    private static final long UPDATE_DURATION = 320L;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final PathInterpolator ease = new PathInterpolator(0.16f, 1f, 0.30f, 1f);
    private final PathInterpolator updateEase = new PathInterpolator(0.22f, 1f, 0.36f, 1f);

    /** 内部拷贝，避免外部数组复用导致绘制状态跟随变化。 */
    private final int[] counts = new int[TOTAL];
    private final boolean[] changed = new boolean[TOTAL];
    private final float[] centersX = new float[TOTAL];
    private final float[] centersY = new float[TOTAL];
    private final int[] heatColors = new int[5];

    private int countLength;
    private float cellSize;
    private float cellRadius;
    private float reveal = 1f;
    private float update = 1f;
    private ValueAnimator introAnimator;
    private ValueAnimator updateAnimator;
    private boolean pendingReveal;
    private boolean introPlayed;

    public HeatmapView(Context context) {
        super(context);
        init();
    }

    public HeatmapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint.setStyle(Paint.Style.FILL);
        heatColors[0] = Ui.color(getContext(), R.color.heat_empty);
        heatColors[1] = Ui.color(getContext(), R.color.heat_1);
        heatColors[2] = Ui.color(getContext(), R.color.heat_2);
        heatColors[3] = Ui.color(getContext(), R.color.heat_3);
        heatColors[4] = Ui.color(getContext(), R.color.heat_4);
        setContentDescription("近五周学习记录");
    }

    public void setCounts(int[] data) {
        int length = data == null ? 0 : Math.min(data.length, TOTAL);
        if (sameCounts(data, length)) {
            invalidate();
            return;
        }
        for (int i = 0; i < TOTAL; i++) {
            int next = i < length ? data[i] : 0;
            changed[i] = next != counts[i];
            counts[i] = next;
        }
        countLength = length;
        if (!introPlayed) {
            // 首次数据：整片逐格点亮；不可见 / 未布局时推迟到真正展示。
            if (isShown() && getWidth() > 0) {
                playIntro();
            } else {
                pendingReveal = true;
                invalidate();
            }
        } else if (isShown() && getWidth() > 0) {
            playUpdate();
        } else {
            invalidate();
        }
    }

    /** 数据有更新且当前可见时补播一次点亮动画。 */
    public void revealIfPending() {
        if (pendingReveal) {
            playIntro();
        }
    }

    private void playIntro() {
        if (getWidth() <= 0) {
            pendingReveal = true;
            return;
        }
        pendingReveal = false;
        cancelIntroAnimator();
        cancelUpdateAnimator();
        introPlayed = true;
        if (!Anim.isEnabled(getContext())) {
            reveal = 1f;
            update = 1f;
            invalidate();
            return;
        }
        reveal = 0f;
        final ValueAnimator valueAnimator = ValueAnimator.ofFloat(0f, 1f);
        valueAnimator.setDuration(scaledDuration(INTRO_DURATION));
        valueAnimator.setInterpolator(ease);
        valueAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                if (animation == introAnimator) {
                    reveal = (float) animation.getAnimatedValue();
                    invalidate();
                }
            }
        });
        valueAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animation == introAnimator) {
                    introAnimator = null;
                    reveal = 1f;
                    invalidate();
                }
            }
        });
        introAnimator = valueAnimator;
        valueAnimator.start();
    }

    /** 数据更新：只让变化的格子轻弹一下，不重播整段入场。 */
    private void playUpdate() {
        cancelIntroAnimator();
        cancelUpdateAnimator();
        reveal = 1f;
        if (!Anim.isEnabled(getContext())) {
            update = 1f;
            invalidate();
            return;
        }
        update = 0f;
        final ValueAnimator valueAnimator = ValueAnimator.ofFloat(0f, 1f);
        valueAnimator.setDuration(scaledDuration(UPDATE_DURATION));
        valueAnimator.setInterpolator(updateEase);
        valueAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                if (animation == updateAnimator) {
                    update = (float) animation.getAnimatedValue();
                    invalidate();
                }
            }
        });
        valueAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animation == updateAnimator) {
                    updateAnimator = null;
                    update = 1f;
                    invalidate();
                }
            }
        });
        updateAnimator = valueAnimator;
        valueAnimator.start();
    }

    private long scaledDuration(long base) {
        long value = Math.round(base * Anim.durationScale(getContext()));
        return value < 1L ? 1L : value;
    }

    private boolean sameCounts(int[] data, int length) {
        if (length != countLength) {
            return false;
        }
        for (int i = 0; i < length; i++) {
            if (counts[i] != data[i]) {
                return false;
            }
        }
        return true;
    }

    private void cancelIntroAnimator() {
        if (introAnimator != null) {
            ValueAnimator old = introAnimator;
            introAnimator = null;
            old.cancel();
        }
    }

    private void cancelUpdateAnimator() {
        if (updateAnimator != null) {
            ValueAnimator old = updateAnimator;
            updateAnimator = null;
            old.cancel();
        }
    }

    private static float clamp01(float value) {
        return value < 0f ? 0f : (value > 1f ? 1f : value);
    }

    /** 轻微回弹的 ease-out（约 5% 过冲后落回 1），让「点亮」更有生气。 */
    private static float easeOutBack(float t) {
        final float c1 = 1.18f;
        final float c3 = c1 + 1f;
        float p = t - 1f;
        return 1f + c3 * p * p * p + c1 * p * p;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateGeometry(w, h);
        if (pendingReveal) {
            playIntro();
        }
    }

    /** 尺寸变化时一次性算好格子中心与圆角，onDraw 不再做 dp 换算。 */
    private void updateGeometry(int w, int h) {
        float gap = Ui.dp(getContext(), 5);
        float padding = Ui.dp(getContext(), 2);
        float cell = Math.min(
                (w - padding * 2 - gap * (COLS - 1)) / COLS,
                (h - padding * 2 - gap * (ROWS - 1)) / ROWS);
        cellSize = Math.max(0f, cell);
        cellRadius = Ui.dp(getContext(), 4);
        float gridWidth = cellSize * COLS + gap * (COLS - 1);
        float gridHeight = cellSize * ROWS + gap * (ROWS - 1);
        float startX = (w - gridWidth) / 2f;
        float startY = (h - gridHeight) / 2f;
        for (int i = 0; i < TOTAL; i++) {
            int row = i / COLS;
            int col = i % COLS;
            centersX[i] = startX + col * (cellSize + gap) + cellSize / 2f;
            centersY[i] = startY + row * (cellSize + gap) + cellSize / 2f;
        }
    }

    /** 可见性变化（含父容器由 GONE 变 VISIBLE）时补播待入场动画。 */
    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == View.VISIBLE && pendingReveal && getWidth() > 0) {
            playIntro();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (cellSize <= 0f) {
            return;
        }
        boolean intro = introAnimator != null;
        boolean updating = updateAnimator != null;
        float bump = updating ? (float) Math.sin(Math.PI * update) : 0f;
        float halfCell = cellSize / 2f;
        for (int i = 0; i < TOTAL; i++) {
            float scale = 1f;
            int alpha = 255;
            if (intro) {
                float order = TOTAL <= 1 ? 0f : i / (float) (TOTAL - 1);
                float local = clamp01((reveal - order * 0.52f) / 0.42f);
                float eased = easeOutBack(local);
                scale = 0.36f + 0.64f * eased;
                alpha = (int) (255f * Math.min(1f, local * 1.4f));
            } else if (updating && changed[i]) {
                scale = 1f + 0.12f * bump;
            }
            float half = halfCell * scale;
            float cx = centersX[i];
            float cy = centersY[i];
            rect.set(cx - half, cy - half, cx + half, cy + half);
            paint.setColor(heatColors[colorIndex(i < countLength ? counts[i] : 0)]);
            paint.setAlpha(alpha);
            float radius = cellRadius * scale;
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
        paint.setAlpha(255);
    }

    private int colorIndex(int count) {
        if (count <= 0) {
            return 0;
        }
        if (count < 5) {
            return 1;
        }
        if (count < 10) {
            return 2;
        }
        if (count < 20) {
            return 3;
        }
        return 4;
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelIntroAnimator();
        cancelUpdateAnimator();
        reveal = 1f;
        update = 1f;
        super.onDetachedFromWindow();
    }
}
