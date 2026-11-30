package com.example.splitsmart;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** White-box tests for PB-02: the Send reminder button on the balances screen. */
public class BalanceReminderTest {

    @Test
    public void reminderButtonOnlyShowsWhenTheOtherMemberOwesYou() {
        assertTrue(BalanceActivity.canRemind("OWES_YOU"));
        assertFalse(BalanceActivity.canRemind("YOU_OWE"));
        assertFalse(BalanceActivity.canRemind("SETTLED"));
        assertFalse(BalanceActivity.canRemind(null));
    }

    @Test
    public void confirmationMessageNamesTheMemberAndAmount() {
        assertEquals("Bob will get an in-app reminder that they owe you $12.50.",
                BalanceActivity.reminderConfirmMessage("Bob", new BigDecimal("12.50")));
        assertEquals("Carol will get an in-app reminder that they owe you $1,005.00.",
                BalanceActivity.reminderConfirmMessage("Carol", new BigDecimal("1005")));
    }
}
