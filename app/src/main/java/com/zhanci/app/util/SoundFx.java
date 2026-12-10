package com.zhanci.app.util;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import com.zhanci.app.R;

/** 答对/答错的空灵提示音；音量跟随媒体音量，不使用铃声模式判断。 */
public final class SoundFx {

    private static SoundPool pool;
    private static int correctId;
    private static int wrongId;
    private static boolean enabled = true;

    private SoundFx() {
    }

    public static synchronized void init(Context context) {
        if (pool != null) {
            return;
        }
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attrs).build();
        try {
            correctId = pool.load(context.getApplicationContext(), R.raw.answer_correct, 1);
            wrongId = pool.load(context.getApplicationContext(), R.raw.answer_wrong, 1);
        } catch (Throwable ignored) {
            pool = null;
        }
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static void correct() {
        play(correctId, 0.72f);
    }

    public static void wrong() {
        play(wrongId, 0.64f);
    }

    private static void play(int id, float volume) {
        if (!enabled || pool == null || id == 0) {
            return;
        }
        try {
            pool.play(id, volume, volume, 1, 0, 1f);
        } catch (Throwable ignored) {
        }
    }
}
