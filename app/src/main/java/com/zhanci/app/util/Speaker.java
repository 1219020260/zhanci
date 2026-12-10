package com.zhanci.app.util;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;
import android.widget.Toast;

import com.zhanci.app.App;
import com.zhanci.app.system.PronounceSession;

import java.net.URLEncoder;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 发音播放器：优先系统 TTS；开启「在线真人发音」时，对单个英文单词尝试
 * dictionaryapi.dev 的真人音频，失败/断网/短语自动回退 TTS。
 *
 * <p>播放行为按小米「Audio 接口使用规范」适配：
 * <ul>
 *     <li>每次朗读申请瞬态焦点 {@link AudioManager#AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK}，
 *     朗读结束 / 播报出错 / 页面销毁时 abandon。</li>
 *     <li>收到 AUDIOFOCUS_LOSS、LOSS_TRANSIENT 立即停止；CAN_DUCK 只把「本次朗读」调低到
 *     {@link #DUCK_VOLUME}，不动系统音量，也不修改用户的静音设置。</li>
 *     <li>静音模式（{@link AudioManager#RINGER_MODE_SILENT}）与通话中不强行出声。</li>
 *     <li>连续点击使用 {@link TextToSpeech#QUEUE_FLUSH}，不会排队叠加多段朗读。</li>
 * </ul>
 */
public class Speaker {

    private static final String TAG = "Speaker";
    private static final Pattern WORD = Pattern.compile("[A-Za-z][A-Za-z'-]*");
    /** 焦点被其他应用临时共享时，本次朗读的播放音量（仅作用于 TTS 的 KEY_PARAM_VOLUME）。 */
    private static final float DUCK_VOLUME = 0.3f;

    private final Context context;
    private final TextToSpeech tts;
    private final AudioFocus audioFocus;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean ready;
    private boolean failed;
    private String pending;
    private MediaPlayer player;
    private int requestId;
    private volatile boolean ducked;
    private boolean englishMissing;
    private boolean warnedUnavailable;
    private boolean warnedMissingEnglish;
    private boolean onlineStarted;
    private boolean warnedSilentAuto;

    /** TTS 播报结束/出错 → 释放焦点，避免焦点泄漏。 */
    private final UtteranceProgressListener progress = new UtteranceProgressListener() {
        @Override
        public void onStart(String utteranceId) {
        }

        @Override
        public void onDone(String utteranceId) {
            finishUtterance(utteranceId);
        }

        @Override
        public void onError(String utteranceId) {
            finishUtterance(utteranceId);
        }

        @Override
        public void onError(String utteranceId, int errorCode) {
            finishUtterance(utteranceId);
        }
    };

    public Speaker(Context context) {
        this.context = context.getApplicationContext();
        PronounceSession.get(this.context).attach(this);
        audioFocus = new AudioFocus(this.context, new AudioFocus.Listener() {
            @Override
            public void onFocusChange(int focusChange) {
                postFocusChange(focusChange);
            }
        });
        tts = new TextToSpeech(this.context, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS) {
                    failed = true;
                    return;
                }
                try {
                    int result = tts.setLanguage(Locale.US);
                    if (result == TextToSpeech.LANG_MISSING_DATA
                            || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        result = tts.setLanguage(Locale.UK);
                    }
                    if (result == TextToSpeech.LANG_MISSING_DATA
                            || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(Locale.getDefault());
                    }
                    tts.setSpeechRate(0.88f);
                    tts.setPitch(1.0f);
                    tts.setOnUtteranceProgressListener(progress);
                    ready = true;
                    if (pending != null) {
                        speak(pending);
                        pending = null;
                    }
                } catch (Exception e) {
                    failed = true;
                }
            }
        });
    }

    public void speak(String text) {
        speak(text, false);
    }

    /**
     * 朗读文本。
     *
     * @param userTap 是否为「用户主动点击发音按钮」触发。按产品现状，自动发音与点击发音
     *                都通过无参 {@link #speak(String)} 调用，故静音模式下统一不出声；
     *                若产品确认「自动发音已开启 + 用户主动点击」需在静音下出声，
     *                由 UI 层传入 true（本类不擅自改变现有语义）。
     */
    public void speak(String text, boolean userTap) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        final int id = ++requestId;
        ducked = false;
        stopPlayback();
        if (!canPlay(userTap)) {
            return;
        }
        if (!audioFocus.request()) {
            Log.i(TAG, "skip speaking: audio focus unavailable");
            return;
        }
        boolean online = onlineEnabled();
        boolean net = hasNetwork();
        // 同步到系统播控中心（单词发音可在耳机 / 播控中心继续上一词 / 下一词）
        PronounceSession.get(context).onSpeak(text.trim());
        if (online && net && WORD.matcher(text.trim()).matches()) {
            playOnline(onlineUrl(text.trim()), text.trim(), id);
        } else {
            speakTts(text);
        }
    }

    /** 静音模式 / 通话中 / 有其他应用占用时不出声；不修改系统音量与静音状态。 */
    private boolean canPlay(boolean userTap) {
        if (AudioFocus.isInCall(context)) {
            Log.i(TAG, "skip speaking: in call");
            return false;
        }
        if (AudioFocus.isSilent(context) && !userTap) {
            // 自动朗读尊重静音；用户主动点喇叭仍然出声，便于确认发音是否正常。
            Log.i(TAG, "skip speaking: ringer silent (auto)");
            warnSilentAuto();
            return false;
        }
        return true;
    }

    private boolean autoSpeakEnabled() {
        try {
            return App.get(context).store().autoSpeak();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean onlineEnabled() {
        try {
            return App.get(context).store().onlineSpeak()
                    && !App.get(context).store().isGuest();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean hasNetwork() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) {
                return true;
            }
            if (Build.VERSION.SDK_INT >= 23) {
                android.net.Network network = cm.getActiveNetwork();
                if (network == null) {
                    return false;
                }
                NetworkCapabilities caps = cm.getNetworkCapabilities(network);
                return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            }
            return true;
        } catch (Throwable ignored) {
            return true;
        }
    }

    private String onlineUrl(String word) {
        try {
            return "https://dict.youdao.com/dictvoice?audio="
                    + URLEncoder.encode(word, "UTF-8") + "&type=2";
        } catch (Exception e) {
            return "https://dict.youdao.com/dictvoice?audio=" + word + "&type=2";
        }
    }

    private void playOnline(String audioUrl, final String word, final int id) {
        try {
            releasePlayer();
            onlineStarted = false;
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            player.setDataSource(audioUrl);
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    if (id != requestId) {
                        releasePlayer();
                        return;
                    }
                    if (ducked) {
                        try {
                            mp.setVolume(DUCK_VOLUME, DUCK_VOLUME);
                        } catch (Throwable ignored) {
                        }
                    }
                    onlineStarted = true;
                    mp.start();
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    releasePlayer();
                    if (id == requestId) {
                        audioFocus.abandon();
                        PronounceSession.get(context).onFinished();
                    }
                }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    releasePlayer();
                    if (id == requestId) {
                        speakTts(word);
                    }
                    return true;
                }
            });
            player.prepareAsync();
            main.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (id == requestId && player != null && !onlineStarted) {
                        releasePlayer();
                        speakTts(word);
                    }
                }
            }, 6000);
        } catch (Throwable e) {
            releasePlayer();
            speakTts(word);
        }
    }

    private void speakTts(String text) {
        if (text == null || text.isEmpty()) {
            audioFocus.abandon();
            return;
        }
        if (failed) {
            audioFocus.abandon();
            warnUnavailable();
            return;
        }
        if (!ready) {
            pending = text;
            main.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!ready) {
                        failed = true;
                        warnUnavailable();
                        audioFocus.abandon();
                    }
                }
            }, 4000);
            return;
        }
        if (englishMissing) {
            warnMissingEnglish();
        }
        try {
            Bundle params = new Bundle();
            params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, ducked ? DUCK_VOLUME : 1.0f);
            int result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, String.valueOf(requestId));
            if (result == TextToSpeech.ERROR) {
                warnUnavailable();
                audioFocus.abandon();
            }
        } catch (Exception ignored) {
            warnUnavailable();
            audioFocus.abandon();
        }
    }

    private boolean mediaVolumeZero() {
        try {
            AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            return am != null && am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void warnSilentAuto() {
        if (warnedSilentAuto) {
            return;
        }
        warnedSilentAuto = true;
        main.post(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(context, "当前为静音模式，自动朗读已暂停；点喇叭可手动发音", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void warnUnavailable() {
        if (warnedUnavailable) {
            return;
        }
        warnedUnavailable = true;
        main.post(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(context, "系统语音不可用：请到「我的 → 发音设置」检查语音引擎，或开启在线真人发音", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void warnMissingEnglish() {
        if (warnedMissingEnglish) {
            return;
        }
        warnedMissingEnglish = true;
        main.post(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(context, "系统缺少英文语音：请在文字转语音设置中安装英文语音，或开启在线真人发音", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void finishUtterance(String utteranceId) {
        final int id;
        try {
            id = Integer.parseInt(utteranceId);
        } catch (Exception e) {
            return;
        }
        main.post(new Runnable() {
            @Override
            public void run() {
                if (id == requestId && player == null) {
                    audioFocus.abandon();
                    PronounceSession.get(context).onFinished();
                }
            }
        });
    }

    private void postFocusChange(final int change) {
        main.post(new Runnable() {
            @Override
            public void run() {
                handleFocusChange(change);
            }
        });
    }

    private void handleFocusChange(int change) {
        if (change == AudioManager.AUDIOFOCUS_LOSS) {
            // 长时间失去焦点：停止并立即放弃，绝不强行恢复播放或其他应用的静音状态。
            Log.i(TAG, "focus LOSS: stop and abandon");
            ducked = false;
            stopPlayback();
            audioFocus.abandon();
        } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            // 通话等临时占用：停止本次朗读，焦点恢复后由用户再次触发时才重新申请。
            Log.i(TAG, "focus LOSS_TRANSIENT: stop and abandon");
            ducked = false;
            stopPlayback();
            // 放弃这次瞬态申请，等用户再次点击时重新申请，避免通话期间一直挂着焦点。
            audioFocus.abandon();
        } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            duck();
        } else if (change == AudioManager.AUDIOFOCUS_GAIN) {
            unduck();
        }
    }

    private void duck() {
        ducked = true;
        if (player != null) {
            try {
                player.setVolume(DUCK_VOLUME, DUCK_VOLUME);
            } catch (Throwable ignored) {
            }
        }
    }

    private void unduck() {
        if (!ducked) {
            return;
        }
        ducked = false;
        if (player != null) {
            try {
                player.setVolume(1f, 1f);
            } catch (Throwable ignored) {
            }
        }
    }

    private void stopPlayback() {
        releasePlayer();
        try {
            if (tts != null) {
                tts.stop();
            }
        } catch (Exception ignored) {
        }
    }

    private void releasePlayer() {
        if (player == null) {
            return;
        }
        try {
            player.reset();
        } catch (Exception ignored) {
        }
        try {
            player.release();
        } catch (Exception ignored) {
        }
        player = null;
    }

    public boolean isFailed() {
        return failed;
    }

    /** 播控中心暂停：停止当前朗读并放弃焦点（不改变用户系统音量/静音状态）。 */
    public void stopSpeak() {
        requestId++;
        ducked = false;
        stopPlayback();
        audioFocus.abandon();
        PronounceSession.get(context).onFinished();
    }

    /** Activity 销毁 / 释放 TTS 时必须调用：停止播放并放弃音频焦点。 */
    public void shutdown() {
        requestId++;
        ducked = false;
        stopPlayback();
        audioFocus.abandon();
        PronounceSession.get(context).detach(this);
        try {
            tts.shutdown();
        } catch (Exception ignored) {
        }
    }
}
