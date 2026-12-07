package com.zhanci.app.util;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.WindowManager;

/**
 * 窗口尺寸断点（对齐小米澎湃OS《断点适配逻辑》pId=2164 与 Material 断点）：
 * Compact 宽 &lt; 600dp；Medium 600dp ≤ 宽 &lt; 840dp；Expanded 宽 ≥ 840dp。
 *
 * 一切以「当前 Activity 窗口」为准，而不是屏幕：分屏 / 小窗 / 平行视界下
 * 屏幕尺寸与窗口尺寸并不相等（《大屏适配技术指南》2.1）。
 */
public final class WindowSize {

    public static final int COMPACT = 0;
    public static final int MEDIUM = 1;
    public static final int EXPANDED = 2;

    public static final int HEIGHT_COMPACT = 0;
    public static final int HEIGHT_MEDIUM = 1;
    public static final int HEIGHT_EXPANDED = 2;

    private WindowSize() {
    }

    /** 当前窗口宽度（像素）。 */
    public static int widthPx(Activity activity) {
        if (activity == null) {
            return 0;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Rect bounds = activity.getWindowManager()
                        .getCurrentWindowMetrics().getBounds();
                return bounds.width();
            } catch (Throwable ignored) {
                // 回退到旧接口
            }
        }
        DisplayMetrics metrics = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getMetrics(metrics);
        return metrics.widthPixels;
    }

    public static int heightPx(Activity activity) {
        if (activity == null) {
            return 0;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Rect bounds = activity.getWindowManager()
                        .getCurrentWindowMetrics().getBounds();
                return bounds.height();
            } catch (Throwable ignored) {
            }
        }
        DisplayMetrics metrics = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getMetrics(metrics);
        return metrics.heightPixels;
    }

    public static int widthDp(Activity activity) {
        if (activity == null) {
            return 0;
        }
        float density = activity.getResources().getDisplayMetrics().density;
        if (density <= 0f) {
            density = 1f;
        }
        int dp = Math.round(widthPx(activity) / density);
        if (dp <= 0) {
            Configuration config = activity.getResources().getConfiguration();
            dp = config.screenWidthDp;
        }
        return dp;
    }

    public static int heightDp(Activity activity) {
        if (activity == null) {
            return 0;
        }
        float density = activity.getResources().getDisplayMetrics().density;
        if (density <= 0f) {
            density = 1f;
        }
        int dp = Math.round(heightPx(activity) / density);
        if (dp <= 0) {
            Configuration config = activity.getResources().getConfiguration();
            dp = config.screenHeightDp;
        }
        return dp;
    }

    public static int widthClass(Activity activity) {
        int dp = widthDp(activity);
        if (dp >= 840) {
            return EXPANDED;
        }
        if (dp >= 600) {
            return MEDIUM;
        }
        return COMPACT;
    }

    public static int heightClass(Activity activity) {
        int dp = heightDp(activity);
        if (dp >= 900) {
            return HEIGHT_EXPANDED;
        }
        if (dp >= 480) {
            return HEIGHT_MEDIUM;
        }
        return HEIGHT_COMPACT;
    }

    public static boolean isExpanded(Activity activity) {
        return widthClass(activity) == EXPANDED;
    }

    /** 是否处于分屏 / 小窗 / 自由窗口。 */
    public static boolean isMultiWindow(Activity activity) {
        if (activity == null || Build.VERSION.SDK_INT < 24) {
            return false;
        }
        try {
            return activity.isInMultiWindowMode();
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 内容最大宽度（dp）：大屏限宽居中，避免文字行过长与卡片被横向拉伸。
     * 返回 0 表示不限制（手机竖屏铺满）。
     */
    public static int contentMaxWidthDp(Activity activity) {
        int sizeClass = widthClass(activity);
        if (sizeClass == EXPANDED) {
            return 880;
        }
        if (sizeClass == MEDIUM) {
            return 720;
        }
        return 0;
    }

    /**
     * 动态方向策略（《大屏适配技术指南》2.2）：窄长屏保持竖屏，接近方形的大屏允许旋转。
     * 只在小屏手机形态锁定竖屏，避免折叠屏展开后被强制竖屏。
     */
    public static void applyOrientation(Activity activity, Configuration config) {
        if (activity == null || config == null) {
            return;
        }
        try {
            float longSide = Math.max(config.screenWidthDp, config.screenHeightDp);
            float shortSide = Math.min(config.screenWidthDp, config.screenHeightDp);
            if (shortSide <= 0f) {
                return;
            }
            boolean tall = longSide / shortSide > 16f / 9f;
            activity.setRequestedOrientation(tall
                    ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        } catch (Throwable ignored) {
        }
    }

    /** 屏幕（而非窗口）尺寸，用于判断折痕所在的整屏坐标。 */
    public static Rect maxWindowBounds(Activity activity) {
        if (activity == null) {
            return new Rect();
        }
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                return new Rect(activity.getWindowManager()
                        .getMaximumWindowMetrics().getBounds());
            } catch (Throwable ignored) {
            }
        }
        WindowManager wm = activity.getWindowManager();
        DisplayMetrics metrics = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(metrics);
        return new Rect(0, 0, metrics.widthPixels, metrics.heightPixels);
    }
}
