package com.zhanci.app.ui;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.data.TranslationRepository;
import com.zhanci.app.model.TranslationItem;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.SoundFx;
import com.zhanci.app.util.Speaker;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.WindowSize;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 考研向句子翻译四选一：训练易混词辨析与同义替换。
 */
public class TranslationActivity extends Activity {

    private static final int SESSION_SIZE = 10;

    private Store store;
    private Speaker speaker;
    private final Random random = new Random();

    private final List<TranslationItem> all = new ArrayList<>();
    private final List<TranslationItem> session = new ArrayList<>();
    private final List<TextView> optionViews = new ArrayList<>();

    private int index;
    private int correctCount;
    private boolean answered;
    private boolean finished;
    private TranslationItem current;

    private LinearLayout content;
    private LinearLayout optionsContainer;
    private LinearLayout explainCard;
    private LinearLayout summaryCard;
    private ProgressBar progressBar;
    private TextView counterView;
    private TextView promptView;
    private TextView sentenceView;
    private TextView feedbackView;
    private TextView explainView;
    private TextView summaryView;
    private TextView nextView;
    private View speakButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = App.get(this).store();
        speaker = new Speaker(this);
        setContentView(R.layout.activity_translation);
        Ui.edgeToEdge(this);
        Ui.padVertical(findViewById(R.id.translation_root));
        WindowSize.applyOrientation(this, getResources().getConfiguration());
        Ui.adaptiveContentWidth(this, findViewById(R.id.translation_root), 720);

        content = findViewById(R.id.translation_content);
        optionsContainer = findViewById(R.id.translation_options);
        explainCard = findViewById(R.id.translation_explain_card);
        summaryCard = findViewById(R.id.translation_summary);
        progressBar = findViewById(R.id.translation_progress);
        counterView = findViewById(R.id.tv_translation_counter);
        promptView = findViewById(R.id.tv_translation_prompt);
        sentenceView = findViewById(R.id.tv_translation_sentence);
        feedbackView = findViewById(R.id.tv_translation_feedback);
        explainView = findViewById(R.id.tv_translation_explain);
        summaryView = findViewById(R.id.tv_translation_summary);
        nextView = findViewById(R.id.btn_translation_next);
        speakButton = findViewById(R.id.btn_translate_speak);

