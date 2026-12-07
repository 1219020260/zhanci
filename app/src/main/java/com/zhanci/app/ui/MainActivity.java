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
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.reminder.ReminderScheduler;
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.Ui;
import com.zhanci.app.view.HeatmapView;
import com.zhanci.app.view.RingView;
import com.zhanci.app.widget.WidgetUpdater;
import com.zhanci.app.widget.ZhanCiWidgetProvider;

public class MainActivity extends Activity {

    private static final int REQUEST_NOTIFICATIONS = 501;
    private static final int REQUEST_EXPORT_BACKUP = 601;
    private static final int REQUEST_IMPORT_BACKUP = 602;

    private App app;
    private Store store;
    private Deck deck;

    private FrameLayout contentFrame;
    private LinearLayout bottomNav;
    private LinearLayout[] navItems;
    private ImageView[] navIcons;
    private TextView[] navLabels;
    private View[] panels;
    private int currentTab;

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

    private TextView tvBookEmoji;
    private TextView tvBookName;
    private TextView tvBookSub;
    private TextView tvBookProgress;
    private TextView tvBookPercent;
    private TextView tvBookSource;
    private ProgressBar bookProgress;
    private TextView btnWordList;
    private TextView btnPracticeChoice;
    private TextView btnPracticeSpell;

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
        Ui.edgeToEdge(this);
        contentFrame = findViewById(R.id.content_frame);
        bottomNav = findViewById(R.id.bottom_nav);
        Ui.padTop(contentFrame);
        Ui.padBottom(findViewById(R.id.bottom_nav_container));

