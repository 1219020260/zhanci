package com.zhanci.app.util;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

public class Speaker {

    private final TextToSpeech tts;
    private boolean ready;
    private boolean failed;
    private String pending;

    public Speaker(Context context) {
        tts = new TextToSpeech(context.getApplicationContext(), new TextToSpeech.OnInitListener() {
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
        if (text == null || text.isEmpty() || failed) {
            return;
        }
        if (!ready) {
            pending = text;
            return;
        }
        try {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "zhanci");
        } catch (Exception ignored) {
        }
    }

    public boolean isFailed() {
        return failed;
    }

    public void shutdown() {
        try {
            tts.stop();
            tts.shutdown();
        } catch (Exception ignored) {
        }
    }
}
