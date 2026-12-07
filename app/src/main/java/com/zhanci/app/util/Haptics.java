package com.zhanci.app.util;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;
import android.util.Log;

/**
 * 线性马达触觉反馈（适配小米 HyperOS / MIUI，参考 MiHaptic 的 Transient / Continuous 划分）。
 *
 * <p>设计要点：
 * <ul>
 *     <li>点击类反馈用 Transient（短脉冲，{@link VibrationEffect#createOneShot} 或系统预置效果），
 *     不制造 Continuous 的长震动；</li>
 *     <li>振幅上限刻意低于默认最大值（不超过 170/255），避免「刺手」，触觉只做辅助确认；</li>
 *     <li>发声前先判断 {@link Vibrator#hasVibrator()} 与系统「触感反馈」开关
 *     （{@link Settings.System#HAPTIC_FEEDBACK_ENABLED}），读取失败按开启处理；</li>
 *     <li>触觉不是唯一反馈：界面本身已有文字/颜色提示，震动只做叠加。</li>
 * </ul>
 */
public final class Haptics {

    private static final String TAG = "Haptics";

    /** 振幅上限（0-255），刻意低于 255，避免长行程马达「刺手」。 */
    private static final int AMP_TICK = 80;
    private static final int AMP_CONFIRM = 130;
    private static final int AMP_ERROR = 160;

    /** 系统触觉开关缓存时间，避免每次点击都读 Settings（跨进程 IO）。 */
    private static final long SETTINGS_TTL_MS = 2000L;

    private static boolean enabled = true;
    private static Context appContext;
    private static Vibrator vibrator;
    private static boolean inited;
    private static boolean hasVibrator;
    private static boolean amplitudeControl;
    private static boolean systemHapticEnabled = true;
    private static long systemHapticCheckedAt;

    private Haptics() {
    }

    public static void init(Context context) {
        try {
            appContext = context == null ? null : context.getApplicationContext();
        } catch (Throwable ignored) {
            appContext = null;
        }
        vibrator = null;
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager manager = (VibratorManager) context
                        .getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = manager == null ? null : manager.getDefaultVibrator();
            } else {
                vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
        } catch (Throwable e) {
            Log.w(TAG, "obtain vibrator failed", e);
            vibrator = null;
        }
        hasVibrator = false;
        amplitudeControl = false;
        if (vibrator != null) {
            try {
                hasVibrator = vibrator.hasVibrator();
            } catch (Throwable e) {
                Log.w(TAG, "check hasVibrator failed", e);
                hasVibrator = false;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                try {
                    amplitudeControl = vibrator.hasAmplitudeControl();
                } catch (Throwable ignored) {
                    amplitudeControl = false;
                }
            }
        }
        systemHapticCheckedAt = 0L;
        inited = true;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean isSupported() {
        refreshVibratorIfNeeded();
        return hasVibrator;
    }

    /** 轻触反馈：选词、翻页、键盘按键等。 */
    public static void tick() {
        if (!canPlay()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            play(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK));
        } else if (Build.VERSION.SDK_INT >= 26) {
            play(VibrationEffect.createOneShot(8L, AMP_TICK));
        } else {
            playLegacy(8L);
        }
    }

    /** 确认反馈：答对、切换成功。 */
    public static void confirm() {
        if (!canPlay()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            play(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK));
        } else if (Build.VERSION.SDK_INT >= 26) {
            play(VibrationEffect.createOneShot(18L, AMP_CONFIRM));
        } else {
            playLegacy(18L);
        }
    }

    /** 错误反馈：短促的双脉冲 Transient，总时长控制在 100ms 内。 */
    public static void error() {
        if (!canPlay()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            play(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK));
        } else if (Build.VERSION.SDK_INT >= 26) {
            if (amplitudeControl) {
                play(VibrationEffect.createWaveform(new long[]{0L, 16L, 50L, 16L},
                        new int[]{0, AMP_ERROR, 0, AMP_ERROR}, -1));
            } else {
                play(VibrationEffect.createWaveform(new long[]{0L, 16L, 50L, 16L}, -1));
            }
        } else {
            playLegacy(45L);
        }
    }

    private static boolean canPlay() {
        if (!enabled) {
            return false;
        }
        refreshVibratorIfNeeded();
        if (!hasVibrator || vibrator == null) {
            return false;
        }
        return isSystemHapticEnabled();
    }

    private static void refreshVibratorIfNeeded() {
        if (vibrator == null && !inited && appContext != null) {
            init(appContext);
        }
    }

    /** 系统「触感反馈 / 振动」总开关；读取失败按开启处理（不因异常吞掉反馈）。 */
    private static boolean isSystemHapticEnabled() {
        long now = System.currentTimeMillis();
        if (now - systemHapticCheckedAt < SETTINGS_TTL_MS) {
            return systemHapticEnabled;
        }
        systemHapticCheckedAt = now;
        if (appContext == null) {
            systemHapticEnabled = true;
            return true;
        }
        try {
            systemHapticEnabled = Settings.System.getInt(appContext.getContentResolver(),
                    Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0;
        } catch (Throwable e) {
            // 部分机型/WorkProfile 下可能无读权限或字段缺失，忽略即可。
            systemHapticEnabled = true;
        }
        return systemHapticEnabled;
    }

    private static void play(VibrationEffect effect) {
        if (vibrator == null) {
            return;
        }
        try {
            vibrator.vibrate(effect);
        } catch (Throwable e) {
            Log.w(TAG, "vibrate failed", e);
        }
    }

    private static void playLegacy(long millis) {
        if (vibrator == null) {
            return;
        }
        try {
            vibrator.vibrate(millis);
        } catch (Throwable e) {
            Log.w(TAG, "vibrate(legacy) failed", e);
        }
    }
}
