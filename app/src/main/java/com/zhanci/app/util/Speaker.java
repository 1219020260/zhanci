package com.zhanci.app.util;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.util.Log;

import com.zhanci.app.App;

import java.net.URLEncoder;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 发音播放器：优先系统 TTS；开启「在线真人发音」时，对单个英文单词尝试
 * dictionaryapi.dev 的真人音频，失败/断网/短语自动回退 TTS。
 */
public class Speaker {

    private static final String TAG = "Speaker";
    private static final Pattern WORD = Pattern.compile("[A-Za-z][A-Za-z'-]*");

    private final Context context;
    private final TextToSpeech tts;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean ready;
    private boolean failed;
    private String pending;
    private MediaPlayer player;
    private int requestId;

    public Speaker(Context context) {
        this.context = context.getApplicationContext();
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
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        final int id = ++requestId;
        stopPlayback();
        boolean online = onlineEnabled();
        boolean net = hasNetwork();
        Log.i(TAG, "speak=" + text + " online=" + online + " net=" + net);
        if (online && net && WORD.matcher(text.trim()).matches()) {
            playOnline(onlineUrl(text.trim()), text.trim(), id);
        } else {
            speakTts(text);
        }
    }

    private boolean onlineEnabled() {
        try {
            return App.get(context).store().onlineSpeak();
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
        Log.i(TAG, "online audio: " + audioUrl);
        try {
            releasePlayer();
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
                    mp.start();
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    releasePlayer();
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
        } catch (Throwable e) {
            releasePlayer();
            speakTts(word);
        }
    }

    private void speakTts(String text) {
        if (text == null || text.isEmpty() || failed) {
            return;
        }
        if (!ready) {
            pending = text;
            return;
        }
        try {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ciya");
        } catch (Exception ignored) {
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

    public void shutdown() {
        requestId++;
        releasePlayer();
        try {
            tts.stop();
            tts.shutdown();
        } catch (Exception ignored) {
        }
    }
}