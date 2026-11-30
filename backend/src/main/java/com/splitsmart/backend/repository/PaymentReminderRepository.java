package com.splitsmart.backend.repository;

import com.splitsmart.backend.entity.PaymentReminder;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface PaymentReminderRepository extends JpaRepository<PaymentReminder, Long> {

    // Used to stop the same member from spamming the same person.
    boolean existsByGroupIdAndSenderIdAndRecipientIdAndCreatedAtAfter(
            Long groupId, Long senderId, Long recipientId, Instant since);

    // Received reminders, newest first (for the reminders screen).
    @EntityGraph(attributePaths = {"group", "sender", "recipient"})
    List<PaymentReminder> findByRecipientIdOrderByCreatedAtDescIdDesc(Long recipientId);
}
