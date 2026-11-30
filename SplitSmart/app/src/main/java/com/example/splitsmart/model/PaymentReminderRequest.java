package com.example.splitsmart.model;

// The server works out the amount from the current balance.
public class PaymentReminderRequest {

    private final Long recipientId;

    public PaymentReminderRequest(Long recipientId) {
        this.recipientId = recipientId;
    }
}
