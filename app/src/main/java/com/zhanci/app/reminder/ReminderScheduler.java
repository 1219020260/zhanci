package com.zhanci.app.reminder;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.ui.MainActivity;
import com.zhanci.app.util.Ui;

import java.util.Calendar;

public final class ReminderScheduler {

    public static final String ACTION_REMIND = "com.zhanci.app.action.STUDY_REMIND";

    /**
     * 通知通道 id。通道创建后名称/description/importance/声音等属性由系统固化，应用侧无法修改；
     * 若确需变更这些属性，必须升级为 "study_reminder_v2" 并用 deleteNotificationChannel 清理旧通道
     * （会丢弃用户在设置页对旧通道的个性化配置，故仅在必要时做）。当前属性稳定，保持原 id。
     */
    public static final String CHANNEL_ID = "study_reminder";
    private static final int REQUEST_CODE = 21001;
    private static final int CONTENT_REQUEST_CODE = 31001;
    /** 固定通知 id：每天复用同一条通知，避免通知栏堆积。 */
    private static final int NOTIFICATION_ID = 21001;

    private ReminderScheduler() {
    }

    public static void schedule(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        PendingIntent pending = pendingIntent(context);
        alarmManager.cancel(pending);
        Store store = App.get(context).store();
        if (!store.onboarded() || store.isGuest() || !store.reminderEnabled()) {
            return;
        }
        long triggerAt = nextTriggerMillis(store.reminderHour(), store.reminderMinute());
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            }
        } catch (Exception ignored) {
        }
    }

    public static long nextTriggerMillis(int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        if (calendar.getTimeInMillis() <= System.currentTimeMillis() + 1000L) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }
        return calendar.getTimeInMillis();
    }

    private static PendingIntent pendingIntent(Context context) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_REMIND);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags);
    }

    public static void showNotification(Context context) {
        Store store = App.get(context).store();
        Deck deck = App.get(context).deck();
        if (!store.onboarded() || store.isGuest() || !store.reminderEnabled()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        int goal = store.goal();
        int learned = store.learnedToday();
        int due = store.dueCount(deck);
        int remaining = Math.max(0, goal - learned);
        if (remaining == 0 && due == 0) {
            return;
        }
        ensureChannel(context);
        // 点击通知回到 App：SINGLE_TOP 避免 CLEAR_TOP 后重建首页
        Intent open = new Intent(context, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent contentIntent = PendingIntent.getActivity(context, CONTENT_REQUEST_CODE, open, flags);

        // 小米《通知小图标适配规范》：必须 setSmallIcon 且为单色透明小图标；标题固定短文案避免抖动；
        // 正文一行（BigText 供展开）；不使用自定义 RemoteViews，走原生通知样式。
        String title = context.getString(R.string.reminder_notification_title);
        String text;
        if (remaining > 0 && due > 0) {
            text = context.getString(R.string.reminder_body_both, remaining, due);
        } else if (remaining > 0) {
            text = context.getString(R.string.reminder_body_new, remaining);
        } else {
            text = context.getString(R.string.reminder_body_review, due);
        }

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
        }
        builder.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                // 提醒类内容不含隐私，锁屏可明文展示，避免被折叠成「已隐藏」
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true);
        if (Build.VERSION.SDK_INT >= 21) {
            builder.setColor(Ui.color(context, R.color.brand));
        }
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            try {
                manager.notify(NOTIFICATION_ID, builder.build());
            } catch (Exception ignored) {
                // 个别 ROM 在通道被禁用/权限被撤销时可能抛异常，静默忽略，不影响提醒重排
            }
        }
    }

    private static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(context.getString(R.string.reminder_channel_desc));
        // DEFAULT 不触发横幅（heads-up），仅出通知栏 + 提示音，符合「每日学习提醒」强度
        channel.enableVibration(true);
        channel.setShowBadge(true);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        manager.createNotificationChannel(channel);
    }
}