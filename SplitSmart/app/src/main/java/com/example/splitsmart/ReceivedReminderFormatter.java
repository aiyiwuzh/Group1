package com.example.splitsmart;

import com.example.splitsmart.model.PaymentReminder;

/** User-facing labels for a received payment reminder card. */
public final class ReceivedReminderFormatter {

    private ReceivedReminderFormatter() {
    }

    public static String senderLine(PaymentReminder reminder) {
        String sender = reminder.getSender() == null
                ? "A group member" : reminder.getSender().getName();
        return "From " + sender;
    }

    public static String amountLine(PaymentReminder reminder) {
        return "Amount: " + ExpenseUtils.formatMoney(reminder.getAmount());
    }

    public static String groupLine(PaymentReminder reminder) {
        String group = reminder.getGroupName() == null || reminder.getGroupName().isBlank()
                ? "Group" : reminder.getGroupName();
        return "Group: " + group;
    }
}
