package com.splitsmart.backend.service;

import com.splitsmart.backend.dto.PaymentReminderRequest;
import com.splitsmart.backend.dto.PaymentReminderResponse;
import com.splitsmart.backend.entity.Group;
import com.splitsmart.backend.entity.PaymentReminder;
import com.splitsmart.backend.entity.User;
import com.splitsmart.backend.repository.GroupRepository;
import com.splitsmart.backend.repository.MembershipRepository;
import com.splitsmart.backend.repository.PaymentReminderRepository;
import com.splitsmart.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** White-box tests for PB-02 to PB-04: sending, listing and marking payment reminders. */
class PaymentReminderServiceTest {

    private static final long GROUP_ID = 10L;
    private static final long ALICE_ID = 1L;
    private static final long BOB_ID = 2L;
    private static final long OUTSIDER_ID = 99L;
    private static final Instant NOW = Instant.parse("2026-11-30T18:00:00Z");

    private PaymentReminderRepository reminderRepository;
    private GroupRepository groupRepository;
    private MembershipRepository membershipRepository;
    private UserRepository userRepository;
    private BalanceService balanceService;
    private PaymentReminderService reminderService;

    private User alice;
    private User bob;
    private Group group;

    private static User user(long id, String name) {
        User user = new User(name, name.toLowerCase().replace(' ', '.') + "@example.com",
                String.format("%010d", id), "test-hash");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @BeforeEach
    void setUp() {
        alice = user(ALICE_ID, "Alice User");
        bob = user(BOB_ID, "Bob User");
        group = new Group("Roommates", null, alice);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);

        reminderRepository = mock(PaymentReminderRepository.class);
        groupRepository = mock(GroupRepository.class);
        membershipRepository = mock(MembershipRepository.class);
        userRepository = mock(UserRepository.class);
        balanceService = mock(BalanceService.class);

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(membershipRepository.existsByGroupIdAndUserId(GROUP_ID, ALICE_ID)).thenReturn(true);
        when(membershipRepository.existsByGroupIdAndUserId(GROUP_ID, BOB_ID)).thenReturn(true);
        when(userRepository.findById(ALICE_ID)).thenReturn(Optional.of(alice));
        when(userRepository.findById(BOB_ID)).thenReturn(Optional.of(bob));
        when(reminderRepository.save(any(PaymentReminder.class))).thenAnswer(inv -> {
            PaymentReminder saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 500L);
            ReflectionTestUtils.setField(saved, "createdAt", NOW);
            return saved;
        });

