package com.zhanci.app.system;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 播控中心 / 蓝牙耳机 / 通知按钮的媒体指令入口。 */
public class MediaActionReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        String cmd = intent.getStringExtra(PronounceSession.EXTRA_CMD);
        PronounceSession.get(context).handleCommand(cmd);
    }
}
