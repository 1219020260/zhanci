package com.zhanci.app.system;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import com.zhanci.app.App;

/**
 * ITGSA/OPPO 公平运行内存适配：
 * TRIM 时释放可回收资源；KILL 前把学习数据落盘。
 * 广播 action: itgsa.intent.action.TRIM / itgsa.intent.action.KILL
 *
 * <p>安全取舍（审计 M-1）：本 Receiver 对外导出，但目前没有可验证发送方身份的可靠手段。
 * minSdk 23 覆盖的 API 23-33 没有 getSentFromUid()/getSentFromPackage()（API 34+ 才有），
 * 也不能在未经真机验证时假定 OEM 发送方 UID 为 Process.SYSTEM_UID。intent 里的
 * callback IBinder 完全由调用方提供，对它执行 transact()/reply() 会形成 confused-deputy
 * 通道：第三方可把自己持有的系统服务 Binder 塞进来，使调用以本应用 UID 发生，同时
 * reply 也意味着解析对方的不可信 Parcel。因此这里不再对 common.callback 做任何
 * Binder 调用——无法确认是系统发送方时宁可不回调；落盘价值由 KILL 时的
 * store.flush() 保留。将来若通过签名级权限 / 发送方 UID、包名校验确认是系统广播，
 * 可再安全地恢复回调（回调实现当前已移除，需要重新实现）。
 */
public class MemoryReceiver extends BroadcastReceiver {

    private static final String TAG = "MemoryReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        Bundle extras = intent.getExtras();
        Bundle common = extras == null ? null : extras.getBundle("common");
        String action = common == null ? null : common.getString("action");

        try {
            if ("kill".equalsIgnoreCase(action)
                    || (intent.getAction() != null && intent.getAction().contains("KILL"))) {
                // 学习数据在每次操作后已落盘；这里再同步 flush 一次，保证查杀前状态完整。
                App.get(context).store().flush();
            }
            // TRIM：当前 App 不持有图片/大对象缓存，不必主动 GC。
            // 安全：不向调用方回传结果，原因见类注释（审计 M-1）。
        } catch (Throwable e) {
            Log.w(TAG, "memory handling failed", e);
        }
    }
}