        LayoutInflater inflater = LayoutInflater.from(this);
        panelHome = inflater.inflate(R.layout.panel_home, contentFrame, false);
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
        selectTab(0);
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
                    Ui.toast(MainActivity.this, "今日目标已完成，明天再来斩词吧");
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
    }

    private void bindBooks() {
        tvBookEmoji = panelBooks.findViewById(R.id.tv_book_emoji);
        tvBookName = panelBooks.findViewById(R.id.tv_book_name);
        tvBookSub = panelBooks.findViewById(R.id.tv_book_sub);
        tvBookProgress = panelBooks.findViewById(R.id.tv_book_progress);
        tvBookPercent = panelBooks.findViewById(R.id.tv_book_percent);
        tvBookSource = panelBooks.findViewById(R.id.tv_book_source);
        bookProgress = panelBooks.findViewById(R.id.book_progress);
        btnWordList = panelBooks.findViewById(R.id.btn_word_list);
        btnPracticeChoice = panelBooks.findViewById(R.id.btn_practice_choice);
        btnPracticeSpell = panelBooks.findViewById(R.id.btn_practice_spell);

        btnWordList.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, WordListActivity.class));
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
        switchReminder = panelProfile.findViewById(R.id.switch_reminder);
        tvReminderTime = panelProfile.findViewById(R.id.tv_reminder_time);
        rowReminderTime = panelProfile.findViewById(R.id.row_reminder_time);
        dividerReminderTime = panelProfile.findViewById(R.id.divider_reminder_time);
        tvFooter = panelProfile.findViewById(R.id.tv_footer);

        switchSpeak.setChecked(store.autoSpeak());
        switchHaptic.setChecked(store.haptic());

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
        switchHaptic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.setHaptic(switchHaptic.isChecked());
                Haptics.setEnabled(switchHaptic.isChecked());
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
        if (requestCode == REQUEST_EXPORT_BACKUP) {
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
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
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
            new AlertDialog.Builder(this)
                    .setTitle(R.string.backup_import)
                    .setMessage(R.string.backup_import_confirm)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.confirm, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            if (store.importBackup(json)) {
                                ReminderScheduler.schedule(MainActivity.this);
                                Haptics.setEnabled(store.haptic());
                                refreshAll();
                                Ui.toast(MainActivity.this, getString(R.string.backup_import_ok));
                            } else {
                                Ui.toast(MainActivity.this, getString(R.string.backup_import_fail));
                            }
                        }
                    })
                    .show();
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
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                store.setReminderTime(hourOfDay, minute);
                if (store.reminderEnabled()) {
                    ReminderScheduler.schedule(MainActivity.this);
                }
                updateReminderRows();
            }
        }, store.reminderHour(), store.reminderMinute(), true).show();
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
            new AlertDialog.Builder(this)
                    .setTitle(R.string.widget_add)
                    .setMessage(R.string.widget_add_tip)
                    .setPositiveButton(R.string.ok, null)
                    .show();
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
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(store.nickname());
        input.setSelection(input.getText().length());
        input.setHint(R.string.name_hint);
        input.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 10));
        new AlertDialog.Builder(this)
                .setTitle(R.string.edit_name)
                .setView(input)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.setNickname(input.getText().toString());
                        refreshProfile();
                    }
                })
                .show();
    }

    private void showGoalDialog() {
        final int[] goals = {10, 20, 30, 50};
        String[] labels = {"10 词 / 天", "20 词 / 天", "30 词 / 天", "50 词 / 天"};
        int checked = 1;
        for (int i = 0; i < goals.length; i++) {
            if (goals[i] == store.goal()) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.goal_dialog_title)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.setGoal(goals[which]);
                        dialog.dismiss();
                        refreshAll();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showPrivacyConsentDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.privacy_title)
                .setMessage("本应用完全离线运行，不收集、不上传任何个人信息。同意后，学习记录才会保存在本机；不同意也可以继续浏览和练习，但记录不会保存。")
                .setNegativeButton("暂不同意", null)
                .setNeutralButton("查看全文", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        startActivity(new Intent(MainActivity.this, PrivacyActivity.class));
                    }
                })
                .setPositiveButton("同意并开启记录", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.acceptPrivacy();
                        refreshAll();
                        Ui.toast(MainActivity.this, "已开启本地学习记录");
                    }
                })
                .show();
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.about_app)
                .setMessage(getString(R.string.about_text, versionName(), deck.words.size()))
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_data)
                .setMessage(R.string.clear_data_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.resetLearning();
                        refreshAll();
                        Ui.toast(MainActivity.this, getString(R.string.clear_data_done));
                    }
                })
                .show();
    }

    private void startLearning(String mode) {
        Intent intent = new Intent(this, LearnActivity.class);
        intent.putExtra(LearnActivity.EXTRA_MODE, mode);
        startActivity(intent);
    }

    private void selectTab(int index) {
        currentTab = index;
        for (int i = 0; i < panels.length; i++) {
            panels[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        int active = Ui.color(this, R.color.brand);
        int inactive = Ui.color(this, R.color.nav_inactive);
        for (int i = 0; i < navIcons.length; i++) {
            boolean selected = i == index;
            navItems[i].setSelected(selected);
            navItems[i].setBackgroundResource(selected ? R.drawable.bg_nav_item_selected : 0);
            navIcons[i].setColorFilter(selected ? active : inactive, PorterDuff.Mode.SRC_IN);
            navLabels[i].setTextColor(selected ? active : inactive);
            navLabels[i].setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
            navIcons[i].animate().scaleX(selected ? 1.08f : 1f).scaleY(selected ? 1.08f : 1f)
                    .setDuration(160).start();
        }
        refreshAll();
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
        tvRingNum.setText(learned + "/" + goal);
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
        tvStatLearned.setText(String.valueOf(store.learnedCount(deck)));
        tvStatMastered.setText(String.valueOf(store.masteredCount(deck)));
        tvStatDays.setText(String.valueOf(store.studyDayCount()));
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
        bookProgress.setProgress(percent);
        tvBookProgress.setText(getString(R.string.book_progress, learned, total));
        tvBookPercent.setText(percent + "%");
        tvBookSource.setText(getString(R.string.book_source, total) + "，保留原稿页码。");
    }

    private void refreshStats() {
        if (tvStatsLearned == null) {
            return;
        }
        int total = deck.words.size();
        int mastered = store.masteredCount(deck);
        int learning = store.learningCount(deck);
        int fresh = Math.max(0, total - mastered - learning);
        tvStatsLearned.setText(String.valueOf(store.learnedCount(deck)));
        tvStatsMastered.setText(String.valueOf(mastered));
        int totalAnswers = store.totalAnswers();
        tvStatsAccuracy.setText(totalAnswers == 0 ? "—" : store.accuracyPercent() + "%");
        tvStatsDays.setText(String.valueOf(store.studyDayCount()));
        heatmap.setCounts(store.recentCounts(35));

        tvMasteryMastered.setText(mastered + " 词");
        tvMasteryLearning.setText(learning + " 词");
        tvMasteryNew.setText(fresh + " 词");
        barMastered.setProgress(total == 0 ? 0 : Math.round(mastered * 100f / total));
        barLearning.setProgress(total == 0 ? 0 : Math.round(learning * 100f / total));
        barNew.setProgress(total == 0 ? 0 : Math.round(fresh * 100f / total));
        if (tvMemoryStrength != null) {
            tvMemoryStrength.setText("🧠 端侧记忆模型 · 平均记忆强度 "
                    + store.averageMemoryStrength(deck) + "% · 薄弱词 "
                    + store.weakCount(deck) + " 个（优先复习，本地计算）");
        }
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
            tvProfileSub.setText("今天也要斩几个词");
        }
        tvGoalValue.setText(getString(R.string.daily_goal_value, store.goal()));
        switchSpeak.setChecked(store.autoSpeak());
        switchHaptic.setChecked(store.haptic());
        Haptics.setEnabled(store.haptic());
        tvFooter.setText(getString(R.string.footer_version, versionName()));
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