        findViewById(R.id.btn_translation_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Ui.slideBack(TranslationActivity.this);
                finish();
            }
        });
        speakButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (current != null) {
                    speaker.speak(current.sentence);
                }
            }
        });
        nextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (finished) {
                    startSession();
                } else if (index + 1 < session.size()) {
                    showQuestion(index + 1);
                } else {
                    showSummary();
                }
            }
        });
        Anim.pressFeedback(findViewById(R.id.btn_translation_close), speakButton, nextView);

        all.addAll(TranslationRepository.load(this));
        if (all.isEmpty()) {
            Ui.toast(this, getString(R.string.translation_empty));
            finish();
            return;
        }
        startSession();
    }

    private void startSession() {
        session.clear();
        List<TranslationItem> pool = new ArrayList<>(all);
        Collections.shuffle(pool, random);
        for (int i = 0; i < Math.min(SESSION_SIZE, pool.size()); i++) {
            session.add(pool.get(i));
        }
        index = 0;
        correctCount = 0;
        finished = false;
        answered = false;
        summaryCard.setVisibility(View.GONE);
        promptView.setVisibility(View.VISIBLE);
        sentenceView.setVisibility(View.VISIBLE);
        speakButton.setVisibility(View.VISIBLE);
        optionsContainer.setVisibility(View.VISIBLE);
        explainCard.setVisibility(View.GONE);
        showQuestion(0);
    }

    private void showQuestion(int nextIndex) {
        index = nextIndex;
        answered = false;
        current = session.get(index);
        summaryCard.setVisibility(View.GONE);
        explainCard.setVisibility(View.GONE);
        nextView.setVisibility(View.GONE);
        promptView.setVisibility(View.VISIBLE);
        sentenceView.setVisibility(View.VISIBLE);
        speakButton.setVisibility(View.VISIBLE);
        optionsContainer.setVisibility(View.VISIBLE);
        sentenceView.setText(current.sentence);
        counterView.setText(getString(R.string.translation_counter, index + 1, session.size()));
        int percent = Math.round((index + 1) * 100f / session.size());
        Anim.progressTo(progressBar, percent);

        optionsContainer.removeAllViews();
        optionViews.clear();
        List<String> options = new ArrayList<>(current.options);
        Collections.shuffle(options, random);
        for (int i = 0; i < options.size(); i++) {
            final String text = options.get(i);
            TextView option = new TextView(this);
            option.setText(letter(i) + ".  " + text);
            option.setTextColor(Ui.color(this, R.color.text_primary));
            option.setTextSize(15f);
            option.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            option.setLineSpacing(Ui.dp(this, 2), 1.15f);
            option.setBackgroundResource(R.drawable.bg_option);
            int padH = Ui.dp(this, 16);
            int padV = Ui.dp(this, 14);
            option.setPadding(padH, padV, padH, padV);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 10);
            option.setLayoutParams(lp);
            option.setClickable(true);
            option.setFocusable(true);
            option.setTag(text);
            option.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    answer((TextView) v, text);
                }
            });
            optionsContainer.addView(option);
            optionViews.add(option);
        }
        Anim.in(content);
        Anim.staggerOptions(optionsContainer);
        if (store.autoSpeak()) {
            speaker.speak(current.sentence);
        }
    }

    private void answer(TextView chosenView, String text) {
        if (answered) {
            return;
        }
        answered = true;
        boolean correct = text.equals(current.answer);
        if (correct) {
            correctCount++;
        }
        if (store.haptic()) {
            if (correct) {
                Haptics.confirm();
            } else {
                Haptics.error();
            }
        }
        if (correct) {
            SoundFx.correct();
        } else {
            SoundFx.wrong();
        }
        for (TextView option : optionViews) {
            option.setOnClickListener(null);
            Object tag = option.getTag();
            if (tag != null && tag.equals(current.answer)) {
                option.setBackgroundResource(R.drawable.bg_option_correct);
                option.setTextColor(Ui.color(this, R.color.brand));
            } else if (option == chosenView) {
                option.setBackgroundResource(R.drawable.bg_option_wrong);
                option.setTextColor(Ui.color(this, R.color.red));
            }
            option.animate().cancel();
            option.setAlpha(1f);
        }
        if (correct) {
            Anim.pulse(chosenView);
            feedbackView.setText(R.string.translation_correct);
            feedbackView.setTextColor(Ui.color(this, R.color.brand));
        } else {
            Anim.shake(chosenView);
            feedbackView.setText(R.string.translation_wrong);
            feedbackView.setTextColor(Ui.color(this, R.color.red));
        }
        explainView.setText(current.explanation);
        explainCard.setVisibility(View.VISIBLE);
        Anim.in(explainCard);
        nextView.setVisibility(View.VISIBLE);
        nextView.setText(index + 1 < session.size()
                ? R.string.translation_next : R.string.translation_show_result);
    }

    private void showSummary() {
        finished = true;
        promptView.setVisibility(View.GONE);
        sentenceView.setVisibility(View.GONE);
        speakButton.setVisibility(View.GONE);
        optionsContainer.setVisibility(View.GONE);
        explainCard.setVisibility(View.GONE);
        summaryCard.setVisibility(View.VISIBLE);
        summaryView.setText(getString(R.string.translation_summary, correctCount, session.size()));
        nextView.setText(R.string.translation_again);
        counterView.setText(getString(R.string.translation_counter, session.size(), session.size()));
        Anim.progressTo(progressBar, 100);
        Anim.in(summaryCard);
        Anim.pop(summaryView);
    }

    private static String letter(int i) {
        return i >= 0 && i < 26 ? String.valueOf((char) ('A' + i)) : "?";
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        speaker.shutdown();
        super.onDestroy();
    }
}