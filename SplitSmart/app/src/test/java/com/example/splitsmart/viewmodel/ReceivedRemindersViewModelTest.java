package com.example.splitsmart.viewmodel;

import com.example.splitsmart.model.PaymentReminder;
import com.google.gson.Gson;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** PB-04: after marking a reminder, the screen swaps in the server's updated copy. */
public class ReceivedRemindersViewModelTest {

    private static PaymentReminder reminder(long id, boolean read) {
        return new Gson().fromJson("{\"id\":" + id + ",\"read\":" + read
                + ",\"amount\":5.00}", PaymentReminder.class);
    }

    @Test
    public void replaceReminderSwapsOnlyTheMatchingIdAndKeepsTheOrder() {
        PaymentReminder newest = reminder(3, false);
        PaymentReminder middle = reminder(2, false);
        PaymentReminder oldest = reminder(1, true);
        PaymentReminder middleNowRead = reminder(2, true);

        List<PaymentReminder> result = ReceivedRemindersViewModel.replaceReminder(
                Arrays.asList(newest, middle, oldest), middleNowRead);

        assertEquals(3, result.size());
        assertSame(newest, result.get(0));
        assertSame(middleNowRead, result.get(1));
        assertTrue(result.get(1).isRead());
        assertSame(oldest, result.get(2));
    }

    @Test
    public void replaceReminderLeavesTheListAloneWhenNoIdMatches() {
        PaymentReminder only = reminder(1, false);

        List<PaymentReminder> result = ReceivedRemindersViewModel.replaceReminder(
                Arrays.asList(only), reminder(99, true));

        assertEquals(1, result.size());
        assertSame(only, result.get(0));
        assertFalse(result.get(0).isRead());
    }

    @Test
    public void replaceReminderHandlesAMissingList() {
        assertTrue(ReceivedRemindersViewModel.replaceReminder(null, reminder(1, true)).isEmpty());
    }
}
