package com.splitsmart.backend.controller;

import com.splitsmart.backend.dto.PaymentReminderRequest;
import com.splitsmart.backend.dto.PaymentReminderResponse;
import com.splitsmart.backend.dto.ReminderReadRequest;
import com.splitsmart.backend.service.PaymentReminderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PaymentReminderController {

    private final PaymentReminderService reminderService;

    public PaymentReminderController(PaymentReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @PostMapping("/groups/{groupId}/reminders")
    public ResponseEntity<PaymentReminderResponse> sendReminder(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long groupId,
            @Valid @RequestBody PaymentReminderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reminderService.sendReminder(
                        currentUserId(jwt), groupId, request));
    }

    @GetMapping("/reminders/received")
    public List<PaymentReminderResponse> getReceivedReminders(
            @AuthenticationPrincipal Jwt jwt) {
        return reminderService.getReceivedReminders(currentUserId(jwt));
    }

    // PB-04: body {"read": true} or {"read": false}; recipient only.
    @PutMapping("/reminders/{id}/read")
    public PaymentReminderResponse setReminderRead(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody ReminderReadRequest request) {
        return reminderService.setReminderRead(currentUserId(jwt), id, request.read());
    }

    private Long currentUserId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
