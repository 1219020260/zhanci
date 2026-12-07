package com.zhanci.app.view;

import android.animation.ValueAnimator;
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
import android.view.animation.LinearInterpolator;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;

/**
 * 词芽「词汇森林」：每 10 个学过的词长成一棵树，树冠会随风轻摆；
 * 已掌握的词会变成金色果实。纯 Canvas 绘制，无图片资源。
 *
 * <p>画面为「治愈系全景插画」：渐变天空 + 太阳/月亮柔光 + 云 + 晨雾 + 远近山脊 +
 * 远/中/近三层森林 + 起伏草坡、小径、树根空地、小花、草叶与光斑，主树位于画面
 * 中心偏左。静态风景一次性烘焙进 Bitmap，onDraw 只绘制缓存图 + 会随风摆动的部分
 * （主树冠、前景草叶、花粉/萤火），逐帧零对象分配，能稳定在 60fps。</p>
 */
public class ForestView extends View {

    private static final int MAX_TREES = 12;
    private static final long SWAY_DURATION_MS = 14000L;
    private static final int FAR_TREES_BACK = 18;
    private static final int FAR_TREES_FRONT = 24;
    private static final int MID_TREES = 11;
    private static final int GRASS_COUNT = 16;
    private static final int MOTE_COUNT = 12;
    private static final int FLOWER_COUNT = 16;

    /* 主树在画面中的相对位置：x 比例、树根 y 比例、树冠半径比例、树干高度比例。 */
    private static final float HERO_CX_F = 0.465f;
    private static final float HERO_BASE_F = 0.885f;
    private static final float HERO_R_F = 0.215f;
    private static final float TRUNK_H_F = 0.380f;

    /** 树冠轮廓的 10 个控制点（单位：树冠半径 R）；用平滑二次曲线连接，避免「圆叠圆」。 */
    private static final float[][] CROWN_POINTS = {
            {-1.02f, 0.16f}, {-0.94f, -0.34f}, {-0.58f, -0.78f}, {-0.06f, -1.00f},
            {0.52f, -0.86f}, {0.94f, -0.42f}, {1.04f, 0.14f}, {0.66f, 0.52f},
            {0.06f, 0.64f}, {-0.58f, 0.56f}
    };
    /** 贴在轮廓上的小叶团：{dx, dy, rx, ry, tone}，tone 0=深色 1=中间 2=受光。 */
    private static final float[][] CROWN_BUMPS = {
            {-0.98f, -0.10f, 0.20f, 0.17f, 1}, {-0.78f, -0.52f, 0.19f, 0.16f, 2},
            {-0.40f, -0.90f, 0.21f, 0.16f, 2}, {0.08f, -1.02f, 0.21f, 0.16f, 2},
            {0.50f, -0.90f, 0.19f, 0.15f, 2}, {0.86f, -0.52f, 0.19f, 0.15f, 2},
            {1.02f, -0.06f, 0.18f, 0.15f, 1}, {0.96f, 0.34f, 0.18f, 0.15f, 1},
            {0.52f, 0.62f, 0.19f, 0.15f, 0}, {-0.02f, 0.70f, 0.19f, 0.15f, 0},
            {-0.52f, 0.64f, 0.19f, 0.15f, 0}, {-0.88f, 0.28f, 0.18f, 0.15f, 1}
    };
    /** 冠内高光叶簇：{dx, dy, rx, ry, 旋转角, tone}（tone 2=受光 3=最亮）。 */
    private static final float[][] CROWN_DAPPLES = {
            {-0.44f, -0.44f, 0.26f, 0.15f, -20f, 2},
            {-0.06f, -0.62f, 0.23f, 0.14f, 10f, 2},
            {0.30f, -0.42f, 0.21f, 0.13f, 18f, 3},
            {-0.62f, -0.12f, 0.17f, 0.11f, -8f, 3},
            {0.08f, -0.20f, 0.19f, 0.12f, 0f, 2},
            {0.54f, 0.04f, 0.15f, 0.10f, 12f, 2},
            {-0.22f, 0.02f, 0.24f, 0.13f, -6f, 3}
    };
    /** 冠内暗部：{dx, dy, rx, ry}。 */
    private static final float[][] CROWN_SHADOWS = {
            {-0.40f, 0.36f, 0.44f, 0.24f}, {0.14f, 0.46f, 0.48f, 0.24f},
            {0.62f, 0.28f, 0.32f, 0.19f}, {-0.66f, 0.12f, 0.28f, 0.17f},
            {0.74f, -0.10f, 0.24f, 0.15f}
    };
    /** 枝头小叶簇（相对树冠中心）：{dx, dy, 半径比例}。 */
    private static final float[][] BRANCH_TUFTS = {
            {-0.98f, 0.30f, 0.23f}, {1.04f, 0.10f, 0.21f}
    };
    /** 金色果实在树冠中的位置（分数坐标，乘以 R）。 */
    private static final float[][] HERO_FRUITS = {
            {-0.66f, -0.04f}, {0.62f, -0.02f}, {-0.34f, -0.58f},
            {0.34f, 0.50f}, {-0.76f, 0.30f}, {0.10f, 0.56f}
    };

    /** 背景树的三种冠形：{dx, dy, rx, ry, 旋转角, 色调}。 */
    private static final float[][] SHAPE_ROUND = {
            {0f, 0f, 1.00f, 0.90f, 0f, 1},
            {-0.52f, 0.04f, 0.58f, 0.56f, -8f, 1},
            {0.52f, 0.02f, 0.60f, 0.58f, 8f, 1},
            {-0.18f, -0.52f, 0.56f, 0.50f, -4f, 2},
            {0.20f, -0.50f, 0.54f, 0.48f, 5f, 2},
            {0.00f, 0.34f, 0.62f, 0.40f, 0f, 0}
    };
    private static final float[][] SHAPE_TALL = {
            {0f, 0f, 0.80f, 1.00f, 0f, 1},
            {-0.40f, -0.34f, 0.54f, 0.58f, -6f, 1},
            {0.38f, -0.30f, 0.54f, 0.58f, 7f, 1},
            {0f, -0.72f, 0.50f, 0.44f, 0f, 2},
            {-0.30f, 0.36f, 0.48f, 0.42f, 4f, 0}
    };
    private static final float[][] SHAPE_WIDE = {
            {0f, 0f, 1.08f, 0.74f, 0f, 1},
            {-0.62f, 0.02f, 0.58f, 0.52f, -6f, 1},
            {0.62f, 0.00f, 0.60f, 0.54f, 6f, 1},
            {0f, -0.42f, 0.70f, 0.48f, 0f, 2},
            {0f, 0.30f, 0.66f, 0.36f, 0f, 0}
    };

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path clip = new Path();
    private final Path grassPath = new Path();
    private final Path crownPath = new Path();

    private ValueAnimator swayAnimator;
    private ValueAnimator growAnimator;
    private float phase;
    private float growth = 1f;
    private int learned;
    private int mastered;

    private boolean night;
    private int brand;
    private int brandDark;
    private int brandSoft;
    private int accent;
    private int yellow;

    private int skyTop;
    private int skyMid;
    private int skyHorizon;
    private int sunColor;
    private int sunHalo;
    private int ridgeFar;
    private int ridgeNear;
    private int ridgeRim;
    private int mistColor;
    private int farLeaf;
    private int farLeafHi;
    private int farLeafBack;
    private int midDeep;
    private int midLight;
    private int midBark;
    private int groundBack;
    private int groundMid;
    private int groundFront;
    private int groundShade;
    private int groundLine;
    private int pathColor;
    private int pathHi;
    private int bark;
    private int leafDeep;
    private int leafShade;
    private int leafMid;
    private int leafLight;
    private int leafHi;
    private int fruit;
    private int fruitHi;
    private int glow;
    private int moteColor;
    private int flowerMain;
    private int flowerWarm;
    private int flowerLight;
    private int grassDeep;
    private int grassLight;
    private int borderColor;
    private int shadowBase;

    private RadialGradient heroGlowShader;
    private RadialGradient fruitGlowShader;
    private float heroGlowRadius;
    private float fruitGlowRadius;

    /** 静态风景缓存（天空/山地/森林/草地/小径等）。 */
    private Bitmap scene;
    private int sceneW;
    private int sceneH;
    private int sceneTrees = -1;
    private boolean sceneNight;
    /** 插画实际绘制高度（底部留白给卡片文字）。 */
    private int contentH;
    private float cornerRadius;
    private int extraCount;

