package com.zhanci.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.net.Uri;
import android.app.TimePickerDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.data.CustomDeckRepository;
import com.zhanci.app.model.Deck;
import com.zhanci.app.reminder.ReminderScheduler;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.DeviceBrand;
import com.zhanci.app.util.FoldPosture;
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.Input;
import com.zhanci.app.util.SoundFx;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.UpdateChecker;
import com.zhanci.app.util.UpdateStoryContent;
import com.zhanci.app.util.UpdateDownloader;
import com.zhanci.app.update.UpdateInstaller;
import com.zhanci.app.util.WindowSize;
import com.zhanci.app.view.FluidBackgroundView;
import com.zhanci.app.view.ForestView;
import com.zhanci.app.view.HeatmapView;
import com.zhanci.app.view.RingView;
import com.zhanci.app.widget.WidgetUpdater;
import com.zhanci.app.widget.ZhanCiWidgetProvider;

public class MainActivity extends Activity {

    private static final int REQUEST_NOTIFICATIONS = 501;
    private static final int REQUEST_EXPORT_BACKUP = 601;
    private static final int REQUEST_IMPORT_BACKUP = 602;
    private static final int REQUEST_IMPORT_DECK = 603;
    private static final String STATE_TAB = "hyperos_current_tab";

    private App app;
    private Store store;
    private Deck deck;

    private FrameLayout contentFrame;
    private FrameLayout contentArea;
    private LinearLayout bottomNavContainer;
    private LinearLayout bottomNav;
    private LinearLayout navRail;
    private LinearLayout[] navItems;
    private ImageView[] navIcons;
    private TextView[] navLabels;
    private LinearLayout[] railItems;
    private ImageView[] railIcons;
    private TextView[] railLabels;
    private View[] panels;
    private int currentTab;
    private boolean tabShown;
    private boolean homeWide;
    private FoldPosture fold;

    // 动画状态：只有数值真正变化时才滚动 / 重播，避免回到前台反复入场
    private int shownRingLearned = -1;
    private int shownRingGoal = -1;
    private int shownHomeStatLearned = -1;
    private int shownHomeStatMastered = -1;
    private int shownHomeStatDays = -1;
    private int shownBookPercent = -1;
    private int shownStatsLearned = -1;
    private int shownStatsMastered = -1;
    private int shownStatsAccuracy = -1;
    private int shownStatsDays = -1;

    private View panelHome;
    private View panelBooks;
    private View panelStats;
    private View panelProfile;

    private TextView tvGreeting;
    private TextView tvDate;
    private TextView tvStreak;
    private TextView tvDeckName;
    private TextView tvPlanRemain;
    private TextView tvPlanSub;
    private TextView tvGuestNotice;
    private TextView tvRingNum;
    private RingView ring;
    private TextView tvReviewSub;
    private TextView btnStart;
    private TextView tvStatLearned;
    private TextView tvStatMastered;
    private TextView tvStatDays;
    private ForestView forestView;
    private TextView tvForestCount;
    private TextView tvForestSub;
    private UpdateNoticeDialog updateNoticeDialog;
    private boolean autoUpdateChecked;
    private UpdateDownloader updateDownloader;
    private UpdateDownloadDialog updateDownloadDialog;

    private static final String[][] QUOTES = {
            {"A little progress each day adds up to big results.", "每天进步一点点，日积月累就是大成就。"},
            {"You don't have to be great to start, but you have to start to be great.", "不必等厉害了才开始，开始了才会变厉害。"},
            {"Small steps every day.", "每天一小步，也能走到很远。"},
            {"The expert in anything was once a beginner.", "任何高手都曾是新手的开始。"},
            {"Discipline beats motivation.", "自律，比一时的热情更可靠。"},
            {"One word at a time, one day at a time.", "一次一个词，一天进一步。"},
            {"Mistakes are proof that you are trying.", "犯错，说明你在努力。"},
            {"Your future self will thank you.", "未来的你，会感谢现在坚持的自己。"},
            {"Keep going. You're closer than you think.", "再坚持一下，你比想象中更接近目标。"},
            {"Consistency is the key.", "坚持，是唯一的捷径。"},
            {"Every review counts.", "每一次复习都算数。"},
            {"Don't quit. One more word.", "别放弃，再记一个词。"},
            {"Progress, not perfection.", "追求进步，不必追求完美。"},
            {"The best time to start was yesterday. The next best time is now.", "最好的开始是昨天，其次就是现在。"}
    };

    private View quoteCard;
    private TextView tvQuoteEn;
    private TextView tvQuoteZh;
    private TextView tvQuoteHint;
    private int quoteIndex;
    private boolean quoteAnimating;
    private final Handler quoteHandler = new Handler(Looper.getMainLooper());
    private final Runnable quoteRunnable = new Runnable() {
        @Override
        public void run() {
            nextQuote(true);
            quoteHandler.postDelayed(this, 8000L);
        }
    };

    private FrameLayout btnSwitchBook;
    private TextView tvBookEmoji;
    private TextView tvBookName;
    private TextView tvBookSub;
    private TextView tvBookProgress;
    private TextView tvBookPercent;
    private TextView tvBookSource;
    private TextView tvBookSourceTitle;
    private ProgressBar bookProgress;
    private TextView btnWordList;
    private TextView btnPracticeChoice;
    private TextView btnPracticeSpell;
    private TextView btnPracticeTranslate;
    private TextView btnPracticeExam;
    private TextView btnWordBook;
    private TextView btnWrongBook;
    private TextView btnImportDeck;

    private TextView tvStatsLearned;
    private TextView tvStatsMastered;
    private TextView tvStatsAccuracy;
    private TextView tvStatsDays;
    private HeatmapView heatmap;
    private TextView tvMasteryMastered;
    private TextView tvMasteryLearning;
    private TextView tvMasteryNew;
    private ProgressBar barMastered;
    private ProgressBar barLearning;
    private ProgressBar barNew;
    private TextView tvMemoryStrength;

    private TextView tvProfileName;
    private TextView tvProfileSub;
    private TextView tvGoalValue;
    private Switch switchSpeak;
    private Switch switchHaptic;
    private Switch switchAnswerSound;
    private Switch switchOnlineSpeak;
    private View rowSpeech;
    private View rowCheckUpdate;
    private Switch switchReminder;
    private TextView tvReminderTime;
    private View rowReminderTime;
    private View dividerReminderTime;
    private boolean updatingReminderSwitch;
    private TextView tvFooter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        app = App.get(this);
        store = app.store();
        deck = app.deck();
        if (!store.onboarded()) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        WindowSize.applyOrientation(this, getResources().getConfiguration());
        Ui.edgeToEdge(this);
        contentFrame = findViewById(R.id.content_frame);
        contentArea = findViewById(R.id.content_area);
        bottomNavContainer = findViewById(R.id.bottom_nav_container);
        bottomNav = findViewById(R.id.bottom_nav);
        navRail = findViewById(R.id.nav_rail);
        Ui.padTop(contentFrame);
        Ui.padTop(navRail);
        Ui.padBottom(bottomNavContainer);

