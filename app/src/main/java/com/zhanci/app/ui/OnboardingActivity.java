package com.zhanci.app.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.util.Ui;

public class OnboardingActivity extends Activity {

    private final int[] goals = {10, 20, 30, 50};
    private final int[] chipIds = {R.id.chip_10, R.id.chip_20, R.id.chip_30, R.id.chip_50};
    private int selectedGoal = 20;
    private CheckBox privacyBox;
    private TextView startButton;
    private Store store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        Ui.edgeToEdge(this);
        View content = findViewById(R.id.onboard_content);
        Ui.padVertical(content);
        App app = App.get(this);
        store = app.store();
        Deck deck = app.deck();

        TextView emoji = findViewById(R.id.tv_onboard_emoji);
        TextView name = findViewById(R.id.tv_onboard_book);
        TextView meta = findViewById(R.id.tv_onboard_meta);
        emoji.setText(deck.emoji);
        name.setText(deck.name);
        meta.setText(getString(R.string.onboarding_book_meta, deck.pageCount(), deck.words.size()));

        for (int i = 0; i < chipIds.length; i++) {
            final int goal = goals[i];
            TextView chip = findViewById(chipIds[i]);
            chip.setSelected(goal == selectedGoal);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedGoal = goal;
                    updateChips();
                }
            });
        }

        privacyBox = findViewById(R.id.cb_privacy);
        startButton = findViewById(R.id.btn_start);
        setupPrivacyText(privacyBox);
        findViewById(R.id.tv_refuse).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.startGuestMode();
                startActivity(new Intent(OnboardingActivity.this, MainActivity.class));
                finish();
            }
        });
        privacyBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateStartButton();
            }
        });
        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!privacyBox.isChecked()) {
                    Ui.toast(OnboardingActivity.this, getString(R.string.onboarding_agree_first));
                    return;
                }
                store.completeOnboarding(selectedGoal, true);
                Intent intent = new Intent(OnboardingActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });
        updateStartButton();
    }

    private void updateChips() {
        for (int i = 0; i < chipIds.length; i++) {
            TextView chip = findViewById(chipIds[i]);
            chip.setSelected(goals[i] == selectedGoal);
        }
    }

    private void updateStartButton() {
        boolean checked = privacyBox.isChecked();
        startButton.setAlpha(checked ? 1f : 0.5f);
    }

    private void setupPrivacyText(CheckBox box) {
        String prefix = getString(R.string.onboarding_privacy_prefix);
        String link = getString(R.string.onboarding_privacy_link);
        SpannableString text = new SpannableString(prefix + link);
        int start = prefix.length();
        int end = text.length();
        ClickableSpan clickable = new ClickableSpan() {
            @Override
            public void onClick(View widget) {
                startActivity(new Intent(OnboardingActivity.this, PrivacyActivity.class));
            }

            @Override
            public void updateDrawState(TextPaint ds) {
                ds.setColor(Ui.color(OnboardingActivity.this, R.color.brand));
                ds.setUnderlineText(false);
            }
        };
        text.setSpan(clickable, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new ForegroundColorSpan(Ui.color(this, R.color.brand)),
                start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        box.setText(text);
        box.setMovementMethod(LinkMovementMethod.getInstance());
        box.setHighlightColor(Color.TRANSPARENT);
    }
}