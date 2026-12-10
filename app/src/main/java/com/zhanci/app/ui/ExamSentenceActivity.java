package com.zhanci.app.ui;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.ExamSentenceRepository;
import com.zhanci.app.model.Deck;
import com.zhanci.app.model.ExamSentence;
import com.zhanci.app.model.ExamSentencePassage;
import com.zhanci.app.model.Word;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.SoundFx;
import com.zhanci.app.util.Speaker;
import com.zhanci.app.util.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 考研英语二 · 68 篇阅读逐句中文翻译四选一。 */
public class ExamSentenceActivity extends Activity {

    private static final Pattern WORD = Pattern.compile("[A-Za-z][A-Za-z'’-]*");
    private static final int MAX_DICT_RESPONSE_BYTES = 512 * 1024;

    private App app;
    private Speaker speaker;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<ExamSentencePassage> passages = new ArrayList<>();
    private final List<TextView> optionViews = new ArrayList<>();
    private final List<String> optionTexts = new ArrayList<>();

    private int passageIndex;
    private int sentenceIndex;
    private int answeredCount;
    private int correctCount;
    private boolean answered;
    private String correctTranslation;
    private ExamSentence currentSentence;

    private TextView picker;
    private TextView meta;
    private TextView sentenceView;
    private TextView feedback;
    private TextView scoreView;
    private TextView nextView;
    private ScrollView scrollView;
    private LinearLayout optionsView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        app = App.get(this);
        speaker = new Speaker(this);
        setContentView(R.layout.activity_exam_sentence);
        Ui.edgeToEdge(this);
        Ui.padVertical(findViewById(R.id.exam_sentence_root));

        picker = findViewById(R.id.tv_sentence_picker);
        meta = findViewById(R.id.tv_sentence_meta);
        sentenceView = findViewById(R.id.tv_sentence);
        feedback = findViewById(R.id.tv_sentence_feedback);
        scoreView = findViewById(R.id.tv_sentence_score);
        nextView = findViewById(R.id.btn_sentence_next);
        scrollView = findViewById(R.id.exam_sentence_scroll);
        optionsView = findViewById(R.id.sentence_options);

