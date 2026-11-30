package com.splitsmart.backend.service;

import com.splitsmart.backend.entity.Expense;
import com.splitsmart.backend.entity.ExpenseReceipt;
import com.splitsmart.backend.entity.Group;
import com.splitsmart.backend.entity.User;
import com.splitsmart.backend.repository.ExpenseReceiptRepository;
import com.splitsmart.backend.repository.ExpenseRepository;
import com.splitsmart.backend.repository.MembershipRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Receipt photo rules: who may add, view and delete a receipt.
class ExpenseReceiptServiceTest {

    private static final long GROUP_ID = 10L;
    private static final long EXPENSE_ID = 100L;
    private static final byte[] PHOTO = {1, 2, 3};

    private ExpenseReceiptRepository receiptRepository;
    private ExpenseReceiptService service;
    private ExpenseReceipt receipt;

    private User creator;
    private User otherMember;
    private User outsider;

    private static User user(long id, String name) {
        User user = new User(name, name.toLowerCase() + "@usc.edu",
                String.format("%010d", id), "hash");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @BeforeEach
    void setUp() {
        creator = user(1, "Alice");
        otherMember = user(2, "Bob");
        outsider = user(3, "Outsider");

        Group group = new Group("Apartment", null, creator);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        Expense expense = new Expense(group, creator);
        ReflectionTestUtils.setField(expense, "id", EXPENSE_ID);
        receipt = new ExpenseReceipt(expense, "image/png", PHOTO);

        ExpenseRepository expenseRepository = mock(ExpenseRepository.class);
        when(expenseRepository.findById(EXPENSE_ID)).thenReturn(Optional.of(expense));

        MembershipRepository membershipRepository = mock(MembershipRepository.class);
        when(membershipRepository.existsByGroupIdAndUserId(anyLong(), anyLong()))
                .thenAnswer(inv -> inv.getArgument(0).equals(GROUP_ID)
                        && !inv.getArgument(1).equals(outsider.getId()));

        receiptRepository = mock(ExpenseReceiptRepository.class);
        when(receiptRepository.findById(EXPENSE_ID)).thenReturn(Optional.of(receipt));

        service = new ExpenseReceiptService(
                expenseRepository, receiptRepository, membershipRepository);
    }

    private static HttpStatus statusOf(ResponseStatusException e) {
        return HttpStatus.valueOf(e.getStatusCode().value());
    }

    @Test
    void creatorCanDeleteTheReceipt() {
        service.delete(creator.getId(), EXPENSE_ID);

        verify(receiptRepository).delete(receipt);
    }

    @Test
    void deletingAReceiptThatIsNotAttachedIsNotFound() {
        when(receiptRepository.findById(EXPENSE_ID)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.delete(creator.getId(), EXPENSE_ID));

        assertEquals(HttpStatus.NOT_FOUND, statusOf(e));
        verify(receiptRepository, never()).delete(any(ExpenseReceipt.class));
    }

    @Test
    void groupMemberWhoIsNotTheCreatorCannotDeleteTheReceipt() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.delete(otherMember.getId(), EXPENSE_ID));

        assertEquals(HttpStatus.FORBIDDEN, statusOf(e));
        verify(receiptRepository, never()).delete(any(ExpenseReceipt.class));
    }

    @Test
    void personOutsideTheGroupCannotDeleteTheReceipt() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.delete(outsider.getId(), EXPENSE_ID));

        assertEquals(HttpStatus.FORBIDDEN, statusOf(e));
        verify(receiptRepository, never()).delete(any(ExpenseReceipt.class));
    }

    @Test
    void deletingAReceiptOfAMissingExpenseIsNotFound() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.delete(creator.getId(), 999L));

        assertEquals(HttpStatus.NOT_FOUND, statusOf(e));
    }

    @Test
    void receiptIsGoneAfterDeleteSoViewingItReturnsNotFound() {
        service.delete(creator.getId(), EXPENSE_ID);
        when(receiptRepository.findById(EXPENSE_ID)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.get(otherMember.getId(), EXPENSE_ID));

        assertEquals(HttpStatus.NOT_FOUND, statusOf(e));
    }
}
