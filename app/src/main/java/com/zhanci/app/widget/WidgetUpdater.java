package com.zhanci.app.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.ui.LearnActivity;
import com.zhanci.app.ui.MainActivity;

/**
 * 桌面小部件内容构建与尺寸适配。
 *
 * 尺寸策略（对齐 HyperOS 小部件规范，手机/折叠屏统一）：
 * - minWidth &lt; 180dp 或 minHeight &lt; 100dp → 2x2：widget_zhanci_small
 * - minHeight &gt;= 200dp                     → 4x4：widget_zhanci_tall
 * - 其余                                     → 4x2：widget_zhanci
 */
public final class WidgetUpdater {

    private static final int REQ_OPEN_APP = 100;
    private static final int REQ_START = 101;

    private static final int SMALL_MAX_WIDTH_DP = 180;
    private static final int SMALL_MAX_HEIGHT_DP = 100;
    private static final int TALL_MIN_HEIGHT_DP = 200;

    private static final int WEEK_DAYS = 7;

    private WidgetUpdater() {
    }

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName provider = new ComponentName(context, ZhanCiWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(provider);
        if (ids == null || ids.length == 0) {
            return;
        }
        // 每个 id 的尺寸可能不同，必须逐 id 单独构建 RemoteViews
        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    /** 单个 id 刷新（尺寸变化、options 变化时调用）。 */
    public static void updateWidget(Context context, AppWidgetManager manager, int appWidgetId) {
        if (manager == null || appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return;
        }
        if (context == null) {
            return;
        }
        Bundle options;
        try {
            options = manager.getAppWidgetOptions(appWidgetId);
        } catch (RuntimeException e) {
            options = null;
        }
        RemoteViews views;
        try {
            views = build(context, options);
        } catch (RuntimeException e) {
            try {
                views = build(context, R.layout.widget_zhanci);
            } catch (RuntimeException fallback) {
                views = null;
            }
        }
        if (views != null) {
            manager.updateAppWidget(appWidgetId, views);
        }
    }

    /** 默认 4x2 布局（保持旧调用方兼容）。 */
    public static RemoteViews build(Context context) {
        return build(context, R.layout.widget_zhanci);
    }

    /** 根据 AppWidgetManager options 选择布局。 */
    public static RemoteViews build(Context context, Bundle options) {
        return build(context, layoutFor(options));
    }

    /** 按给定布局 id 构建内容。 */
    public static RemoteViews build(Context context, int layoutId) {
        if (layoutId != R.layout.widget_zhanci
                && layoutId != R.layout.widget_zhanci_small
                && layoutId != R.layout.widget_zhanci_tall) {
            layoutId = R.layout.widget_zhanci;
        }

        App app;
        if (context.getApplicationContext() instanceof App) {
            app = (App) context.getApplicationContext();
        } else {
            app = App.get(context);
        }
        Store store = app.store();
        Deck deck = app.deck();

        int goalRaw = store.goal();
        int goal = Math.max(1, goalRaw);
        int learned = Math.min(goal, store.learnedToday());
        int due = store.dueCount(deck);
        int remaining = Math.max(0, goal - learned);
        boolean onboarded = store.onboarded();
        boolean guest = store.isGuest();

        String streak;
        String sub;
        String smallSub;
        String action;
        int actionMode = 0;
        if (!onboarded) {
            streak = "📒 " + context.getString(R.string.widget_streak_words, deck.words.size());
            sub = context.getString(R.string.widget_sub_onboard);
            smallSub = context.getString(R.string.widget_sub_onboard_small);
            action = context.getString(R.string.widget_action_open);
        } else if (guest) {
            streak = context.getString(R.string.widget_streak_guest);
            sub = context.getString(R.string.widget_sub_guest, remaining);
            smallSub = context.getString(R.string.widget_sub_guest_small, remaining);
            action = context.getString(R.string.widget_action_go);
            actionMode = remaining > 0 ? 1 : 2;
        } else {
            streak = store.currentStreak() > 0
                    ? context.getString(R.string.widget_streak_days, store.currentStreak())
                    : context.getString(R.string.widget_streak_none);
            if (remaining > 0) {
                sub = context.getString(R.string.widget_sub_remain, remaining)
                        + (due > 0 ? context.getString(R.string.widget_sub_due_suffix, due) : "");
                smallSub = context.getString(R.string.widget_sub_remain, remaining);
                action = context.getString(R.string.widget_action_start);
                actionMode = 1;
            } else if (due > 0) {
                sub = context.getString(R.string.widget_sub_done_due, due);
                smallSub = context.getString(R.string.widget_sub_done_due_small, due);
                action = context.getString(R.string.widget_action_review);
                actionMode = 2;
            } else {
                sub = context.getString(R.string.widget_sub_done);
                smallSub = context.getString(R.string.widget_sub_done_small);
                action = context.getString(R.string.widget_action_done);
            }
        }

        int[] week = store.recentCounts(WEEK_DAYS);
        int weekActive = 0;
        StringBuilder bars = new StringBuilder();
        for (int i = 0; i < week.length; i++) {
            if (week[i] > 0) {
                weekActive++;
                bars.append("▮");
            } else {
                bars.append("▯");
            }
            if (i < week.length - 1) {
                bars.append(' ');
            }
        }
        String weekText = context.getString(R.string.widget_week_text,
                bars.toString(), weekActive, WEEK_DAYS);

        RemoteViews views = new RemoteViews(context.getPackageName(), layoutId);

        // 以下 id 在三种布局里都存在（small/tall 只用公有 id），week 相关仅 tall 有
        views.setTextViewText(R.id.widget_progress_text, learned + " / " + goalRaw);
        views.setProgressBar(R.id.widget_progress, goal, learned, false);
        views.setTextViewText(R.id.widget_streak, streak);
        views.setTextViewText(R.id.widget_sub, layoutId == R.layout.widget_zhanci_small ? smallSub : sub);
        views.setTextViewText(R.id.widget_action, action);

        if (layoutId == R.layout.widget_zhanci_tall) {
            // 仅 4x4 布局存在的 id，避免在 small/4x2 上对不存在的控件下发动作
            views.setTextViewText(R.id.widget_week, weekText);
            views.setProgressBar(R.id.widget_week_progress, WEEK_DAYS, weekActive, false);
        }

        Intent openApp = new Intent(context, MainActivity.class);
        openApp.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(context, REQ_OPEN_APP, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, openPi);

        Intent target;
        if (actionMode == 1 || actionMode == 2) {
            target = new Intent(context, LearnActivity.class);
            target.putExtra(LearnActivity.EXTRA_MODE,
                    actionMode == 1 ? LearnActivity.MODE_LEARN : LearnActivity.MODE_REVIEW);
            target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        } else {
            target = openApp;
        }
        PendingIntent actionPi = PendingIntent.getActivity(context, REQ_START, target,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_action, actionPi);

        // 无障碍：整卡与动作按钮各自有独立、可读的描述
        String rootDesc = onboarded
                ? context.getString(R.string.widget_desc_progress, learned, goalRaw, sub)
                : context.getString(R.string.widget_desc_deck, deck.words.size(), sub);
        if (layoutId == R.layout.widget_zhanci_tall) {
            rootDesc += context.getString(R.string.widget_desc_week, weekActive);
        }
        rootDesc += context.getString(R.string.widget_desc_open);
        views.setContentDescription(R.id.widget_root, rootDesc);

        String actionDesc;
        if (actionMode == 1) {
            actionDesc = action + context.getString(R.string.widget_desc_start);
        } else if (actionMode == 2) {
            actionDesc = action + context.getString(R.string.widget_desc_review);
        } else {
            actionDesc = action + context.getString(R.string.widget_desc_open);
        }
        views.setContentDescription(R.id.widget_action, actionDesc);
        return views;
    }

    /** 依据桌面给的尺寸选择布局。 */
    public static int layoutFor(Bundle options) {
        if (options == null) {
            return R.layout.widget_zhanci;
        }
        int width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
        if (width <= 0 || height <= 0) {
            return R.layout.widget_zhanci;
        }
        if (width < SMALL_MAX_WIDTH_DP || height < SMALL_MAX_HEIGHT_DP) {
            return R.layout.widget_zhanci_small;
        }
        if (height >= TALL_MIN_HEIGHT_DP) {
            return R.layout.widget_zhanci_tall;
        }
        return R.layout.widget_zhanci;
    }
}
