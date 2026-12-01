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

    // PB-04: the button on each card offers the opposite of its current state.
    public static String readToggleLabel(PaymentReminder reminder) {
        return reminder.isRead() ? "Mark as unread" : "Mark as read";
    }

    // Shown above the list, e.g. "2 unread of 5".
    public static String unreadSummary(java.util.List<PaymentReminder> reminders) {
        int total = reminders == null ? 0 : reminders.size();
        int unread = 0;
        for (int i = 0; i < total; i++) {
            if (!reminders.get(i).isRead()) unread++;
        }
        if (total == 0) return "";
        return unread == 0 ? "All caught up" : unread + " unread of " + total;
    }
}
