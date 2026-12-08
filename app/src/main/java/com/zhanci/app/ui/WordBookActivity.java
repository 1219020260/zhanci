package com.zhanci.app.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.model.Word;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.WindowSize;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 生词本 / 错题本页面（v1.11）。
 *
 * <p>入口 Intent extra {@code mode}：{@link #MODE_BOOKMARK}（默认）或 {@link #MODE_WRONG}。
 * 词条来自 Store 的 {@code bookmarkedTerms()} / {@code wrongTerms()}，释义在
 * {@code App.decks()} 的全部词书中按 term 解析；解析不到的旧词条仍然展示（提示暂无释义），
 * 但不参与练习，避免打开练习后找不到词。
 *
 * <p>结构：顶部关闭按钮 + 标题 + 数量副标题；ScrollView 内动态卡片行（term、词性/音标、
 * meaning、右侧 ★ / ✕）；点击行用 {@link OppoSheet#content} 显示详情；底部固定
 * 「开始练习」「清空」。清空走 {@link OppoDialog#confirm} 二次确认。
 *
 * <p>开始练习：按 Store 返回的词条顺序去重解析，最多 {@link #MAX_PRACTICE} 个 term，
 * 通过 {@code terms}（String[]）+ {@code mode="book"} 交给 LearnActivity（由 lead 实现读取）。
 *
 * <p>健壮性：所有 Store / 词书访问都做了兜底；数据为空、词条失效或解析异常时只显示空态，
 * 不崩溃。文案直接中文字面量，不改 strings.xml。
 */
public class WordBookActivity extends Activity {

    /** 页面模式 extra。 */
    public static final String EXTRA_MODE = "mode";
    /** 生词本（Store 收藏的单词）。 */
    public static final String MODE_BOOKMARK = "bookmark";
    /** 错题本（Store 记录的错词）。 */
    public static final String MODE_WRONG = "wrong";

    /** 与 LearnActivity 约定的练习启动参数（lead 负责在 LearnActivity 读取）。 */
    private static final String LEARN_EXTRA_TERMS = "terms";
    private static final String LEARN_EXTRA_MODE = "mode";
    private static final String LEARN_MODE_BOOK = "book";

    /** 单次练习最多带入的单词数（约定上限）。 */
    private static final int MAX_PRACTICE = 300;
    /** ScrollView 里最多铺多少行卡片，超出只提示不铺满，避免超长列表拖慢首帧。 */
    private static final int MAX_ROWS = 500;
    /** 首次进入的行错峰入场窗口。 */
    private static final long ENTRANCE_WINDOW_MS = 700L;

    private static final String EMPTY_BOOKMARK = "还没有生词，学习中点 ☆ 加入";
    private static final String EMPTY_WRONG = "还没有错题，继续保持";

    private String mode = MODE_BOOKMARK;
    private Store store;
    private LinearLayout listContainer;
    private ScrollView scrollView;
    private View emptyView;
    private TextView subtitleView;
    private TextView practiceButton;
    private TextView clearButton;

    /** 已铺到界面上的行（受 {@link #MAX_ROWS} 限制，顺序与 Store 返回一致）。 */
    private final List<Entry> shownWords = new ArrayList<>();
    private int totalCount;
    private int resolvableCount;
    private boolean rowsTruncated;

    private long entranceUntil;
    private boolean firstResume = true;

    /** 列表行数据：resolved=false 表示词条已不在任何词书中，只展示、不参与练习。 */
    private static final class Entry {
        final Word word;
        final boolean resolved;

        Entry(Word word, boolean resolved) {
            this.word = word;
            this.resolved = resolved;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String requested = null;
        try {
            requested = getIntent().getStringExtra(EXTRA_MODE);
        } catch (Throwable ignored) {
        }
        mode = MODE_WRONG.equals(requested) ? MODE_WRONG : MODE_BOOKMARK;
        try {
            store = App.get(this).store();
        } catch (Throwable ignored) {
            store = null;
        }

        setContentView(R.layout.activity_word_book);
        Ui.edgeToEdge(this);
        WindowSize.applyOrientation(this, getResources().getConfiguration());
        Ui.padVertical(findViewById(R.id.root));
        Ui.adaptiveContentWidth(this, findViewById(R.id.root), 760);

        listContainer = findViewById(R.id.list_container);
        scrollView = findViewById(R.id.scroll);
        emptyView = findViewById(R.id.empty_view);
        subtitleView = findViewById(R.id.tv_subtitle);
        practiceButton = findViewById(R.id.btn_practice);
        clearButton = findViewById(R.id.btn_clear);

        boolean bookmarkMode = isBookmarkMode();
        ((TextView) findViewById(R.id.tv_title)).setText(bookmarkMode ? "生词本" : "错题本");
        ((TextView) findViewById(R.id.tv_empty_icon)).setText(bookmarkMode ? "📒" : "📕");
        ((TextView) findViewById(R.id.tv_empty)).setText(bookmarkMode ? EMPTY_BOOKMARK : EMPTY_WRONG);

        findViewById(R.id.btn_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                close();
            }
        });
        practiceButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startPractice();
            }
        });
        clearButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClear();
            }
        });
        Anim.pressFeedback(practiceButton, clearButton);
        Anim.pressFeedback(findViewById(R.id.btn_close));

        entranceUntil = SystemClock.uptimeMillis() + ENTRANCE_WINDOW_MS;
        refresh();
        Anim.riseIn(findViewById(R.id.top_bar), 0L);
        Anim.riseIn(findViewById(R.id.action_bar), 90L);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (firstResume) {
            firstResume = false;
            return;
        }
        // 从开始练习（LearnActivity）返回时刷新：学习中有可能新增收藏或消除错题。
        entranceUntil = 0L;
        refresh();
    }

    @Override
    public void onBackPressed() {
        close();
    }

    private void close() {
        Ui.slideBack(this);
        finish();
    }

    private boolean isBookmarkMode() {
        return MODE_BOOKMARK.equals(mode);
    }

    /* ------------------------------------------------------------------ */
    /* 数据 → 界面                                                          */
    /* ------------------------------------------------------------------ */

    private void refresh() {
        if (listContainer == null || scrollView == null) {
            return;
        }
        final int keepScroll = listContainer.getChildCount() > 0 ? scrollView.getScrollY() : 0;
        listContainer.removeAllViews();
        shownWords.clear();

        List<String> terms = new ArrayList<>(readTerms());
        Map<String, Word> index = buildWordIndex();
        totalCount = terms.size();
        resolvableCount = 0;
        int rendered = 0;
        for (int i = 0; i < terms.size(); i++) {
            String term = terms.get(i);
            Word resolvedWord = index.get(term);
            if (resolvedWord != null) {
                resolvableCount++;
            }
            if (i >= MAX_ROWS) {
                continue;
            }
            Word word = resolvedWord;
            if (word == null) {
                word = new Word();
                word.term = term;
            }
            shownWords.add(new Entry(word, resolvedWord != null));
            addRow(word, rendered);
            rendered++;
        }
        rowsTruncated = totalCount > MAX_ROWS;
        if (rowsTruncated) {
            addTruncationFooter(totalCount - rendered);
        }
        applyState();
        if (keepScroll > 0) {
            scrollView.post(new Runnable() {
                @Override
                public void run() {
                    scrollView.scrollTo(0, keepScroll);
                }
            });
        }
    }

    /** 读取当前模式下的词条（保持 Store 返回顺序，过滤 null/空白）。 */
    private Set<String> readTerms() {
        Set<String> terms = new LinkedHashSet<>();
        if (store == null) {
            return terms;
        }
        try {
            Set<String> raw = isBookmarkMode() ? store.bookmarkedTerms() : store.wrongTerms();
            if (raw != null) {
                for (String term : raw) {
                    if (term != null && !term.trim().isEmpty()) {
                        terms.add(term);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return terms;
    }

    /** 所有词书的 term → Word 索引（跨词书去重，先出现的优先）。 */
    private Map<String, Word> buildWordIndex() {
        Map<String, Word> index = new LinkedHashMap<>();
        try {
            List<Deck> decks = App.get(this).decks();
            if (decks == null) {
                return index;
            }
            for (Deck deck : decks) {
                if (deck == null || deck.words == null) {
                    continue;
                }
                for (Word word : deck.words) {
                    if (word == null || word.term == null || word.term.isEmpty()) {
                        continue;
                    }
                    if (!index.containsKey(word.term)) {
                        index.put(word.term, word);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return index;
    }

    private void applyState() {
        if (subtitleView != null) {
            subtitleView.setText(isBookmarkMode()
                    ? "共 " + Math.max(0, totalCount) + " 个生词"
                    : "共 " + Math.max(0, totalCount) + " 个错词");
        }
        boolean empty = totalCount <= 0;
        Ui.visible(emptyView, empty);
        Ui.visible(scrollView, !empty);
        applyEnabled(practiceButton, resolvableCount > 0);
        applyEnabled(clearButton, totalCount > 0);
    }

    private void applyEnabled(TextView button, boolean enabled) {
        if (button == null) {
            return;
        }
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.42f);
    }

    /* ------------------------------------------------------------------ */
    /* 动态行                                                              */
    /* ------------------------------------------------------------------ */

    private void addRow(final Word word, int position) {
        final boolean bookmarkMode = isBookmarkMode();
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int padding = Ui.dp(this, 16);
        card.setPadding(padding, Ui.dp(this, 13), padding, Ui.dp(this, 13));
        card.setClickable(true);
        card.setFocusable(true);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = Ui.dp(this, 10);
        card.setLayoutParams(cardParams);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView termView = new TextView(this);
        termView.setText(trim(word.term));
        termView.setTextSize(17f);
        termView.setTextColor(Ui.color(this, R.color.text_primary));
        termView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        termView.setSingleLine(true);
        termView.setEllipsize(TextUtils.TruncateAt.END);
        head.addView(termView, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView actionView = new TextView(this);
        actionView.setText(bookmarkMode ? "★" : "✕");
        actionView.setTextSize(bookmarkMode ? 18f : 15f);
        actionView.setTextColor(Ui.color(this, bookmarkMode ? R.color.yellow : R.color.text_tertiary));
        actionView.setGravity(Gravity.CENTER);
        actionView.setBackgroundResource(R.drawable.bg_tag);
        actionView.setContentDescription(bookmarkMode ? "移出生词本" : "移出错题本");
        actionView.setClickable(true);
        actionView.setFocusable(true);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                Ui.dp(this, 44), Ui.dp(this, 36));
        actionParams.leftMargin = Ui.dp(this, 8);
        head.addView(actionView, actionParams);
        card.addView(head);

        String pos = trim(word.pos);
        String phonetic = trim(word.phonetic);
        if (!pos.isEmpty() || !phonetic.isEmpty()) {
            LinearLayout sub = new LinearLayout(this);
            sub.setOrientation(LinearLayout.HORIZONTAL);
            sub.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            subParams.topMargin = Ui.dp(this, 6);
            sub.setLayoutParams(subParams);
            if (!pos.isEmpty()) {
                TextView posView = new TextView(this);
                posView.setText(pos);
                posView.setTextSize(10f);
                posView.setTextColor(Ui.color(this, R.color.brand));
                posView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                posView.setBackgroundResource(R.drawable.bg_tag);
                posView.setPadding(Ui.dp(this, 8), Ui.dp(this, 2),
                        Ui.dp(this, 8), Ui.dp(this, 2));
                sub.addView(posView);
            }
            if (!phonetic.isEmpty()) {
                TextView phoneticView = new TextView(this);
                phoneticView.setText(phonetic);
                phoneticView.setTextSize(11f);
                phoneticView.setTextColor(Ui.color(this, R.color.text_tertiary));
                LinearLayout.LayoutParams phoneticParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                phoneticParams.leftMargin = Ui.dp(this, 8);
                sub.addView(phoneticView, phoneticParams);
            }
            card.addView(sub);
        }

        TextView meaningView = new TextView(this);
        String meaning = trim(word.meaning);
        if (meaning.isEmpty()) {
            meaningView.setText("词库中暂无该词释义");
            meaningView.setTextColor(Ui.color(this, R.color.text_tertiary));
        } else {
            meaningView.setText(meaning);
            meaningView.setTextColor(Ui.color(this, R.color.text_secondary));
        }
        meaningView.setTextSize(13f);
        meaningView.setMaxLines(2);
        meaningView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams meaningParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        meaningParams.topMargin = Ui.dp(this, 6);
        card.addView(meaningView, meaningParams);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDetail(word);
            }
        });
        actionView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                removeWord(word, card, actionView);
            }
        });
        Anim.pressFeedback(card);
        if (SystemClock.uptimeMillis() < entranceUntil && position < 16) {
            Anim.riseIn(card, Math.min(position, 8) * 35L);
        }
        if (listContainer != null) {
            listContainer.addView(card);
        }
    }

    private void addTruncationFooter(int remaining) {
        TextView footer = new TextView(this);
        footer.setText("已显示前 " + MAX_ROWS + " 条，其余 " + Math.max(0, remaining) + " 条未展开");
        footer.setTextColor(Ui.color(this, R.color.text_tertiary));
        footer.setTextSize(11f);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 10));
        listContainer.addView(footer);
    }

    /** 行点击：OPPO 底部弹层显示 term / 词性·音标 / 释义（+ 例句、笔记）。 */
    private void showDetail(Word word) {
        if (word == null) {
            return;
        }
        String subtitle = detailSubtitle(word);
        StringBuilder body = new StringBuilder();
        String meaning = trim(word.meaning);
        body.append(meaning.isEmpty() ? "词库中暂无该词释义" : meaning);
        if (!trim(word.example).isEmpty()) {
            body.append("\n\n例句：").append(trim(word.example));
            if (!trim(word.exampleZh).isEmpty()) {
                body.append("\n").append(trim(word.exampleZh));
            }
        }
        if (!trim(word.note).isEmpty()) {
            body.append("\n\n笔记：").append(trim(word.note));
        }
        try {
            OppoSheet.content(this, trim(word.term), subtitle.isEmpty() ? null : subtitle,
                    body.toString(), "关闭");
        } catch (Throwable ignored) {
        }
    }

    private String detailSubtitle(Word word) {
        StringBuilder subtitle = new StringBuilder();
        String pos = trim(word.pos);
        String phonetic = trim(word.phonetic);
        if (!pos.isEmpty()) {
            subtitle.append(pos);
        }
        if (!phonetic.isEmpty()) {
            if (subtitle.length() > 0) {
                subtitle.append("  ");
            }
            subtitle.append(phonetic);
        }
        return subtitle.toString();
    }

    /* ------------------------------------------------------------------ */
    /* 移出 / 清空 / 开始练习                                                */
    /* ------------------------------------------------------------------ */

    private void removeWord(final Word word, final View card, final View source) {
        if (word == null || card == null || store == null) {
            return;
        }
        // 动画退场期间屏蔽再次点击，避免连点把刚移出的词条又 toggle 回来。
        source.setClickable(false);
        card.setClickable(false);
        Anim.pulse(source);
        try {
            if (isBookmarkMode()) {
                store.toggleBookmark(trim(word.term));
            } else {
                store.removeWrong(trim(word.term));
            }
        } catch (Throwable ignored) {
        }
        boolean wasResolved = false;
        for (int i = 0; i < shownWords.size(); i++) {
            Entry entry = shownWords.get(i);
            if (entry.word == word) {
                wasResolved = entry.resolved;
                shownWords.remove(i);
                break;
            }
        }
        if (wasResolved && resolvableCount > 0) {
            resolvableCount--;
        }
        totalCount = readTerms().size();
        Ui.toast(this, isBookmarkMode() ? "已移出生词本" : "已移出错题本");
        if (rowsTruncated) {
            entranceUntil = 0L;
            refresh();
            return;
        }
        card.animate().cancel();
        card.animate()
                .alpha(0f)
                .translationX(Ui.dp(this, 36))
                .setDuration(160L)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (listContainer != null) {
                            listContainer.removeView(card);
                        }
                        if (totalCount <= 0) {
                            entranceUntil = 0L;
                            refresh();
                        } else {
                            applyState();
                        }
                    }
                })
                .start();
    }

    private void confirmClear() {
        if (store == null) {
            return;
        }
        final int total = readTerms().size();
        if (total <= 0) {
            return;
        }
        String title = isBookmarkMode() ? "清空生词本" : "清空错题本";
        String message = isBookmarkMode()
                ? "将移除全部 " + total + " 个生词，此操作无法恢复。"
                : "将移除全部 " + total + " 个错题，此操作无法恢复。";
        try {
            OppoDialog.confirm(this, title, message, "清空", true, new OppoDialog.OnAction() {
                @Override
                public void onAction() {
                    try {
                        if (isBookmarkMode()) {
                            store.clearBookmarks();
                        } else {
                            store.clearWrong();
                        }
                    } catch (Throwable ignored) {
                    }
                    entranceUntil = 0L;
                    refresh();
                    Ui.toast(WordBookActivity.this,
                            isBookmarkMode() ? "生词本已清空" : "错题本已清空");
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /** 收集去重后的 term（保持词条顺序、最多 MAX_PRACTICE 个）并交给 LearnActivity。 */
    private void startPractice() {
        if (store == null) {
            return;
        }
        Set<String> terms = readTerms();
        if (terms.isEmpty()) {
            Ui.toast(this, "暂无可练习的单词");
            return;
        }
        Map<String, Word> index = buildWordIndex();
        LinkedHashSet<String> practice = new LinkedHashSet<>();
        for (String term : terms) {
            if (!index.containsKey(term)) {
                continue;
            }
            practice.add(term);
            if (practice.size() >= MAX_PRACTICE) {
                break;
            }
        }
        if (practice.isEmpty()) {
            Ui.toast(this, "暂无可练习的单词");
            return;
        }
        Intent intent = new Intent(this, LearnActivity.class);
        intent.putExtra(LEARN_EXTRA_TERMS, practice.toArray(new String[0]));
        intent.putExtra(LEARN_EXTRA_MODE, LEARN_MODE_BOOK);
        try {
            startActivity(intent);
            Ui.slideForward(this);
        } catch (Throwable t) {
            Ui.toast(this, "打开练习失败，请稍后再试");
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
