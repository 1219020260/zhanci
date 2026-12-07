package com.zhanci.app.system;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.model.Deck;
import com.zhanci.app.model.Word;
import com.zhanci.app.ui.MainActivity;
import com.zhanci.app.util.Speaker;

import java.util.ArrayList;
import java.util.List;

/**
 * 单词发音的系统媒体会话（Level 1「媒体播放控制」）。
 *
 * 让单词朗读出现在系统播控中心 / 蓝牙耳机 / 智能设备上：可播放、暂停、上一词、下一词。
 * 用系统自带 android.media.session.MediaSession + Notification.MediaStyle，
 * 不依赖 AndroidX，也不依赖厂商私有 SDK；小米妙播等深度能力需要在系统侧识别
 * 标准 MediaSession，应用侧不再额外接 SDK。
 */
public final class PronounceSession {

    public static final String ACTION = "com.zhanci.app.action.MEDIA";
    public static final String EXTRA_CMD = "cmd";
    public static final String CMD_PLAY = "play";
    public static final String CMD_PAUSE = "pause";
    public static final String CMD_NEXT = "next";
    public static final String CMD_PREV = "prev";
    public static final String CMD_STOP = "stop";

    private static final String CHANNEL_ID = "word_audio";
    private static final int NOTIFICATION_ID = 22001;
    private static final String SESSION_TAG = "WordSproutPronounce";

    private static PronounceSession instance;

    public static synchronized PronounceSession get(Context context) {
        if (instance == null) {
            instance = new PronounceSession(context.getApplicationContext());
        }
        return instance;
    }

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<String> queue = new ArrayList<>();
    private MediaSession session;
    private Speaker bridge;
    private String current = "";
    private String queueDeckId = "";
    private int index = -1;
    private boolean playing;

    private PronounceSession(Context context) {
        this.context = context;
    }

    public void attach(Speaker speaker) {
        bridge = speaker;
    }

    public void detach(Speaker speaker) {
        if (bridge == speaker) {
            bridge = null;
        }
    }

    /** 每次朗读时同步到播控中心。 */
    public void onSpeak(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        ensureSession();
        loadQueue();
        current = text;
        int found = queue.indexOf(text);
        if (found >= 0) {
            index = found;
        }
        playing = true;
        publish();
    }

    public void onFinished() {
        playing = false;
        publish();
    }

    public void handleCommand(String cmd) {
        if (cmd == null) {
            return;
        }
        if (CMD_PLAY.equals(cmd)) {
            play();
        } else if (CMD_PAUSE.equals(cmd)) {
            pause();
        } else if (CMD_NEXT.equals(cmd)) {
            step(1);
        } else if (CMD_PREV.equals(cmd)) {
            step(-1);
        } else if (CMD_STOP.equals(cmd)) {
            stop();
        }
    }

    private void ensureSession() {
        if (session != null) {
            return;
        }
        try {
            session = new MediaSession(context, SESSION_TAG);
            session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                    | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
            session.setCallback(new MediaSession.Callback() {
                @Override
                public void onPlay() {
                    play();
                }

                @Override
                public void onPause() {
                    pause();
                }

                @Override
                public void onStop() {
                    stop();
                }

                @Override
                public void onSkipToNext() {
                    step(1);
                }

                @Override
                public void onSkipToPrevious() {
                    step(-1);
                }
            }, main);
            session.setActive(true);
        } catch (Throwable ignored) {
            session = null;
        }
    }

