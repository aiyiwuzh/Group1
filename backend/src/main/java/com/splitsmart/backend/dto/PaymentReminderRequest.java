package com.splitsmart.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// The amount is not sent by the client; the server uses the current debt.
public record PaymentReminderRequest(
        @NotNull(message = "Choose a group member to remind")
        @Positive(message = "The recipient must be a valid group member")
        Long recipientId
) {}
