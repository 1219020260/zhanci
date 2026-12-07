package com.zhanci.app.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        // 先发通知、再排下一次闹钟；两步都必须执行到——若发通知异常而中断，
        // 每日提醒链会彻底断掉（Android 12+ 广播未捕获异常还会直接崩溃）。
        try {
            ReminderScheduler.showNotification(context);
        } catch (Exception ignored) {
        }
        try {
            ReminderScheduler.schedule(context);
        } catch (Exception ignored) {
        }
    }
}