    private void loadQueue() {
        try {
            Deck deck = App.get(context).deck();
            if (deck == null) {
                return;
            }
            String deckId = deck.id == null ? "" : deck.id;
            // 切换词书后重建队列，避免播控「下一词」还在旧词书里打转
            if (deckId.equals(queueDeckId) && !queue.isEmpty()) {
                return;
            }
            queueDeckId = deckId;
            queue.clear();
            index = -1;
            for (Word word : deck.words) {
                if (word.term != null && !word.term.isEmpty()) {
                    queue.add(word.term);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Activity 的 Speaker 已销毁时，用应用级 Speaker 兜底，保证播控仍能发声。 */
    private Speaker speakerOrFallback() {
        if (bridge == null) {
            try {
                bridge = new Speaker(context);
            } catch (Throwable ignored) {
                return null;
            }
        }
        return bridge;
    }

    private void play() {
        if (current.isEmpty()) {
            step(1);
            return;
        }
        playing = true;
        publish();
        Speaker speaker = speakerOrFallback();
        if (speaker != null) {
            speaker.speak(current, true);
        }
    }

    private void pause() {
        playing = false;
        if (bridge != null) {
            bridge.stopSpeak();
        }
        publish();
    }

    private void stop() {
        playing = false;
        current = "";
        if (bridge != null) {
            bridge.stopSpeak();
        }
        cancelNotification();
        if (session != null) {
            try {
                session.setActive(false);
            } catch (Throwable ignored) {
            }
        }
    }

    private void step(int delta) {
        loadQueue();
        if (queue.isEmpty()) {
            return;
        }
        index = (index + delta + queue.size()) % queue.size();
        current = queue.get(index);
        playing = true;
        publish();
        Speaker speaker = speakerOrFallback();
        if (speaker != null) {
            speaker.speak(current, true);
        }
    }

    private void publish() {
        publishState();
        publishNotification();
    }

    private void publishState() {
        if (session == null) {
            return;
        }
        try {
            long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_STOP
                    | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS;
            PlaybackState.Builder builder = new PlaybackState.Builder()
                    .setActions(actions)
                    .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                            PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f);
            session.setPlaybackState(builder.build());
            if (!current.isEmpty()) {
                MediaMetadata.Builder meta = new MediaMetadata.Builder()
                        .putString(MediaMetadata.METADATA_KEY_TITLE, current)
                        .putString(MediaMetadata.METADATA_KEY_ARTIST, "词芽 · 单词发音")
                        .putString(MediaMetadata.METADATA_KEY_ALBUM, "WordSprout");
                session.setMetadata(meta.build());
            }
        } catch (Throwable ignored) {
        }
    }

    private void publishNotification() {
        if (!hasNotificationPermission()) {
            return;
        }
        try {
            ensureChannel();
            Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(context, CHANNEL_ID)
                    : new Notification.Builder(context);
            Intent open = new Intent(context, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent content = PendingIntent.getActivity(context, 0, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            builder.setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(current)
                    .setContentText("词芽 · 单词发音")
                    .setContentIntent(content)
                    .setOngoing(playing)
                    .setShowWhen(false)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setColor(Color.TRANSPARENT)
                    .addAction(R.drawable.ic_back, "上一词", command(CMD_PREV))
                    .addAction(playing ? R.drawable.ic_refresh : R.drawable.ic_sound,
                            playing ? "暂停" : "播放", command(playing ? CMD_PAUSE : CMD_PLAY))
                    .addAction(R.drawable.ic_chevron_right, "下一词", command(CMD_NEXT));
            if (Build.VERSION.SDK_INT >= 21 && session != null) {
                builder.setStyle(new Notification.MediaStyle()
                        .setMediaSession(session.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2));
            }
            NotificationManager manager = (NotificationManager)
                    context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.notify(NOTIFICATION_ID, builder.build());
            }
        } catch (Throwable ignored) {
        }
    }

    private PendingIntent command(String cmd) {
        Intent intent = new Intent(context, MediaActionReceiver.class);
        intent.setAction(ACTION);
        intent.putExtra(EXTRA_CMD, cmd);
        return PendingIntent.getBroadcast(context, cmd.hashCode() & 0xFFFF, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void cancelNotification() {
        try {
            NotificationManager manager = (NotificationManager)
                    context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.cancel(NOTIFICATION_ID);
            }
        } catch (Throwable ignored) {
        }
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                "单词发音", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("在播控中心控制单词朗读");
        channel.setShowBadge(false);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        manager.createNotificationChannel(channel);
    }

    private boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) {
            return true;
        }
        try {
            return context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
        } catch (Throwable ignored) {
            return true;
        }
    }
}