    private final float[] extraX = new float[MAX_TREES];
    private final float[] extraY = new float[MAX_TREES];
    private final float[] extraR = new float[MAX_TREES];
    private final int[] extraVariant = new int[MAX_TREES];
    private final float[] grassX = new float[GRASS_COUNT];
    private final float[] grassY = new float[GRASS_COUNT];
    private final float[] grassS = new float[GRASS_COUNT];
    private final float[] grassPhase = new float[GRASS_COUNT];
    private final float[] moteX = new float[MOTE_COUNT];
    private final float[] moteY = new float[MOTE_COUNT];
    private final float[] motePhase = new float[MOTE_COUNT];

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
        night = Ui.isNight(context);
        resolvePalette();
        buildGrassPath();
        paint.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
    }

    /** 数据与原来完全一致：累计学习词数、已掌握词数。 */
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
        boolean isNight = Ui.isNight(getContext());
        if (isNight != night) {
            night = isNight;
            resolvePalette();
            invalidate();
        }
        if (!Anim.isEnabled(getContext()) || swayAnimator != null) {
            return;
        }
        swayAnimator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
        swayAnimator.setDuration(SWAY_DURATION_MS);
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
        ensureScene(w, h);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setAlpha(255);
        canvas.drawBitmap(scene, 0f, 0f, null);

        clip.reset();
        clip.addRoundRect(0f, 0f, w, contentH, cornerRadius, cornerRadius, Path.Direction.CW);
        int save = canvas.save();
        canvas.clipPath(clip);
        if (learned < 10) {
            drawSapling(canvas, w, contentH);
        } else {
            drawHeroTree(canvas, w, contentH);
        }
        drawBackFruits(canvas, w, contentH);
        drawForeground(canvas, w, contentH);
        canvas.restoreToCount(save);
    }

    /* ------------------------------------------------------------------ */
    /* 场景缓存                                                            */
    /* ------------------------------------------------------------------ */

    private void ensureScene(int w, int h) {
        int trees = learned >= 10 ? Math.max(1, Math.min(MAX_TREES, learned / 10)) : 0;
        if (scene != null && w == sceneW && h == sceneH && trees == sceneTrees && night == sceneNight) {
            return;
        }
        sceneW = w;
        sceneH = h;
        sceneTrees = trees;
        sceneNight = night;
        contentH = Math.max(1, h - Math.round(h * 0.07f));
        cornerRadius = Math.min(w * 0.09f, contentH * 0.115f);
        extraCount = Math.max(0, trees - 1);
        layoutExtraTrees(w, contentH);
        layoutLive(w, contentH);
        if (scene != null && scene.getWidth() == w && scene.getHeight() == h) {
            scene.eraseColor(Color.TRANSPARENT);
        } else {
            scene = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        }
        buildScene(new Canvas(scene), w, contentH);
        buildShaders(contentH);
    }

    private void buildShaders(int h) {
        heroGlowRadius = Math.max(1f, h * 0.34f);
        fruitGlowRadius = Math.max(1f, h * 0.055f);
        int haloAlpha = night ? 46 : 70;
        heroGlowShader = new RadialGradient(0f, 0f, heroGlowRadius,
                new int[]{withAlpha(glow, haloAlpha), withAlpha(glow, 0)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        fruitGlowShader = new RadialGradient(0f, 0f, fruitGlowRadius,
                new int[]{withAlpha(fruit, night ? 200 : 150), withAlpha(fruit, 0)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
    }

    private void layoutExtraTrees(int w, int h) {
        for (int i = 0; i < extraCount; i++) {
            float r1 = rand(i * 13 + 5);
            float r2 = rand(i * 13 + 7);
            float r3 = rand(i * 13 + 11);
            float g = (i * 0.618034f + 0.11f) % 1f;
            float x = w * (0.055f + g * 0.89f);
            if (Math.abs(x - w * HERO_CX_F) < w * 0.055f) {
                x += (x < w * HERO_CX_F ? -1f : 1f) * w * 0.07f;
            }
            boolean front = (i % 2 == 0) || extraCount <= 2;
            float baseY = front
                    ? h * (0.878f + 0.036f * r1)
                    : h * (0.792f + 0.030f * r1);
            float radius = front
                    ? h * (0.066f + 0.030f * r2)
                    : h * (0.046f + 0.022f * r2);
            if (extraCount > 6) {
                radius *= 0.90f;
            }
            extraX[i] = x;
            extraY[i] = baseY;
            extraR[i] = radius;
            extraVariant[i] = (int) (r3 * 3f) % 3;
        }
    }

    private void layoutLive(int w, int h) {
        for (int i = 0; i < GRASS_COUNT; i++) {
            grassX[i] = w * (0.015f + 0.97f * rand(i * 17 + 3));
            grassY[i] = h * (0.948f + 0.040f * rand(i * 17 + 5));
            grassS[i] = h * (0.060f + 0.048f * rand(i * 17 + 7));
            grassPhase[i] = rand(i * 17 + 9) * 6.2832f;
        }
        for (int i = 0; i < MOTE_COUNT; i++) {
            moteX[i] = 0.06f + 0.88f * rand(i * 19 + 2);
            moteY[i] = 0.24f + 0.64f * rand(i * 19 + 4);
            motePhase[i] = rand(i * 19 + 6);
        }
    }

    /* ------------------------------------------------------------------ */
    /* 静态风景                                                            */
    /* ------------------------------------------------------------------ */

    private void buildScene(Canvas canvas, int w, int h) {
        float horizon = h * 0.705f;
        clip.reset();
        clip.addRoundRect(0f, 0f, w, h, cornerRadius, cornerRadius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setAlpha(255);
        paint.setShader(new LinearGradient(0f, -h * 0.06f, 0f, horizon * 1.10f,
                new int[]{skyTop, skyMid, skyHorizon},
                new float[]{0f, 0.50f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0f, 0f, w, h, paint);
        paint.setShader(null);

        drawSunMoon(canvas, w, h);
        if (night) {
            drawStars(canvas, w, h);
        } else {
            drawClouds(canvas, w, h);
        }
        drawBirds(canvas, w, h);
        drawRidges(canvas, w, h, horizon);
        drawFarForest(canvas, w, h);
        drawMidForest(canvas, w, h);
        drawMistPuffs(canvas, w, h);
        drawGround(canvas, w, h);
        drawTrail(canvas, w, h);
        drawClearing(canvas, w, h);
        drawGroundDetails(canvas, w, h);
        drawBushes(canvas, w, h);
        drawExtraTrees(canvas, w, h);
        drawStaticPlants(canvas, w, h);
        drawLightWash(canvas, w, h);

        canvas.restore();

        // 圆角内描边，让插画像一张嵌在卡片里的明信片。
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, h * 0.0055f));
        stroke.setColor(borderColor);
        canvas.drawRoundRect(h * 0.0028f, h * 0.0028f, w - h * 0.0028f, h - h * 0.0028f,
                cornerRadius, cornerRadius, stroke);
    }

    private void drawSunMoon(Canvas canvas, int w, int h) {
        float sx = w * 0.825f;
        float sy = h * 0.205f;
        float halo = h * 0.360f;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(sx, sy, halo,
                new int[]{withAlpha(sunHalo, night ? 34 : 58), withAlpha(sunHalo, 0)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(sx, sy, halo, paint);
        paint.setShader(null);

        float core = h * (night ? 0.044f : 0.043f);
        paint.setColor(withAlpha(sunColor, night ? 220 : 235));
        canvas.drawCircle(sx, sy, core, paint);
        paint.setColor(withAlpha(mix(sunColor, Color.WHITE, 0.55f), 200));
        canvas.drawCircle(sx - core * 0.20f, sy - core * 0.20f, core * 0.70f, paint);

        if (night) {
            paint.setColor(withAlpha(brandSoft, 66));
            canvas.drawCircle(sx + core * 0.26f, sy + core * 0.20f, core * 0.22f, paint);
            canvas.drawCircle(sx - core * 0.30f, sy + core * 0.34f, core * 0.15f, paint);
            canvas.drawCircle(sx + core * 0.10f, sy - core * 0.38f, core * 0.12f, paint);
        } else {
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Math.max(1f, h * 0.0038f));
            stroke.setColor(withAlpha(sunColor, 46));
            canvas.drawCircle(sx, sy, core * 1.9f, stroke);
        }
    }

    private void drawStars(Canvas canvas, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 24; i++) {
            float x = w * rand(i * 23 + 1);
            float y = h * (0.02f + 0.44f * rand(i * 23 + 4));
            float r = h * (0.0018f + 0.0026f * rand(i * 23 + 7));
            int alpha = 36 + (int) (120 * rand(i * 23 + 9));
            paint.setColor(withAlpha(Color.WHITE, alpha));
            canvas.drawCircle(x, y, r, paint);
            if (i % 7 == 0) {
                stroke.setStyle(Paint.Style.STROKE);
                stroke.setStrokeWidth(Math.max(0.8f, h * 0.0016f));
                stroke.setColor(withAlpha(Color.WHITE, alpha / 2));
                canvas.drawLine(x - r * 3f, y, x + r * 3f, y, stroke);
                canvas.drawLine(x, y - r * 3f, x, y + r * 3f, stroke);
            }
        }
    }

    private void drawClouds(Canvas canvas, int w, int h) {
        drawCloud(canvas, w * 0.145f, h * 0.135f, h * 0.062f, withAlpha(Color.WHITE, 82));
        drawCloud(canvas, w * 0.725f, h * 0.075f, h * 0.044f, withAlpha(Color.WHITE, 66));
        drawCloud(canvas, w * 0.315f, h * 0.215f, h * 0.032f, withAlpha(Color.WHITE, 46));
    }

    private void drawCloud(Canvas canvas, float x, float y, float r, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        canvas.drawCircle(x - r * 0.95f, y + r * 0.14f, r * 0.52f, paint);
        canvas.drawCircle(x - r * 0.20f, y - r * 0.16f, r * 0.66f, paint);
        canvas.drawCircle(x + r * 0.62f, y - r * 0.04f, r * 0.52f, paint);
        canvas.drawCircle(x + r * 0.22f, y + r * 0.24f, r * 0.46f, paint);
        canvas.drawOval(x - r * 1.38f, y + r * 0.10f, x + r * 1.20f, y + r * 0.54f, paint);
    }

    private void drawBirds(Canvas canvas, int w, int h) {
        if (night) {
            return;
        }
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, h * 0.0040f));
        stroke.setColor(withAlpha(brandDark, 130));
        path.reset();
        path.moveTo(w * 0.60f, h * 0.275f);
        path.quadTo(w * 0.615f, h * 0.258f, w * 0.630f, h * 0.275f);
        path.quadTo(w * 0.645f, h * 0.258f, w * 0.660f, h * 0.275f);
        path.moveTo(w * 0.675f, h * 0.225f);
        path.quadTo(w * 0.686f, h * 0.213f, w * 0.697f, h * 0.225f);
        path.quadTo(w * 0.708f, h * 0.213f, w * 0.719f, h * 0.225f);
        path.moveTo(w * 0.53f, h * 0.335f);
        path.quadTo(w * 0.538f, h * 0.326f, w * 0.546f, h * 0.335f);
        path.quadTo(w * 0.554f, h * 0.326f, w * 0.562f, h * 0.335f);
        canvas.drawPath(path, stroke);
    }

    private void drawRidges(Canvas canvas, int w, int h, float horizon) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);

        // 远山（偏冷的空气透视）
        path.reset();
        path.moveTo(-w * 0.03f, h * 0.660f);
        path.cubicTo(w * 0.15f, h * 0.505f, w * 0.30f, h * 0.615f, w * 0.44f, h * 0.645f);
        path.cubicTo(w * 0.58f, h * 0.678f, w * 0.70f, h * 0.540f, w * 0.84f, h * 0.602f);
        path.cubicTo(w * 0.92f, h * 0.632f, w * 0.98f, h * 0.586f, w * 1.03f, h * 0.618f);
        path.lineTo(w * 1.03f, horizon + h * 0.04f);
        path.lineTo(-w * 0.03f, horizon + h * 0.04f);
        path.close();
        paint.setColor(ridgeFar);
        canvas.drawPath(path, paint);

        drawMist(canvas, w, h, h * 0.560f, h * 0.735f, night ? 30 : 54);

        // 近山（更低、更实）
        path.reset();
        path.moveTo(-w * 0.03f, h * 0.695f);
        path.cubicTo(w * 0.09f, h * 0.638f, w * 0.21f, h * 0.675f, w * 0.33f, h * 0.658f);
        path.cubicTo(w * 0.49f, h * 0.636f, w * 0.62f, h * 0.692f, w * 0.76f, h * 0.668f);
        path.cubicTo(w * 0.88f, h * 0.648f, w * 0.95f, h * 0.686f, w * 1.03f, h * 0.664f);
        path.lineTo(w * 1.03f, horizon + h * 0.05f);
        path.lineTo(-w * 0.03f, horizon + h * 0.05f);
        path.close();
        paint.setColor(ridgeNear);
        canvas.drawPath(path, paint);

        // 山脊受光边
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, h * 0.005f));
        stroke.setColor(ridgeRim);
        path.reset();
        path.moveTo(-w * 0.03f, h * 0.695f);
        path.cubicTo(w * 0.09f, h * 0.638f, w * 0.21f, h * 0.675f, w * 0.33f, h * 0.658f);
        path.cubicTo(w * 0.49f, h * 0.636f, w * 0.62f, h * 0.692f, w * 0.76f, h * 0.668f);
        path.cubicTo(w * 0.88f, h * 0.648f, w * 0.95f, h * 0.686f, w * 1.03f, h * 0.664f);
        canvas.drawPath(path, stroke);

        drawMist(canvas, w, h, h * 0.658f, h * 0.782f, night ? 24 : 44);
    }

    private void drawMist(Canvas canvas, int w, int h, float y0, float y1, int alpha) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0f, y0, 0f, y1,
                new int[]{withAlpha(mistColor, 0), withAlpha(mistColor, alpha), withAlpha(mistColor, 0)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0f, y0, w, y1, paint);
        paint.setShader(null);
    }

    private void drawMistPuffs(Canvas canvas, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(mistColor, night ? 18 : 34));
        canvas.drawOval(w * 0.06f, h * 0.700f, w * 0.30f, h * 0.735f, paint);
        canvas.drawOval(w * 0.44f, h * 0.690f, w * 0.66f, h * 0.718f, paint);
        canvas.drawOval(w * 0.74f, h * 0.706f, w * 0.98f, h * 0.742f, paint);
    }

    /** 远景森林：两排圆润树冠剪影，前排略大略实，避免「一排三角形」。 */
    private void drawFarForest(Canvas canvas, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < FAR_TREES_BACK; i++) {
            float t = (i + 0.5f) / FAR_TREES_BACK;
            float x = w * (0.01f + t * 0.98f) + (rand(i * 7 + 2) - 0.5f) * w * 0.030f;
            float baseY = h * (0.699f + (rand(i * 7 + 3) - 0.5f) * 0.014f);
            float r = h * (0.020f + 0.014f * rand(i * 7 + 4));
            paint.setColor(withAlpha(farLeafBack, 165));
            canvas.drawCircle(x - r * 0.55f, baseY - r * 1.05f, r * 0.60f, paint);
            canvas.drawCircle(x + r * 0.52f, baseY - r * 0.98f, r * 0.58f, paint);
            canvas.drawCircle(x, baseY - r * 1.50f, r * 0.74f, paint);
        }
        for (int i = 0; i < FAR_TREES_FRONT; i++) {
            float t = (i + 0.5f) / FAR_TREES_FRONT;
            float x = w * (0.005f + t * 0.99f) + (rand(i * 11 + 2) - 0.5f) * w * 0.034f;
            float baseY = h * (0.716f + (rand(i * 11 + 3) - 0.5f) * 0.016f);
            float r = h * (0.026f + 0.017f * rand(i * 11 + 4));
            paint.setColor(withAlpha(farLeaf, 218));
            canvas.drawCircle(x - r * 0.58f, baseY - r * 1.10f, r * 0.60f, paint);
            canvas.drawCircle(x + r * 0.54f, baseY - r * 1.02f, r * 0.58f, paint);
            canvas.drawCircle(x, baseY - r * 1.55f, r * 0.76f, paint);
            paint.setColor(withAlpha(farLeafHi, 120));
            canvas.drawCircle(x - r * 0.30f, baseY - r * 1.78f, r * 0.30f, paint);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Math.max(1f, r * 0.22f));
            stroke.setColor(withAlpha(farLeaf, 180));
            canvas.drawLine(x, baseY - r * 0.55f, x, baseY + r * 0.20f, stroke);
        }
    }

    /** 中景森林：更大更实，部分被草坡遮挡，制造纵深。 */
    private void drawMidForest(Canvas canvas, int w, int h) {
        float[] slots = {0.040f, 0.115f, 0.190f, 0.270f, 0.720f, 0.800f, 0.875f, 0.950f,
                0.330f, 0.600f, 0.995f};
        for (int i = 0; i < MID_TREES; i++) {
            float x = w * slots[i] + (rand(i * 9 + 1) - 0.5f) * w * 0.024f;
            float baseY = h * (0.738f + rand(i * 9 + 2) * 0.020f);
            float r = h * (0.044f + 0.030f * rand(i * 9 + 3));
            drawBakedTree(canvas, x, baseY, r, i % 3, false);
        }
    }

    /** 近景「我的树」：主树以外的树，错落种在草坡上。 */
    private void drawExtraTrees(Canvas canvas, int w, int h) {
        for (int i = 0; i < extraCount; i++) {
            drawBakedTree(canvas, extraX[i], extraY[i], extraR[i], extraVariant[i], true);
        }
    }

    private void drawBakedTree(Canvas canvas, float x, float baseY, float r, int variant, boolean near) {
        int cDeep = near ? leafDeep : midDeep;
        int cMid = near ? leafMid : mix(midDeep, midLight, 0.55f);
        int cLight = near ? leafLight : midLight;
        int cHi = near ? leafHi : farLeafHi;
        int trunkColor = near ? bark : midBark;
        float cy = baseY - r * 1.85f;

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(withAlpha(shadowBase, near ? 58 : 32));
        canvas.drawOval(x - r * 1.15f, baseY - r * 0.14f, x + r * 1.15f, baseY + r * 0.20f, paint);

        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1.2f, r * 0.13f));
        stroke.setColor(withAlpha(trunkColor, near ? 255 : 225));
        path.reset();
        path.moveTo(x, baseY);
        path.quadTo(x + r * 0.07f, baseY - r * 0.95f, x - r * 0.02f, cy + r * 0.30f);
        canvas.drawPath(path, stroke);

        float[][] shape = variant == 1 ? SHAPE_TALL : (variant == 2 ? SHAPE_WIDE : SHAPE_ROUND);
        int toneAlpha = near ? 255 : 235;
        paint.setColor(withAlpha(cDeep, toneAlpha));
        for (int i = 0; i < shape.length; i++) {
            float[] b = shape[i];
            drawBlob(canvas, x + b[0] * r, cy + b[1] * r + r * 0.06f, b[2] * r, b[3] * r, b[4]);
        }
        for (int i = 0; i < shape.length; i++) {
            float[] b = shape[i];
            int tone = (int) b[5];
            int color = tone == 0 ? cDeep : (tone == 1 ? cMid : cLight);
            paint.setColor(withAlpha(color, toneAlpha));
            drawBlob(canvas, x + b[0] * r, cy + b[1] * r, b[2] * r, b[3] * r, b[4]);
        }
        paint.setColor(withAlpha(cHi, near ? 125 : 80));
        canvas.drawOval(x - r * 0.80f, cy - r * 0.98f, x - r * 0.06f, cy - r * 0.34f, paint);
        if (near) {
            paint.setColor(withAlpha(cHi, 72));
            canvas.drawOval(x + r * 0.30f, cy - r * 0.10f, x + r * 0.86f, cy + r * 0.38f, paint);
        }
    }

    /* ------------------------------------------------------------------ */
    /* 地面 / 小径 / 细节                                                  */
    /* ------------------------------------------------------------------ */

    private void drawGround(Canvas canvas, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);

        // 后层草坡（受光、偏暖）
        path.reset();
        path.moveTo(-w * 0.03f, h * 0.742f);
        path.cubicTo(w * 0.18f, h * 0.700f, w * 0.34f, h * 0.754f, w * 0.52f, h * 0.730f);
        path.cubicTo(w * 0.70f, h * 0.708f, w * 0.84f, h * 0.748f, w * 1.03f, h * 0.718f);
        path.lineTo(w * 1.03f, h * 1.04f);
        path.lineTo(-w * 0.03f, h * 1.04f);
        path.close();
        paint.setColor(groundBack);
        canvas.drawPath(path, paint);

        // 草坡受光边
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, h * 0.005f));
        stroke.setColor(night ? withAlpha(brand, 30) : withAlpha(Color.WHITE, 88));
        path.reset();
        path.moveTo(-w * 0.03f, h * 0.742f);
        path.cubicTo(w * 0.18f, h * 0.700f, w * 0.34f, h * 0.754f, w * 0.52f, h * 0.730f);
        path.cubicTo(w * 0.70f, h * 0.708f, w * 0.84f, h * 0.748f, w * 1.03f, h * 0.718f);
        canvas.drawPath(path, stroke);

        // 中层草坡（带一处缓坡起伏）
        path.reset();
        path.moveTo(-w * 0.03f, h * 0.836f);
        path.cubicTo(w * 0.14f, h * 0.862f, w * 0.34f, h * 0.812f, w * 0.54f, h * 0.842f);
        path.cubicTo(w * 0.72f, h * 0.866f, w * 0.88f, h * 0.818f, w * 1.03f, h * 0.836f);
        path.lineTo(w * 1.03f, h * 1.04f);
        path.lineTo(-w * 0.03f, h * 1.04f);
        path.close();
        paint.setColor(groundMid);
        canvas.drawPath(path, paint);

        // 前层草坡（左低右高的小土丘）
        path.reset();
        path.moveTo(-w * 0.03f, h * 0.958f);
        path.cubicTo(w * 0.14f, h * 0.918f, w * 0.30f, h * 0.968f, w * 0.46f, h * 0.944f);
        path.cubicTo(w * 0.64f, h * 0.918f, w * 0.80f, h * 0.958f, w * 1.03f, h * 0.936f);
        path.lineTo(w * 1.03f, h * 1.04f);
        path.lineTo(-w * 0.03f, h * 1.04f);
        path.close();
        paint.setColor(groundFront);
        canvas.drawPath(path, paint);

        // 底部压暗，压住画面重心
        paint.setShader(new LinearGradient(0f, h * 0.78f, 0f, h,
                new int[]{withAlpha(groundShade, 0), groundShade},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0f, h * 0.78f, w, h, paint);
        paint.setShader(null);

        // 草坡上的浅色起伏线
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, h * 0.0035f));
        stroke.setColor(groundLine);
        path.reset();
        path.moveTo(w * 0.05f, h * 0.790f);
        path.cubicTo(w * 0.24f, h * 0.772f, w * 0.46f, h * 0.802f, w * 0.68f, h * 0.780f);
        path.cubicTo(w * 0.80f, h * 0.768f, w * 0.90f, h * 0.786f, w * 1.00f, h * 0.776f);
        canvas.drawPath(path, stroke);
        path.reset();
        path.moveTo(w * 0.08f, h * 0.900f);
        path.cubicTo(w * 0.30f, h * 0.878f, w * 0.54f, h * 0.910f, w * 0.78f, h * 0.888f);
        canvas.drawPath(path, stroke);
        path.reset();
        path.moveTo(w * 0.16f, h * 0.986f);
        path.cubicTo(w * 0.36f, h * 0.966f, w * 0.62f, h * 0.992f, w * 0.88f, h * 0.970f);
        canvas.drawPath(path, stroke);

        // 草地细碎纹理
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 16; i++) {
            float x = w * (0.03f + 0.94f * rand(i * 37 + 5));
            float y = h * (0.790f + 0.190f * rand(i * 37 + 7));
            float len = w * (0.008f + 0.012f * rand(i * 37 + 9));
            paint.setColor(withAlpha(i % 2 == 0 ? groundLine : groundFront, night ? 26 : 34));
            canvas.drawOval(x - len, y - len * 0.28f, x + len, y + len * 0.28f, paint);
        }
    }

    private void drawTrail(Canvas canvas, int w, int h) {
        float cx = w * HERO_CX_F;
        float baseY = h * HERO_BASE_F;
        float r = h * HERO_R_F;
        float endX = cx - r * 1.05f;
        float endY = baseY - r * 0.06f;
        float bottomHalf = w * 0.072f;
        float topHalf = w * 0.013f;
        float startX = w * 0.100f;

        path.reset();
        path.moveTo(startX - bottomHalf, h * 1.02f);
        path.cubicTo(w * 0.215f - bottomHalf * 0.62f, h * 0.952f,
                w * 0.400f - topHalf * 2.6f, h * 0.858f,
                endX - topHalf, endY);
        path.lineTo(endX + topHalf, endY);
        path.cubicTo(w * 0.400f + topHalf * 2.6f, h * 0.858f,
                w * 0.215f + bottomHalf * 0.62f, h * 0.952f,
                startX + bottomHalf, h * 1.02f);
        path.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(pathColor);
        canvas.drawPath(path, paint);

        // 小径中央更亮的笔触
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, h * 0.017f));
        stroke.setColor(pathHi);
        path.reset();
        path.moveTo(startX, h * 1.02f);
        path.cubicTo(w * 0.215f, h * 0.952f, w * 0.400f, h * 0.858f, endX, endY);
        canvas.drawPath(path, stroke);

        // 路上的小石子
        paint.setColor(withAlpha(mix(yellow, Color.WHITE, 0.55f), night ? 44 : 105));
        for (int i = 0; i < 7; i++) {
            float t = 0.12f + i * 0.115f;
            float x = startX + (endX - startX) * t + (rand(i * 31 + 3) - 0.5f) * w * 0.038f;
            float y = h * 1.02f + (endY - h * 1.02f) * t;
            float rr = h * (0.005f + 0.005f * rand(i * 31 + 5));
            canvas.drawOval(x - rr * 1.3f, y - rr * 0.8f, x + rr * 1.3f, y + rr * 0.8f, paint);
        }
    }

    /** 主树根部的空地与汀步，让树「种」在草地上而不是浮着。 */
    private void drawClearing(Canvas canvas, int w, int h) {
        float cx = w * (learned < 10 ? 0.470f : HERO_CX_F);
        float baseY = h * HERO_BASE_F;
        float r = h * HERO_R_F * (learned < 10 ? 0.56f : 1f);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);

        paint.setColor(withAlpha(mix(groundMid, yellow, 0.20f), night ? 46 : 84));
        canvas.drawOval(cx - r * 1.30f, baseY - r * 0.30f, cx + r * 1.30f, baseY + r * 0.38f, paint);
        paint.setColor(withAlpha(mix(groundMid, yellow, 0.34f), night ? 36 : 58));
        canvas.drawOval(cx - r * 0.88f, baseY - r * 0.18f, cx + r * 0.88f, baseY + r * 0.28f, paint);

        // 树根处的汀步和碎石
        paint.setColor(withAlpha(mix(groundFront, Color.WHITE, night ? 0.10f : 0.26f), night ? 70 : 150));
        for (int i = 0; i < 4; i++) {
            float ang = 2.6f + i * 0.42f;
            float sx = cx + cosf(ang) * r * (0.95f + 0.10f * rand(i * 41 + 3));
            float sy = baseY + sinf(ang) * r * (0.26f + 0.06f * rand(i * 41 + 5)) + r * 0.06f;
            float rr = h * (0.008f + 0.006f * rand(i * 41 + 7));
            canvas.drawOval(sx - rr * 1.35f, sy - rr * 0.75f, sx + rr * 1.35f, sy + rr * 0.75f, paint);
        }

        // 空地边缘的草簇
        stroke.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 6; i++) {
            float ang = 2.2f + i * 0.50f;
            float gx = cx + cosf(ang) * r * (1.22f + 0.16f * rand(i * 43 + 3));
            float gy = baseY + sinf(ang) * r * (0.34f + 0.10f * rand(i * 43 + 5)) + r * 0.08f;
            float s = h * (0.040f + 0.022f * rand(i * 43 + 7));
            canvas.save();
            canvas.translate(gx, gy);
            canvas.scale(s, s);
            canvas.rotate(-8f + 16f * rand(i * 43 + 9));
            paint.setColor(withAlpha(i % 2 == 0 ? grassDeep : grassLight, night ? 110 : 150));
            canvas.drawPath(grassPath, paint);
            canvas.restore();
        }
    }

    private void drawGroundDetails(Canvas canvas, int w, int h) {
        // 阳光洒在草坡上的光斑
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        float[][] patches = {
                {0.22f, 0.806f, 0.120f, 0.026f},
                {0.68f, 0.856f, 0.140f, 0.030f},
                {0.46f, 0.934f, 0.170f, 0.034f},
                {0.86f, 0.952f, 0.115f, 0.026f},
                {0.08f, 0.892f, 0.095f, 0.022f}
        };
        for (int i = 0; i < patches.length; i++) {
            paint.setColor(withAlpha(yellow, night ? 14 : 26));
            canvas.drawOval(w * (patches[i][0] - patches[i][2]), h * (patches[i][1] - patches[i][3]),
                    w * (patches[i][0] + patches[i][2]), h * (patches[i][1] + patches[i][3]), paint);
        }
        if (learned < 10) {
            paint.setColor(withAlpha(yellow, night ? 20 : 40));
            canvas.drawOval(w * 0.31f, h * 0.842f, w * 0.63f, h * 0.942f, paint);
        }
    }

    private void drawBushes(Canvas canvas, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        float[][] spots = {
                {0.085f, 0.812f, 0.030f}, {0.895f, 0.800f, 0.026f},
                {0.335f, 0.775f, 0.020f}, {0.665f, 0.786f, 0.022f}
        };
        for (int i = 0; i < spots.length; i++) {
            float x = w * spots[i][0];
            float y = h * spots[i][1];
            float r = h * spots[i][2];
            paint.setColor(withAlpha(midDeep, night ? 190 : 220));
            canvas.drawOval(x - r * 1.2f, y - r * 0.95f, x + r * 1.2f, y + r * 0.25f, paint);
            paint.setColor(withAlpha(midLight, night ? 170 : 200));
            canvas.drawOval(x - r * 0.66f, y - r * 1.15f, x + r * 0.72f, y + r * 0.15f, paint);
            paint.setColor(withAlpha(farLeafHi, night ? 110 : 150));
            canvas.drawOval(x - r * 0.36f, y - r * 1.02f, x + r * 0.22f, y - r * 0.32f, paint);
        }
    }

    private void drawStaticPlants(Canvas canvas, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);

        // 小花：成簇分布，而不是满草坡散点
        float[][] clusters = {
                {0.135f, 0.905f, 0.075f}, {0.400f, 0.950f, 0.060f},
                {0.745f, 0.888f, 0.070f}, {0.610f, 0.962f, 0.045f}
        };
        int placed = 0;
        for (int c = 0; c < clusters.length && placed < FLOWER_COUNT; c++) {
            int count = 4;
            for (int i = 0; i < count && placed < FLOWER_COUNT; i++) {
                float ang = placed * 1.7f + i * 1.1f;
                float dist = 0.35f + 0.65f * rand(placed * 13 + 5);
                float x = w * clusters[c][0] + cosf(ang) * w * clusters[c][2] * dist;
                float y = h * clusters[c][1] + sinf(ang) * h * clusters[c][2] * 0.55f * dist;
                if (Math.abs(x - w * HERO_CX_F) < w * 0.075f && y > h * 0.86f) {
                    placed++;
                    continue;
                }
                float r = h * (0.006f + 0.004f * rand(placed * 13 + 7));
                int petal = placed % 3 == 0 ? flowerMain : (placed % 3 == 1 ? flowerWarm : flowerLight);
                paint.setColor(night ? withAlpha(petal, 145) : withAlpha(petal, 200));
                for (int k = 0; k < 4; k++) {
                    float pa = k * 1.5708f + 0.4f;
                    canvas.drawCircle(x + cosf(pa) * r * 0.82f, y + sinf(pa) * r * 0.82f,
                            r * 0.55f, paint);
                }
                paint.setColor(withAlpha(yellow, night ? 170 : 225));
                canvas.drawCircle(x, y, r * 0.40f, paint);
                placed++;
            }
        }

        // 中景草簇（靠近花丛和草坡边缘）
        stroke.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 12; i++) {
            float x = w * (0.03f + 0.94f * rand(i * 29 + 3));
            float y = h * (0.800f + 0.165f * rand(i * 29 + 5));
            float s = h * (0.040f + 0.028f * rand(i * 29 + 7));
            if (Math.abs(x - w * HERO_CX_F) < w * 0.10f && y > h * 0.84f) {
                continue;
            }
            canvas.save();
            canvas.translate(x, y);
            canvas.scale(s, s);
            canvas.rotate(-10f + 20f * rand(i * 29 + 9));
            paint.setColor(withAlpha(i % 2 == 0 ? grassDeep : grassLight, night ? 115 : 155));
            canvas.drawPath(grassPath, paint);
            canvas.restore();
        }

        // 一只停在草坡边的小蝴蝶
        float bx = w * 0.660f;
        float by = h * 0.648f;
        paint.setColor(withAlpha(flowerMain, night ? 115 : 185));
        canvas.save();
        canvas.rotate(-18f, bx, by);
        canvas.drawOval(bx - h * 0.024f, by - h * 0.017f, bx - h * 0.002f, by + h * 0.010f, paint);
        canvas.drawOval(bx + h * 0.002f, by - h * 0.017f, bx + h * 0.024f, by + h * 0.010f, paint);
        canvas.restore();
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(0.8f, h * 0.0028f));
        stroke.setColor(withAlpha(bark, 110));
        canvas.drawLine(bx, by - h * 0.008f, bx, by + h * 0.012f, stroke);
    }

    private void drawLightWash(Canvas canvas, int w, int h) {
        // 从太阳方向落下的暖光，统一整张插画的色温
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setShader(new RadialGradient(w * 0.80f, h * 0.16f, w * 0.64f,
                new int[]{withAlpha(sunHalo, night ? 10 : 24), withAlpha(sunHalo, 0)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0f, 0f, w, h, paint);
        paint.setShader(null);
    }

    /* ------------------------------------------------------------------ */
    /* 主树 / 幼苗（逐帧绘制，带风摆）                                      */
    /* ------------------------------------------------------------------ */

    private void drawHeroTree(Canvas canvas, int w, int h) {
        float cx = w * HERO_CX_F;
        float baseY = h * HERO_BASE_F;
        float r = h * HERO_R_F;
        float trunkH = h * TRUNK_H_F;
        float sway = sinf(phase) * h * 0.012f + sinf(phase * 1.7f + 1.2f) * h * 0.004f;
        float ccx = cx + sway * 1.40f;
        float ccy = baseY - trunkH - r * 0.55f;

        int save = canvas.save();
        canvas.scale(growth, growth, cx, baseY);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setAlpha(255);

        // 树下柔和阴影
        paint.setColor(shadowBase);
        paint.setAlpha(72);
        canvas.drawOval(cx - r * 1.55f, baseY - r * 0.16f, cx + r * 1.55f, baseY + r * 0.26f, paint);
        paint.setAlpha(255);

        // 树冠后的暖光
        if (heroGlowShader != null) {
            canvas.save();
            canvas.translate(ccx, ccy);
            paint.setShader(heroGlowShader);
            paint.setAlpha(160);
            canvas.drawCircle(0f, 0f, heroGlowRadius, paint);
            paint.setAlpha(255);
            canvas.restore();
            paint.setShader(null);
        }

        // 树干：根部外扩、下粗上细、随风弯曲
        float bw = h * 0.044f;
        float tw = h * 0.017f;
        float trunkTopY = baseY - trunkH;
        path.reset();
        path.moveTo(cx - bw * 1.35f, baseY);
        path.cubicTo(cx - bw * 0.70f, baseY - trunkH * 0.10f,
                cx - bw * 0.55f, baseY - trunkH * 0.34f,
                cx - tw * 1.5f + sway * 0.30f, trunkTopY + trunkH * 0.28f);
        path.lineTo(cx - tw * 0.9f + sway, trunkTopY);
        path.lineTo(cx + tw * 0.9f + sway, trunkTopY);
        path.cubicTo(cx + bw * 0.55f, baseY - trunkH * 0.34f,
                cx + bw * 0.70f + 0f, baseY - trunkH * 0.10f,
                cx + bw * 1.35f, baseY);
        path.close();
        paint.setColor(bark);
        canvas.drawPath(path, paint);

        // 树干受光面
        paint.setColor(withAlpha(leafLight, night ? 42 : 62));
        path.reset();
        path.moveTo(cx - bw * 0.55f, baseY - h * 0.010f);
        path.cubicTo(cx - bw * 0.28f, baseY - trunkH * 0.36f,
                cx - tw * 0.85f + sway * 0.30f, trunkTopY + trunkH * 0.26f,
                cx - tw * 0.42f + sway, trunkTopY + h * 0.006f);
        path.lineTo(cx + tw * 0.06f + sway, trunkTopY + h * 0.006f);
        path.cubicTo(cx - tw * 0.24f + sway * 0.30f, trunkTopY + trunkH * 0.26f,
                cx - bw * 0.08f, baseY - trunkH * 0.36f,
                cx - bw * 0.18f, baseY - h * 0.010f);
        path.close();
        canvas.drawPath(path, paint);

        // 两根外向枝干
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1.5f, h * 0.011f));
        stroke.setColor(bark);
        path.reset();
        path.moveTo(cx - tw * 0.2f + sway * 0.25f, baseY - trunkH * 0.58f);
        path.quadTo(cx - r * 0.45f, baseY - trunkH * 0.76f, cx - r * 0.98f, ccy + r * 0.22f);
        path.moveTo(cx + tw * 0.5f + sway * 0.45f, baseY - trunkH * 0.70f);
        path.quadTo(cx + r * 0.50f, baseY - trunkH * 0.84f, cx + r * 1.02f, ccy + r * 0.02f);
        canvas.drawPath(path, stroke);

        // 树冠
        drawHeroCanopy(canvas, ccx, ccy, r);

        // 枝头露出冠外的小叶簇
        for (int i = 0; i < BRANCH_TUFTS.length; i++) {
            float tx = ccx + BRANCH_TUFTS[i][0] * r;
            float ty = ccy + BRANCH_TUFTS[i][1] * r;
            drawTuft(canvas, tx, ty, r * BRANCH_TUFTS[i][2]);
        }

        // 已掌握的金色果实
        int heroFruits = Math.min(5, mastered);
        for (int i = 0; i < heroFruits; i++) {
            float fx = ccx + HERO_FRUITS[i][0] * r;
            float fy = ccy + HERO_FRUITS[i][1] * r;
            drawFruit(canvas, fx, fy, h * 0.0125f, i);
        }

        canvas.restoreToCount(save);
    }

    /** 用平滑曲线连成一个有机树冠，再在内部做暗部/受光/高光，最后用叶团打破轮廓。 */
    private void drawHeroCanopy(Canvas canvas, float cx, float cy, float r) {
        buildCrownPath(crownPath, cx, cy, r);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(leafMid);
        canvas.drawPath(crownPath, paint);

        // 冠内的明暗层次（裁剪在轮廓内，保证边缘自然）
        int save = canvas.save();
        canvas.clipPath(crownPath);
        paint.setColor(withAlpha(leafDeep, 205));
        for (int i = 0; i < CROWN_SHADOWS.length; i++) {
            float[] b = CROWN_SHADOWS[i];
            canvas.drawOval(cx + (b[0] - b[2]) * r, cy + (b[1] - b[3]) * r,
                    cx + (b[0] + b[2]) * r, cy + (b[1] + b[3]) * r, paint);
        }
        paint.setColor(withAlpha(leafShade, 130));
        canvas.drawOval(cx - r * 1.05f, cy - r * 0.20f, cx - r * 0.20f, cy + r * 0.70f, paint);
        for (int i = 0; i < CROWN_DAPPLES.length; i++) {
            float[] b = CROWN_DAPPLES[i];
            paint.setColor(withAlpha((int) b[5] == 3 ? leafHi : leafLight, night ? 140 : 190));
            drawBlob(canvas, cx + b[0] * r, cy + b[1] * r, b[2] * r, b[3] * r, b[4]);
        }
        paint.setColor(withAlpha(leafHi, 70));
        for (int i = 0; i < 10; i++) {
            float a = i * 2.4f;
            float rr = 0.32f + 0.48f * rand(i * 47 + 3);
            canvas.drawCircle(cx + cosf(a) * r * 0.62f, cy + sinf(a) * r * 0.52f,
                    r * 0.045f + r * 0.035f * rand(i * 47 + 5), paint);
        }
        canvas.restoreToCount(save);

        // 先描轮廓，再盖叶团：叶团凸出轮廓时不会出现「线穿过叶球」的割裂感
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, r * 0.026f));
        stroke.setColor(withAlpha(leafShade, night ? 64 : 72));
        canvas.drawPath(crownPath, stroke);

        // 轮廓上的叶团：让树冠边缘有起伏
        for (int i = 0; i < CROWN_BUMPS.length; i++) {
            float[] b = CROWN_BUMPS[i];
            int tone = (int) b[4];
            int color = tone == 0 ? leafDeep : (tone == 1 ? leafMid : leafLight);
            paint.setColor(withAlpha(color, 242));
            drawBlob(canvas, cx + b[0] * r, cy + b[1] * r, b[2] * r, b[3] * r,
                    (i % 2 == 0 ? 1f : -1f) * (4f + 5f * rand(i * 53 + 3)));
        }

        save = canvas.save();
        canvas.clipPath(crownPath);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(2f, r * 0.16f));
        stroke.setColor(withAlpha(leafHi, night ? 70 : 118));
        canvas.drawCircle(cx + r * 0.10f, cy - r * 0.10f, r * 0.98f, stroke);
        canvas.restoreToCount(save);
    }

    private void buildCrownPath(Path p, float cx, float cy, float r) {
        int n = CROWN_POINTS.length;
        p.reset();
        float mx = (CROWN_POINTS[n - 1][0] + CROWN_POINTS[0][0]) * 0.5f;
        float my = (CROWN_POINTS[n - 1][1] + CROWN_POINTS[0][1]) * 0.5f;
        p.moveTo(cx + mx * r, cy + my * r);
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float ax = cx + CROWN_POINTS[i][0] * r;
            float ay = cy + CROWN_POINTS[i][1] * r;
            float nx = (CROWN_POINTS[i][0] + CROWN_POINTS[j][0]) * 0.5f;
            float ny = (CROWN_POINTS[i][1] + CROWN_POINTS[j][1]) * 0.5f;
            p.quadTo(ax, ay, cx + nx * r, cy + ny * r);
        }
        p.close();
    }

    private void drawTuft(Canvas canvas, float x, float y, float r) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(withAlpha(leafDeep, 235));
        canvas.drawOval(x - r * 0.90f, y - r * 0.55f, x + r * 0.30f, y + r * 0.60f, paint);
        paint.setColor(leafMid);
        canvas.drawOval(x - r * 0.55f, y - r * 0.80f, x + r * 0.75f, y + r * 0.40f, paint);
        paint.setColor(withAlpha(leafLight, 240));
        canvas.drawOval(x - r * 0.20f, y - r * 0.95f, x + r * 0.55f, y - r * 0.10f, paint);
        paint.setColor(withAlpha(leafHi, 150));
        canvas.drawCircle(x + r * 0.02f, y - r * 0.55f, r * 0.22f, paint);
    }

    private void drawSapling(Canvas canvas, int w, int h) {
        float cx = w * 0.470f;
        float baseY = h * 0.885f;
        float sh = h * 0.440f;
        float sway = sinf(phase) * h * 0.013f + sinf(phase * 1.6f + 0.7f) * h * 0.004f;

        int save = canvas.save();
        canvas.scale(growth, growth, cx, baseY);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setAlpha(255);

        paint.setColor(shadowBase);
        paint.setAlpha(66);
        canvas.drawOval(cx - h * 0.105f, baseY - h * 0.016f, cx + h * 0.105f, baseY + h * 0.030f, paint);
        paint.setAlpha(255);

        if (heroGlowShader != null) {
            canvas.save();
            canvas.translate(cx + sway * 0.4f, baseY - sh * 0.58f);
            paint.setShader(heroGlowShader);
            paint.setAlpha(130);
            canvas.drawCircle(0f, 0f, heroGlowRadius * 0.60f, paint);
            paint.setAlpha(255);
            canvas.restore();
            paint.setShader(null);
        }

        // 土丘
        paint.setColor(groundMid);
        canvas.drawOval(cx - h * 0.118f, baseY - h * 0.014f, cx + h * 0.118f, baseY + h * 0.040f, paint);
        paint.setColor(withAlpha(bark, 55));
        canvas.drawOval(cx - h * 0.080f, baseY - h * 0.006f, cx + h * 0.080f, baseY + h * 0.024f, paint);

        // 茎
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(2.5f, h * 0.017f));
        stroke.setColor(bark);
        path.reset();
        path.moveTo(cx, baseY);
        path.cubicTo(cx - h * 0.006f, baseY - sh * 0.32f,
                cx + sway, baseY - sh * 0.72f, cx + sway, baseY - sh);
        canvas.drawPath(path, stroke);
        stroke.setStrokeWidth(Math.max(1f, h * 0.005f));
        stroke.setColor(withAlpha(leafLight, 190));
        path.reset();
        path.moveTo(cx + h * 0.004f, baseY - h * 0.008f);
        path.cubicTo(cx + h * 0.004f, baseY - sh * 0.34f,
                cx + sway + h * 0.005f, baseY - sh * 0.70f, cx + sway + h * 0.004f, baseY - sh * 0.94f);
        canvas.drawPath(path, stroke);

        float leafLen = h * 0.165f;
        float sw = sinf(phase + 0.8f) * 3.5f;
        drawLeaf(canvas, cx + sway * 0.40f, baseY - sh * 0.38f, -20f + sw, leafLen, leafMid);
        drawLeaf(canvas, cx + sway * 0.46f, baseY - sh * 0.42f, 200f - sw, leafLen * 0.92f, leafDeep);
        drawLeaf(canvas, cx + sway * 0.65f, baseY - sh * 0.60f, -38f + sw * 0.8f,
                leafLen * 0.82f, leafLight);
        drawLeaf(canvas, cx + sway * 0.70f, baseY - sh * 0.64f, 218f - sw * 0.8f,
                leafLen * 0.74f, leafMid);
        drawLeaf(canvas, cx + sway * 0.82f, baseY - sh * 0.78f, -52f + sw * 1.1f,
                leafLen * 0.55f, leafLight);
        drawLeaf(canvas, cx + sway * 0.86f, baseY - sh * 0.81f, 232f - sw * 1.1f,
                leafLen * 0.48f, leafMid);

        // 顶芽
        paint.setColor(leafHi);
        canvas.drawOval(cx + sway - h * 0.014f, baseY - sh - h * 0.032f,
                cx + sway + h * 0.016f, baseY - sh + h * 0.010f, paint);
        paint.setColor(withAlpha(leafLight, 220));
        canvas.drawOval(cx + sway - h * 0.008f, baseY - sh - h * 0.046f,
                cx + sway + h * 0.008f, baseY - sh - h * 0.014f, paint);

        // 已掌握的金色芽果
        int buds = Math.min(3, mastered);
        for (int i = 0; i < buds; i++) {
            float fx = cx + sway + (i == 0 ? -h * 0.026f : h * 0.020f + i * h * 0.008f);
            float fy = baseY - sh * (0.86f + i * 0.05f);
            drawFruit(canvas, fx, fy, h * 0.0135f, i + 2);
        }

        // 闪光小星
        paint.setColor(withAlpha(yellow, night ? 165 : 205));
        drawSparkle(canvas, cx - h * 0.125f, baseY - sh * 0.68f, h * 0.013f);
        drawSparkle(canvas, cx + h * 0.130f, baseY - sh * 0.40f, h * 0.010f);
        drawSparkle(canvas, cx + h * 0.085f, baseY - sh * 1.04f, h * 0.009f);

        canvas.restoreToCount(save);
    }

    private void drawLeaf(Canvas canvas, float x, float y, float angleDeg, float len, int color) {
        canvas.save();
        canvas.rotate(angleDeg, x, y);
        float ry = len * 0.30f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        canvas.drawOval(x - len * 0.14f, y - ry, x + len * 0.88f, y + ry, paint);
        paint.setColor(withAlpha(leafHi, 125));
        canvas.drawOval(x + len * 0.10f, y - ry * 0.55f, x + len * 0.58f, y + ry * 0.04f, paint);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(0.8f, len * 0.040f));
        stroke.setColor(withAlpha(bark, 95));
        canvas.drawLine(x + len * 0.02f, y, x + len * 0.82f, y, stroke);
        canvas.restore();
    }

    private void drawFruit(Canvas canvas, float fx, float fy, float r, int index) {
        float pulse = 0.88f + 0.12f * sinf(phase * 2.0f + index * 1.7f);
        paint.setStyle(Paint.Style.FILL);
        canvas.save();
        canvas.translate(fx, fy);
        if (fruitGlowShader != null) {
            paint.setShader(fruitGlowShader);
            canvas.drawCircle(0f, 0f, fruitGlowRadius * pulse, paint);
            paint.setShader(null);
        }
        paint.setColor(fruit);
        canvas.drawCircle(0f, 0f, r * pulse, paint);
        paint.setColor(fruitHi);
        canvas.drawCircle(-r * 0.30f, -r * 0.32f, r * 0.40f, paint);
        canvas.restore();
    }

    private void drawSparkle(Canvas canvas, float x, float y, float r) {
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(x, y, r * 0.22f, paint);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(0.8f, r * 0.18f));
        stroke.setColor(paint.getColor());
        canvas.drawLine(x - r, y, x + r, y, stroke);
        canvas.drawLine(x, y - r, x, y + r, stroke);
    }

    private void drawBackFruits(Canvas canvas, int w, int h) {
        int total = mastered - Math.min(5, mastered);
        int count = Math.min(3, total);
        int done = 0;
        for (int i = 0; i < extraCount && done < count; i++) {
            if (extraR[i] < h * 0.075f) {
                continue;
            }
            float fx = extraX[i] + cosf(i * 2.1f) * extraR[i] * 0.32f;
            float fy = extraY[i] - extraR[i] * 1.85f + sinf(i * 1.3f) * extraR[i] * 0.28f;
            drawFruit(canvas, fx, fy, h * 0.0095f, i + 5);
            done++;
        }
    }

    /* ------------------------------------------------------------------ */
    /* 前景：会摆动的草叶 + 空气中的花粉/萤火                               */
    /* ------------------------------------------------------------------ */

    private void drawForeground(Canvas canvas, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        for (int i = 0; i < GRASS_COUNT; i++) {
            float sway = sinf(phase * 1.5f + grassPhase[i]) * grassS[i] * 0.10f;
            canvas.save();
            canvas.translate(grassX[i] + sway, grassY[i]);
            canvas.rotate(sway * 0.12f);
            canvas.scale(grassS[i], grassS[i]);
            paint.setColor(withAlpha((i & 1) == 0 ? grassDeep : grassLight, night ? 140 : 190));
            canvas.drawPath(grassPath, paint);
            canvas.restore();
        }

        // 主树 / 幼苗根部的草叶
        drawRootGrass(canvas, w, h);

        for (int i = 0; i < MOTE_COUNT; i++) {
            float drift = (phase * 0.045f + motePhase[i]) % 1f;
            float x = moteX[i] * w + sinf(phase * 0.7f + i * 1.9f) * h * 0.030f;
            float y = (moteY[i] - drift * 0.10f) * h;
            float tw = 0.55f + 0.45f * sinf(phase * 2.1f + i * 2.3f);
            if (night) {
                paint.setColor(withAlpha(glow, (int) (16 + 26 * tw)));
                canvas.drawCircle(x, y, h * 0.017f, paint);
                paint.setColor(withAlpha(glow, (int) (110 + 100 * tw)));
                canvas.drawCircle(x, y, h * 0.0062f, paint);
            } else {
                paint.setColor(withAlpha(moteColor, (int) (60 + 110 * tw)));
                canvas.drawCircle(x, y, h * 0.0055f, paint);
            }
        }
    }

    private void drawRootGrass(Canvas canvas, int w, int h) {
        float cx = w * (learned < 10 ? 0.470f : HERO_CX_F);
        float baseY = h * HERO_BASE_F;
        float spread = h * (learned < 10 ? 0.135f : 0.115f);
        for (int i = 0; i < 4; i++) {
            float side = i % 2 == 0 ? -1f : 1f;
            float x = cx + side * spread * (0.55f + 0.55f * rand(i * 59 + 3));
            float y = baseY + h * (0.008f + 0.012f * rand(i * 59 + 5));
            float s = h * (0.042f + 0.026f * rand(i * 59 + 7));
            float sway = sinf(phase * 1.6f + i * 1.4f) * s * 0.10f;
            canvas.save();
            canvas.translate(x + sway, y);
            canvas.rotate(sway * 0.14f);
            canvas.scale(s, s);
            paint.setColor(withAlpha(i % 2 == 0 ? grassDeep : grassLight, night ? 150 : 205));
            canvas.drawPath(grassPath, paint);
            canvas.restore();
        }
    }

    /* ------------------------------------------------------------------ */
    /* 基础绘制工具                                                        */
    /* ------------------------------------------------------------------ */

    private void drawBlob(Canvas canvas, float x, float y, float rx, float ry, float deg) {
        canvas.save();
        canvas.rotate(deg, x, y);
        canvas.drawOval(x - rx, y - ry, x + rx, y + ry, paint);
        canvas.restore();
    }

    private void buildGrassPath() {
        grassPath.reset();
        addBlade(-0.17f, -0.44f, -0.86f, 0.050f);
        addBlade(0.00f, 0.03f, -1.00f, 0.060f);
        addBlade(0.18f, 0.38f, -0.72f, 0.045f);
        addBlade(-0.02f, -0.16f, -0.52f, 0.036f);
    }

    private void addBlade(float rootX, float tipX, float tipY, float halfW) {
        grassPath.moveTo(rootX - halfW, 0f);
        grassPath.quadTo(rootX - halfW * 0.40f, tipY * 0.55f, tipX, tipY);
        grassPath.quadTo(rootX + halfW * 0.60f, tipY * 0.50f, rootX + halfW, 0f);
        grassPath.close();
    }

    private void resolvePalette() {
        if (!night) {
            skyTop = mix(brandSoft, brand, 0.44f);
            skyMid = mix(skyTop, Color.WHITE, 0.38f);
            skyHorizon = mix(yellow, Color.WHITE, 0.72f);
            sunColor = mix(yellow, Color.WHITE, 0.66f);
            sunHalo = mix(yellow, Color.WHITE, 0.32f);
            ridgeFar = mix(mix(brandSoft, brand, 0.22f), accent, 0.10f);
            ridgeNear = mix(brandSoft, brand, 0.38f);
            ridgeRim = withAlpha(Color.WHITE, 118);
            mistColor = Color.WHITE;
            farLeaf = mix(mix(brand, brandSoft, 0.40f), Color.WHITE, 0.18f);
            farLeafHi = mix(farLeaf, Color.WHITE, 0.38f);
            farLeafBack = mix(farLeaf, ridgeFar, 0.45f);
            midDeep = mix(brand, brandSoft, 0.14f);
            midLight = mix(brand, yellow, 0.30f);
            midBark = mix(brandDark, Color.BLACK, 0.10f);
            groundBack = mix(mix(brandSoft, brand, 0.30f), yellow, 0.06f);
            groundMid = mix(mix(brandSoft, brand, 0.45f), yellow, 0.04f);
            groundFront = mix(mix(brand, yellow, 0.20f), brandDark, 0.22f);
            groundShade = withAlpha(mix(brandDark, Color.BLACK, 0.45f), 50);
            groundLine = withAlpha(Color.WHITE, 30);
            pathColor = withAlpha(mix(yellow, Color.WHITE, 0.66f), 170);
            pathHi = withAlpha(mix(yellow, Color.WHITE, 0.86f), 105);
            bark = mix(mix(yellow, brandDark, 0.50f), Color.BLACK, 0.40f);
            leafDeep = mix(brandDark, brand, 0.30f);
            leafShade = mix(leafDeep, Color.BLACK, 0.15f);
            leafMid = mix(brand, brandSoft, 0.26f);
            leafLight = mix(brand, yellow, 0.34f);
            leafHi = mix(leafLight, Color.WHITE, 0.42f);
            fruit = mix(yellow, Color.WHITE, 0.12f);
            fruitHi = mix(yellow, Color.WHITE, 0.75f);
            glow = yellow;
            moteColor = mix(yellow, Color.WHITE, 0.45f);
            flowerMain = accent;
            flowerWarm = yellow;
            flowerLight = mix(brandSoft, Color.WHITE, 0.50f);
            grassDeep = mix(brand, Color.BLACK, 0.15f);
            grassLight = mix(brand, yellow, 0.30f);
            borderColor = withAlpha(Color.WHITE, 100);
            shadowBase = mix(brandDark, Color.BLACK, 0.35f);
        } else {
            skyTop = mix(mix(brandSoft, Color.BLACK, 0.40f), accent, 0.12f);
            skyMid = mix(skyTop, brandSoft, 0.40f);
            skyHorizon = mix(brandSoft, brand, 0.25f);
            sunColor = mix(yellow, Color.WHITE, 0.55f);
            sunHalo = mix(yellow, Color.WHITE, 0.40f);
            ridgeFar = mix(brandSoft, Color.BLACK, 0.25f);
            ridgeNear = mix(brandSoft, brand, 0.10f);
            ridgeRim = withAlpha(brand, 125);
            mistColor = mix(brand, Color.WHITE, 0.15f);
            farLeaf = mix(brandSoft, brand, 0.22f);
            farLeafHi = mix(farLeaf, brand, 0.45f);
            farLeafBack = mix(farLeaf, ridgeFar, 0.40f);
            midDeep = mix(brandSoft, Color.BLACK, 0.10f);
            midLight = mix(brandSoft, brand, 0.32f);
            midBark = mix(brandSoft, Color.BLACK, 0.35f);
            groundBack = mix(brandSoft, brand, 0.10f);
            groundMid = mix(brandSoft, Color.BLACK, 0.15f);
            groundFront = mix(brandSoft, Color.BLACK, 0.35f);
            groundShade = withAlpha(Color.BLACK, 78);
            groundLine = withAlpha(brand, 42);
            pathColor = withAlpha(mix(brand, Color.WHITE, 0.35f), 60);
            pathHi = withAlpha(mix(brand, Color.WHITE, 0.60f), 78);
            bark = mix(mix(yellow, brandDark, 0.30f), Color.BLACK, 0.58f);
            leafDeep = mix(brandSoft, Color.BLACK, 0.22f);
            leafShade = mix(leafDeep, Color.BLACK, 0.25f);
            leafMid = mix(brandSoft, brand, 0.34f);
            leafLight = mix(brand, brandSoft, 0.30f);
            leafHi = mix(brand, Color.WHITE, 0.40f);
            fruit = mix(yellow, Color.WHITE, 0.15f);
            fruitHi = mix(yellow, Color.WHITE, 0.70f);
            glow = yellow;
            moteColor = mix(yellow, Color.WHITE, 0.30f);
            flowerMain = accent;
            flowerWarm = yellow;
            flowerLight = mix(brand, Color.WHITE, 0.60f);
            grassDeep = mix(brandSoft, Color.BLACK, 0.28f);
            grassLight = mix(brandSoft, brand, 0.40f);
            borderColor = withAlpha(brand, 44);
            shadowBase = Color.BLACK;
        }
    }

    private static int mix(int a, int b, float t) {
        if (t < 0f) {
            t = 0f;
        } else if (t > 1f) {
            t = 1f;
        }
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        return Color.rgb(r, g, bl);
    }

    private static int withAlpha(int color, int alpha) {
        if (alpha < 0) {
            alpha = 0;
        } else if (alpha > 255) {
            alpha = 255;
        }
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static float rand(int seed) {
        float v = (float) Math.sin(seed * 12.9898f + 4.1414f) * 43758.5453f;
        return v - (float) Math.floor(v);
    }

    private static float sinf(float v) {
        return (float) Math.sin(v);
    }

    private static float cosf(float v) {
        return (float) Math.cos(v);
    }
}
