package com.splitsmart.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentReminderResponse(
        Long id,
        Long groupId,
        String groupName,
        MemberResponse sender,
        MemberResponse recipient,
        BigDecimal amount,
        boolean read,
        Instant createdAt
) {}