        passages.addAll(ExamSentenceRepository.load(this));
        if (passages.isEmpty()) {
            Ui.toast(this, getString(R.string.exam_sentence_empty));
            finish();
            return;
        }
        findViewById(R.id.btn_sentence_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishWithTransition();
            }
        });
        picker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showYearPicker();
            }
        });
        nextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                advance();
            }
        });
        Anim.pressFeedback(findViewById(R.id.btn_sentence_close), picker, nextView);
        showPassage(0);
    }

    private void showPassage(int index) {
        passageIndex = Math.max(0, Math.min(passages.size() - 1, index));
        sentenceIndex = 0;
        answeredCount = 0;
        correctCount = 0;
        ExamSentencePassage p = passages.get(passageIndex);
        picker.setText(getString(R.string.exam_pick, p.year, p.textNum));
        showSentence(0);
    }

    private void showSentence(int index) {
        ExamSentencePassage p = passages.get(passageIndex);
        sentenceIndex = Math.max(0, Math.min(p.sentences.size() - 1, index));
        currentSentence = p.sentences.get(sentenceIndex);
        answered = false;
        feedback.setVisibility(View.GONE);
        meta.setText(getString(R.string.exam_sentence_meta, p.year, p.textNum,
                sentenceIndex + 1, p.sentences.size()));
        sentenceView.setText(clickableSentence(currentSentence.en));
        sentenceView.setMovementMethod(LinkMovementMethod.getInstance());
        sentenceView.setHighlightColor(Color.TRANSPARENT);
        buildOptions();
        updateScore();
        nextView.setText(sentenceIndex == p.sentences.size() - 1
                ? R.string.exam_sentence_finish : R.string.exam_sentence_next);
        Anim.in(optionsView);
    }

    private void updateScore() {
        ExamSentencePassage p = passages.get(passageIndex);
        scoreView.setText(getString(R.string.exam_sentence_score,
                answeredCount, p.sentences.size(), correctCount));
    }

    private void buildOptions() {
        optionsView.removeAllViews();
        optionViews.clear();
        optionTexts.clear();
        correctTranslation = currentSentence.correct;
        optionTexts.add(correctTranslation);
        for (String d : currentSentence.distractors) {
            optionTexts.add(d);
        }
        Collections.shuffle(optionTexts);
        for (int i = 0; i < optionTexts.size(); i++) {
            final String option = optionTexts.get(i);
            TextView item = new TextView(this);
            item.setText(option);
            item.setTextColor(Ui.color(this, R.color.text_primary));
            item.setTextSize(15f);
            item.setLineSpacing(Ui.dp(this, 2), 1.25f);
            item.setBackgroundResource(R.drawable.bg_option);
            item.setPadding(Ui.dp(this, 16), Ui.dp(this, 13),
                    Ui.dp(this, 16), Ui.dp(this, 13));
            item.setClickable(true);
            item.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 9);
            item.setLayoutParams(lp);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    choose(option, (TextView) v);
                }
            });
            optionsView.addView(item);
            optionViews.add(item);
        }
    }

    private void choose(String chosen, TextView view) {
        if (answered) {
            return;
        }
        answered = true;
        answeredCount++;
        boolean right = chosen.equals(correctTranslation);
        if (right) {
            correctCount++;
            Haptics.confirm();
            SoundFx.correct();
        } else {
            Haptics.error();
            SoundFx.wrong();
        }
        for (TextView option : optionViews) {
            option.setOnClickListener(null);
            if (option.getText().toString().equals(correctTranslation)) {
                option.setBackgroundResource(R.drawable.bg_option_correct);
            } else if (option == view) {
                option.setBackgroundResource(R.drawable.bg_option_wrong);
            }
        }
        if (right) {
            feedback.setText(R.string.exam_sentence_correct);
        } else {
            feedback.setText(R.string.exam_sentence_wrong);
        }
        feedback.setVisibility(View.VISIBLE);
        updateScore();
        Anim.pulse(feedback);
        if (scrollView != null) {
            scrollView.post(new Runnable() {
                @Override
                public void run() {
                    scrollView.fullScroll(View.FOCUS_DOWN);
                }
            });
        }
    }

    private void advance() {
        if (!answered) {
            Ui.toast(this, getString(R.string.exam_sentence_select_first));
            return;
        }
        ExamSentencePassage p = passages.get(passageIndex);
        if (sentenceIndex < p.sentences.size() - 1) {
            showSentence(sentenceIndex + 1);
        } else {
            final boolean hasNext = passageIndex < passages.size() - 1;
            OppoDialog.confirmWithCancel(this,
                    getString(R.string.exam_sentence_title),
                    getString(R.string.exam_sentence_summary, p.sentences.size(), correctCount),
                    getString(R.string.exam_sentence_restart),
                    hasNext ? getString(R.string.exam_sentence_next_passage) : getString(R.string.exam_sentence_restart),
                    false, new OppoDialog.OnAction() {
                        @Override
                        public void onAction() {
                            if (hasNext) {
                                showPassage(passageIndex + 1);
                            } else {
                                showPassage(0);
                            }
                        }
                    });
        }
    }

    private SpannableString clickableSentence(String content) {
        SpannableString span = new SpannableString(content);
        Matcher matcher = WORD.matcher(content);
        while (matcher.find()) {
            final String word = matcher.group();
            span.setSpan(new ClickableSpan() {
                @Override
                public void onClick(View widget) {
                    openWordDetail(word);
                }

                @Override
                public void updateDrawState(android.text.TextPaint ds) {
                    ds.setColor(Ui.color(ExamSentenceActivity.this, R.color.text_primary));
                    ds.setUnderlineText(false);
                }
            }, matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return span;
    }

    private void showYearPicker() {
        final Set<Integer> yearSet = new LinkedHashSet<>();
        for (ExamSentencePassage p : passages) {
            yearSet.add(p.year);
        }
        final List<Integer> years = new ArrayList<>(yearSet);
        String[] labels = new String[years.size()];
        int checked = 0;
        int currentYear = passages.get(passageIndex).year;
        for (int i = 0; i < years.size(); i++) {
            labels[i] = years.get(i) + " 年";
            if (years.get(i) == currentYear) {
                checked = i;
            }
        }
        OppoSheet.choice(this, getString(R.string.exam_year_title), "选择年份",
                labels, checked, new OppoSheet.OnChoice() {
                    @Override
                    public void onChoice(int index) {
                        showTextPicker(years.get(index));
                    }
                });
    }

    private void showTextPicker(final int year) {
        final List<Integer> indices = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        int checked = 0;
        int currentYear = passages.get(passageIndex).year;
        for (int i = 0; i < passages.size(); i++) {
            ExamSentencePassage p = passages.get(i);
            if (p.year != year) {
                continue;
            }
            if (p.year == currentYear && i == passageIndex) {
                checked = indices.size();
            }
            indices.add(i);
            labels.add("Text " + p.textNum);
        }
        OppoSheet.choice(this, getString(R.string.exam_text_title), year + " 年阅读",
                labels.toArray(new String[0]), checked, new OppoSheet.OnChoice() {
                    @Override
                    public void onChoice(int index) {
                        showPassage(indices.get(index));
                    }
                });
    }

    private void openWordDetail(final String rawWord) {
        final String word = rawWord.toLowerCase();
        if (speaker != null) {
            speaker.speak(rawWord, true);
        }
        for (Deck deck : app.decks()) {
            for (Word w : deck.words) {
                if (word.equalsIgnoreCase(w.term)) {
                    String subtitle = (w.pos == null || w.pos.isEmpty() ? "" : w.pos + "  ")
                            + (w.phonetic == null || w.phonetic.isEmpty() ? "" : w.phonetic);
                    StringBuilder body = new StringBuilder(w.meaning == null ? "" : w.meaning);
                    if (w.example != null && !w.example.isEmpty()) {
                        body.append("\n\n").append(w.example);
                    }
                    body.append("\n\n—— 本地词书：").append(deck.name);
                    OppoSheet.content(this, rawWord, subtitle, body.toString(), "关闭");
                    return;
                }
            }
        }
        if (app.store().isGuest()) {
            OppoSheet.content(this, rawWord, getString(R.string.exam_word_online),
                    "本地词书暂未收录。访客模式下不进行联网查词，请先同意隐私政策。", "关闭");
            return;
        }
        Ui.toast(this, getString(R.string.exam_word_loading));
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String meaning = lookupOnline(word);
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        OppoSheet.content(ExamSentenceActivity.this, rawWord,
                                getString(R.string.exam_word_online),
                                meaning == null ? getString(R.string.exam_word_missing) : meaning,
                                "关闭");
                    }
                });
            }
        }, "sentence-dict").start();
    }

    private String lookupOnline(String word) {
        HttpURLConnection connection = null;
        try {
            String url = "https://dict.youdao.com/suggest?num=1&ver=3.0&doctype=json&cache=false&le=en&q="
                    + URLEncoder.encode(word, "UTF-8");
            if (!url.startsWith("https://dict.youdao.com/")) {
                return null;
            }
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent", "Ciya-Android");
            if (connection.getResponseCode() != 200) {
                return null;
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            InputStream in = connection.getInputStream();
            byte[] buf = new byte[4096];
            int read;
            int total = 0;
            while ((read = in.read(buf)) > 0) {
                total += read;
                if (total > MAX_DICT_RESPONSE_BYTES) {
                    return null;
                }
                bos.write(buf, 0, read);
            }
            in.close();
            JSONObject root = new JSONObject(bos.toString("UTF-8"));
            JSONObject data = root.optJSONObject("data");
            if (data == null) {
                return null;
            }
            JSONArray entries = data.optJSONArray("entries");
            if (entries == null || entries.length() == 0) {
                return null;
            }
            JSONObject entry = entries.optJSONObject(0);
            if (entry == null) {
                return null;
            }
            String explain = entry.optString("explain", "").trim();
            return explain.isEmpty() ? null : explain;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void finishWithTransition() {
        Ui.slideBack(this);
        finish();
    }

    @Override
    public void onBackPressed() {
        finishWithTransition();
    }

    @Override
    protected void onDestroy() {
        if (speaker != null) {
            speaker.shutdown();
        }
        super.onDestroy();
    }
}