        contentFrame.addView(new FluidBackgroundView(this), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LayoutInflater inflater = LayoutInflater.from(this);
        homeWide = WindowSize.isExpanded(this);
        panelHome = inflateHome(inflater);
        panelBooks = inflater.inflate(R.layout.panel_books, contentFrame, false);
        panelStats = inflater.inflate(R.layout.panel_stats, contentFrame, false);
        panelProfile = inflater.inflate(R.layout.panel_profile, contentFrame, false);
        panels = new View[]{panelHome, panelBooks, panelStats, panelProfile};
        for (View panel : panels) {
            contentFrame.addView(panel, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            panel.setVisibility(View.GONE);
        }

        bindBottomNav();
        bindHome();
        bindBooks();
        bindStats();
        bindProfile();
        if (savedInstanceState != null) {
            int tab = savedInstanceState.getInt(STATE_TAB, 0);
            currentTab = (tab >= 0 && tab < panels.length) ? tab : 0;
        }
        selectTab(currentTab);
        applyWindowLayout();
        fold = new FoldPosture(this);
        fold.start(new FoldPosture.Listener() {
            @Override
            public void onPostureChanged(FoldPosture posture) {
                applyFoldAdjustment();
            }
        });
        applyFoldAdjustment();
        Input.enhance(getWindow().getDecorView());
        if (Input.shouldTakeInitialFocus(this)) {
            navItems[currentTab].requestFocus();
        }
        maybeShowUpdateNotice();
    }

    private View inflateHome(LayoutInflater inflater) {
        int layoutId = homeWide ? R.layout.panel_home_wide : R.layout.panel_home;
        return inflater.inflate(layoutId, contentFrame, false);
    }

    /**
     * 断点跨过 840dp 时表格形态变化：单列 ⇄ 双列。
     * 只重组首页布局，当前 tab、学习数据、引用与事件都在，滚动位置按需恢复。
     */
    private void rebuildHomeIfNeeded() {
        boolean wide = WindowSize.isExpanded(this);
        if (wide == homeWide || panelHome == null) {
            return;
        }
        final int scrollY = panelHome instanceof ScrollView
                ? ((ScrollView) panelHome).getScrollY() : 0;
        final int savedQuote = quoteIndex;
        homeWide = wide;
        stopQuoteRotation();
        contentFrame.removeView(panelHome);
        shownRingLearned = -1;
        shownRingGoal = -1;
        shownHomeStatLearned = -1;
        shownHomeStatMastered = -1;
        shownHomeStatDays = -1;
        panelHome = inflateHome(LayoutInflater.from(this));
        panels[0] = panelHome;
        contentFrame.addView(panelHome, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        panelHome.setVisibility(tabShown && currentTab == 0 ? View.VISIBLE : View.GONE);
        bindHome();
        quoteIndex = savedQuote;
        applyQuote();
        refreshHome();
        Input.enhance(panelHome);
        if (scrollY > 0 && panelHome instanceof ScrollView) {
            final ScrollView scroll = (ScrollView) panelHome;
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    scroll.scrollTo(0, scrollY);
                }
            });
        }
        if (currentTab == 0) {
            startQuoteRotation();
        }
    }

    /**
     * 断点布局：≥840dp 用侧边导航（Navigation rail）+ 内容限宽居中；
     * 600–839dp 保留底部导航但内容限宽；手机铺满。
     */
    private void applyWindowLayout() {
        int widthPx = WindowSize.widthPx(this);
        int widthDp = WindowSize.widthDp(this);
        boolean expanded = widthDp >= 840;
        navRail.setVisibility(expanded ? View.VISIBLE : View.GONE);
        bottomNavContainer.setVisibility(expanded ? View.GONE : View.VISIBLE);

        int railSpace = expanded ? Ui.dp(this, 96) : 0;
        int capDp = WindowSize.contentMaxWidthDp(this);
        int available = Math.max(0, widthPx - railSpace);
        int cap = capDp > 0 ? Math.min(Ui.dp(this, capDp), available) : available;
        int side = Math.max(0, (available - cap) / 2);

        FrameLayout.LayoutParams areaParams =
                (FrameLayout.LayoutParams) contentArea.getLayoutParams();
        areaParams.leftMargin = railSpace;
        areaParams.rightMargin = 0;
        contentArea.setLayoutParams(areaParams);

        FrameLayout.LayoutParams frameParams =
                (FrameLayout.LayoutParams) contentFrame.getLayoutParams();
        frameParams.leftMargin = side;
        frameParams.rightMargin = side;
        contentFrame.setLayoutParams(frameParams);
        applyContentWidthMargins();

        int navSide = Math.max(Ui.dp(this, 16), (widthPx - Ui.dp(this, 520)) / 2);
        // 只改左右留白，底部继续由系统栏 inset 监听维护
        bottomNavContainer.setPadding(navSide, bottomNavContainer.getPaddingTop(),
                navSide, bottomNavContainer.getPaddingBottom());

        // 底部导航改为悬浮覆盖后，内容区需让出导航高度，避免最后一张卡被遮住
        int contentBottom = expanded ? 0 : Ui.dp(this, 78);
        if (contentFrame.getPaddingBottom() != contentBottom) {
            contentFrame.setPadding(contentFrame.getPaddingLeft(), contentFrame.getPaddingTop(),
                    contentFrame.getPaddingRight(), contentBottom);
        }
    }

    /**
     * 悬停（半折）避让：折痕两侧不跨内容。
     * - 横折（上/下两半）：内容收在上半屏，底部导航留在下半屏
     * - 竖折（左/右两半）：内容收在左半屏，底部导航跟随左半屏，不跨折痕
     * 分屏/小窗下折痕坐标与窗口坐标不再对应，此时保守跳过。
     */
    private void applyFoldAdjustment() {
        if (contentArea == null || bottomNavContainer == null) {
            return;
        }
        FrameLayout.LayoutParams areaParams =
                (FrameLayout.LayoutParams) contentArea.getLayoutParams();
        FrameLayout.LayoutParams navParams =
                (FrameLayout.LayoutParams) bottomNavContainer.getLayoutParams();
        FrameLayout.LayoutParams railParams =
                (FrameLayout.LayoutParams) navRail.getLayoutParams();
        int widthPx = WindowSize.widthPx(this);
        int heightPx = WindowSize.heightPx(this);
        areaParams.bottomMargin = 0;
        areaParams.rightMargin = 0;
        railParams.bottomMargin = Ui.dp(this, 8);
        navParams.width = FrameLayout.LayoutParams.MATCH_PARENT;
        navParams.gravity = Gravity.BOTTOM;

        boolean active = fold != null && fold.isHalfOpened()
                && !WindowSize.isMultiWindow(this) && widthPx > 0 && heightPx > 0;
        boolean verticalCrease = active && fold.isVerticalCreaseOnScreen();
        if (active) {
            Rect hinge = fold.hingeBounds();
            int crease = fold.creaseThicknessPx();
            if (fold.isVerticalCreaseOnScreen()) {
                int half = hinge.left - crease / 2;
                if (half > widthPx * 0.28f && half < widthPx * 0.72f) {
                    areaParams.rightMargin = Math.max(0, widthPx - half);
                    navParams.width = Math.max(0, half);
                    navParams.gravity = Gravity.BOTTOM | Gravity.START;
                }
            } else {
                int top = hinge.top - crease / 2;
                if (top > heightPx * 0.28f && top < heightPx * 0.72f) {
                    areaParams.bottomMargin = Math.max(0, heightPx - top);
                    // 侧边导航也不能跨折痕
                    railParams.bottomMargin = Math.max(Ui.dp(this, 8),
                            Math.max(0, heightPx - top) + Ui.dp(this, 8));
                }
            }
        }
        // 竖折后导航只剩半屏宽，左右留白按容器宽度重算，避免 4 个 tab 被压没
        int baseSide = Math.max(Ui.dp(this, 16), (widthPx - Ui.dp(this, 520)) / 2);
        int navSide = verticalCrease
                ? Math.min(baseSide, Ui.dp(this, 12)) : baseSide;
        bottomNavContainer.setPadding(navSide, bottomNavContainer.getPaddingTop(),
                navSide, bottomNavContainer.getPaddingBottom());
        contentArea.setLayoutParams(areaParams);
        bottomNavContainer.setLayoutParams(navParams);
        navRail.setLayoutParams(railParams);
        applyContentWidthMargins();
    }

    /** 内容限宽：可用宽度 = 窗口宽 - 侧栏 - 折痕占位，超宽时限宽居中。 */
    private void applyContentWidthMargins() {
        int widthPx = WindowSize.widthPx(this);
        int railSpace = WindowSize.isExpanded(this) ? Ui.dp(this, 96) : 0;
        FrameLayout.LayoutParams areaParams =
                (FrameLayout.LayoutParams) contentArea.getLayoutParams();
        int available = Math.max(0, widthPx - railSpace - areaParams.rightMargin);
        int capDp = WindowSize.contentMaxWidthDp(this);
        int cap = capDp > 0 ? Math.min(Ui.dp(this, capDp), available) : available;
        int side = Math.max(0, (available - cap) / 2);
        FrameLayout.LayoutParams frameParams =
                (FrameLayout.LayoutParams) contentFrame.getLayoutParams();
        if (frameParams.leftMargin != side || frameParams.rightMargin != side) {
            frameParams.leftMargin = side;
            frameParams.rightMargin = side;
            contentFrame.setLayoutParams(frameParams);
        }
    }

    private void bindBottomNav() {
        navItems = new LinearLayout[]{
                findViewById(R.id.nav_home),
                findViewById(R.id.nav_books),
                findViewById(R.id.nav_stats),
                findViewById(R.id.nav_profile)
        };
        navIcons = new ImageView[]{
                findViewById(R.id.icon_home),
                findViewById(R.id.icon_books),
                findViewById(R.id.icon_stats),
                findViewById(R.id.icon_profile)
        };
        navLabels = new TextView[]{
                findViewById(R.id.label_home),
                findViewById(R.id.label_books),
                findViewById(R.id.label_stats),
                findViewById(R.id.label_profile)
        };
        railItems = new LinearLayout[]{
                findViewById(R.id.rail_home),
                findViewById(R.id.rail_books),
                findViewById(R.id.rail_stats),
                findViewById(R.id.rail_profile)
        };
        railIcons = new ImageView[]{
                findViewById(R.id.rail_icon_home),
                findViewById(R.id.rail_icon_books),
                findViewById(R.id.rail_icon_stats),
                findViewById(R.id.rail_icon_profile)
        };
        railLabels = new TextView[]{
                findViewById(R.id.rail_label_home),
                findViewById(R.id.rail_label_books),
                findViewById(R.id.rail_label_stats),
                findViewById(R.id.rail_label_profile)
        };
        for (int i = 0; i < navItems.length; i++) {
            final int index = i;
            navItems[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (store.haptic()) {
                        Haptics.tick();
                    }
                    selectTab(index);
                }
            });
        }
        for (int i = 0; i < railItems.length; i++) {
            final int index = i;
            railItems[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (store.haptic()) {
                        Haptics.tick();
                    }
                    selectTab(index);
                }
            });
        }
        Anim.pressFeedback(navItems);
        Anim.pressFeedback(railItems);
    }

    private void bindHome() {
        tvGreeting = panelHome.findViewById(R.id.tv_greeting);
        tvDate = panelHome.findViewById(R.id.tv_date);
        tvStreak = panelHome.findViewById(R.id.tv_streak);
        tvDeckName = panelHome.findViewById(R.id.tv_deck_name);
        tvPlanRemain = panelHome.findViewById(R.id.tv_plan_remain);
        tvPlanSub = panelHome.findViewById(R.id.tv_plan_sub);
        tvRingNum = panelHome.findViewById(R.id.tv_ring_num);
        tvGuestNotice = panelHome.findViewById(R.id.tv_guest_notice);
        tvGuestNotice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPrivacyConsentDialog();
            }
        });
        ring = panelHome.findViewById(R.id.ring_today);
        tvReviewSub = panelHome.findViewById(R.id.tv_review_sub);
        btnStart = panelHome.findViewById(R.id.btn_start);
        tvStatLearned = panelHome.findViewById(R.id.tv_stat_learned);
        tvStatMastered = panelHome.findViewById(R.id.tv_stat_mastered);
        tvStatDays = panelHome.findViewById(R.id.tv_stat_days);
        forestView = panelHome.findViewById(R.id.forest_view);
        tvForestCount = panelHome.findViewById(R.id.tv_forest_count);
        tvForestSub = panelHome.findViewById(R.id.tv_forest_sub);
        panelHome.findViewById(R.id.card_forest).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(2);
            }
        });
        Anim.pressFeedback(panelHome.findViewById(R.id.card_forest));
        quoteCard = panelHome.findViewById(R.id.quote_card);
        tvQuoteEn = panelHome.findViewById(R.id.tv_quote_en);
        tvQuoteZh = panelHome.findViewById(R.id.tv_quote_zh);
        tvQuoteHint = panelHome.findViewById(R.id.tv_quote_hint);
        quoteIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % QUOTES.length;
        applyQuote();
        quoteCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (store.haptic()) {
                    Haptics.tick();
                }
                nextQuote(true);
            }
        });
        Anim.pressFeedback(quoteCard);

        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int remaining = Math.max(0, store.goal() - store.learnedToday());
                int due = store.dueCount(deck);
                if (remaining > 0) {
                    startLearning(LearnActivity.MODE_LEARN);
                } else if (due > 0) {
                    startLearning(LearnActivity.MODE_REVIEW);
                } else {
                    Ui.toast(MainActivity.this, "今日目标已完成，明天再来词芽吧");
                }
            }
        });
        panelHome.findViewById(R.id.card_review).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (store.dueCount(deck) > 0) {
                    startLearning(LearnActivity.MODE_REVIEW);
                } else {
                    Ui.toast(MainActivity.this, getString(R.string.review_none));
                }
            }
        });
        panelHome.findViewById(R.id.card_spell).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (store.learnedCount(deck) < 1) {
                    Ui.toast(MainActivity.this, getString(R.string.learn_empty_practice));
                } else {
                    startLearning(LearnActivity.MODE_SPELL);
                }
            }
        });
        Anim.pressFeedback(btnStart, panelHome.findViewById(R.id.card_review),
                panelHome.findViewById(R.id.card_spell));
    }

    private void applyQuote() {
        String[] quote = QUOTES[quoteIndex % QUOTES.length];
        if (tvQuoteEn != null) {
            tvQuoteEn.setText(quote[0]);
            tvQuoteZh.setText(quote[1]);
            tvQuoteHint.setText("第 " + (quoteIndex % QUOTES.length + 1) + " / " + QUOTES.length + " 句 · 轻点换一句");
        }
    }

    private void nextQuote(boolean animate) {
        if (quoteCard == null || quoteAnimating) {
            return;
        }
        quoteAnimating = true;
        quoteCard.animate().cancel();
        if (!animate) {
            applyQuote();
            quoteAnimating = false;
            return;
        }
        final float shift = Ui.dp(this, 6);
        quoteCard.animate().alpha(0.25f).translationY(-shift).setDuration(150L)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        quoteIndex = (quoteIndex + 1) % QUOTES.length;
                        applyQuote();
                        quoteCard.setTranslationY(shift);
                        quoteCard.animate().alpha(1f).translationY(0f).setDuration(260L)
                                .withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        quoteAnimating = false;
                                    }
                                }).start();
                    }
                }).start();
    }

    private void startQuoteRotation() {
        quoteHandler.removeCallbacks(quoteRunnable);
        if (quoteCard != null) {
            quoteHandler.postDelayed(quoteRunnable, 8000L);
        }
    }

    private void stopQuoteRotation() {
        quoteHandler.removeCallbacks(quoteRunnable);
    }

    private void bindBooks() {
        btnSwitchBook = panelBooks.findViewById(R.id.btn_switch_book);
        tvBookEmoji = panelBooks.findViewById(R.id.tv_book_emoji);
        tvBookName = panelBooks.findViewById(R.id.tv_book_name);
        tvBookSub = panelBooks.findViewById(R.id.tv_book_sub);
        tvBookProgress = panelBooks.findViewById(R.id.tv_book_progress);
        tvBookPercent = panelBooks.findViewById(R.id.tv_book_percent);
        tvBookSource = panelBooks.findViewById(R.id.tv_book_source);
        tvBookSourceTitle = panelBooks.findViewById(R.id.tv_book_source_title);
        bookProgress = panelBooks.findViewById(R.id.book_progress);
        btnWordList = panelBooks.findViewById(R.id.btn_word_list);
        btnPracticeChoice = panelBooks.findViewById(R.id.btn_practice_choice);
        btnPracticeSpell = panelBooks.findViewById(R.id.btn_practice_spell);
        btnPracticeTranslate = panelBooks.findViewById(R.id.btn_practice_translate);
        btnPracticeExam = panelBooks.findViewById(R.id.btn_practice_exam);
        btnWordBook = panelBooks.findViewById(R.id.btn_word_book);
        btnWrongBook = panelBooks.findViewById(R.id.btn_wrong_book);
        btnImportDeck = panelBooks.findViewById(R.id.btn_import_deck);

        btnWordList.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, WordListActivity.class));
                Anim.slideForward(MainActivity.this);
            }
        });
        if (btnPracticeChoice != null) {
            btnPracticeChoice.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (store.learnedCount(deck) < 1) {
                        Ui.toast(MainActivity.this, getString(R.string.learn_empty_practice));
                    } else {
                        startLearning(LearnActivity.MODE_CHOICE);
                    }
                }
            });
        }
        if (btnPracticeTranslate != null) {
            btnPracticeTranslate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TranslationActivity.class));
                Ui.seamlessForward(MainActivity.this);
            }
        });
        }
        if (btnPracticeExam != null) {
            btnPracticeExam.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ExamSentenceActivity.class));
                Ui.seamlessForward(MainActivity.this);
            }
        });
        }
        if (btnPracticeSpell != null) {
            btnPracticeSpell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (store.learnedCount(deck) < 1) {
                        Ui.toast(MainActivity.this, getString(R.string.learn_empty_practice));
                    } else {
                        startLearning(LearnActivity.MODE_SPELL);
                    }
                }
            });
        }
        if (btnWordBook != null) {
            btnWordBook.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, WordBookActivity.class)
                            .putExtra("mode", "bookmark"));
                    Anim.slideForward(MainActivity.this);
                }
            });
        }
        if (btnWrongBook != null) {
            btnWrongBook.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, WordBookActivity.class)
                            .putExtra("mode", "wrong"));
                    Anim.slideForward(MainActivity.this);
                }
            });
        }
        if (btnImportDeck != null) {
            btnImportDeck.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    importCustomDeck();
                }
            });
        }
        if (btnWordBook != null) {
            Anim.pressFeedback(btnWordBook, btnWrongBook, btnImportDeck);
        }
        if (btnSwitchBook != null) {
            btnSwitchBook.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showDeckPicker();
                }
            });
            Anim.pressFeedback(btnSwitchBook);
        }
        Anim.pressFeedback(btnWordList);
        if (btnPracticeChoice != null) {
            Anim.pressFeedback(btnPracticeChoice);
        }
        if (btnPracticeSpell != null) {
            Anim.pressFeedback(btnPracticeSpell);
        }
        if (btnPracticeTranslate != null) {
            Anim.pressFeedback(btnPracticeTranslate);
        }
        if (btnPracticeExam != null) {
            Anim.pressFeedback(btnPracticeExam);
        }
    }

    private void bindStats() {
        tvStatsLearned = panelStats.findViewById(R.id.tv_stats_learned);
        tvStatsMastered = panelStats.findViewById(R.id.tv_stats_mastered);
        tvStatsAccuracy = panelStats.findViewById(R.id.tv_stats_accuracy);
        tvStatsDays = panelStats.findViewById(R.id.tv_stats_days);
        heatmap = panelStats.findViewById(R.id.heatmap);
        tvMasteryMastered = panelStats.findViewById(R.id.tv_mastery_mastered);
        tvMasteryLearning = panelStats.findViewById(R.id.tv_mastery_learning);
        tvMasteryNew = panelStats.findViewById(R.id.tv_mastery_new);
        barMastered = panelStats.findViewById(R.id.bar_mastered);
        barLearning = panelStats.findViewById(R.id.bar_learning);
        barNew = panelStats.findViewById(R.id.bar_new);
        tvMemoryStrength = panelStats.findViewById(R.id.tv_memory_strength);
    }

    private void bindProfile() {
        tvProfileName = panelProfile.findViewById(R.id.tv_profile_name);
        tvProfileSub = panelProfile.findViewById(R.id.tv_profile_sub);
        tvGoalValue = panelProfile.findViewById(R.id.tv_goal_value);
        switchSpeak = panelProfile.findViewById(R.id.switch_speak);
        switchHaptic = panelProfile.findViewById(R.id.switch_haptic);
        switchAnswerSound = panelProfile.findViewById(R.id.switch_answer_sound);
        switchOnlineSpeak = panelProfile.findViewById(R.id.switch_online_speak);
        rowSpeech = panelProfile.findViewById(R.id.row_speech);
        rowCheckUpdate = panelProfile.findViewById(R.id.row_check_update);
        panelProfile.findViewById(R.id.row_pip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT < 26) {
                    Ui.toast(MainActivity.this, getString(R.string.pip_unsupported));
                    return;
                }
                startActivity(new Intent(MainActivity.this, WordPipActivity.class));
                Ui.slideForward(MainActivity.this);
            }
        });
        switchReminder = panelProfile.findViewById(R.id.switch_reminder);
        tvReminderTime = panelProfile.findViewById(R.id.tv_reminder_time);
        rowReminderTime = panelProfile.findViewById(R.id.row_reminder_time);
        dividerReminderTime = panelProfile.findViewById(R.id.divider_reminder_time);
        tvFooter = panelProfile.findViewById(R.id.tv_footer);

        switchSpeak.setChecked(store.autoSpeak());
        switchHaptic.setChecked(store.haptic());
        switchOnlineSpeak.setChecked(store.onlineSpeak());
        if (switchAnswerSound != null) {
            switchAnswerSound.setChecked(store.answerSound());
        }

        panelProfile.findViewById(R.id.card_profile).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showNicknameDialog();
            }
        });
        panelProfile.findViewById(R.id.row_goal).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showGoalDialog();
            }
        });
        switchSpeak.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.setAutoSpeak(switchSpeak.isChecked());
            }
        });
        if (switchAnswerSound != null) {
            switchAnswerSound.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.setAnswerSound(switchAnswerSound.isChecked());
                    SoundFx.setEnabled(switchAnswerSound.isChecked());
                    if (switchAnswerSound.isChecked()) {
                        SoundFx.correct();
                    }
                }
            });
        }
        switchHaptic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.setHaptic(switchHaptic.isChecked());
                Haptics.setEnabled(switchHaptic.isChecked());
            }
        });
        switchOnlineSpeak.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.setOnlineSpeak(switchOnlineSpeak.isChecked());
                Ui.toast(MainActivity.this, switchOnlineSpeak.isChecked()
                        ? "在线真人发音已开启，词库词条会联网获取真人读音"
                        : "已关闭在线真人发音，使用系统语音");
            }
        });
        if (rowSpeech != null) {
            rowSpeech.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showSpeechDialog();
                }
            });
        }
        rowCheckUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, UpdateStoryActivity.class));
                Ui.updateForward(MainActivity.this);
            }
        });
        switchReminder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (updatingReminderSwitch) {
                    return;
                }
                if (switchReminder.isChecked()) {
                    if (store.isGuest()) {
                        switchReminder.setChecked(false);
                        Ui.toast(MainActivity.this, "请先同意隐私政策，再开启每日提醒");
                        return;
                    }
                    if (Build.VERSION.SDK_INT >= 33
                            && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                            != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},
                                REQUEST_NOTIFICATIONS);
                        return;
                    }
                    enableReminder();
                } else {
                    store.setReminderEnabled(false);
                    ReminderScheduler.schedule(MainActivity.this);
                    updateReminderRows();
                }
            }
        });
        rowReminderTime.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showReminderTimePicker();
            }
        });
        panelProfile.findViewById(R.id.row_widget).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pinWidget();
            }
        });
        panelProfile.findViewById(R.id.row_export).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportLearningData();
            }
        });
        panelProfile.findViewById(R.id.row_import).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                importLearningData();
            }
        });
        panelProfile.findViewById(R.id.row_privacy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, PrivacyActivity.class));
                Anim.slideForward(MainActivity.this);
            }
        });
        panelProfile.findViewById(R.id.row_about).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAboutDialog();
            }
        });
        panelProfile.findViewById(R.id.row_clear).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClear();
            }
        });
        Anim.pressFeedback(panelProfile.findViewById(R.id.card_profile));
    }

    private void exportLearningData() {
        if (store.isGuest()) {
            Ui.toast(this, getString(R.string.backup_guest));
            return;
        }
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        String filename = "zhanci-backup-"
                + new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date()) + ".json";
        intent.putExtra(Intent.EXTRA_TITLE, filename);
        try {
            startActivityForResult(intent, REQUEST_EXPORT_BACKUP);
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.backup_export_fail));
        }
    }

    private void importLearningData() {
        if (store.isGuest()) {
            Ui.toast(this, getString(R.string.backup_guest));
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQUEST_IMPORT_BACKUP);
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.backup_import_fail));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) {
            return;
        }
        Uri uri = data.getData();
        if (uri == null) {
            return;
        }
        if (requestCode == REQUEST_IMPORT_DECK) {
            importDeckFromUri(uri);
        } else if (requestCode == REQUEST_EXPORT_BACKUP) {
            try {
                String json = store.exportBackup();
                if (json == null) {
                    throw new IllegalStateException("export null");
                }
                OutputStream out = getContentResolver().openOutputStream(uri);
                if (out == null) {
                    throw new IllegalStateException("no stream");
                }
                out.write(json.getBytes("UTF-8"));
                out.close();
                Ui.toast(this, getString(R.string.backup_export_ok));
            } catch (Exception e) {
                Ui.toast(this, getString(R.string.backup_export_fail));
            }
        } else if (requestCode == REQUEST_IMPORT_BACKUP) {
            final String json;
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                if (in == null) {
                    throw new IllegalStateException("no stream");
                }
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                StringBuilder sb = new StringBuilder();
                char[] buf = new char[4096];
                int read;
                long total = 0;
                while ((read = reader.read(buf)) > 0) {
                    total += read;
                    if (total > 2L * 1024L * 1024L) {
                        throw new IllegalStateException("backup too large");
                    }
                    sb.append(buf, 0, read);
                }
                reader.close();
                json = sb.toString();
                if (json.trim().isEmpty()) {
                    throw new IllegalStateException("empty");
                }
            } catch (Exception e) {
                Ui.toast(this, getString(R.string.backup_import_fail));
                return;
            }
            OppoDialog.confirm(this, getString(R.string.backup_import),
                    getString(R.string.backup_import_confirm), getString(R.string.confirm), false,
                    new OppoDialog.OnAction() {
                        @Override
                        public void onAction() {
                            if (store.importBackup(json)) {
                                ReminderScheduler.schedule(MainActivity.this);
                                Haptics.setEnabled(store.haptic());
                                app.reloadDecks();
                                deck = app.deck();
                                refreshAll();
                                Ui.toast(MainActivity.this, getString(R.string.backup_import_ok));
                            } else {
                                Ui.toast(MainActivity.this, getString(R.string.backup_import_fail));
                            }
                        }
                    });
        }
    }

    private void importCustomDeck() {
        if (store.isGuest()) {
            Ui.toast(this, getString(R.string.import_deck_guest));
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQUEST_IMPORT_DECK);
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.import_deck_fail));
        }
    }

    private void importDeckFromUri(Uri uri) {
        try {
            String name = "自定义词书";
            android.database.Cursor cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null) {
                try {
                    int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (index >= 0 && cursor.moveToFirst()) {
                        String found = cursor.getString(index);
                        if (found != null && !found.trim().isEmpty()) {
                            name = found.trim();
                        }
                    }
                } finally {
                    cursor.close();
                }
            }
            java.io.InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) {
                throw new java.io.IOException("no stream");
            }
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int read;
            long total = 0L;
            while ((read = in.read(buf)) > 0) {
                total += read;
                if (total > 2L * 1024L * 1024L) {
                    throw new IllegalStateException("too large");
                }
                bos.write(buf, 0, read);
            }
            in.close();
            String content = bos.toString("UTF-8");
            com.zhanci.app.model.Deck imported = CustomDeckRepository.parseImport(content, name);
            CustomDeckRepository.save(this, imported);
            app.reloadDecks();
            app.selectDeck(imported.id);
            deck = app.deck();
            refreshAll();
            Ui.toast(this, getString(R.string.import_deck_ok, imported.name, imported.words.size()));
        } catch (Throwable e) {
            Ui.toast(this, getString(R.string.import_deck_fail));
        }
    }

    private void enableReminder() {
        store.setReminderEnabled(true);
        ReminderScheduler.schedule(this);
        updateReminderRows();
        Ui.toast(this, getString(R.string.reminder_enabled));
    }

    private void updateReminderRows() {
        if (switchReminder == null) {
            return;
        }
        updatingReminderSwitch = true;
        switchReminder.setChecked(store.reminderEnabled());
        updatingReminderSwitch = false;
        boolean show = store.reminderEnabled();
        rowReminderTime.setVisibility(show ? View.VISIBLE : View.GONE);
        dividerReminderTime.setVisibility(show ? View.VISIBLE : View.GONE);
        tvReminderTime.setText(String.format(java.util.Locale.US, "%02d:%02d",
                store.reminderHour(), store.reminderMinute()));
    }

    private void showReminderTimePicker() {
        OppoTimePicker.show(this, store.reminderHour(), store.reminderMinute(),
                new OppoTimePicker.OnTimePicked() {
                    @Override
                    public void onTimePicked(int hourOfDay, int minute) {
                        store.setReminderTime(hourOfDay, minute);
                        if (store.reminderEnabled()) {
                            ReminderScheduler.schedule(MainActivity.this);
                        }
                        updateReminderRows();
                    }
                });
    }

    private void pinWidget() {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        if (Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported()) {
            ComponentName provider = new ComponentName(this, ZhanCiWidgetProvider.class);
            Intent success = new Intent(this, MainActivity.class);
            PendingIntent successPi = PendingIntent.getActivity(this, 0, success,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            manager.requestPinAppWidget(provider, null, successPi);
        } else {
            OppoDialog.message(this, getString(R.string.widget_add),
                    getString(R.string.widget_add_tip));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                enableReminder();
            } else {
                updatingReminderSwitch = true;
                switchReminder.setChecked(false);
                updatingReminderSwitch = false;
                store.setReminderEnabled(false);
                Ui.toast(this, getString(R.string.reminder_permission_denied));
                updateReminderRows();
            }
        }
    }

    private void showNicknameDialog() {
        OppoDialog.input(this, getString(R.string.edit_name), getString(R.string.name_hint),
                store.nickname(), new OppoDialog.OnInput() {
                    @Override
                    public void onInput(String text) {
                        store.setNickname(text);
                        refreshProfile();
                    }
                });
    }

    private void showGoalDialog() {
        final int[] presets = {10, 20, 30, 50};
        final int current = store.goal();
        final java.util.List<Integer> values = new java.util.ArrayList<>();
        final java.util.List<String> labels = new java.util.ArrayList<>();
        int checked = -1;
        for (int preset : presets) {
            values.add(preset);
            labels.add(preset + " 词 / 天");
            if (preset == current) {
                checked = values.size() - 1;
            }
        }
        if (!values.contains(current)) {
            values.add(current);
            labels.add(current + " 词 / 天（当前）");
            checked = values.size() - 1;
        }
        values.add(-1);
        labels.add(getString(R.string.goal_custom));
        final int customIndex = values.size() - 1;
        OppoSheet.choice(this, getString(R.string.goal_dialog_title), "每天想培育多少个词？",
                labels.toArray(new String[0]), checked, new OppoSheet.OnChoice() {
                    @Override
                    public void onChoice(int index) {
                        if (index == customIndex) {
                            showCustomGoalDialog();
                            return;
                        }
                        store.setGoal(values.get(index));
                        refreshAll();
                    }
                });
    }

    private void showCustomGoalDialog() {
        OppoDialog.input(this, getString(R.string.goal_dialog_title),
                getString(R.string.goal_input_hint), String.valueOf(store.goal()),
                new OppoDialog.OnInput() {
                    @Override
                    public void onInput(String text) {
                        try {
                            int goal = Integer.parseInt(text.trim());
                            if (goal < 1) {
                                Ui.toast(MainActivity.this, getString(R.string.goal_invalid));
                                return;
                            }
                            store.setGoal(goal);
                            refreshAll();
                            Ui.toast(MainActivity.this, getString(R.string.daily_goal_value, goal));
                        } catch (Exception e) {
                            Ui.toast(MainActivity.this, getString(R.string.goal_invalid));
                        }
                    }
                });
    }

    /** 切换词书：用统一的 OPPO 底部弹层列出全部词书，显示名称、词数与当前选中项。 */
    private void showDeckPicker() {
        final List<Deck> decks = app.decks();
        if (decks == null || decks.isEmpty() || deck == null) {
            Ui.toast(this, getString(R.string.deck_picker_empty));
            return;
        }
        if (decks.size() < 2) {
            Ui.toast(this, getString(R.string.deck_picker_single, deck.name));
            return;
        }
        String[] labels = new String[decks.size()];
        int checked = 0;
        for (int i = 0; i < decks.size(); i++) {
            Deck item = decks.get(i);
            boolean current = deck.id.equals(item.id);
            labels[i] = getString(current ? R.string.deck_option_current : R.string.deck_option,
                    item.emoji, item.name, item.words.size());
            if (current) {
                checked = i;
            }
        }
        OppoSheet.choice(this, getString(R.string.deck_picker_title),
                getString(R.string.deck_picker_sub), labels, checked,
                new OppoSheet.OnChoice() {
                    @Override
                    public void onChoice(int index) {
                        if (index < 0 || index >= decks.size()) {
                            return;
                        }
                        switchDeck(decks.get(index));
                    }
                });
    }

    /** 应用词书切换：更新 App/Store 选择，同步首页、词书、统计、提醒与桌面小组件。 */
    private void switchDeck(Deck target) {
        if (target == null || (deck != null && target.id.equals(deck.id))) {
            return;
        }
        app.selectDeck(target.id);
        deck = app.deck();
        if (deck == null) {
            return;
        }
        resetShownValues();
        refreshAll();
        ReminderScheduler.schedule(this);
        WidgetUpdater.updateAll(this);
        Ui.toast(this, getString(R.string.deck_switched, deck.name));
    }

    /** 词书切换后重置「数值滚动」基准，让新词书的数据直接以终值刷新，不从旧值滚过去。 */
    private void resetShownValues() {
        shownRingLearned = -1;
        shownRingGoal = -1;
        shownHomeStatLearned = -1;
        shownHomeStatMastered = -1;
        shownHomeStatDays = -1;
        shownBookPercent = -1;
        shownStatsLearned = -1;
        shownStatsMastered = -1;
        shownStatsAccuracy = -1;
        shownStatsDays = -1;
    }

    private void showPrivacyConsentDialog() {
        OppoDialog.neutral(this, getString(R.string.privacy_title),
                "核心学习在本机离线运行，不收集、不上传任何个人信息；可选联网真人发音/检查更新。同意后，学习记录才会保存在本机；不同意也可以继续浏览和练习，但记录不会保存。",
                "查看全文", new OppoDialog.OnAction() {
                    @Override
                    public void onAction() {
                        startActivity(new Intent(MainActivity.this, PrivacyActivity.class));
                        Anim.slideForward(MainActivity.this);
                    }
                },
                "暂不同意", "同意并开启记录", false, new OppoDialog.OnAction() {
                    @Override
                    public void onAction() {
                        store.acceptPrivacy();
                        refreshAll();
                        Ui.toast(MainActivity.this, "已开启本地学习记录");
                    }
                });
    }

    private void showAboutDialog() {
        String body = getString(R.string.about_text, versionName(), deck.words.size())
                + "\n\n" + DeviceBrand.deviceLabel(this)
                + "\n" + DeviceBrand.backgroundHint(this);
        OppoDialog.message(this, getString(R.string.about_app), body);
    }

    private void confirmClear() {
        OppoDialog.confirm(this, getString(R.string.clear_data),
                getString(R.string.clear_data_confirm), getString(R.string.confirm), true,
                new OppoDialog.OnAction() {
                    @Override
                    public void onAction() {
                        store.resetLearning();
                        refreshAll();
                        Ui.toast(MainActivity.this, getString(R.string.clear_data_done));
                    }
                });
    }

    private void startLearning(String mode) {
        Intent intent = new Intent(this, LearnActivity.class);
        intent.putExtra(LearnActivity.EXTRA_MODE, mode);
        startActivity(intent);
        Anim.slideForward(this);
    }

    private void selectTab(int index) {
        if (tabShown && index == currentTab) {
            // 重复点击当前 tab：只做一次呼吸反馈，不重播整页入场
            Anim.navSelected(navItems[index], navIcons[index]);
            Anim.navSelected(railItems[index], railIcons[index]);
            return;
        }
        View oldPanel = tabShown ? panels[currentTab] : null;
        currentTab = index;
        // 先取消上一轮未完成的切页动画，避免旧动画把面板留在半透明状态
        for (View panel : panels) {
            panel.animate().cancel();
            panel.setAlpha(1f);
            panel.setTranslationY(0f);
            panel.setScaleX(1f);
            panel.setScaleY(1f);
        }
        for (int i = 0; i < panels.length; i++) {
            if (i != index && panels[i] != oldPanel) {
                panels[i].setVisibility(View.GONE);
            }
        }
        panels[index].setVisibility(View.VISIBLE);
        Anim.switchPanels(oldPanel, panels[index]);
        ViewGroup content = panelContent(panels[index]);
        if (content != null) {
            Anim.enterChildren(content, index == 0 && !tabShown ? 60L : 45L);
        }
        int active = Ui.color(this, R.color.brand);
        int inactive = Ui.color(this, R.color.nav_inactive);
        for (int i = 0; i < navItems.length; i++) {
            boolean selected = i == index;
            navItems[i].setSelected(selected);
            navItems[i].setBackgroundResource(selected ? R.drawable.bg_nav_item_selected : 0);
            navIcons[i].setColorFilter(selected ? active : inactive, PorterDuff.Mode.SRC_IN);
            navLabels[i].setTextColor(selected ? active : inactive);
            navLabels[i].setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
            if (selected) {
                Anim.navSelected(navItems[i], navIcons[i]);
            } else {
                Anim.navUnselected(navItems[i], navIcons[i]);
            }
        }
        // 侧边导航（大屏）与底部导航保持同一选中态
        for (int i = 0; i < railItems.length; i++) {
            boolean selected = i == index;
            railItems[i].setSelected(selected);
            railItems[i].setBackgroundResource(selected ? R.drawable.bg_nav_item_selected : 0);
            railIcons[i].setColorFilter(selected ? active : inactive, PorterDuff.Mode.SRC_IN);
            railLabels[i].setTextColor(selected ? active : inactive);
            railLabels[i].setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
            if (selected) {
                Anim.navSelected(railItems[i], railIcons[i]);
            } else {
                Anim.navUnselected(railItems[i], railIcons[i]);
            }
        }
        refreshAll();
        if (index == 2 && heatmap != null) {
            heatmap.revealIfPending();
        }
        if (index == 0) {
            startQuoteRotation();
        } else {
            stopQuoteRotation();
        }
        tabShown = true;
    }

    /** ScrollView 面板的实际内容容器（用于子元素错峰入场）。 */
    private ViewGroup panelContent(View panel) {
        if (panel instanceof ScrollView) {
            View child = ((ScrollView) panel).getChildAt(0);
            if (child instanceof ViewGroup) {
                return (ViewGroup) child;
            }
        }
        if (panel instanceof ViewGroup) {
            return (ViewGroup) panel;
        }
        return null;
    }

    /** 数值有变化才滚动，否则保持（避免每次刷新都重播）。 */
    private int countOrAnim(TextView view, int previous, int value) {
        if (view == null) {
            return value;
        }
        if (previous != value) {
            Anim.countUp(view, previous < 0 ? 0 : previous, value, "%d");
        } else if (previous < 0) {
            view.setText(String.valueOf(value));
        }
        return value;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (deck == null) {
            deck = app.deck();
        }
        ReminderScheduler.schedule(this);
        WidgetUpdater.updateAll(this);
        refreshAll();
        startQuoteRotation();
        if (fold != null) {
            fold.notifyNow();
        }
        maybeShowUpdateNotice();
    }

    @Override
    protected void onPause() {
        stopQuoteRotation();
        super.onPause();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // 不重启 Activity 处理配置变更：转屏、折叠展开、投屏改 density 都走这里
        WindowSize.applyOrientation(this, newConfig);
        Ui.edgeToEdge(this);
        rebuildHomeIfNeeded();
        applyWindowLayout();
        if (fold != null) {
            fold.notifyNow();
        }
        applyFoldAdjustment();
        Input.enhance(getWindow().getDecorView());
        refreshAll();
    }

    @Override
    public void onMultiWindowModeChanged(boolean isInMultiWindowMode, Configuration newConfig) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig);
        if (newConfig != null) {
            WindowSize.applyOrientation(this, newConfig);
        }
        rebuildHomeIfNeeded();
        applyWindowLayout();
        applyFoldAdjustment();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, currentTab);
    }

    @Override
    protected void onDestroy() {
        if (fold != null) {
            fold.stop();
            fold = null;
        }
        stopQuoteRotation();
        if (updateDownloader != null) {
            updateDownloader.cancel();
        }
        if (updateDownloadDialog != null) {
            updateDownloadDialog.dismiss();
        }
        super.onDestroy();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN
                && (event.isCtrlPressed() || event.isAltPressed())) {
            int index = shortcutTab(event.getKeyCode());
            if (index >= 0) {
                selectTab(index);
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private int shortcutTab(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_1:
            case KeyEvent.KEYCODE_NUMPAD_1:
                return 0;
            case KeyEvent.KEYCODE_2:
            case KeyEvent.KEYCODE_NUMPAD_2:
                return 1;
            case KeyEvent.KEYCODE_3:
            case KeyEvent.KEYCODE_NUMPAD_3:
                return 2;
            case KeyEvent.KEYCODE_4:
            case KeyEvent.KEYCODE_NUMPAD_4:
                return 3;
            default:
                return -1;
        }
    }

    private void refreshAll() {
        refreshHome();
        refreshBooks();
        refreshStats();
        refreshProfile();
        updateReminderRows();
        WidgetUpdater.updateAll(this);
    }

    private void refreshHome() {
        if (tvGreeting == null) {
            return;
        }
        int goal = store.goal();
        int learned = store.learnedToday();
        int due = store.dueCount(deck);
        int remaining = Math.max(0, goal - learned);
        int streak = store.currentStreak();
        tvGreeting.setText(Ui.greeting(this));
        tvDate.setText(Ui.dateLabel());
        if (streak > 0) {
            tvStreak.setText("🔥 " + getString(R.string.streak_days, streak));
        } else {
            tvStreak.setText("🔥 " + getString(R.string.streak_none));
        }
        tvDeckName.setText(deck.name);
        ring.setProgress(goal == 0 ? 0f : Math.min(1f, learned / (float) goal));
        if (shownRingLearned != learned || shownRingGoal != goal) {
            Anim.countUp(tvRingNum, shownRingLearned < 0 ? 0 : shownRingLearned,
                    learned, "%d/" + goal);
            shownRingLearned = learned;
            shownRingGoal = goal;
        }
        if (remaining > 0) {
            tvPlanRemain.setText(getString(R.string.today_plan_remain, remaining));
            btnStart.setText(R.string.start_learn);
        } else {
            tvPlanRemain.setText(R.string.today_plan_done);
            btnStart.setText(due > 0 ? "去复习吧" : "今日已完成");
        }
        tvPlanSub.setText("目标 " + goal + " 词 · 待复习 " + due + " 个");
        tvReviewSub.setText(due > 0 ? due + " 个词待复习" : getString(R.string.review_none));
        tvGuestNotice.setVisibility(store.isGuest() ? View.VISIBLE : View.GONE);
        shownHomeStatLearned = countOrAnim(tvStatLearned, shownHomeStatLearned,
                store.learnedCount(deck));
        shownHomeStatMastered = countOrAnim(tvStatMastered, shownHomeStatMastered,
                store.masteredCount(deck));
        shownHomeStatDays = countOrAnim(tvStatDays, shownHomeStatDays,
                store.studyDayCount());
        int totalLearned = store.learnedCount(deck);
        int totalMastered = store.masteredCount(deck);
        if (forestView != null) {
            forestView.setData(totalLearned, totalMastered);
            int trees = Math.max(1, Math.min(12, totalLearned / 10));
            tvForestCount.setText(totalLearned < 10
                    ? getString(R.string.forest_count_young)
                    : getString(R.string.forest_count_trees, trees));
            tvForestSub.setText(getString(R.string.forest_sub, totalLearned, totalMastered));
        }
    }

    private void refreshBooks() {
        if (tvBookName == null) {
            return;
        }
        int total = deck.words.size();
        int learned = store.learnedCount(deck);
        int percent = total == 0 ? 0 : Math.round(learned * 100f / total);
        tvBookEmoji.setText(deck.emoji);
        tvBookName.setText(deck.name);
        tvBookSub.setText(deck.subtitle);
        Anim.progressTo(bookProgress, percent);
        tvBookProgress.setText(getString(R.string.book_progress, learned, total));
        if (shownBookPercent != percent) {
            Anim.countUp(tvBookPercent, shownBookPercent < 0 ? 0 : shownBookPercent,
                    percent, "%d%%");
            shownBookPercent = percent;
        } else if (shownBookPercent < 0) {
            tvBookPercent.setText(percent + "%");
        }
        if ("workbook".equals(deck.id)) {
            tvBookSourceTitle.setText("来自练习册配套单词页");
            tvBookSource.setText(getString(R.string.book_source_workbook, total) + "，按 Lesson 页码整理。");
        } else {
            tvBookSourceTitle.setText("来自你的手写笔记");
            tvBookSource.setText(getString(R.string.book_source, total) + "，保留原稿页码。");
        }
    }

    private void refreshStats() {
        if (tvStatsLearned == null) {
            return;
        }
        int total = deck.words.size();
        int mastered = store.masteredCount(deck);
        int learning = store.learningCount(deck);
        int fresh = Math.max(0, total - mastered - learning);
        shownStatsLearned = countOrAnim(tvStatsLearned, shownStatsLearned,
                store.learnedCount(deck));
        shownStatsMastered = countOrAnim(tvStatsMastered, shownStatsMastered, mastered);
        int totalAnswers = store.totalAnswers();
        if (totalAnswers == 0) {
            tvStatsAccuracy.setText("—");
            shownStatsAccuracy = -1;
        } else {
            int accuracy = store.accuracyPercent();
            if (shownStatsAccuracy != accuracy) {
                Anim.countUp(tvStatsAccuracy, shownStatsAccuracy < 0 ? 0 : shownStatsAccuracy,
                        accuracy, "%d%%");
            } else if (shownStatsAccuracy < 0) {
                tvStatsAccuracy.setText(accuracy + "%");
            }
            shownStatsAccuracy = accuracy;
        }
        shownStatsDays = countOrAnim(tvStatsDays, shownStatsDays, store.studyDayCount());
        heatmap.setCounts(store.recentCounts(35));

        tvMasteryMastered.setText(mastered + " 词");
        tvMasteryLearning.setText(learning + " 词");
        tvMasteryNew.setText(fresh + " 词");
        Anim.progressTo(barMastered, total == 0 ? 0 : Math.round(mastered * 100f / total));
        Anim.progressTo(barLearning, total == 0 ? 0 : Math.round(learning * 100f / total));
        Anim.progressTo(barNew, total == 0 ? 0 : Math.round(fresh * 100f / total));
        if (tvMemoryStrength != null) {
            tvMemoryStrength.setText("🧠 端侧记忆模型 · 平均记忆强度 "
                    + store.averageMemoryStrength(deck) + "% · 薄弱词 "
                    + store.weakCount(deck) + " 个（优先复习，本地计算）");
        }
    }

    private void showSpeechDialog() {
        OppoSheet.choice(this, "发音设置",
                "系统语音不可用时，可安装英文语音，或开启在线真人发音",
                new CharSequence[]{"测试发音（hello）", "打开系统文字转语音设置", "开启在线真人发音"},
                -1, new OppoSheet.OnChoice() {
                    @Override
                    public void onChoice(int index) {
                        if (index == 0) {
                            final com.zhanci.app.util.Speaker tester =
                                    new com.zhanci.app.util.Speaker(MainActivity.this);
                            tester.speak("hello", true);
                            new android.os.Handler(getMainLooper()).postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    tester.shutdown();
                                }
                            }, 6000L);
                        } else if (index == 1) {
                            openTtsSettings();
                        } else if (index == 2) {
                            store.setOnlineSpeak(true);
                            if (switchOnlineSpeak != null) {
                                switchOnlineSpeak.setChecked(true);
                            }
                            Ui.toast(MainActivity.this, getString(R.string.speech_online_on));
                        }
                    }
                });
    }

    private void openTtsSettings() {
        try {
            startActivity(new Intent("com.android.settings.TTS_SETTINGS"));
        } catch (Throwable e) {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
            } catch (Throwable ignored) {
                Ui.toast(MainActivity.this, "无法打开系统设置");
            }
        }
    }

    private void checkForUpdate() {
        if (store.isGuest()) {
            Ui.toast(this, getString(R.string.guest_network));
            return;
        }
        Ui.toast(this, getString(R.string.update_checking));
        UpdateChecker.check(this, new UpdateChecker.Callback() {
            @Override
            public void onResult(UpdateChecker.Result result) {
                if (result.error != null) {
                    Ui.toast(MainActivity.this, getString(R.string.update_failed));
                } else if (!result.hasUpdate) {
                    OppoDialog.message(MainActivity.this, getString(R.string.check_update),
                            getString(R.string.update_latest, versionName()));
                } else {
                    String notes = result.notes == null ? "" : result.notes.trim();
                    notes = notes.replace("#", "").replace("*", "").replace("`", "");
                    notes = notes.replaceAll("\n{2,}", "\n").trim();
                    if (notes.length() > 180) {
                        notes = notes.substring(0, 180) + "…";
                    }
                    OppoDialog.confirm(MainActivity.this,
                            getString(R.string.update_found, result.latestTag),
                            notes.isEmpty() ? getString(R.string.check_update_sub) : notes
                                    + "\n\n" + getString(R.string.update_security_tip),
                            getString(R.string.update_go_download), false, new OppoDialog.OnAction() {
                                @Override
                                public void onAction() {
                                    startUpdateDownload(result);
                                }
                            });
                }
            }
        });
    }

    private void startUpdateDownload(final UpdateChecker.Result result) {
        if (result == null || result.apkUrl == null || result.apkSha256 == null) {
            openRelease(result == null ? null : result.latestUrl);
            return;
        }
        if (updateDownloader != null) {
            updateDownloader.cancel();
        }
        if (updateDownloadDialog != null && updateDownloadDialog.isShowing()) {
            updateDownloadDialog.dismiss();
        }
        updateDownloadDialog = new UpdateDownloadDialog(this, result.latestTag,
                new UpdateDownloadDialog.Listener() {
                    @Override
                    public void onCancel() {
                        if (updateDownloader != null) {
                            updateDownloader.cancel();
                        }
                        Ui.toast(MainActivity.this, getString(R.string.update_cancelled));
                    }
                });
        updateDownloadDialog.show();
        updateDownloader = new UpdateDownloader();
        updateDownloader.download(this, result.apkUrl, result.apkSha256, result.apkSize,
                new UpdateDownloader.Callback() {
                    @Override
                    public void onProgress(int percent) {
                        if (updateDownloadDialog != null && updateDownloadDialog.isShowing()) {
                            updateDownloadDialog.setProgress(percent);
                        }
                    }

                    @Override
                    public void onSuccess(final java.io.File apk) {
                        if (updateDownloadDialog != null) {
                            updateDownloadDialog.setProgress(100);
                            updateDownloadDialog.setStatus(R.string.update_download_verifying);
                            updateDownloadDialog.dismiss();
                        }
                        UpdateInstaller.verifyAndOpen(MainActivity.this, apk, result.apkSha256, result.apkSize,
                                new UpdateInstaller.Callback() {
                                    @Override
                                    public void onLaunched() {
                                    }

                                    @Override
                                    public void onFailure(String message) {
                                        OppoDialog.message(MainActivity.this,
                                                getString(R.string.update_install_failed), message);
                                    }
                                });
                    }

                    @Override
                    public void onFailure(String message) {
                        if (updateDownloadDialog != null) {
                            updateDownloadDialog.dismiss();
                        }
                        if (message != null && message.contains("已取消")) {
                            return;
                        }
                        OppoDialog.confirmWithCancel(MainActivity.this,
                                getString(R.string.update_download_failed),
                                getString(R.string.update_download_failed_msg, message),
                                getString(R.string.cancel),
                                getString(R.string.update_open_release), false,
                                new OppoDialog.OnAction() {
                                    @Override
                                    public void onAction() {
                                        openRelease(result.latestUrl);
                                    }
                                });
                    }
                });
    }

    private void openRelease(String url) {
        String safe = "https://github.com/1219020260/zhanci/releases";
        if (url != null && url.startsWith("https://github.com/1219020260/zhanci/releases/")) {
            safe = url;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(safe)));
        } catch (Exception e) {
            Ui.toast(this, safe);
        }
    }

    private void maybeShowUpdateNotice() {
        if (store == null || isFinishing()) {
            return;
        }
        final String current = getString(R.string.app_version);
        if (current.equals(store.noticeVersion())) {
            maybeAutoCheckUpdate();
            return;
        }
        if (updateNoticeDialog != null && updateNoticeDialog.isShowing()) {
            return;
        }
        updateNoticeDialog = new UpdateNoticeDialog(this, current, new UpdateNoticeDialog.Listener() {
            @Override
            public void onAgree() {
                store.setNoticeVersion(current);
                maybeAutoCheckUpdate();
            }

            @Override
            public void onDecline() {
                finishAffinity();
            }

            @Override
            public void onPrivacy() {
                startActivity(new Intent(MainActivity.this, PrivacyActivity.class));
                Ui.slideForward(MainActivity.this);
            }
        });
        updateNoticeDialog.show();
    }

    /** 每次冷启动自动检查一次更新；只在已同意隐私协议且非访客时发起。 */
    private void maybeAutoCheckUpdate() {
        if (autoUpdateChecked || isFinishing() || store == null || store.isGuest() || !store.consentGiven()) {
            return;
        }
        autoUpdateChecked = true;
        UpdateChecker.check(this, new UpdateChecker.Callback() {
            @Override
            public void onResult(UpdateChecker.Result result) {
                if (isFinishing() || result == null || !result.hasUpdate) {
                    return;
                }
                new UpdateDetailsDialog(MainActivity.this, result,
                        UpdateStoryContent.load(MainActivity.this),
                        new UpdateDetailsDialog.Listener() {
                            @Override
                            public void onDownload() {
                                startUpdateDownload(result);
                            }
                        }).show();
            }
        });
    }

    private void refreshProfile() {
        if (tvProfileName == null) {
            return;
        }
        int streak = store.currentStreak();
        tvProfileName.setText(store.nickname());
        if (streak > 0) {
            tvProfileSub.setText("已连续打卡 " + streak + " 天 · 累计学会 "
                    + store.learnedCount(deck) + " 词");
        } else {
            tvProfileSub.setText("今天也要种几个新词");
        }
        tvGoalValue.setText(getString(R.string.daily_goal_value, store.goal()));
        switchSpeak.setChecked(store.autoSpeak());
        switchHaptic.setChecked(store.haptic());
        Haptics.setEnabled(store.haptic());
        tvFooter.setText(getString(R.string.footer_version, versionName())
                + "\n" + getString(R.string.footer_device,
                DeviceBrand.deviceLabel(this), DeviceBrand.backgroundHint(this)));
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    @Override
    public void onBackPressed() {
        if (currentTab != 0) {
            selectTab(0);
            return;
        }
        super.onBackPressed();
    }

}
