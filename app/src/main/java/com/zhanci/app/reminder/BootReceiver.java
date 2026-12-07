package com.zhanci.app.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        // 该 Receiver 在 Manifest 中 exported=true（系统广播必须），因此只认系统开机 / 覆盖安装广播，
        // 其他来源的 Intent 一律忽略。
        String action = intent == null ? null : intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }
        try {
            ReminderScheduler.schedule(context);
        } catch (Exception ignored) {
        }
    }
}
