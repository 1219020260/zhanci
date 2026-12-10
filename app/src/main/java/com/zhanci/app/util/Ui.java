package com.zhanci.app.util;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.view.DisplayCutout;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import com.zhanci.app.R;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class Ui {

    private Ui() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static int sp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().scaledDensity);
    }

    public static int color(Context context, int resId) {
        if (Build.VERSION.SDK_INT >= 23) {
            return context.getColor(resId);
        }
        return context.getResources().getColor(resId);
    }

    public static boolean isNight(Context context) {
        int mode = context.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    public static void edgeToEdge(Activity activity) {
        Window window = activity.getWindow();
        window.getDecorView().setFilterTouchesWhenObscured(true);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = window.getAttributes();
            if (Build.VERSION.SDK_INT >= 30) {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            } else {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
            window.setAttributes(lp);
        }
        boolean night = isNight(activity);
        if (Build.VERSION.SDK_INT >= 30) {
            window.setNavigationBarColor(Color.TRANSPARENT);
            window.setDecorFitsSystemWindows(false);
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(night ? 0 : mask, mask);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            if (!night) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                flags |= View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
                if (!night) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                window.setNavigationBarColor(Color.TRANSPARENT);
            } else {
                window.setNavigationBarColor(color(activity, R.color.nav_bg));
            }
            window.getDecorView().setSystemUiVisibility(flags);
        }
    }

    public static void padTop(final View view) {
        final int baseTop = view.getPaddingTop();
        view.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top;
                if (Build.VERSION.SDK_INT >= 30) {
                    top = insets.getInsets(WindowInsets.Type.statusBars()
                            | WindowInsets.Type.displayCutout()).top;
                } else {
                    top = insets.getSystemWindowInsetTop();
                    if (Build.VERSION.SDK_INT >= 28) {
                        DisplayCutout cutout = insets.getDisplayCutout();
                        if (cutout != null) {
                            top = Math.max(top, cutout.getSafeInsetTop());
                        }
                    }
                }
                v.setPadding(v.getPaddingLeft(), baseTop + top,
                        v.getPaddingRight(), v.getPaddingBottom());
                return insets;
            }
        });
        view.requestApplyInsets();
    }

    public static void padBottom(final View view) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        final int baseBottom = view.getPaddingBottom();
        view.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int bottom;
                if (Build.VERSION.SDK_INT >= 30) {
                    bottom = insets.getInsets(WindowInsets.Type.navigationBars()
                            | WindowInsets.Type.displayCutout()).bottom;
                } else {
                    bottom = insets.getSystemWindowInsetBottom();
                }
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(), baseBottom + bottom);
                return insets;
            }
        });
        view.requestApplyInsets();
    }

    public static void padVertical(final View view) {
        final int baseTop = view.getPaddingTop();
        final int baseBottom = view.getPaddingBottom();
        view.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top;
                int bottom = 0;
                if (Build.VERSION.SDK_INT >= 30) {
                    top = insets.getInsets(WindowInsets.Type.statusBars()
                            | WindowInsets.Type.displayCutout()).top;
                    bottom = insets.getInsets(WindowInsets.Type.navigationBars()
                            | WindowInsets.Type.displayCutout()).bottom;
                } else {
                    top = insets.getSystemWindowInsetTop();
                    if (Build.VERSION.SDK_INT >= 28) {
                        DisplayCutout cutout = insets.getDisplayCutout();
                        if (cutout != null) {
                            top = Math.max(top, cutout.getSafeInsetTop());
                        }
                    }
                    if (Build.VERSION.SDK_INT >= 26) {
                        bottom = insets.getSystemWindowInsetBottom();
                    }
                }
                v.setPadding(v.getPaddingLeft(), baseTop + top,
                        v.getPaddingRight(), baseBottom + bottom);
                return insets;
            }
        });
        view.requestApplyInsets();
    }

    /**
     * 大屏限宽：给容器左右补内边距，使内容不超过 maxDp 并居中。
     * 只收窄内容区，不影响外层背景铺满。
     */
    public static void capContentWidth(Activity activity, View view, int maxDp) {
        if (activity == null || view == null || maxDp <= 0) {
            return;
        }
        int width = WindowSize.widthPx(activity);
        int max = dp(activity, maxDp);
        int pad = Math.max(0, (width - max) / 2);
        view.setPadding(pad, view.getPaddingTop(), pad, view.getPaddingBottom());
    }

    /**
     * 跟随窗口宽度自动限宽：宽度变化（转屏 / 分屏 / 折叠展开 / 投屏改 density）后
     * 重新计算左右留白，不依赖 Activity 重建。
     */
    public static void adaptiveContentWidth(final Activity activity, final View root,
                                            final int maxDp) {
        if (activity == null || root == null || maxDp <= 0) {
            return;
        }
        capContentWidth(activity, root, maxDp);
        root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (right - left == oldRight - oldLeft) {
                    return;
                }
                int max = dp(activity, maxDp);
                int pad = Math.max(0, (right - left - max) / 2);
                if (pad != v.getPaddingLeft() || pad != v.getPaddingRight()) {
                    v.setPadding(pad, v.getPaddingTop(), pad, v.getPaddingBottom());
                }
            }
        });
    }

    /** Android 12+ 系统窗口模糊（若设备支持）；不支持时保留现有半透明玻璃材质。 */
    public static void enableWindowBlur(Window window) {
        if (window == null || Build.VERSION.SDK_INT < 31) {
            return;
        }
        try {
            WindowManager.LayoutParams params = window.getAttributes();
            params.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            window.setAttributes(params);
            window.setBackgroundBlurRadius(dp(window.getContext(), 24));
        } catch (Throwable ignored) {
        }
    }

    public static void slideForward(Activity activity) {
        try {
            activity.overridePendingTransition(R.anim.slide_in_right, R.anim.fade_out);
        } catch (Exception ignored) {
        }
    }

    /** OPPO 无缝过渡的本地降级：卡片/全屏页进入用缩放+淡入，保持视觉连续。 */
    public static void seamlessForward(Activity activity) {
        try {
            activity.overridePendingTransition(R.anim.seamless_enter, R.anim.fade_out);
        } catch (Exception ignored) {
        }
    }

    public static void seamlessBack(Activity activity) {
        try {
            activity.overridePendingTransition(R.anim.slide_in_left, R.anim.fade_in);
        } catch (Exception ignored) {
        }
    }

    public static void updateForward(Activity activity) {
        try {
            activity.overridePendingTransition(R.anim.update_enter, R.anim.fade_out);
        } catch (Exception ignored) {
        }
    }

    public static void slideBack(Activity activity) {
        try {
            activity.overridePendingTransition(R.anim.slide_in_left, R.anim.fade_in);
        } catch (Exception ignored) {
        }
    }

    public static void toast(Context context, CharSequence text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }

    public static String greeting(Context context) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 11) {
            return context.getString(R.string.greeting_morning);
        }
        if (hour >= 11 && hour < 13) {
            return context.getString(R.string.greeting_noon);
        }
        if (hour >= 13 && hour < 18) {
            return context.getString(R.string.greeting_afternoon);
        }
        if (hour >= 18 && hour < 23) {
            return context.getString(R.string.greeting_evening);
        }
        return context.getString(R.string.greeting_night);
    }

    public static String dateLabel() {
        Calendar c = Calendar.getInstance();
        String[] week = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
        return (c.get(Calendar.MONTH) + 1) + " 月 " + c.get(Calendar.DAY_OF_MONTH)
                + " 日 · " + week[c.get(Calendar.DAY_OF_WEEK) - 1];
    }

    public static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String formatDuration(long millis) {
        long seconds = Math.max(0, millis / 1000L);
        if (seconds < 60) {
            return seconds + " 秒";
        }
        long minutes = seconds / 60;
        long rest = seconds % 60;
        if (rest == 0) {
            return minutes + " 分";
        }
        return minutes + " 分 " + rest + " 秒";
    }

    public static void visible(View view, boolean visible) {
        if (view != null) {
            view.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    public static void setText(TextView view, CharSequence text) {
        if (view != null) {
            view.setText(text == null ? "" : text);
        }
    }
}