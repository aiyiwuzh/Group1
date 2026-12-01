package com.splitsmart.backend.service;

import com.splitsmart.backend.dto.MemberResponse;
import com.splitsmart.backend.dto.PaymentReminderRequest;
import com.splitsmart.backend.dto.PaymentReminderResponse;
import com.splitsmart.backend.entity.Group;
import com.splitsmart.backend.entity.PaymentReminder;
import com.splitsmart.backend.entity.User;
import com.splitsmart.backend.repository.GroupRepository;
import com.splitsmart.backend.repository.MembershipRepository;
import com.splitsmart.backend.repository.PaymentReminderRepository;
import com.splitsmart.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class PaymentReminderService {

    // A member can remind the same person in the same group once per day.
    static final Duration REMINDER_COOLDOWN = Duration.ofHours(24);

    private final PaymentReminderRepository reminderRepository;
    private final GroupRepository groupRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final BalanceService balanceService;
    private final Clock clock;

    @Autowired
    public PaymentReminderService(
            PaymentReminderRepository reminderRepository,
            GroupRepository groupRepository,
            MembershipRepository membershipRepository,
            UserRepository userRepository,
            BalanceService balanceService) {
        this(reminderRepository, groupRepository, membershipRepository,
                userRepository, balanceService, Clock.systemUTC());
    }

    // Tests pass a fixed clock so the cooldown window is predictable.
    PaymentReminderService(
            PaymentReminderRepository reminderRepository,
            GroupRepository groupRepository,
            MembershipRepository membershipRepository,
            UserRepository userRepository,
            BalanceService balanceService,
            Clock clock) {
        this.reminderRepository = reminderRepository;
        this.groupRepository = groupRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.balanceService = balanceService;
        this.clock = clock;
    }

    @Transactional
    public PaymentReminderResponse sendReminder(
            Long senderId, Long groupId, PaymentReminderRequest request) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Group not found"));

        if (!membershipRepository.existsByGroupIdAndUserId(groupId, senderId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You are not a member of this group");
        }
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        Long recipientId = request.recipientId();
        if (senderId.equals(recipientId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "You cannot send a reminder to yourself");
        }
        if (!membershipRepository.existsByGroupIdAndUserId(groupId, recipientId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "That person is not a member of this group");
        }
        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "That person is not a member of this group"));

        // Only someone who is currently owed money can send a reminder.
        BigDecimal amountOwed = balanceService.getOutstandingDebt(
                groupId, recipientId, senderId, null);
        if (amountOwed.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    recipient.getName() + " does not owe you money in this group");
        }

        Instant now = Instant.now(clock);
        if (reminderRepository.existsByGroupIdAndSenderIdAndRecipientIdAndCreatedAtAfter(
                groupId, senderId, recipientId, now.minus(REMINDER_COOLDOWN))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You already reminded " + recipient.getName()
                            + " in the last 24 hours");
        }

        PaymentReminder reminder = reminderRepository.save(
                new PaymentReminder(group, sender, recipient, amountOwed));
        return toResponse(reminder);
    }

    @Transactional(readOnly = true)
    public List<PaymentReminderResponse> getReceivedReminders(Long recipientId) {
        return reminderRepository.findByRecipientIdOrderByCreatedAtDescIdDesc(recipientId)
                .stream()
                .map(PaymentReminderService::toResponse)
                .toList();
    }

    // PB-04: only the member who received a reminder can mark it read or unread.
    // Setting the value it already has is allowed, so a repeated tap is harmless.
    @Transactional
    public PaymentReminderResponse setReminderRead(
            Long userId, Long reminderId, boolean read) {
        PaymentReminder reminder = reminderRepository.findById(reminderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Reminder not found"));

        if (!reminder.getRecipient().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the person who received this reminder can mark it read or unread");
        }

        if (reminder.isRead() != read) {
            reminder.setRead(read);
            reminder = reminderRepository.save(reminder);
        }
        return toResponse(reminder);
    }

    static PaymentReminderResponse toResponse(PaymentReminder reminder) {
        return new PaymentReminderResponse(
                reminder.getId(),
                reminder.getGroup().getId(),
                reminder.getGroup().getName(),
                toMember(reminder.getSender()),
                toMember(reminder.getRecipient()),
                reminder.getAmount(),
                reminder.isRead(),
                reminder.getCreatedAt());
    }

    private static MemberResponse toMember(User user) {
        return new MemberResponse(user.getId(), user.getName(), user.getEmail());
    }
}