        reminderService = new PaymentReminderService(reminderRepository, groupRepository,
                membershipRepository, userRepository, balanceService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void bobOwesAlice(String amount) {
        when(balanceService.getOutstandingDebt(GROUP_ID, BOB_ID, ALICE_ID, null))
                .thenReturn(new BigDecimal(amount));
    }

    private static HttpStatus statusOf(ResponseStatusException exception) {
        return HttpStatus.valueOf(exception.getStatusCode().value());
    }

    @Test
    void sendsReminderUsingTheCurrentDebtAsTheAmount() {
        bobOwesAlice("12.50");

        PaymentReminderResponse response = reminderService.sendReminder(
                ALICE_ID, GROUP_ID, new PaymentReminderRequest(BOB_ID));

        ArgumentCaptor<PaymentReminder> saved = ArgumentCaptor.forClass(PaymentReminder.class);
        verify(reminderRepository).save(saved.capture());
        assertSame(group, saved.getValue().getGroup());
        assertSame(alice, saved.getValue().getSender());
        assertSame(bob, saved.getValue().getRecipient());
        assertEquals(new BigDecimal("12.50"), saved.getValue().getAmount());
        assertFalse(saved.getValue().isRead());

        assertEquals(500L, response.id());
        assertEquals(GROUP_ID, response.groupId());
        assertEquals("Roommates", response.groupName());
        assertEquals(ALICE_ID, response.sender().id());
        assertEquals("Alice User", response.sender().name());
        assertEquals(BOB_ID, response.recipient().id());
        assertEquals(new BigDecimal("12.50"), response.amount());
        assertFalse(response.read());
        assertEquals(NOW, response.createdAt());
    }

    @Test
    void rejectsReminderWhenRecipientDoesNotOweTheSender() {
        bobOwesAlice("0.00");

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reminderService.sendReminder(
                        ALICE_ID, GROUP_ID, new PaymentReminderRequest(BOB_ID)));

        assertEquals(HttpStatus.BAD_REQUEST, statusOf(exception));
        assertEquals("Bob User does not owe you money in this group", exception.getReason());
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void debtorCannotRemindTheMemberTheyOwe() {
        // Bob owes Alice, so Alice is not in debt to Bob and Bob cannot remind her.
        when(balanceService.getOutstandingDebt(GROUP_ID, ALICE_ID, BOB_ID, null))
                .thenReturn(new BigDecimal("0.00"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reminderService.sendReminder(
                        BOB_ID, GROUP_ID, new PaymentReminderRequest(ALICE_ID)));

        assertEquals(HttpStatus.BAD_REQUEST, statusOf(exception));
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void rejectsReminderToYourself() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reminderService.sendReminder(
                        ALICE_ID, GROUP_ID, new PaymentReminderRequest(ALICE_ID)));

        assertEquals(HttpStatus.BAD_REQUEST, statusOf(exception));
        assertEquals("You cannot send a reminder to yourself", exception.getReason());
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void rejectsSenderWhoIsNotInTheGroup() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reminderService.sendReminder(
                        OUTSIDER_ID, GROUP_ID, new PaymentReminderRequest(BOB_ID)));

        assertEquals(HttpStatus.FORBIDDEN, statusOf(exception));
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void rejectsRecipientWhoIsNotInTheGroup() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reminderService.sendReminder(
                        ALICE_ID, GROUP_ID, new PaymentReminderRequest(OUTSIDER_ID)));

