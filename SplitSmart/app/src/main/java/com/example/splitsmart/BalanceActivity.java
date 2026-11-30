package com.example.splitsmart;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.splitsmart.model.BalanceSummary;
import com.example.splitsmart.model.PairwiseBalance;
import com.example.splitsmart.model.PaymentReminder;
import com.example.splitsmart.model.Settlement;
import com.example.splitsmart.model.SuggestedPayment;
import com.example.splitsmart.network.RetrofitClient;
import com.example.splitsmart.viewmodel.BalanceViewModel;
import com.example.splitsmart.viewmodel.ReminderViewModel;
import com.example.splitsmart.viewmodel.SettlementViewModel;
import com.google.android.material.button.MaterialButton;

import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BalanceActivity extends AppCompatActivity {

    public static final String EXTRA_GROUP_ID = "group_id";
    public static final String EXTRA_GROUP_NAME = "group_name";

    private long groupId;
    private long currentUserId = -1;
    private String groupName;
    private String auth;
    private BalanceViewModel balanceViewModel;
    private SettlementViewModel settlementViewModel;
    private ReminderViewModel reminderViewModel;
    private MaterialButton pendingReminderButton;
    private TextView totals;
    private TextView balanceError;
    private TextView settlementError;
    private TextView noBalances;
    private TextView noSettlements;
    private LinearLayout balanceRows;
    private LinearLayout settlementRows;
    private LinearLayout suggestedPaymentRows;
    private TextView noSuggestions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_balance);

        groupId = getIntent().getLongExtra(EXTRA_GROUP_ID, -1);
        groupName = getIntent().getStringExtra(EXTRA_GROUP_NAME);
        auth = ExpenseUtils.requireAuth(this);
        if (auth == null) return;
        if (groupId <= 0) {
            finish();
            return;
        }

        ((TextView) findViewById(R.id.tvBalanceGroupName)).setText(
                groupName == null ? "Group balances" : groupName + " balances");
        totals = findViewById(R.id.tvBalanceTotals);
        balanceError = findViewById(R.id.tvBalanceError);
        settlementError = findViewById(R.id.tvSettlementError);
        noBalances = findViewById(R.id.tvNoBalances);
        noSettlements = findViewById(R.id.tvNoSettlements);
        balanceRows = findViewById(R.id.layoutBalanceRows);
        settlementRows = findViewById(R.id.layoutSettlementRows);
        suggestedPaymentRows = findViewById(R.id.layoutSuggestedPayments);
        noSuggestions = findViewById(R.id.tvNoSuggestions);

        findViewById(R.id.btnBalanceBack).setOnClickListener(v -> finish());

        balanceViewModel = new ViewModelProvider(this).get(BalanceViewModel.class);
        settlementViewModel = new ViewModelProvider(this).get(SettlementViewModel.class);
        reminderViewModel = new ViewModelProvider(this).get(ReminderViewModel.class);

        balanceViewModel.getSummary().observe(this, this::renderBalances);
        balanceViewModel.getError().observe(this,
                message -> showMessage(balanceError, message));
        settlementViewModel.getSettlements().observe(this, this::renderSettlements);
        settlementViewModel.getError().observe(this,
                message -> showMessage(settlementError, message));
        settlementViewModel.getOperationSucceeded().observe(this, succeeded -> {
            if (Boolean.TRUE.equals(succeeded)) {
                loadData();
            }
        });
        reminderViewModel.getSentReminder().observe(this, this::onReminderSent);
        reminderViewModel.getError().observe(this, this::onReminderFailed);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (auth != null && balanceViewModel != null) loadData();
    }

    private void loadData() {
        balanceViewModel.loadBalances(auth, groupId);
        settlementViewModel.loadSettlements(auth, groupId);
        RetrofitClient.getApiService().getSuggestedPayments(auth, groupId)
                .enqueue(new Callback<List<SuggestedPayment>>() {
                    @Override public void onResponse(Call<List<SuggestedPayment>> call,
                                                     Response<List<SuggestedPayment>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            renderSuggestedPayments(response.body());
                        } else {
                            showMessage(balanceError, ExpenseUtils.errorMessage(
                                    response, "Could not load the suggested payment plan"));
                        }
                    }
                    @Override public void onFailure(Call<List<SuggestedPayment>> call, Throwable t) {
                        showMessage(balanceError, "Cannot load suggested payments. Check your connection.");
                    }
                });
    }

    private void renderSuggestedPayments(List<SuggestedPayment> suggestions) {
        suggestedPaymentRows.removeAllViews();
        noSuggestions.setVisibility(suggestions.isEmpty() ? View.VISIBLE : View.GONE);
        for (SuggestedPayment suggestion : suggestions) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            row.setBackground(cardBackground(row));
            TextView description = new TextView(this);
            description.setText(suggestion.getPayerName() + " pays "
                    + suggestion.getPayeeName() + " "
                    + ExpenseUtils.formatMoney(suggestion.getAmount()));
            description.setTextSize(16);
            description.setTextColor(0xFF17212B);
            row.addView(description);
            addCardRow(suggestedPaymentRows, row);
        }
    }

    private void renderBalances(BalanceSummary summary) {
        if (summary == null) return;
        totals.setText("You owe " + ExpenseUtils.formatMoney(summary.getTotalOwed())
                + "  ·  You are owed "
                + ExpenseUtils.formatMoney(summary.getTotalReceivable()));
        balanceRows.removeAllViews();

        List<PairwiseBalance> balances = summary.getBalances();
        currentUserId = summary.getUserId() == null ? -1 : summary.getUserId();
        noBalances.setVisibility(balances == null || balances.isEmpty()
                ? View.VISIBLE : View.GONE);
        if (balances == null) return;

        for (PairwiseBalance balance : balances) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            row.setBackground(cardBackground(row));

            TextView description = new TextView(this);
            String amount = ExpenseUtils.formatMoney(balance.getAmount());
            String text;
            if ("YOU_OWE".equals(balance.getStatus())) {
                text = "You owe " + balance.getMemberName() + " " + amount;
            } else if ("OWES_YOU".equals(balance.getStatus())) {
                text = balance.getMemberName() + " owes you " + amount;
            } else {
                text = "You and " + balance.getMemberName() + " are settled up";
            }
            description.setText(text);
            description.setTextSize(16);
            description.setTextColor(0xFF17212B);
            row.addView(description);

            if ("YOU_OWE".equals(balance.getStatus())
                    || "OWES_YOU".equals(balance.getStatus())) {
                com.google.android.material.button.MaterialButton payButton =
                        new com.google.android.material.button.MaterialButton(this);
                boolean youPay = "YOU_OWE".equals(balance.getStatus());
                payButton.setText(youPay ? "Record payment sent" : "Record payment received");
                payButton.setAllCaps(false);
                payButton.setTextColor(Color.WHITE);
                payButton.setCornerRadius(dp(14));
                payButton.setBackgroundTintList(ColorStateList.valueOf(0xFF0F8B8D));
                payButton.setOnClickListener(v -> openSettlement(
                        youPay ? currentUserId : balance.getMemberId(),
                        youPay ? "You" : balance.getMemberName(),
                        youPay ? balance.getMemberId() : currentUserId,
                        youPay ? balance.getMemberName() : "You",
                        balance.getAmount(), null));
                LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
                buttonParams.topMargin = dp(12);
                row.addView(payButton, buttonParams);
            }

            if (canRemind(balance.getStatus())) {
                MaterialButton remindButton = new MaterialButton(this, null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                remindButton.setText("Send reminder");
                remindButton.setAllCaps(false);
                remindButton.setTextColor(0xFF0F8B8D);
                remindButton.setStrokeColor(ColorStateList.valueOf(0xFF0F8B8D));
                remindButton.setCornerRadius(dp(14));
                remindButton.setContentDescription(
                        "Send payment reminder to " + balance.getMemberName());
                remindButton.setOnClickListener(v -> confirmReminder(balance, remindButton));
                LinearLayout.LayoutParams remindParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
                remindParams.topMargin = dp(8);
                row.addView(remindButton, remindParams);
            }

            addCardRow(balanceRows, row);
        }
    }

    // Only members who are owed money can remind the other person.
    static boolean canRemind(String status) {
        return "OWES_YOU".equals(status);
    }

    static String reminderConfirmMessage(String memberName, BigDecimal amount) {
        return memberName + " will get an in-app reminder that they owe you "
                + ExpenseUtils.formatMoney(amount) + ".";
    }

    private void confirmReminder(PairwiseBalance balance, MaterialButton button) {
        new AlertDialog.Builder(this)
                .setTitle("Send payment reminder?")
                .setMessage(reminderConfirmMessage(
                        balance.getMemberName(), balance.getAmount()))
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send", (dialog, which) -> {
                    pendingReminderButton = button;
                    button.setEnabled(false);
                    reminderViewModel.sendReminder(auth, groupId, balance.getMemberId());
                })
                .show();
    }

    private void onReminderSent(PaymentReminder reminder) {
        if (reminder == null) return;
        String name = reminder.getRecipient() == null
                ? "your group member" : reminder.getRecipient().getName();
        Toast.makeText(this, "Reminder sent to " + name, Toast.LENGTH_SHORT).show();
        finishReminder();
    }

    private void onReminderFailed(String message) {
        if (message == null || message.isBlank()) return;
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finishReminder();
    }

    private void finishReminder() {
        if (pendingReminderButton != null) {
            pendingReminderButton.setEnabled(true);
            pendingReminderButton = null;
        }
        reminderViewModel.clearResult();
    }

    private void renderSettlements(List<Settlement> settlements) {
        if (settlements == null) return;
        settlementRows.removeAllViews();
        noSettlements.setVisibility(settlements.isEmpty()
                ? View.VISIBLE : View.GONE);

        for (Settlement settlement : settlements) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            row.setBackground(cardBackground(row));

            TextView summary = new TextView(this);
            summary.setText(settlement.getPayer().getName() + " paid "
                    + settlement.getPayee().getName() + " "
                    + ExpenseUtils.formatMoney(settlement.getAmount())
                    + " · " + ExpenseUtils.formatDate(settlement.getCreatedAt()));
            summary.setTextSize(15);
            summary.setTextColor(0xFF17212B);
            row.addView(summary);
            if (settlement.getNote() != null && !settlement.getNote().isBlank()) {
                TextView note = new TextView(this);
                note.setText(settlement.getNote());
                note.setTextSize(14);
                note.setTextColor(0xFF526273);
                row.addView(note);
            }

            if (settlement.canEdit()) {
                LinearLayout actions = new LinearLayout(this);
                actions.setOrientation(LinearLayout.HORIZONTAL);

                Button edit = new Button(this);
                edit.setText("Edit");
                edit.setAllCaps(false);
                edit.setOnClickListener(v -> openSettlement(
                        settlement.getPayer().getId(), settlement.getPayer().getName(),
                        settlement.getPayee().getId(), settlement.getPayee().getName(),
                        null, settlement));
                actions.addView(edit, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

                Button delete = new Button(this);
                delete.setText("Delete");
                delete.setAllCaps(false);
                delete.setOnClickListener(v -> confirmDelete(settlement));
                actions.addView(delete, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                row.addView(actions);
            }

            addCardRow(settlementRows, row);
        }
    }

    private void openSettlement(
            Long payerId, String payerName, Long payeeId, String payeeName, BigDecimal maxAmount,
            Settlement existing) {
        Intent intent = new Intent(this, SettleUpActivity.class);
        intent.putExtra(SettleUpActivity.EXTRA_GROUP_ID, groupId);
        intent.putExtra(SettleUpActivity.EXTRA_GROUP_NAME, groupName);
        intent.putExtra(SettleUpActivity.EXTRA_PAYEE_ID, payeeId);
        intent.putExtra(SettleUpActivity.EXTRA_PAYEE_NAME, payeeName);
        intent.putExtra(SettleUpActivity.EXTRA_PAYER_ID, payerId);
        intent.putExtra(SettleUpActivity.EXTRA_PAYER_NAME, payerName);
        if (maxAmount != null) {
            intent.putExtra(SettleUpActivity.EXTRA_MAX_AMOUNT,
                    maxAmount.toPlainString());
        }
        if (existing != null) {
            intent.putExtra(SettleUpActivity.EXTRA_SETTLEMENT_ID,
                    existing.getId());
            intent.putExtra(SettleUpActivity.EXTRA_AMOUNT,
                    existing.getAmount().toPlainString());
            intent.putExtra(SettleUpActivity.EXTRA_NOTE, existing.getNote());
        }
        startActivity(intent);
    }

    private void confirmDelete(Settlement settlement) {
        new AlertDialog.Builder(this)
                .setTitle("Delete settlement?")
                .setMessage("This removes the recorded payment and recalculates the balance.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) ->
                        settlementViewModel.deleteSettlement(
                                auth, settlement.getId()))
                .show();
    }

    private static void addCardRow(LinearLayout parent, View row) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(parent, 10);
        parent.addView(row, params);
    }

    private static GradientDrawable cardBackground(View view) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(view, 16));
        background.setStroke(dp(view, 1), 0xFFE0E7EA);
        return background;
    }

    private static int dp(View view, int value) {
        return (int) (value * view.getResources().getDisplayMetrics().density + 0.5f);
    }

    private int dp(int value) {
        return dp(findViewById(R.id.layoutBalanceRows), value);
    }

    private static void showMessage(TextView view, String message) {
        if (message == null || message.isBlank()) {
            view.setVisibility(View.GONE);
        } else {
            view.setText(message);
            view.setVisibility(View.VISIBLE);
        }
    }
}
