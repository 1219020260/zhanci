package com.zhanci.app.ui;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Rational;
import android.view.View;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.model.Word;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.WindowSize;

import java.util.ArrayList;
import java.util.List;

/**
 * 单词浮窗（画中画，Level 1 独家体验）。
 *
 * 系统画中画里轮播待复习单词：做事时也能扫一眼；点击画面回到本页，
 * 再点「回到首页」退出。API 26 以下直接提示不支持，不影响主流程。
 */
public class WordPipActivity extends Activity {

    private static final long ROTATE_MS = 8000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Word> words = new ArrayList<>();
    private int index;
    private boolean inPip;
    private boolean pipRequested;

    private View rootView;
    private TextView tagView;
    private TextView termView;
    private TextView phoneticView;
    private TextView meaningView;
    private TextView hintView;
    private View exitView;

    private final Runnable rotate = new Runnable() {
        @Override
        public void run() {
            showNext();
            handler.postDelayed(this, ROTATE_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT < 26) {
            Ui.toast(this, getString(R.string.pip_unsupported));
            finish();
            return;
        }
        setContentView(R.layout.activity_word_pip);
        Ui.edgeToEdge(this);
        WindowSize.applyOrientation(this, getResources().getConfiguration());
        rootView = findViewById(R.id.pip_root);
        tagView = findViewById(R.id.pip_tag);
        termView = findViewById(R.id.pip_term);
        phoneticView = findViewById(R.id.pip_phonetic);
        meaningView = findViewById(R.id.pip_meaning);
        hintView = findViewById(R.id.pip_hint);
        exitView = findViewById(R.id.pip_exit);

        loadWords();
        if (words.isEmpty()) {
            Ui.toast(this, getString(R.string.pip_unsupported));
            finish();
            return;
        }
        showNext();
        exitView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!inPip && !pipRequested) {
            pipRequested = true;
            exitView.post(new Runnable() {
                @Override
                public void run() {
                    enterPip();
                }
            });
        }
        handler.removeCallbacks(rotate);
        handler.postDelayed(rotate, ROTATE_MS);
    }

    private void loadWords() {
        try {
            App app = App.get(this);
            Store store = app.store();
            Deck deck = app.deck();
            words.addAll(store.dueWords(deck, 24));
            if (words.isEmpty()) {
                for (Word word : store.practiceWords(deck, 24, false)) {
                    words.add(word);
                }
            }
            if (words.isEmpty() && deck != null) {
                for (int i = 0; i < Math.min(24, deck.words.size()); i++) {
                    words.add(deck.words.get(i));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void showNext() {
        if (words.isEmpty()) {
            return;
        }
        Word word = words.get(index % words.size());
        index++;
        termView.setText(word.term);
        meaningView.setText(word.meaning);
        if (word.phonetic == null || word.phonetic.isEmpty()) {
            phoneticView.setVisibility(View.GONE);
        } else {
            phoneticView.setVisibility(View.VISIBLE);
            phoneticView.setText(word.phonetic);
        }
        termView.setContentDescription(word.term + "，" + word.meaning);
    }

    private void enterPip() {
        try {
            PictureInPictureParams.Builder builder = new PictureInPictureParams.Builder();
            builder.setAspectRatio(new Rational(4, 3));
            setPictureInPictureParams(builder.build());
            enterPictureInPictureMode(builder.build());
        } catch (Throwable ignored) {
            // 部分设备/系统关闭了画中画：留在全屏页面，用户仍可查看
        }
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode,
                                              Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        inPip = isInPictureInPictureMode;
        if (hintView != null) {
            hintView.setVisibility(inPip ? View.GONE : View.VISIBLE);
        }
        if (exitView != null) {
            exitView.setVisibility(inPip ? View.GONE : View.VISIBLE);
        }
        if (rootView != null) {
            int h = Ui.dp(this, isInPictureInPictureMode ? 8 : 16);
            int w = Ui.dp(this, isInPictureInPictureMode ? 12 : 20);
            rootView.setPadding(w, h, w, h);
        }
        if (tagView != null) {
            tagView.setVisibility(isInPictureInPictureMode ? View.GONE : View.VISIBLE);
        }
        if (termView != null) {
            termView.setTextSize(isInPictureInPictureMode ? 19 : 28);
        }
        if (phoneticView != null) {
            phoneticView.setTextSize(isInPictureInPictureMode ? 10 : 12);
        }
        if (meaningView != null) {
            meaningView.setTextSize(isInPictureInPictureMode ? 13 : 15);
            meaningView.setMaxLines(isInPictureInPictureMode ? 3 : 2);
        }
        handler.removeCallbacks(rotate);
        if (inPip) {
            handler.postDelayed(rotate, ROTATE_MS);
        }
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(rotate);
        super.onStop();
    }

    @Override
    protected void onUserLeaveHint() {
        // 用户按 Home / 切走时继续保持浮窗（若首次进入未成功）
        if (!inPip && Build.VERSION.SDK_INT >= 26) {
            enterPip();
        }
        super.onUserLeaveHint();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
