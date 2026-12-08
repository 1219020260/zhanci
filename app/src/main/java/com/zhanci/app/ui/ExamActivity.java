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
import com.zhanci.app.data.ExamRepository;
import com.zhanci.app.model.Deck;
import com.zhanci.app.model.ExamPassage;
import com.zhanci.app.model.ExamQuestion;
import com.zhanci.app.model.Word;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.Speaker;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.WindowSize;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 考研英语二阅读真题：文章点击查词 + 四选一。 */
public class ExamActivity extends Activity {

    private static final Pattern WORD = Pattern.compile("[A-Za-z][A-Za-z'’-]*");
    /** 在线查词唯一允许的主机（固定 HTTPS，安全审计 L-3）。 */
    private static final String DICT_HOST = "dict.youdao.com";
    /** 在线查词响应上限 512 KB，避免异常大 JSON 占用内存（安全审计 L-3）。 */
    private static final int MAX_DICT_RESPONSE_BYTES = 512 * 1024;

    private App app;
    private Speaker speaker;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<ExamPassage> passages = new ArrayList<>();
    private final List<QuestionBlock> blocks = new ArrayList<>();
    private final int[] selected = new int[0];

    private int currentIndex;
    private boolean submitted;
    private TextView picker;
    private TextView meta;
    private TextView passageView;
    private TextView scoreView;
    private TextView submitView;
    private LinearLayout questions;

    private static final class QuestionBlock {
        final ExamQuestion question;
        final List<TextView> optionViews = new ArrayList<>();
        int chosen = -1;

        QuestionBlock(ExamQuestion question) {
            this.question = question;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        app = App.get(this);
        speaker = new Speaker(this);
        setContentView(R.layout.activity_exam);
        Ui.edgeToEdge(this);
        Ui.padVertical(findViewById(R.id.exam_root));
        WindowSize.applyOrientation(this, getResources().getConfiguration());
        Ui.adaptiveContentWidth(this, findViewById(R.id.exam_root), 760);

        picker = findViewById(R.id.tv_exam_picker);
        meta = findViewById(R.id.tv_exam_meta);
        passageView = findViewById(R.id.tv_exam_passage);
        scoreView = findViewById(R.id.tv_exam_score);
        submitView = findViewById(R.id.btn_exam_submit);
        questions = findViewById(R.id.exam_questions);

        passages.addAll(ExamRepository.load(this));
        if (passages.isEmpty()) {
            Ui.toast(this, getString(R.string.exam_empty));
            finish();
            return;
        }
        findViewById(R.id.btn_exam_close).setOnClickListener(new View.OnClickListener() {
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
        submitView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (submitted) {
                    showPassage(currentIndex);
                } else {
                    submitAnswers();
                }
            }
        });
        Anim.pressFeedback(findViewById(R.id.btn_exam_close), picker, submitView);
        showPassage(0);
    }

    private void showPassage(int index) {
        if (passages.isEmpty()) {
            return;
        }
        currentIndex = Math.max(0, Math.min(passages.size() - 1, index));
        ExamPassage p = passages.get(currentIndex);
        picker.setText(getString(R.string.exam_pick, p.year, p.textNum));
        meta.setText(getString(R.string.exam_meta, p.year, p.textNum,
                p.topic == null || p.topic.isEmpty() ? "考研" : p.topic,
                p.difficulty == null || p.difficulty.isEmpty() ? "阅读" : p.difficulty));
        passageView.setText(clickablePassage(p.content));
        passageView.setMovementMethod(LinkMovementMethod.getInstance());
        passageView.setHighlightColor(Color.TRANSPARENT);
        submitted = false;
        scoreView.setVisibility(View.GONE);
        submitView.setText(R.string.exam_submit);
        buildQuestions(p);
    }

