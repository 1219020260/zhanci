package com.zhanci.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Srs;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.model.Word;
import com.zhanci.app.model.WordState;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.FoldPosture;
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.SoundFx;
import com.zhanci.app.util.Input;
import com.zhanci.app.util.Speaker;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.WindowSize;
import com.zhanci.app.view.ConfettiView;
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
    public static final String EXTRA_TERMS = "terms";
    public static final String MODE_BOOK = "book";

    private App app;
    private Store store;
    private Deck deck;
    private Speaker speaker;
    private String mode = MODE_LEARN;
    private String[] extraTerms;

    private FrameLayout contentFrame;
    private LinearLayout learnBody;
    private View learnTopBar;
    private LinearLayout hoverDock;
    private FoldPosture fold;
    private ProgressBar progressBar;
    private TextView counterView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** 同步输入框时临时屏蔽 TextWatcher，避免自我递归。 */
    private boolean suppressSpellWatcher;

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
    private boolean spellHintUsed;
    private boolean lastSpellHinted;
    private String lastAnswerText = "";
    private boolean lastCorrectAnswer;
    private List<Option> currentOptions;

    private static final int QUESTION_EN_ZH = 0;
    private static final int QUESTION_ZH_EN = 1;
    private int questionType;
    private String restoredTyped = "";
    private boolean restoredAnswered;
    private boolean restoredLastCorrect = true;
    private boolean restoredHintUsed;

    private static final String STATE_MODE = "learn.state.mode";
    private static final String STATE_INDEX = "learn.state.index";
    private static final String STATE_ANSWERED = "learn.state.answered";
    private static final String STATE_CORRECT = "learn.state.correct";
    private static final String STATE_NEW = "learn.state.new";
    private static final String STATE_REVIEWED = "learn.state.reviewed";
    private static final String STATE_REQUEUED = "learn.state.requeued";
    private static final String STATE_STARTED = "learn.state.started";
    private static final String STATE_TIME_ADDED = "learn.state.time_added";
    private static final String STATE_QTYPE = "learn.state.qtype";
    private static final String STATE_TYPED = "learn.state.typed";
    private static final String STATE_ANSWERED_CURRENT = "learn.state.answered_current";
    private static final String STATE_HINT_USED = "learn.state.hint_used";
    private static final String STATE_LAST_HINTED = "learn.state.last_hinted";
    private static final String STATE_LAST_CORRECT = "learn.state.last_correct";
    private static final String STATE_TERMS = "learn.state.terms";
    private static final String STATE_FLAGS = "learn.state.flags";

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
        extraTerms = getIntent().getStringArrayExtra(EXTRA_TERMS);
        if (mode == null) {
            mode = MODE_LEARN;
        }
        if (!store.onboarded()) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_learning);
        Ui.edgeToEdge(this);
        WindowSize.applyOrientation(this, getResources().getConfiguration());
        Ui.padVertical(findViewById(R.id.root));
        contentFrame = findViewById(R.id.content_frame);
        learnBody = findViewById(R.id.learn_body);
        learnTopBar = findViewById(R.id.learn_top_bar);
        hoverDock = findViewById(R.id.hover_dock);
        Ui.adaptiveContentWidth(this, contentFrame, 720);
        progressBar = findViewById(R.id.learn_progress);
        counterView = findViewById(R.id.tv_counter);
        // 系统键盘弹出时（API 30+）让内容区自动让出 IME 高度，避免输入框被遮挡
        contentFrame.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int bottom = 0;
                if (Build.VERSION.SDK_INT >= 30) {
                    bottom = insets.getInsets(WindowInsets.Type.ime()).bottom;
                }
                if (v.getPaddingBottom() != bottom) {
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), bottom);
                }
                return insets;
            }
        });
        contentFrame.requestApplyInsets();
        fold = new FoldPosture(this);
        fold.start(new FoldPosture.Listener() {
            @Override
            public void onPostureChanged(FoldPosture posture) {
                applyHoverLayout();
                syncHoverDock();
            }
        });
        applyHoverLayout();
        learnBody.post(new Runnable() {
            @Override
            public void run() {
                applyHoverLayout();
                syncHoverDock();
            }
        });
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
        boolean restored = savedInstanceState != null && restoreSession(savedInstanceState);
        if (!restored) {
            startedAt = System.currentTimeMillis();
            buildSession();
        }
        if (queue.isEmpty()) {
            finish();
            return;
        }
        updateTop();
        showCurrent();
        if (restored && restoredAnswered) {
            // 已作答但还没点「继续」：直接回到结果页，避免重复计分
            answeredCurrent = true;
            spellHintUsed = restoredHintUsed;
            lastSpellHinted = restoredHintUsed;
            showFeedback(restoredLastCorrect);
        } else {
            applyRestoredInput();
        }
        Input.enhance(getWindow().getDecorView());
    }

    /**
     * 旋转以外的重建（例如显示大小 / 进程回收）也要保住本轮进度：
     * 队列、序号、答题统计、已输入字母都序列化到 Bundle。
     */
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (queue.isEmpty()) {
            return;
        }
        outState.putString(STATE_MODE, mode);
        outState.putInt(STATE_INDEX, index);
        outState.putInt(STATE_ANSWERED, answered);
        outState.putInt(STATE_CORRECT, correctAnswers);
        outState.putInt(STATE_NEW, newLearned);
        outState.putInt(STATE_REVIEWED, reviewed);
        outState.putInt(STATE_REQUEUED, wrongRequeued);
        outState.putLong(STATE_STARTED, startedAt);
        outState.putBoolean(STATE_TIME_ADDED, timeAdded);
        outState.putInt(STATE_QTYPE, questionType);
        outState.putString(STATE_TYPED, typed);
        outState.putBoolean(STATE_ANSWERED_CURRENT, answeredCurrent);
        outState.putBoolean(STATE_HINT_USED, spellHintUsed);
        outState.putBoolean(STATE_LAST_HINTED, lastSpellHinted);
        outState.putBoolean(STATE_LAST_CORRECT, lastCorrectAnswer);
        ArrayList<String> terms = new ArrayList<>();
        ArrayList<String> flags = new ArrayList<>();
        for (Item item : queue) {
            terms.add(item.word.term);
            flags.add((item.isNew ? "1" : "0") + ","
                    + (item.redo ? "1" : "0") + ","
                    + (item.spell ? "1" : "0"));
        }
        outState.putStringArrayList(STATE_TERMS, terms);
        outState.putStringArrayList(STATE_FLAGS, flags);
    }

    private boolean restoreSession(Bundle state) {
        ArrayList<String> terms = state.getStringArrayList(STATE_TERMS);
        ArrayList<String> flags = state.getStringArrayList(STATE_FLAGS);
        if (terms == null || flags == null || terms.isEmpty() || terms.size() != flags.size()
                || deck == null) {
            return false;
        }
        ArrayList<Item> restoredQueue = new ArrayList<>();
        for (int i = 0; i < terms.size(); i++) {
            Word word = findWord(terms.get(i));
            if (word == null) {
                return false;
            }
            String[] parts = flags.get(i).split(",");
            restoredQueue.add(new Item(word,
                    parts.length > 0 && "1".equals(parts[0]),
                    parts.length > 1 && "1".equals(parts[1]),
                    parts.length > 2 && "1".equals(parts[2])));
        }
        mode = state.getString(STATE_MODE, mode);
        queue.clear();
        queue.addAll(restoredQueue);
        index = Math.max(0, Math.min(state.getInt(STATE_INDEX, 0), queue.size() - 1));
        answered = state.getInt(STATE_ANSWERED, 0);
        correctAnswers = state.getInt(STATE_CORRECT, 0);
        newLearned = state.getInt(STATE_NEW, 0);
        reviewed = state.getInt(STATE_REVIEWED, 0);
        wrongRequeued = state.getInt(STATE_REQUEUED, 0);
        startedAt = state.getLong(STATE_STARTED, System.currentTimeMillis());
        timeAdded = state.getBoolean(STATE_TIME_ADDED, false);
        questionType = state.getInt(STATE_QTYPE, QUESTION_EN_ZH);
        restoredTyped = state.getString(STATE_TYPED, "");
        restoredAnswered = state.getBoolean(STATE_ANSWERED_CURRENT, false);
        restoredLastCorrect = state.getBoolean(STATE_LAST_CORRECT, true);
        restoredHintUsed = state.getBoolean(STATE_HINT_USED, false);
        return true;
    }

    private Word findWord(String term) {
        for (Word word : deck.words) {
            if (word.term.equals(term)) {
                return word;
            }
        }
        return null;
    }

    private void applyRestoredInput() {
        if (restoredTyped == null || restoredTyped.isEmpty()) {
            return;
        }
        EditText input = contentFrame.findViewById(R.id.et_spell);
        if (input == null) {
            restoredTyped = "";
            return;
        }
        suppressSpellWatcher = true;
        input.setText(restoredTyped);
        input.setSelection(restoredTyped.length());
        suppressSpellWatcher = false;
        typed = restoredTyped;
        LetterSlotsView slots = contentFrame.findViewById(R.id.slots);
        if (slots != null) {
            slots.setTyped(restoredTyped);
        }
        restoredTyped = "";
    }

    /**
     * 悬停（半折）布局：内容与主要操作分置折痕两侧。
     * 横折（TableTop）：上内容、下操作；竖折（Book）：左内容、右操作。
     * 折痕坐标拿不到或不合理时退回「单侧展示 + 内容避让」，不做激进分栏。
     */
    private void applyHoverLayout() {
        if (learnBody == null || hoverDock == null) {
            return;
        }
        LinearLayout.LayoutParams contentParams =
                (LinearLayout.LayoutParams) contentFrame.getLayoutParams();
        LinearLayout.LayoutParams dockParams =
                (LinearLayout.LayoutParams) hoverDock.getLayoutParams();
        boolean active = fold != null && fold.isHalfOpened()
                && !WindowSize.isMultiWindow(this);
        if (!active) {
            learnBody.setOrientation(LinearLayout.VERTICAL);
            contentParams.width = LinearLayout.LayoutParams.MATCH_PARENT;
            contentParams.height = 0;
            contentParams.weight = 1f;
            dockParams.width = LinearLayout.LayoutParams.MATCH_PARENT;
            dockParams.height = LinearLayout.LayoutParams.WRAP_CONTENT;
            dockParams.weight = 0f;
            dockParams.leftMargin = 0;
            dockParams.topMargin = 0;
            setTopBarRightMargin(0);
            contentFrame.setLayoutParams(contentParams);
            hoverDock.setLayoutParams(dockParams);
            hoverDock.setVisibility(View.GONE);
            return;
        }
        int[] location = new int[2];
        learnBody.getLocationOnScreen(location);
        Rect hinge = fold.hingeBounds();
        int crease = fold.creaseThicknessPx();
        int bodyWidth = Math.max(1, learnBody.getWidth());
        int bodyHeight = Math.max(1, learnBody.getHeight());
        int minimum = Ui.dp(this, 150);
        if (fold.isVerticalCreaseOnScreen()) {
            int rightWidth = WindowSize.widthPx(this) - (hinge.left + crease / 2) - location[0];
            if (rightWidth < minimum || rightWidth > bodyWidth * 0.78f) {
                rightWidth = Math.max(minimum, bodyWidth / 2);
            }
            learnBody.setOrientation(LinearLayout.HORIZONTAL);
            contentParams.width = 0;
            contentParams.height = LinearLayout.LayoutParams.MATCH_PARENT;
            contentParams.weight = 1f;
            dockParams.width = rightWidth;
            dockParams.height = LinearLayout.LayoutParams.MATCH_PARENT;
            dockParams.weight = 0f;
            dockParams.leftMargin = Ui.dp(this, 8);
            dockParams.topMargin = 0;
            setTopBarRightMargin(rightWidth + Ui.dp(this, 8));
            hoverDock.setOrientation(LinearLayout.VERTICAL);
        } else {
            int lowerHeight = WindowSize.heightPx(this) - (hinge.top + crease / 2) - location[1];
            if (lowerHeight < minimum || lowerHeight > bodyHeight * 0.78f) {
                lowerHeight = Math.max(minimum, bodyHeight / 2);
            }
            learnBody.setOrientation(LinearLayout.VERTICAL);
            contentParams.width = LinearLayout.LayoutParams.MATCH_PARENT;
            contentParams.height = 0;
            contentParams.weight = 1f;
            dockParams.width = LinearLayout.LayoutParams.MATCH_PARENT;
            dockParams.height = lowerHeight;
            dockParams.weight = 0f;
            dockParams.leftMargin = 0;
            dockParams.topMargin = Ui.dp(this, 8);
            setTopBarRightMargin(0);
            hoverDock.setOrientation(LinearLayout.VERTICAL);
        }
        contentFrame.setLayoutParams(contentParams);
        hoverDock.setLayoutParams(dockParams);
        hoverDock.setVisibility(View.VISIBLE);
    }

    private void setTopBarRightMargin(int margin) {
        if (learnTopBar == null) {
            return;
        }
        LinearLayout.LayoutParams params =
                (LinearLayout.LayoutParams) learnTopBar.getLayoutParams();
        if (params.rightMargin != margin) {
            params.rightMargin = margin;
            learnTopBar.setLayoutParams(params);
        }
    }

    /** 悬停态下把当前阶段的主要操作镜像到折痕另一侧，内容区保持可读。 */
    private void syncHoverDock() {
        if (hoverDock == null) {
            return;
        }
        hoverDock.removeAllViews();
        if (fold == null || !fold.isHalfOpened() || contentFrame.getChildCount() == 0) {
            hoverDock.setVisibility(View.GONE);
            return;
        }
        View options = contentFrame.findViewById(R.id.options_container);
        if (options instanceof LinearLayout && ((LinearLayout) options).getChildCount() > 0) {
            LinearLayout container = (LinearLayout) options;
            String[] letters = {"A", "B", "C", "D"};
            for (int i = 0; i < container.getChildCount(); i++) {
                final View optionView = container.getChildAt(i);
                String label = ((TextView) optionView).getText().toString();
                label = label.replaceFirst("^[A-D]\\.\\s*", "");
                TextView button = dockButton(letters[i] + ". " + label);
                button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        optionView.performClick();
                    }
                });
                hoverDock.addView(button);
            }
            hoverDock.setVisibility(View.VISIBLE);
            return;
        }
        View remember = contentFrame.findViewById(R.id.btn_remember);
        if (remember != null && remember.getVisibility() == View.VISIBLE) {
            addDockMirror(remember, getString(R.string.learn_remember));
            return;
        }
        View feedback = contentFrame.findViewById(R.id.btn_fb_continue);
        if (feedback != null && feedback.getVisibility() == View.VISIBLE) {
            addDockMirror(feedback, getString(R.string.learn_continue));
            return;
        }
        EditText spellInput = contentFrame.findViewById(R.id.et_spell);
        if (spellInput != null) {
            TextView submit = dockButton(getString(R.string.learn_spell_submit));
            submit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    maybeAutoCheck();
                }
            });
            hoverDock.addView(submit);
            View hint = contentFrame.findViewById(R.id.btn_hint);
            if (hint != null) {
                addDockMirror(hint, getString(R.string.learn_hint));
            }
            hoverDock.setVisibility(View.VISIBLE);
            return;
        }
        View home = contentFrame.findViewById(R.id.btn_summary_home);
        if (home != null) {
            addDockMirror(home, getString(R.string.summary_home));
            View again = contentFrame.findViewById(R.id.btn_summary_again);
            if (again != null) {
                addDockMirror(again, getString(R.string.summary_again));
            }
            View spell = contentFrame.findViewById(R.id.btn_summary_spell);
            if (spell != null) {
                addDockMirror(spell, getString(R.string.summary_spell));
            }
            hoverDock.setVisibility(View.VISIBLE);
        }
    }

    private void addDockMirror(final View source, String label) {
        TextView button = dockButton(label);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                source.performClick();
            }
        });
        hoverDock.addView(button);
    }

    private TextView dockButton(String label) {
        TextView button = new TextView(this);
        button.setText(label);
        button.setTextSize(15);
        button.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                android.graphics.Typeface.NORMAL));
        button.setTextColor(Ui.color(this, R.color.white));
        button.setBackgroundResource(R.drawable.bg_btn_primary);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(Ui.dp(this, 18), Ui.dp(this, 12), Ui.dp(this, 18), Ui.dp(this, 12));
        button.setMinHeight(Ui.dp(this, 48));
        button.setClickable(true);
        button.setFocusable(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 8);
        button.setLayoutParams(params);
        return button;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        WindowSize.applyOrientation(this, newConfig);
        Ui.edgeToEdge(this);
        if (fold != null) {
            fold.notifyNow();
        }
        applyHoverLayout();
        syncHoverDock();
        Input.enhance(getWindow().getDecorView());
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN
                && !event.isCtrlPressed() && !event.isAltPressed()) {
            boolean typing = getCurrentFocus() instanceof EditText;
            if (!typing) {
                int option = event.getKeyCode() - KeyEvent.KEYCODE_1;
                if (option >= 0 && option <= 3 && clickOption(option)) {
                    return true;
                }
                int keyCode = event.getKeyCode();
                if (keyCode == KeyEvent.KEYCODE_ENTER
                        || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                        || keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                    if (clickPrimary()) {
                        return true;
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private boolean clickOption(int index) {
        View container = contentFrame.findViewById(R.id.options_container);
        if (container instanceof LinearLayout) {
            LinearLayout options = (LinearLayout) container;
            if (index < options.getChildCount()) {
                View option = options.getChildAt(index);
                if (option.isClickable()) {
                    option.performClick();
                    return true;
                }
            }
        }
        return false;
    }

    private boolean clickPrimary() {
        int[] ids = {R.id.btn_remember, R.id.btn_fb_continue,
                R.id.btn_summary_again, R.id.btn_summary_home};
        for (int id : ids) {
            View view = contentFrame.findViewById(id);
            if (view != null && view.getVisibility() == View.VISIBLE && view.isClickable()) {
                view.performClick();
                return true;
            }
        }
        return false;
    }

    private void buildSession() {
        if (extraTerms != null && extraTerms.length > 0) {
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (String term : extraTerms) {
                if (term == null || term.trim().isEmpty() || !seen.add(term)) {
                    continue;
                }
                com.zhanci.app.model.Word found = null;
                for (com.zhanci.app.model.Deck d : app.decks()) {
                    com.zhanci.app.model.Word w = d.byTerm.get(term);
                    if (w != null) {
                        found = w;
                        break;
                    }
                }
                if (found != null) {
                    queue.add(new Item(found, false, false, false));
                }
            }
            if (queue.isEmpty()) {
                Ui.toast(this, getString(R.string.learn_empty_practice));
            }
            return;
        }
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

    private void updateTop() {
        int total = Math.max(1, queue.size());
        progressBar.setMax(total);
        Anim.progressTo(progressBar, Math.min(index, total));
        int shown = Math.min(index + 1, total);
        counterView.setText(shown + " / " + total);
    }

    /** 弹出系统键盘（英文布局）。 */
    private void showSystemKeyboard(final EditText input) {
        if (input == null) {
            return;
        }
        input.requestFocus();
        input.setSelection(input.getText().length());
        input.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) {
                    return;
                }
                try {
                    InputMethodManager imm = (InputMethodManager)
                            getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
                    }
                } catch (Throwable ignored) {
                }
            }
        }, 160L);
        // 兼容部分机型 adjustNothing 不自动上移：把输入框滚到键盘上方的安全位置
        input.postDelayed(new Runnable() {
            @Override
            public void run() {
                View phase = contentFrame.getChildAt(0);
                if (phase instanceof ScrollView) {
                    int target = Math.max(0,
                            input.getTop() - Ui.dp(LearnActivity.this, 150));
                    ((ScrollView) phase).smoothScrollTo(0, target);
                }
            }
        }, 360L);
    }

    /** 收起系统键盘（进入反馈 / 结果 / 退出时）。 */
    private void hideSystemKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager)
                    getSystemService(Context.INPUT_METHOD_SERVICE);
            View focus = getCurrentFocus();
            if (imm != null) {
                if (focus != null) {
                    imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
                } else if (contentFrame != null) {
                    imm.hideSoftInputFromWindow(contentFrame.getWindowToken(), 0);
                }
            }
            if (focus != null) {
                focus.clearFocus();
            }
        } catch (Throwable ignored) {
        }
    }

    private View inflatePhase(int layoutId) {
        View view = LayoutInflater.from(this).inflate(layoutId, contentFrame, false);
        contentFrame.removeAllViews();
        contentFrame.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Anim.phaseIn(view);
        // 等本阶段控件（选项、按钮）全部挂载后，再同步悬停态的操作区
        view.post(new Runnable() {
            @Override
            public void run() {
                syncHoverDock();
            }
        });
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
        spellHintUsed = false;
        lastSpellHinted = false;
        typed = "";
        lastRequeued = false;
        lastAnswerText = "";
        hideSystemKeyboard();
        updateTop();
        if (currentItem.spell) {
            showSpell();
        } else if (currentItem.isNew && !currentItem.redo) {
            showLearnCard();
        } else {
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
        TextView pageView = view.findViewById(R.id.tv_page);
        if (word.page > 0) {
            pageView.setText("workbook".equals(deck.id)
                    ? "练习册 P" + word.page
                    : getString(R.string.learn_page_tag, word.page));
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
                speaker.speak(word.term, true);
            }
        });
        view.findViewById(R.id.btn_remember).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showChoice();
            }
        });
        // 学习卡：emoji 弹入后，标签/单词/词性/释义/例句/按钮依次错峰上浮
        Anim.staggerIn(45L, view.findViewById(R.id.tv_tag),
                view.findViewById(R.id.tv_term),
                (View) posView.getParent(),
                view.findViewById(R.id.tv_meaning),
                exampleCard,
                view.findViewById(R.id.btn_remember));
        if (pageView.getVisibility() == View.VISIBLE) {
            Anim.pop(pageView, 220L);
        }
        Anim.pressFeedback(view.findViewById(R.id.btn_speak),
                view.findViewById(R.id.btn_remember));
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
                    speaker.speak(word.term, true);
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
            Anim.pressFeedback(optionView);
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
        Anim.staggerOptions(optionsContainer);
        // 题干先落位，四个选项随后依次滑入
        Anim.staggerIn(40L, view.findViewById(R.id.tv_tag),
                view.findViewById(R.id.tv_prompt),
                view.findViewById(R.id.tv_question_word),
                view.findViewById(R.id.tv_question_phonetic));
        Anim.riseIn(choiceSpeak, 170L);
        Anim.pressFeedback(choiceSpeak);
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
        lastCorrectAnswer = chosen.correct;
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
                optionView.animate().alpha(0.5f).setDuration(180L).start();
            }
        }
        if (store.haptic()) {
            if (chosen.correct) {
                Haptics.confirm();
            } else {
                Haptics.error();
            }
        }
        if (chosen.correct) {
            SoundFx.correct();
        } else {
            SoundFx.wrong();
        }
        if (chosen.correct) {
            Anim.pulse(chosenView);
        } else {
            Anim.shake(container);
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
        final TextView hintTip = view.findViewById(R.id.tv_hint_tip);
        final LetterSlotsView slots = view.findViewById(R.id.slots);
        if (slots != null) {
            slots.setWord(word.term);
            slots.setTyped("");
            Anim.riseIn(slots, 150L);
            slots.animateIn();
        }
        final EditText input = view.findViewById(R.id.et_spell);
        if (input != null) {
            // 隐藏输入源：系统英文键盘（可见密码 + 禁止联想 + 强制 ASCII）
            input.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_FORCE_ASCII);
            input.setRawInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            input.setSingleLine(true);
            input.setFilters(new InputFilter[]{
                    new InputFilter.LengthFilter(word.term.length())});
            suppressSpellWatcher = true;
            input.setText("");
            suppressSpellWatcher = false;
            input.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (suppressSpellWatcher) {
                        return;
                    }
                    String raw = s == null ? "" : s.toString();
                    int max = word.term.length();
                    StringBuilder builder = new StringBuilder(raw.length());
                    for (int i = 0; i < raw.length() && builder.length() < max; i++) {
                        char ch = raw.charAt(i);
                        if (ch >= 'a' && ch <= 'z') {
                            builder.append(ch);
                        } else if (ch >= 'A' && ch <= 'Z') {
                            builder.append((char) (ch - 'A' + 'a'));
                        }
                    }
                    String cleaned = builder.toString();
                    if (!cleaned.equals(raw)) {
                        suppressSpellWatcher = true;
                        input.setText(cleaned);
                        input.setSelection(cleaned.length());
                        suppressSpellWatcher = false;
                    }
                    typed = cleaned;
                    if (slots != null) {
                        slots.setTyped(cleaned);
                        slots.setResult(null);
                    }
                    hintTip.setText(cleaned.length() == 0
                            ? "输完自动检查"
                            : "已输入 " + cleaned.length() + " / " + max);
                    maybeAutoCheck();
                }
            });
            input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                    if (actionId == EditorInfo.IME_ACTION_DONE) {
                        maybeAutoCheck();
                        return true;
                    }
                    return false;
                }
            });
            showSystemKeyboard(input);
        }
        final EditText inputView = input;
        if (slots != null) {
            slots.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showSystemKeyboard(inputView);
                }
            });
        }
        // 点击页面空白处同样唤起系统键盘（按钮区域由按钮自己消费点击）
        final View clickArea;
        if (view instanceof ScrollView && ((ScrollView) view).getChildAt(0) != null) {
            clickArea = ((ScrollView) view).getChildAt(0);
        } else {
            clickArea = view;
        }
        clickArea.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSystemKeyboard(inputView);
            }
        });
        final TextView hintTipView = hintTip;
        view.findViewById(R.id.btn_hint).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (answeredCurrent || inputView == null
                        || typed.length() >= word.term.length()) {
                    return;
                }
                Haptics.tick();
                spellHintUsed = true;
                String next = typed + word.term.toLowerCase().charAt(typed.length());
                inputView.setText(next);
                inputView.setSelection(next.length());
                hintTipView.setText("已提示 " + next.length() + " 个字母");
            }
        });
        View speakButton = view.findViewById(R.id.btn_spell_speak);
        speakButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speaker.speak(word.term, true);
            }
        });
        // 拼写页：释义 / 系统输入框 / 提示按钮依次出现
        Anim.staggerIn(45L, view.findViewById(R.id.tv_tag),
                view.findViewById(R.id.tv_spell_meaning),
                metaView,
                view.findViewById(R.id.tv_spell_example));
        Anim.riseIn((View) view.findViewById(R.id.btn_hint).getParent(), 220L);
        Anim.pressFeedback(view.findViewById(R.id.btn_hint), speakButton);
        if (store.autoSpeak()) {
            // 进入拼写题自动朗读一次（只读英文单词）
            speaker.speak(word.term);
        }
    }

    private void maybeAutoCheck() {
        if (answeredCurrent || currentItem == null || !currentItem.spell) {
            return;
        }
        if (typed.length() < currentItem.word.term.length()) {
            return;
        }
        answeredCurrent = true;
        lastSpellHinted = spellHintUsed;
        final boolean correct = typed.equalsIgnoreCase(currentItem.word.term) && !lastSpellHinted;
        lastAnswerText = typed;
        lastCorrectAnswer = correct;
        record(correct);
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
        LetterSlotsView slots = contentFrame.findViewById(R.id.slots);
        if (slots != null) {
            slots.setResult(correct);
            if (correct) {
                Anim.pulse(slots);
            } else {
                slots.shake();
            }
        }
        hideSystemKeyboard();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                showFeedback(correct);
            }
        }, correct ? 260L : 520L);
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
        hideSystemKeyboard();
        View view = inflatePhase(R.layout.view_feedback);
        Word word = currentItem.word;
        TextView fbEmoji = view.findViewById(R.id.tv_fb_emoji);
        fbEmoji.setText(correct ? "✅" : "❌");
        Anim.pop(fbEmoji);
        ((TextView) view.findViewById(R.id.tv_fb_title)).setText(
                correct ? R.string.learn_correct
                        : (lastSpellHinted ? R.string.learn_hint_used : R.string.learn_wrong));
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
            if (lastSpellHinted) {
                sub.setText("这一题用了提示，不算通过。\n" + requeue);
            } else {
                sub.setText(answer + requeue);
            }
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
        final android.widget.TextView bookmark = view.findViewById(R.id.btn_fb_bookmark);
        if (bookmark != null) {
            final boolean[] marked = {store.isBookmarked(word.term)};
            bookmark.setText(marked[0] ? "★ 已加入生词本" : "☆ 加入生词本");
            bookmark.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    marked[0] = store.toggleBookmark(word.term);
                    bookmark.setText(marked[0] ? "★ 已加入生词本" : "☆ 加入生词本");
                    Anim.pulse(bookmark);
                    Ui.toast(LearnActivity.this, getString(marked[0]
                            ? R.string.bookmarked : R.string.unbookmarked));
                }
            });
        }
        view.findViewById(R.id.btn_fb_speak).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speaker.speak(word.term, true);
            }
        });
        view.findViewById(R.id.btn_fb_continue).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                index++;
                showCurrent();
            }
        });
        // 反馈页：emoji 弹入后，标题/说明/单词/释义/例句依次上浮，按钮最后落位
        Anim.staggerIn(45L, view.findViewById(R.id.tv_fb_title),
                view.findViewById(R.id.tv_fb_sub),
                view.findViewById(R.id.tv_fb_word),
                phonetic,
                view.findViewById(R.id.tv_fb_meaning),
                exampleCard);
        Anim.riseIn(view.findViewById(R.id.btn_fb_speak), 300L);
        Anim.riseIn(view.findViewById(R.id.btn_fb_continue), 350L);
        Anim.pressFeedback(view.findViewById(R.id.btn_fb_speak),
                view.findViewById(R.id.btn_fb_continue));
        if (store.autoSpeak()) {
            speaker.speak(word.term);
        }
    }

    private void showSummary() {
        summaryShown = true;
        handler.removeCallbacksAndMessages(null);
        hideSystemKeyboard();
        if (!timeAdded) {
            timeAdded = true;
            long elapsed = System.currentTimeMillis() - startedAt;
            store.addStudySeconds((int) (elapsed / 1000L));
        }
        inflatePhase(R.layout.view_summary);
        View view = contentFrame.getChildAt(0);
        TextView emoji = view.findViewById(R.id.tv_summary_emoji);
        TextView title = view.findViewById(R.id.tv_summary_title);
        TextView sub = view.findViewById(R.id.tv_summary_sub);
        View statsColumn = (View) view.findViewById(R.id.tv_sum_new).getParent();
        final View statsCard = statsColumn.getParent() instanceof View
                ? (View) statsColumn.getParent() : statsColumn;
        View homeButton = view.findViewById(R.id.btn_summary_home);
        View againButton = view.findViewById(R.id.btn_summary_again);
        final View spellButton = view.findViewById(R.id.btn_summary_spell);

        boolean goalDone = store.learnedToday() >= store.goal();
        int goal = store.goal();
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

        Anim.progressTo(progressBar, progressBar.getMax());
        counterView.setText("完成");

        view.findViewById(R.id.btn_summary_home).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Anim.slideBack(LearnActivity.this);
                finish();
            }
        });
        againButton.setOnClickListener(new View.OnClickListener() {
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
                    Anim.slideBack(LearnActivity.this);
                    finish();
                } else {
                    recreate();
                }
            }
        });
        if (!MODE_SPELL.equals(mode) && store.learnedCount(deck) > 0) {
            spellButton.setVisibility(View.VISIBLE);
            spellButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(LearnActivity.this, LearnActivity.class)
                            .putExtra(EXTRA_MODE, MODE_SPELL));
                    Anim.slideBack(LearnActivity.this);
                    finish();
                }
            });
        }

        // 结果页：emoji 弹入 → 标题/副标题/统计卡/按钮依次上浮 → 数字滚动
        Anim.pop(emoji);
        Anim.staggerIn(55L, title, sub, statsCard, homeButton, againButton);
        if (spellButton.getVisibility() == View.VISIBLE) {
            Anim.riseIn(spellButton, 275L);
        }
        int accuracy = answered == 0 ? 0 : Math.round(correctAnswers * 100f / answered);
        Anim.countUp((TextView) view.findViewById(R.id.tv_sum_new), 0, newLearned, "%d", 190L);
        Anim.countUp((TextView) view.findViewById(R.id.tv_sum_review), 0, reviewed, "%d", 260L);
        Anim.countUp((TextView) view.findViewById(R.id.tv_sum_acc), 0, accuracy, "%d%%", 330L);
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
        Anim.pressFeedback(homeButton, againButton, spellButton);

        if (goalDone || !MODE_LEARN.equals(mode)) {
            final ConfettiView confetti = new ConfettiView(this);
            contentFrame.addView(confetti, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            confetti.setClickable(false);
            final boolean strong = goalDone;
            confetti.post(new Runnable() {
                @Override
                public void run() {
                    // 尺寸就绪后再绽放；目标达成时多一波彩带，但粒子数固定，不卡顿
                    if (contentFrame.indexOfChild(confetti) >= 0) {
                        confetti.burst(strong ? 2 : 1);
                    }
                }
            });
        }
    }

    private void confirmExit() {
        hideSystemKeyboard();
        if (summaryShown || answered == 0) {
            Anim.slideBack(this);
            finish();
            return;
        }
        OppoDialog.confirmWithCancel(this, getString(R.string.learn_exit_title),
                getString(R.string.learn_exit_msg),
                getString(R.string.learn_continue_study), getString(R.string.learn_exit), true,
                new OppoDialog.OnAction() {
                    @Override
                    public void onAction() {
                        Anim.slideBack(LearnActivity.this);
                        finish();
                    }
                });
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
        if (fold != null) {
            fold.stop();
            fold = null;
        }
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