package com.zhanci.app.util;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Build;
import android.util.Log;

/**
 * 音频焦点与系统音频状态工具（小米 HyperOS / MIUI 音频接口规范适配）。
 *
 * <p>要点：
 * <ul>
 *     <li>朗读只申请「瞬态」焦点 {@link AudioManager#AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK}，
 *     结束/出错/页面销毁时立即放弃，避免长期占用导致其他应用（音乐、通话）被打断。</li>
 *     <li>静音/震动判断统一用 {@link AudioManager#getRingerMode()}，不使用
 *     {@code getStreamVolume()}（官方文档指出静音时该值恒为 0，无法区分「音量小」与「被静音」）。</li>
 *     <li>不调用 {@code setStreamVolume} / {@code setSpeakerphoneOn} / {@code setMode}，
 *     不改变用户静音状态与系统音量。</li>
 * </ul>
 */
public final class AudioFocus {

    private static final String TAG = "AudioFocus";

    /** 焦点变化回调，注意可能不在主线程。 */
    public interface Listener {
        void onFocusChange(int focusChange);
    }

    private final AudioManager am;
    private final Listener listener;
    private final AudioManager.OnAudioFocusChangeListener changeListener;
    /** API 26+ 的 AudioFocusRequest，低版本恒为 null（用老接口）。 */
    private final Object request;
    private boolean held;

    public AudioFocus(Context context, Listener listener) {
        Context app = context.getApplicationContext();
        this.am = (AudioManager) (app == null ? null : app.getSystemService(Context.AUDIO_SERVICE));
        this.listener = listener;
        this.changeListener = new AudioManager.OnAudioFocusChangeListener() {
            @Override
            public void onAudioFocusChange(int focusChange) {
                Listener target = AudioFocus.this.listener;
                if (target != null) {
                    target.onFocusChange(focusChange);
                }
            }
        };
        this.request = (am != null && Build.VERSION.SDK_INT >= 26)
                ? Api26.create(changeListener) : null;
    }

    /**
     * 申请瞬态音频焦点（允许对方继续以低音量播放）。
     *
     * @return 是否真正获得焦点；未获得时调用方应放弃本次发声。
     */
    public boolean request() {
        if (am == null) {
            return false;
        }
        if (held) {
            return true;
        }
        int result = AudioManager.AUDIOFOCUS_REQUEST_FAILED;
        try {
            if (Build.VERSION.SDK_INT >= 26 && request != null) {
                result = Api26.request(am, request);
            } else {
                result = am.requestAudioFocus(changeListener, AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK);
            }
        } catch (Throwable e) {
            Log.w(TAG, "requestAudioFocus failed", e);
        }
        held = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        if (!held) {
            Log.i(TAG, "audio focus not granted: " + result);
        }
        return held;
    }

    /** 放弃焦点；可重复调用，不抛异常。 */
    public void abandon() {
        boolean wasHeld = held;
        held = false;
        if (am == null) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 26 && request != null) {
                Api26.abandon(am, request);
            } else {
                am.abandonAudioFocus(changeListener);
            }
        } catch (Throwable e) {
            Log.w(TAG, "abandonAudioFocus failed, held=" + wasHeld, e);
        }
    }

    public boolean isHeld() {
        return held;
    }

    // ---------------- 系统音频状态（只读） ----------------

    public static int ringerMode(Context context) {
        try {
            AudioManager manager = audioManager(context);
            return manager == null ? AudioManager.RINGER_MODE_NORMAL : manager.getRingerMode();
        } catch (Throwable ignored) {
            return AudioManager.RINGER_MODE_NORMAL;
        }
    }

    /** 静音模式：按官方建议此时不要强行出声。 */
    public static boolean isSilent(Context context) {
        return ringerMode(context) == AudioManager.RINGER_MODE_SILENT;
    }

    /** 仅震动模式：系统仍允许媒体音量，本应用不额外限制。 */
    public static boolean isVibrateOnly(Context context) {
        return ringerMode(context) == AudioManager.RINGER_MODE_VIBRATE;
    }

    /**
     * 是否处于通话音频路由（来电/通话中）。通话期间让路：不朗读。
     * 只读取 {@link AudioManager#getMode()}，不需要 READ_PHONE_STATE 权限。
     */
    public static boolean isInCall(Context context) {
        try {
            AudioManager manager = audioManager(context);
            if (manager == null) {
                return false;
            }
            int mode = manager.getMode();
            return mode == AudioManager.MODE_IN_CALL
                    || mode == AudioManager.MODE_IN_COMMUNICATION
                    || mode == AudioManager.MODE_RINGTONE;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static AudioManager audioManager(Context context) {
        if (context == null) {
            return null;
        }
        return (AudioManager) context.getApplicationContext()
                .getSystemService(Context.AUDIO_SERVICE);
    }

    /** 隔离 API 26 才存在的类型，避免低版本机型类校验问题。 */
    private static final class Api26 {

        static Object create(AudioManager.OnAudioFocusChangeListener changeListener) {
            try {
                AudioAttributes attributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build();
                return new AudioFocusRequest.Builder(
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                        .setAudioAttributes(attributes)
                        .setAcceptsDelayedFocusGain(false)
                        .setWillPauseWhenDucked(false)
                        .setOnAudioFocusChangeListener(changeListener)
                        .build();
            } catch (Throwable e) {
                Log.w(TAG, "build AudioFocusRequest failed", e);
                return null;
            }
        }

        static int request(AudioManager am, Object req) {
            return am.requestAudioFocus((AudioFocusRequest) req);
        }

        static int abandon(AudioManager am, Object req) {
            return am.abandonAudioFocusRequest((AudioFocusRequest) req);
        }
    }
}
