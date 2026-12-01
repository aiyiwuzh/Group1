package com.splitsmart.backend.dto;

import jakarta.validation.constraints.NotNull;

// Marks a received reminder as read (true) or unread (false).
public record ReminderReadRequest(
        @NotNull(message = "Say whether the reminder is read (true) or unread (false)")
        Boolean read
) {}
