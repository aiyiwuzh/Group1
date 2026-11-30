package com.example.splitsmart;

import com.example.splitsmart.model.PaymentReminder;
import com.google.gson.Gson;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Verifies the sender, amount, and group labels used by the received-reminder cards. */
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
}
