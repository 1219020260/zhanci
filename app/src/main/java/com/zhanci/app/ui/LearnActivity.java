package com.zhanci.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Srs;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.model.Word;
import com.zhanci.app.model.WordState;
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.Speaker;
import com.zhanci.app.util.Ui;
import com.zhanci.app.view.ConfettiView;
import com.zhanci.app.view.LetterKeyboardView;
import com.zhanci.app.view.LetterSlotsView;
import com.zhanci.app.widget.WidgetUpdater;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class LearnActivity extends Activity {

    public static final String EXTRA_MODE = "mode";
    public static final String MODE_LEARN = "learn";
    public static final String MODE_REVIEW = "review";
    public static final String MODE_SPELL = "spell";
    public static final String MODE_CHOICE = "choice";

    private App app;
    private Store store;
    private Deck deck;
    private Speaker speaker;
    private String mode = MODE_LEARN;

    private FrameLayout contentFrame;
    private ProgressBar progressBar;
    private TextView counterView;
    private LetterKeyboardView keyboard;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final List<Item> queue = new ArrayList<>();
    private int index;
    private int answered;
    private int correctAnswers;
    private int newLearned;
    private int reviewed;
    private int wrongRequeued;
    private long startedAt;
    private boolean timeAdded;
    private boolean summaryShown;

    private Item currentItem;
    private String typed = "";
    private boolean answeredCurrent;
    private boolean lastRequeued;
    private String lastAnswerText = "";
    private List<Option> currentOptions;

    private static final int QUESTION_EN_ZH = 0;
    private static final int QUESTION_ZH_EN = 1;
    private int questionType;

    private static class Item {
        final Word word;
        final boolean isNew;
        final boolean redo;
        final boolean spell;

        Item(Word word, boolean isNew, boolean redo, boolean spell) {
            this.word = word;
            this.isNew = isNew;
            this.redo = redo;
            this.spell = spell;
        }
    }

    private static class Option {
        final String text;
        final boolean correct;

        Option(String text, boolean correct) {
            this.text = text;
            this.correct = correct;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        app = App.get(this);
        store = app.store();
        deck = app.deck();
        mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) {
            mode = MODE_LEARN;
        }
        setContentView(R.layout.activity_learning);
        Ui.edgeToEdge(this);
        Ui.padVertical(findViewById(R.id.root));
        contentFrame = findViewById(R.id.content_frame);
        progressBar = findViewById(R.id.learn_progress);
        counterView = findViewById(R.id.tv_counter);
        keyboard = findViewById(R.id.keyboard);
        speaker = new Speaker(this);
        contentFrame.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (speaker != null && speaker.isFailed()) {
                    Ui.toast(LearnActivity.this, getString(R.string.tts_unavailable));
                }
            }
        }, 1800L);
        findViewById(R.id.btn_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmExit();
            }
        });
        startedAt = System.currentTimeMillis();
        buildSession();
        if (queue.isEmpty()) {
            finish();
            return;
        }
        setupKeyboard();
        updateTop();
        showCurrent();
    }

    private void buildSession() {
        if (MODE_LEARN.equals(mode)) {
            for (Word word : store.newWordsForToday(deck, 40)) {
                queue.add(new Item(word, true, false, false));
            }
            for (Word word : store.dueWords(deck, 20)) {
                queue.add(new Item(word, false, false, word.isSpellable()));
            }
        } else if (MODE_REVIEW.equals(mode)) {
            for (Word word : store.dueWords(deck, 30)) {
                queue.add(new Item(word, false, false, word.isSpellable()));
            }
        } else if (MODE_SPELL.equals(mode)) {
            for (Word word : store.practiceWords(deck, 10, true)) {
                queue.add(new Item(word, false, false, true));
            }
        } else {
            for (Word word : store.practiceWords(deck, 10, false)) {
                queue.add(new Item(word, false, false, false));
            }
        }
        if (queue.isEmpty()) {
            String message;
            if (MODE_REVIEW.equals(mode)) {
                message = getString(R.string.learn_empty_review);
            } else if (MODE_LEARN.equals(mode)) {
                message = getString(R.string.learn_empty_learn);
            } else {
                message = getString(R.string.learn_empty_practice);
            }
            Ui.toast(this, message);
        }
    }

    private void setupKeyboard() {
        keyboard.setKeyListener(new LetterKeyboardView.KeyListener() {
            @Override
            public void onLetter(char letter) {
                if (currentItem == null || !currentItem.spell || answeredCurrent) {
                    return;
                }
                if (typed.length() >= currentItem.word.term.length()) {
                    return;
                }
                typed += letter;
                updateSlots();
                maybeAutoCheck();
            }

            @Override
            public void onDelete() {
                if (currentItem == null || !currentItem.spell || answeredCurrent) {
                    return;
                }
                if (!typed.isEmpty()) {
                    typed = typed.substring(0, typed.length() - 1);
                    updateSlots();
                }
            }
        });
    }

    private void updateSlots() {
        LetterSlotsView slots = contentFrame.findViewById(R.id.slots);
        if (slots != null) {
            slots.setTyped(typed);
        }
    }

    private void updateTop() {
        int total = Math.max(1, queue.size());
        progressBar.setMax(total);
        progressBar.setProgress(Math.min(index, total));
        int shown = Math.min(index + 1, total);
        counterView.setText(shown + " / " + total);
    }

    private void setKeyboardVisible(boolean visible) {
        keyboard.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private View inflatePhase(int layoutId) {
        View view = LayoutInflater.from(this).inflate(layoutId, contentFrame, false);
        contentFrame.removeAllViews();
        contentFrame.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return view;
    }

    private void showCurrent() {
        handler.removeCallbacksAndMessages(null);
        if (index >= queue.size()) {
            showSummary();
            return;
        }
        currentItem = queue.get(index);
        answeredCurrent = false;
        typed = "";
        lastRequeued = false;
        lastAnswerText = "";
        updateTop();
        if (currentItem.spell) {
            setKeyboardVisible(true);
            showSpell();
        } else if (currentItem.isNew && !currentItem.redo) {
            setKeyboardVisible(false);
            showLearnCard();
        } else {
            setKeyboardVisible(false);
            questionType = QUESTION_EN_ZH;
            if (MODE_CHOICE.equals(mode) && !currentItem.isNew) {
                questionType = (index % 2 == 0) ? QUESTION_EN_ZH : QUESTION_ZH_EN;
            }
            showChoice();
        }
    }

    private String tagText(String prefix) {
        int total = Math.max(queue.size(), index + 1);
        return prefix + " · " + Math.min(index + 1, total) + "/" + total;
    }

    private void showLearnCard() {
        View view = inflatePhase(R.layout.view_learn_card);
        Word word = currentItem.word;
        ((TextView) view.findViewById(R.id.tv_tag)).setText(tagText(getString(R.string.learn_new_tag)));
        ((TextView) view.findViewById(R.id.tv_emoji)).setText(word.emojiOr("📖"));
        TextView pageView = view.findViewById(R.id.tv_page);
        if (word.page > 0) {
            pageView.setText(getString(R.string.learn_page_tag, word.page));
            pageView.setVisibility(View.VISIBLE);
        } else {
            pageView.setVisibility(View.GONE);
        }
        ((TextView) view.findViewById(R.id.tv_term)).setText(word.term);
        TextView posView = view.findViewById(R.id.tv_pos);
        if (word.pos.isEmpty()) {
            posView.setVisibility(View.GONE);
        } else {
            posView.setText(word.pos);
        }
        TextView phoneticView = view.findViewById(R.id.tv_phonetic);
        if (word.phonetic.isEmpty()) {
            phoneticView.setVisibility(View.GONE);
        } else {
            phoneticView.setText(word.phonetic);
        }
        ((TextView) view.findViewById(R.id.tv_meaning)).setText(word.meaning);
        TextView exampleEn = view.findViewById(R.id.tv_example_en);
        TextView exampleZh = view.findViewById(R.id.tv_example_zh);
        View exampleCard = (View) exampleEn.getParent();
        if (word.example.isEmpty() && word.exampleZh.isEmpty()) {
            exampleCard.setVisibility(View.GONE);
        } else {
            exampleEn.setText(word.example);
            exampleZh.setText(word.exampleZh);
        }
        TextView noteView = view.findViewById(R.id.tv_note);
        if (word.note.isEmpty()) {
            noteView.setVisibility(View.GONE);
        } else {
            noteView.setVisibility(View.VISIBLE);
            noteView.setText("笔记：" + word.note);
        }
        view.findViewById(R.id.btn_speak).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speaker.speak(word.term);
            }
        });
        view.findViewById(R.id.btn_remember).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showChoice();
            }
        });
        if (store.autoSpeak()) {
            speaker.speak(word.term);
        }
    }

    private void showChoice() {
        final View view = inflatePhase(R.layout.view_choice);
        final Word word = currentItem.word;
        String prefix = currentItem.redo ? getString(R.string.learn_redo_tag)
                : (currentItem.isNew ? getString(R.string.learn_new_tag) : getString(R.string.learn_practice_tag));
        ((TextView) view.findViewById(R.id.tv_tag)).setText(tagText(prefix));
        TextView prompt = view.findViewById(R.id.tv_prompt);
        TextView questionWord = view.findViewById(R.id.tv_question_word);
        TextView questionPhonetic = view.findViewById(R.id.tv_question_phonetic);
        TextView choiceSpeak = view.findViewById(R.id.btn_choice_speak);
        boolean enToZh = questionType == QUESTION_EN_ZH;
        if (enToZh) {
            prompt.setText(R.string.learn_choose_mean);
            questionWord.setText(word.term);
            if (word.phonetic.isEmpty()) {
                questionPhonetic.setVisibility(View.GONE);
            } else {
                questionPhonetic.setText(word.phonetic);
            }
            choiceSpeak.setVisibility(View.VISIBLE);
            choiceSpeak.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    speaker.speak(word.term);
                }
            });
            if (store.autoSpeak()) {
                speaker.speak(word.term);
            }
        } else {
            prompt.setText(R.string.learn_choose_word);
            questionWord.setText(word.meaning);
            questionWord.setTextSize(24);
            questionPhonetic.setVisibility(View.GONE);
            choiceSpeak.setVisibility(View.GONE);
        }
        currentOptions = buildOptions(word, enToZh);
        LinearLayout optionsContainer = view.findViewById(R.id.options_container);
        final String[] letters = {"A", "B", "C", "D"};
        for (int i = 0; i < currentOptions.size(); i++) {
            final Option option = currentOptions.get(i);
            TextView optionView = new TextView(this);
            optionView.setText(letters[i] + ".  " + option.text);
            optionView.setTextSize(16);
            optionView.setTextColor(Ui.color(this, R.color.text_primary));
            optionView.setGravity(android.view.Gravity.CENTER_VERTICAL);
            optionView.setBackgroundResource(R.drawable.bg_option);
            optionView.setPadding(Ui.dp(this, 16), Ui.dp(this, 14),
                    Ui.dp(this, 16), Ui.dp(this, 14));
            optionView.setMinHeight(Ui.dp(this, 56));
            optionView.setClickable(true);
            optionView.setFocusable(true);
            if (!enToZh) {
                optionView.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                        android.graphics.Typeface.NORMAL));
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = Ui.dp(this, 10);
            optionsContainer.addView(optionView, params);
            optionView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (answeredCurrent) {
                        return;
                    }
                    answerChoice(optionView, option);
                }
            });
        }
    }

    private List<Option> buildOptions(Word word, boolean enToZh) {
        List<Option> options = new ArrayList<>();
        String correctText = enToZh ? word.meaning : word.term;
        options.add(new Option(correctText, true));
        Set<String> used = new HashSet<>();
        used.add(correctText);
        List<Word> pool = new ArrayList<>(deck.words);
        Collections.shuffle(pool, new Random(word.term.hashCode() * 31L + index * 17L + (enToZh ? 3 : 7)));
        for (Word candidate : pool) {
            if (candidate.term.equals(word.term)) {
                continue;
            }
            String text = enToZh ? candidate.meaning : candidate.term;
            if (text.isEmpty() || used.contains(text)) {
                continue;
            }
            used.add(text);
            options.add(new Option(text, false));
            if (options.size() >= 4) {
                break;
            }
        }
        Collections.shuffle(options, new Random(System.nanoTime() + index));
        return options;
    }

    private void answerChoice(TextView chosenView, Option chosen) {
        answeredCurrent = true;
        lastAnswerText = chosen.text;
        LinearLayout container = (LinearLayout) chosenView.getParent();
        for (int i = 0; i < container.getChildCount(); i++) {
            TextView optionView = (TextView) container.getChildAt(i);
            Option option = currentOptions.get(i);
            optionView.setClickable(false);
            if (option.correct) {
                optionView.setBackgroundResource(R.drawable.bg_option_correct);
                optionView.setTextColor(Ui.color(this, R.color.green));
            } else if (option == chosen) {
                optionView.setBackgroundResource(R.drawable.bg_option_wrong);
                optionView.setTextColor(Ui.color(this, R.color.red));
            } else {
                optionView.setAlpha(0.55f);
            }
        }
        if (store.haptic()) {
            if (chosen.correct) {
                Haptics.confirm();
            } else {
                Haptics.error();
            }
        }
        record(chosen.correct);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                showFeedback(chosen.correct);
            }
        }, 520L);
    }

    private void showSpell() {
        final View view = inflatePhase(R.layout.view_spell);
        final Word word = currentItem.word;
        String prefix = currentItem.redo ? getString(R.string.learn_redo_tag)
                : (MODE_SPELL.equals(mode) ? getString(R.string.learn_practice_tag) : getString(R.string.learn_review_tag));
        ((TextView) view.findViewById(R.id.tv_tag)).setText(tagText(prefix));
        ((TextView) view.findViewById(R.id.tv_spell_meaning)).setText(word.meaning);
        StringBuilder meta = new StringBuilder();
        if (!word.pos.isEmpty()) {
            meta.append(word.pos);
        }
        if (!word.phonetic.isEmpty()) {
            if (meta.length() > 0) {
                meta.append(" · ");
            }
            meta.append(word.phonetic);
        }
        TextView metaView = view.findViewById(R.id.tv_spell_meta);
        if (meta.length() == 0) {
            metaView.setVisibility(View.GONE);
        } else {
            metaView.setText(meta.toString());
        }
        ((TextView) view.findViewById(R.id.tv_spell_emoji)).setText(word.emojiOr("🔤"));
        TextView exampleView = view.findViewById(R.id.tv_spell_example);
        if (word.example.isEmpty()) {
            exampleView.setVisibility(View.GONE);
        } else {
            String example = word.example;
            String lower = example.toLowerCase();
            String term = word.term.toLowerCase();
            int pos = lower.indexOf(term);
            if (pos >= 0) {
                example = example.substring(0, pos) + "______" + example.substring(pos + term.length());
            }
            exampleView.setText(example);
        }
        final LetterSlotsView slots = view.findViewById(R.id.slots);
        slots.setWord(word.term);
        slots.setTyped("");
        final TextView hintTip = view.findViewById(R.id.tv_hint_tip);
        view.findViewById(R.id.btn_hint).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (answeredCurrent || typed.length() >= word.term.length()) {
                    return;
                }
                Haptics.tick();
                typed += word.term.toLowerCase().charAt(typed.length());
                slots.setTyped(typed);
                hintTip.setText("已提示 " + typed.length() + " 个字母");
                maybeAutoCheck();
            }
        });
        currentItem = queue.get(index);
        setKeyboardVisible(true);
    }

    private void maybeAutoCheck() {
        if (answeredCurrent || currentItem == null || !currentItem.spell) {
            return;
        }
        if (typed.length() < currentItem.word.term.length()) {
            return;
        }
        answeredCurrent = true;
        final boolean correct = typed.equalsIgnoreCase(currentItem.word.term);
        lastAnswerText = typed;
        record(correct);
        LetterSlotsView slots = contentFrame.findViewById(R.id.slots);
        if (slots != null) {
            if (store.haptic()) {
                if (correct) {
                    Haptics.confirm();
                } else {
                    Haptics.error();
                }
            }
            if (!correct) {
                slots.shake();
            }
        }
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                showFeedback(correct);
            }
        }, correct ? 220L : 420L);
    }

    private void record(boolean correct) {
        Word word = currentItem.word;
        store.recordAnswer(word, correct);
        if (!currentItem.redo) {
            if (currentItem.isNew) {
                store.countNewWord();
                newLearned++;
            } else {
                store.countReview();
                reviewed++;
            }
        }
        answered++;
        if (correct) {
            correctAnswers++;
        }
        lastRequeued = false;
        if (!correct && !currentItem.redo && wrongRequeued < 10) {
            queue.add(new Item(word, false, true, word.isSpellable()));
            wrongRequeued++;
            lastRequeued = true;
        }
    }

    private void showFeedback(boolean correct) {
        handler.removeCallbacksAndMessages(null);
        setKeyboardVisible(false);
        View view = inflatePhase(R.layout.view_feedback);
        Word word = currentItem.word;
        ((TextView) view.findViewById(R.id.tv_fb_emoji)).setText(correct ? "✅" : "❌");
        ((TextView) view.findViewById(R.id.tv_fb_title)).setText(
                correct ? R.string.learn_correct : R.string.learn_wrong);
        TextView sub = view.findViewById(R.id.tv_fb_sub);
        WordState state = store.state(word.term);
        if (correct) {
            String dueText = state == null ? "明天" : Srs.describeDue(state.due, store.today());
            String strength = state == null ? "" : "记忆强度 " + Srs.memoryStrength(state) + "% · ";
            if (currentItem.redo) {
                sub.setText("这次记住了 · " + strength + "下次复习：" + dueText);
            } else if (currentItem.isNew) {
                sub.setText("已加入复习计划 · " + strength + "下次复习：" + dueText);
            } else {
                sub.setText(strength + "下次复习：" + dueText);
            }
        } else {
            String answer = lastAnswerText.isEmpty() ? "" : "你的答案：" + lastAnswerText + "\n";
            String requeue = lastRequeued ? "稍后会再考你一次" : "把它记下来，下次别再错";
            sub.setText(answer + requeue);
        }
        ((TextView) view.findViewById(R.id.tv_fb_word)).setText(word.term);
        TextView phonetic = view.findViewById(R.id.tv_fb_phonetic);
        if (word.phonetic.isEmpty()) {
            phonetic.setVisibility(View.GONE);
        } else {
            phonetic.setText(word.phonetic);
        }
        ((TextView) view.findViewById(R.id.tv_fb_meaning)).setText(word.meaning);
        TextView exampleEn = view.findViewById(R.id.tv_fb_example_en);
        TextView exampleZh = view.findViewById(R.id.tv_fb_example_zh);
        View exampleCard = (View) exampleEn.getParent();
        if (word.example.isEmpty() && word.exampleZh.isEmpty()) {
            exampleCard.setVisibility(View.GONE);
        } else {
            exampleEn.setText(word.example);
            exampleZh.setText(word.exampleZh);
        }
        view.findViewById(R.id.btn_fb_speak).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speaker.speak(word.term);
            }
        });
        view.findViewById(R.id.btn_fb_continue).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                index++;
                showCurrent();
            }
        });
        if (store.autoSpeak()) {
            speaker.speak(word.term);
        }
    }

    private void showSummary() {
        summaryShown = true;
        handler.removeCallbacksAndMessages(null);
        setKeyboardVisible(false);
        if (!timeAdded) {
            timeAdded = true;
            long elapsed = System.currentTimeMillis() - startedAt;
            store.addStudySeconds((int) (elapsed / 1000L));
        }
        inflatePhase(R.layout.view_summary);
        View view = contentFrame.getChildAt(0);
        progressBar.setProgress(progressBar.getMax());
        counterView.setText("完成");
        boolean goalDone = store.learnedToday() >= store.goal();
        int goal = store.goal();
        TextView title = view.findViewById(R.id.tv_summary_title);
        TextView sub = view.findViewById(R.id.tv_summary_sub);
        TextView emoji = view.findViewById(R.id.tv_summary_emoji);
        if (goalDone) {
            title.setText(R.string.summary_goal_done);
            emoji.setText("🎉");
            sub.setText(getString(R.string.summary_goal_sub, store.currentStreak()));
        } else if (MODE_LEARN.equals(mode) || MODE_REVIEW.equals(mode)) {
            title.setText(R.string.summary_done);
            emoji.setText("💪");
            sub.setText("今日已学 " + store.learnedToday() + " / " + goal + " 个新词");
        } else {
            title.setText(R.string.summary_done);
            emoji.setText("⚡");
            sub.setText(R.string.summary_practice_sub);
        }
        ((TextView) view.findViewById(R.id.tv_sum_new)).setText(String.valueOf(newLearned));
        ((TextView) view.findViewById(R.id.tv_sum_review)).setText(String.valueOf(reviewed));
        int accuracy = answered == 0 ? 0 : Math.round(correctAnswers * 100f / answered);
        ((TextView) view.findViewById(R.id.tv_sum_acc)).setText(accuracy + "%");
        long elapsed = System.currentTimeMillis() - startedAt;
        int seconds = (int) Math.max(0, elapsed / 1000L);
        ((TextView) view.findViewById(R.id.tv_sum_time)).setText(
                seconds >= 60 ? (seconds / 60) + "分" + (seconds % 60) + "秒" : seconds + "秒");
        TextView streak = view.findViewById(R.id.tv_sum_streak);
        if (store.currentStreak() > 0) {
            streak.setText("🔥 已连续打卡 " + store.currentStreak() + " 天");
        } else {
            streak.setText("完成今日目标即可打卡");
        }
        view.findViewById(R.id.btn_summary_home).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        View again = view.findViewById(R.id.btn_summary_again);
        again.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (MODE_LEARN.equals(mode)) {
                    if (store.dueCount(deck) > 0) {
                        startActivity(new Intent(LearnActivity.this, LearnActivity.class)
                                .putExtra(EXTRA_MODE, MODE_REVIEW));
                    } else if (store.learnedCount(deck) > 0) {
                        startActivity(new Intent(LearnActivity.this, LearnActivity.class)
                                .putExtra(EXTRA_MODE, MODE_SPELL));
                    } else {
                        Ui.toast(LearnActivity.this, "今天的任务已经完成啦");
                    }
                    finish();
                } else {
                    recreate();
                }
            }
        });
        View spellButton = view.findViewById(R.id.btn_summary_spell);
        if (!MODE_SPELL.equals(mode) && store.learnedCount(deck) > 0) {
            spellButton.setVisibility(View.VISIBLE);
            spellButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(LearnActivity.this, LearnActivity.class)
                            .putExtra(EXTRA_MODE, MODE_SPELL));
                    finish();
                }
            });
        }
        if (goalDone || !MODE_LEARN.equals(mode)) {
            ConfettiView confetti = new ConfettiView(this);
            contentFrame.addView(confetti, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            confetti.setClickable(false);
            confetti.post(new Runnable() {
                @Override
                public void run() {
                    // ConfettiView 自身的 burst 由视图尺寸就绪后触发
                    View child = contentFrame.getChildAt(contentFrame.getChildCount() - 1);
                    if (child instanceof ConfettiView) {
                        ((ConfettiView) child).burst();
                    }
                }
            });
        }
    }

    private void confirmExit() {
        if (summaryShown || answered == 0) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.learn_exit_title)
                .setMessage(R.string.learn_exit_msg)
                .setNegativeButton(R.string.learn_continue_study, null)
                .setPositiveButton(R.string.learn_exit, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        finish();
                    }
                })
                .show();
    }

    @Override
    public void onBackPressed() {
        confirmExit();
    }

    @Override
    protected void onPause() {
        super.onPause();
        WidgetUpdater.updateAll(this);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        WidgetUpdater.updateAll(this);
        if (!timeAdded && startedAt > 0 && answered > 0) {
            timeAdded = true;
            store.addStudySeconds((int) ((System.currentTimeMillis() - startedAt) / 1000L));
        }
        if (speaker != null) {
            speaker.shutdown();
        }
        super.onDestroy();
    }
}