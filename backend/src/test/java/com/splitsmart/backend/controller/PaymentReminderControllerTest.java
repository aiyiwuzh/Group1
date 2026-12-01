package com.splitsmart.backend.controller;

import com.splitsmart.backend.dto.MemberResponse;
import com.splitsmart.backend.dto.PaymentReminderResponse;
import com.splitsmart.backend.dto.ReminderReadRequest;
import com.splitsmart.backend.service.PaymentReminderService;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentReminderControllerTest {

    @Test
    void receivedEndpointUsesTheAuthenticatedUserId() {
        PaymentReminderService service = mock(PaymentReminderService.class);
        PaymentReminderController controller = new PaymentReminderController(service);
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("2")
                .build();
        PaymentReminderResponse reminder = new PaymentReminderResponse(
                7L, 10L, "Roommates",
                new MemberResponse(1L, "Alice", "alice@example.com"),
                new MemberResponse(2L, "Bob", "bob@example.com"),
                new BigDecimal("12.50"), false, Instant.parse("2026-11-30T18:00:00Z"));
        when(service.getReceivedReminders(2L)).thenReturn(List.of(reminder));

        List<PaymentReminderResponse> result = controller.getReceivedReminders(jwt);

        assertEquals(List.of(reminder), result);
        verify(service).getReceivedReminders(2L);
    }

    @Test
    void readEndpointPassesTheAuthenticatedUserTheReminderAndTheNewValue() {
        PaymentReminderService service = mock(PaymentReminderService.class);
        PaymentReminderController controller = new PaymentReminderController(service);
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("2")
                .build();
        PaymentReminderResponse updated = new PaymentReminderResponse(
                7L, 10L, "Roommates",
                new MemberResponse(1L, "Alice", "alice@example.com"),
                new MemberResponse(2L, "Bob", "bob@example.com"),
                new BigDecimal("12.50"), true, Instant.parse("2026-11-30T18:00:00Z"));
        when(service.setReminderRead(2L, 7L, true)).thenReturn(updated);

        PaymentReminderResponse result =
                controller.setReminderRead(jwt, 7L, new ReminderReadRequest(true));

        assertEquals(updated, result);
        verify(service).setReminderRead(2L, 7L, true);
    }
}
