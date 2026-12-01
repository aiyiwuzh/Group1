package com.example.splitsmart;

import com.example.splitsmart.model.PaymentReminder;
import com.google.gson.Gson;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Verifies the labels used by the received-reminder cards, including the PB-04 read toggle. */
public class ReceivedReminderFormatterTest {

    @Test
    public void reminderCardLabelsShowSenderAmountAndGroup() {
        PaymentReminder reminder = new Gson().fromJson("{"
                + "\"sender\":{\"id\":1,\"name\":\"Alice User\"},"
                + "\"groupName\":\"Roommates\","
                + "\"amount\":12.50"
                + "}", PaymentReminder.class);

        assertEquals("From Alice User", ReceivedReminderFormatter.senderLine(reminder));
        assertEquals("Amount: $12.50", ReceivedReminderFormatter.amountLine(reminder));
        assertEquals("Group: Roommates", ReceivedReminderFormatter.groupLine(reminder));
    }

    private static PaymentReminder reminder(long id, boolean read) {
        return new Gson().fromJson("{\"id\":" + id + ",\"read\":" + read
                + ",\"amount\":5.00}", PaymentReminder.class);
    }

    @Test
    public void toggleOffersTheOppositeOfTheCurrentState() {
        assertEquals("Mark as read", ReceivedReminderFormatter.readToggleLabel(reminder(1, false)));
        assertEquals("Mark as unread", ReceivedReminderFormatter.readToggleLabel(reminder(2, true)));
    }

    @Test
    public void unreadSummaryCountsOnlyUnreadReminders() {
        assertEquals("2 unread of 3", ReceivedReminderFormatter.unreadSummary(
                java.util.Arrays.asList(reminder(1, false), reminder(2, true), reminder(3, false))));
        assertEquals("All caught up", ReceivedReminderFormatter.unreadSummary(
                java.util.Arrays.asList(reminder(1, true), reminder(2, true))));
        assertEquals("", ReceivedReminderFormatter.unreadSummary(java.util.Collections.emptyList()));
        assertEquals("", ReceivedReminderFormatter.unreadSummary(null));
    }
}