    private SpannableString clickablePassage(String content) {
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
                    ds.setColor(Ui.color(ExamActivity.this, R.color.text_primary));
                    ds.setUnderlineText(false);
                }
            }, matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return span;
    }

    private void buildQuestions(ExamPassage p) {
        questions.removeAllViews();
        blocks.clear();
        for (int i = 0; i < p.questions.size(); i++) {
            ExamQuestion q = p.questions.get(i);
            QuestionBlock block = new QuestionBlock(q);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14),
                    Ui.dp(this, 16), Ui.dp(this, 14));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = Ui.dp(this, 12);
            questions.addView(card, cardLp);

            TextView stem = new TextView(this);
            stem.setText(q.num + ". " + q.stem);
            stem.setTextColor(Ui.color(this, R.color.text_primary));
            stem.setTextSize(15f);
            stem.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
            stem.setLineSpacing(Ui.dp(this, 2), 1.3f);
            card.addView(stem);

            for (int j = 0; j < q.options.size(); j++) {
                final int optionIndex = j;
                TextView option = new TextView(this);
                option.setText(q.options.get(j));
                option.setTextColor(Ui.color(this, R.color.text_primary));
                option.setTextSize(14f);
                option.setLineSpacing(Ui.dp(this, 2), 1.2f);
                option.setBackgroundResource(R.drawable.bg_option);
                option.setPadding(Ui.dp(this, 14), Ui.dp(this, 11),
                        Ui.dp(this, 14), Ui.dp(this, 11));
                option.setClickable(true);
                option.setFocusable(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = Ui.dp(this, 8);
                option.setLayoutParams(lp);
                option.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (submitted) {
                            return;
                        }
                        block.chosen = optionIndex;
                        if (app.store().haptic()) {
                            Haptics.tick();
                        }
                        for (int k = 0; k < block.optionViews.size(); k++) {
                            block.optionViews.get(k).setBackgroundResource(
                                    k == optionIndex ? R.drawable.bg_option_selected : R.drawable.bg_option);
                        }
                        Anim.pulse(v);
                    }
                });
                card.addView(option);
                block.optionViews.add(option);
            }
            blocks.add(block);
        }
        Anim.in(questions);
    }

    private void submitAnswers() {
        submitted = true;
        int correct = 0;
        for (QuestionBlock block : blocks) {
            int answerIndex = answerIndex(block.question.answer, block.question.options.size());
            for (int i = 0; i < block.optionViews.size(); i++) {
                TextView option = block.optionViews.get(i);
                option.setOnClickListener(null);
                if (i == answerIndex) {
                    option.setBackgroundResource(R.drawable.bg_option_correct);
                } else if (i == block.chosen) {
                    option.setBackgroundResource(R.drawable.bg_option_wrong);
                }
            }
            if (block.chosen == answerIndex) {
                correct++;
            }
        }
        scoreView.setVisibility(View.VISIBLE);
        scoreView.setText(getString(R.string.exam_score, correct, blocks.size()));
        submitView.setText(R.string.exam_replay);
        Anim.pop(scoreView);
    }

    private int answerIndex(String answer, int optionCount) {
        if (answer == null || answer.isEmpty() || optionCount <= 0) {
            return 0;
        }
        int index = Character.toUpperCase(answer.charAt(0)) - 'A';
        return Math.max(0, Math.min(optionCount - 1, index));
    }

    private void showYearPicker() {
        final Set<Integer> yearSet = new LinkedHashSet<>();
        for (ExamPassage p : passages) {
            yearSet.add(p.year);
        }
        final List<Integer> years = new ArrayList<>(yearSet);
        String[] labels = new String[years.size()];
        int checked = 0;
        int currentYear = passages.get(currentIndex).year;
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
        int currentYear = passages.get(currentIndex).year;
        for (int i = 0; i < passages.size(); i++) {
            ExamPassage p = passages.get(i);
            if (p.year != year) {
                continue;
            }
            if (p.year == currentYear && i == currentIndex) {
                checked = indices.size();
            }
            indices.add(i);
            labels.add("Text " + p.textNum + (p.topic == null || p.topic.isEmpty()
                    ? "" : " · " + p.topic));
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
        // 审计 L-3：本地词书未收录且处于访客模式（拒绝隐私政策）时，不联网查词，
        // 只提示本地未收录，避免「未同意隐私政策仍把单词发给第三方」的合规问题。
        if (app.store().isGuest()) {
            OppoSheet.content(this, rawWord, "本地词书",
                    "本地词书暂未收录该词；访客模式下不联网查词，同意隐私政策后可在线查询。",
                    "关闭");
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
                        OppoSheet.content(ExamActivity.this, rawWord,
                                getString(R.string.exam_word_online),
                                meaning == null ? getString(R.string.exam_word_missing) : meaning,
                                "关闭");
                    }
                });
            }
        }, "exam-dict").start();
    }

    private String lookupOnline(String word) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL("https://" + DICT_HOST
                    + "/suggest?num=1&ver=3.0&doctype=json&cache=false&le=en&q="
                    + URLEncoder.encode(word, "UTF-8"));
            // 安全审计 L-3：只允许固定 HTTPS 主机；URL 为常量拼接，这里再做一次防御性断言。
            if (!"https".equalsIgnoreCase(url.getProtocol())
                    || !DICT_HOST.equalsIgnoreCase(url.getHost())) {
                return null;
            }
            connection = (HttpURLConnection) url.openConnection();
            // 不跟随重定向，确保请求始终只落在固定主机上。
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setRequestProperty("User-Agent", "Ciya-Android");
            if (connection.getResponseCode() != 200) {
                return null;
            }
            byte[] raw = readAtMost(connection.getInputStream(), MAX_DICT_RESPONSE_BYTES);
            if (raw == null) {
                return null;
            }
            JSONObject root = new JSONObject(new String(raw, "UTF-8"));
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

    /** 读取响应体，超过 maxBytes 时返回 null；用于避免异常大响应/JSON 占用内存（L-3）。 */
    private static byte[] readAtMost(InputStream in, int maxBytes) throws IOException {
        if (in == null) {
            return null;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            byte[] buf = new byte[4096];
            int read;
            while ((read = in.read(buf)) > 0) {
                if (out.size() + read > maxBytes) {
                    return null;
                }
                out.write(buf, 0, read);
            }
            return out.toByteArray();
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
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
