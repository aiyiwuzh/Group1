package com.splitsmart.backend.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentReminderRequestValidationTest {

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsAValidRecipient() {
        assertTrue(validator.validate(new PaymentReminderRequest(2L)).isEmpty());
    }

    @Test
    void rejectsMissingRecipient() {
        assertFalse(validator.validate(new PaymentReminderRequest(null)).isEmpty());
    }

    @Test
    void rejectsZeroOrNegativeRecipientId() {
        assertFalse(validator.validate(new PaymentReminderRequest(0L)).isEmpty());
        assertFalse(validator.validate(new PaymentReminderRequest(-3L)).isEmpty());
    }
}
