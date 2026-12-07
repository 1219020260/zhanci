package com.zhanci.app.util;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/**
 * 适配手机线性震动马达：优先使用系统预置的 click / heavy-click 效果，
 * 使 OPPO 等线性马达机型的反馈更自然；旧机型降级为短震动。
 */
public final class Haptics {

    private static boolean enabled = true;
    private static Vibrator vibrator;

    private Haptics() {
    }

    public static void init(Context context) {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager manager = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = manager == null ? null : manager.getDefaultVibrator();
            } else {
                vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
        } catch (Exception ignored) {
            vibrator = null;
        }
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void tick() {
        if (!enabled) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            play(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK));
        } else if (Build.VERSION.SDK_INT >= 26) {
            play(VibrationEffect.createOneShot(10L, 90));
        } else {
            playLegacy(10L);
        }
    }

    public static void confirm() {
        if (!enabled) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            play(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK));
        } else if (Build.VERSION.SDK_INT >= 26) {
            play(VibrationEffect.createOneShot(22L, 160));
        } else {
            playLegacy(22L);
        }
    }

    public static void error() {
        if (!enabled) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            play(VibrationEffect.createWaveform(new long[]{0L, 26L, 42L, 55L},
                    new int[]{0, 180, 0, 255}, -1));
        } else {
            playLegacy(65L);
        }
    }

    private static void play(VibrationEffect effect) {
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        try {
            vibrator.vibrate(effect);
        } catch (Exception ignored) {
        }
    }

    private static void playLegacy(long millis) {
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        try {
            vibrator.vibrate(millis);
        } catch (Exception ignored) {
        }
    }
}
