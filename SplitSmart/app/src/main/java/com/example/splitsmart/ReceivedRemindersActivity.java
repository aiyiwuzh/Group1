package com.example.splitsmart;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.splitsmart.model.PaymentReminder;
import com.example.splitsmart.viewmodel.ReceivedRemindersViewModel;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/** Shows in-app payment reminders received by the current account. */
public class ReceivedRemindersActivity extends AppCompatActivity {

    private ReceivedRemindersViewModel viewModel;
    private String auth;
    private LinearLayout reminderRows;
    private TextView status;
    private TextView emptyState;
    private TextView unreadSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_received_reminders);

        auth = ExpenseUtils.requireAuth(this);
        if (auth == null) return;

        reminderRows = findViewById(R.id.layoutReceivedReminderRows);
        status = findViewById(R.id.tvReceivedReminderStatus);
        emptyState = findViewById(R.id.tvNoReceivedReminders);
        unreadSummary = findViewById(R.id.tvUnreadReminderSummary);
        findViewById(R.id.btnReceivedRemindersBack).setOnClickListener(v -> finish());
        MaterialButton refresh = findViewById(R.id.btnRefreshReceivedReminders);
        refresh.setOnClickListener(v -> viewModel.load(auth));

        viewModel = new ViewModelProvider(this).get(ReceivedRemindersViewModel.class);
        viewModel.getReminders().observe(this, this::renderReminders);
        viewModel.getError().observe(this, message -> {
            if (message == null || message.isBlank()) return;
            status.setText(message);
            status.setTextColor(getColor(R.color.error));
            status.setVisibility(View.VISIBLE);
        });
        viewModel.isLoading().observe(this, loading -> {
            if (Boolean.TRUE.equals(loading)) {
                status.setText("Loading reminders…");
                status.setTextColor(getColor(R.color.text_secondary));
                status.setVisibility(View.VISIBLE);
            }
        });
        viewModel.load(auth);
    }

    private void renderReminders(List<PaymentReminder> reminders) {
        reminderRows.removeAllViews();
        status.setVisibility(View.GONE);
        boolean empty = reminders == null || reminders.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        String summary = ReceivedReminderFormatter.unreadSummary(reminders);
        unreadSummary.setText(summary);
        unreadSummary.setVisibility(summary.isEmpty() ? View.GONE : View.VISIBLE);
        if (empty) return;

        for (PaymentReminder reminder : reminders) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setBackground(cardBackground());

            TextView sender = text(ReceivedReminderFormatter.senderLine(reminder), 17,
                    0xFF17212B, true);
            TextView amount = text(ReceivedReminderFormatter.amountLine(reminder), 16,
                    0xFF243746, true);
            TextView group = text(ReceivedReminderFormatter.groupLine(reminder), 14,
                    0xFF61717D, false);
            card.addView(sender);
            addTextWithSpacing(card, amount, 6);
            addTextWithSpacing(card, group, 4);

            String createdAt = reminder.getCreatedAt();
            if (createdAt != null && !createdAt.isBlank()) {
                addTextWithSpacing(card, text("Received "
                        + ExpenseUtils.formatDate(createdAt), 12, 0xFF61717D, false), 6);
            }
            if (!reminder.isRead()) {
                addTextWithSpacing(card, text("New reminder", 12, 0xFF087477, true), 6);
            }

            // PB-04: toggle read / unread. Disabled while the request is in flight;
            // the list is redrawn when the server answers.
            MaterialButton toggle = new MaterialButton(this,
                    null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            toggle.setText(ReceivedReminderFormatter.readToggleLabel(reminder));
            toggle.setAllCaps(false);
            toggle.setTextColor(getColor(R.color.brand_ink));
            toggle.setCornerRadius(dp(14));
            toggle.setOnClickListener(v -> {
                if (reminder.getId() == null) return;
                toggle.setEnabled(false);
                viewModel.setRead(auth, reminder.getId(), !reminder.isRead());
            });
            LinearLayout.LayoutParams toggleParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(44));
            toggleParams.topMargin = dp(10);
            card.addView(toggle, toggleParams);

            // Read reminders are dimmed so new ones stand out.
            card.setAlpha(reminder.isRead() ? 0.7f : 1f);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(12);
            reminderRows.addView(card, params);
        }
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        return view;
    }

    private void addTextWithSpacing(LinearLayout parent, TextView child, int topMarginDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(topMarginDp);
        parent.addView(child, params);
    }

    private GradientDrawable cardBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(18));
        background.setStroke(dp(1), 0xFFE0E7EA);
        return background;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