        assertEquals(HttpStatus.BAD_REQUEST, statusOf(exception));
        assertEquals("That person is not a member of this group", exception.getReason());
        verify(balanceService, never()).getOutstandingDebt(anyLong(), anyLong(), anyLong(), any());
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void rejectsReminderForMissingGroup() {
        when(groupRepository.findById(404L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reminderService.sendReminder(
                        ALICE_ID, 404L, new PaymentReminderRequest(BOB_ID)));

        assertEquals(HttpStatus.NOT_FOUND, statusOf(exception));
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void rejectsSecondReminderToSamePersonWithin24Hours() {
        bobOwesAlice("12.50");
        Instant windowStart = NOW.minus(PaymentReminderService.REMINDER_COOLDOWN);
        when(reminderRepository.existsByGroupIdAndSenderIdAndRecipientIdAndCreatedAtAfter(
                GROUP_ID, ALICE_ID, BOB_ID, windowStart)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reminderService.sendReminder(
                        ALICE_ID, GROUP_ID, new PaymentReminderRequest(BOB_ID)));

        assertEquals(HttpStatus.CONFLICT, statusOf(exception));
        assertEquals("You already reminded Bob User in the last 24 hours",
                exception.getReason());
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void cooldownWindowStartsExactly24HoursBeforeNow() {
        bobOwesAlice("5.00");

        reminderService.sendReminder(ALICE_ID, GROUP_ID, new PaymentReminderRequest(BOB_ID));

        verify(reminderRepository).existsByGroupIdAndSenderIdAndRecipientIdAndCreatedAtAfter(
                eq(GROUP_ID), eq(ALICE_ID), eq(BOB_ID),
                eq(Instant.parse("2026-11-29T18:00:00Z")));
        verify(reminderRepository).save(any(PaymentReminder.class));
    }

    @Test
    void receivedRemindersAreScopedToRecipientAndMappedNewestFirst() {
        PaymentReminder newer = new PaymentReminder(group, alice, bob,
                new BigDecimal("12.50"));
        ReflectionTestUtils.setField(newer, "id", 502L);
        ReflectionTestUtils.setField(newer, "createdAt", NOW);
        PaymentReminder older = new PaymentReminder(group, alice, bob,
                new BigDecimal("8.00"));
        ReflectionTestUtils.setField(older, "id", 501L);
        ReflectionTestUtils.setField(older, "createdAt", NOW.minusSeconds(60));
        when(reminderRepository.findByRecipientIdOrderByCreatedAtDescIdDesc(BOB_ID))
                .thenReturn(List.of(newer, older));

        List<PaymentReminderResponse> received =
                reminderService.getReceivedReminders(BOB_ID);

        assertEquals(2, received.size());
        assertEquals(502L, received.get(0).id());
        assertEquals("Alice User", received.get(0).sender().name());
        assertEquals("Roommates", received.get(0).groupName());
        assertEquals(new BigDecimal("12.50"), received.get(0).amount());
        assertEquals(501L, received.get(1).id());
        verify(reminderRepository)
                .findByRecipientIdOrderByCreatedAtDescIdDesc(BOB_ID);
        verifyNoMoreInteractions(reminderRepository);
    }

    @Test
    void receivedRemindersReturnsAnEmptyListWhenNoneExist() {
        when(reminderRepository.findByRecipientIdOrderByCreatedAtDescIdDesc(BOB_ID))
                .thenReturn(List.of());

        assertTrue(reminderService.getReceivedReminders(BOB_ID).isEmpty());
        verify(reminderRepository)
                .findByRecipientIdOrderByCreatedAtDescIdDesc(BOB_ID);
    }

    // ------------------------------------------------------------------ PB-04: read / unread

    private PaymentReminder receivedByBob(long id, boolean read) {
        PaymentReminder reminder = new PaymentReminder(group, alice, bob, new BigDecimal("12.50"));
        // Stub save first: stubbing calls save once, which runs setUp's answer
        // (id 500). The fields below are set afterwards so they are not overwritten.
        when(reminderRepository.save(reminder)).thenReturn(reminder);
        when(reminderRepository.findById(id)).thenReturn(Optional.of(reminder));
        ReflectionTestUtils.setField(reminder, "id", id);
        ReflectionTestUtils.setField(reminder, "createdAt", NOW);
        reminder.setRead(read);
        return reminder;
    }

    @Test
    void recipientMarksAnUnreadReminderAsRead() {
        PaymentReminder reminder = receivedByBob(600L, false);

        PaymentReminderResponse response = reminderService.setReminderRead(BOB_ID, 600L, true);

        assertTrue(reminder.isRead());
        assertTrue(response.read());
        assertEquals(600L, response.id());
        assertEquals("Roommates", response.groupName());
        verify(reminderRepository).save(reminder);
    }

    @Test
    void recipientMarksAReadReminderAsUnread() {
        PaymentReminder reminder = receivedByBob(601L, true);

        PaymentReminderResponse response = reminderService.setReminderRead(BOB_ID, 601L, false);

        assertFalse(reminder.isRead());
        assertFalse(response.read());
        verify(reminderRepository).save(reminder);
    }

    @Test
    void settingTheSameValueAgainChangesNothing() {
        PaymentReminder reminder = receivedByBob(602L, true);

        PaymentReminderResponse response = reminderService.setReminderRead(BOB_ID, 602L, true);

        assertTrue(response.read());
        assertTrue(reminder.isRead());
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void senderCannotMarkTheRecipientsReminder() {
        PaymentReminder reminder = receivedByBob(603L, false);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reminderService.setReminderRead(ALICE_ID, 603L, true));

        assertEquals(HttpStatus.FORBIDDEN, statusOf(exception));
        assertEquals("Only the person who received this reminder can mark it read or unread",
                exception.getReason());
        assertFalse(reminder.isRead());
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void missingReminderIsNotFound() {
        when(reminderRepository.findById(404L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reminderService.setReminderRead(BOB_ID, 404L, true));

        assertEquals(HttpStatus.NOT_FOUND, statusOf(exception));
        assertEquals("Reminder not found", exception.getReason());
        verify(reminderRepository, never()).save(any());
    }
}
