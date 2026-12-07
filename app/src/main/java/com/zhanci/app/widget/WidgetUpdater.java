package com.zhanci.app.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.ui.LearnActivity;
import com.zhanci.app.ui.MainActivity;

public final class WidgetUpdater {

    private static final int REQ_OPEN_APP = 100;
    private static final int REQ_START = 101;

    private WidgetUpdater() {
    }

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName provider = new ComponentName(context, ZhanCiWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(provider);
        if (ids == null || ids.length == 0) {
            return;
        }
        RemoteViews views = build(context);
        for (int id : ids) {
            manager.updateAppWidget(id, views);
        }
    }

    public static RemoteViews build(Context context) {
        App app;
        if (context.getApplicationContext() instanceof App) {
            app = (App) context.getApplicationContext();
        } else {
            app = App.get(context);
        }
        Store store = app.store();
        Deck deck = app.deck();

        int goal = store.goal();
        int learned = store.learnedToday();
        int due = store.dueCount(deck);
        int remaining = Math.max(0, goal - learned);
        boolean onboarded = store.onboarded();
        boolean guest = store.isGuest();

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_zhanci);
        views.setTextViewText(R.id.widget_progress_text, learned + " / " + goal);
        views.setProgressBar(R.id.widget_progress, Math.max(1, goal),
                Math.min(goal, learned), false);

        String streak;
        String sub;
        String action;
        int actionMode = 0;
        if (!onboarded) {
            streak = "📒 " + deck.words.size() + " 词";
            sub = "打开斩词，开始你的手写词库";
            action = "打开斩词";
        } else if (guest) {
            streak = "🛡️ 访客模式";
            sub = "未开启学习记录 · 还差 " + remaining + " 个词";
            action = "去学习";
            actionMode = remaining > 0 ? 1 : 2;
        } else {
            streak = store.currentStreak() > 0
                    ? "🔥 连续 " + store.currentStreak() + " 天"
                    : "🔥 今天开始打卡";
            if (remaining > 0) {
                sub = "还差 " + remaining + " 个词" + (due > 0 ? " · 待复习 " + due : "");
                action = "开始学习";
                actionMode = 1;
            } else if (due > 0) {
                sub = "今日目标已完成 · 待复习 " + due;
                action = "去复习";
                actionMode = 2;
            } else {
                sub = "今日目标已完成 · 明天见";
                action = "已达标";
            }
        }
        views.setTextViewText(R.id.widget_streak, streak);
        views.setTextViewText(R.id.widget_sub, sub);
        views.setTextViewText(R.id.widget_action, action);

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
        views.setContentDescription(R.id.widget_root, "斩词今日学习进度，点击打开应用");
        return views;
    }
}
