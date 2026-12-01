package com.splitsmart.backend.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReminderReadRequestValidationTest {

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsReadAndUnread() {
        assertTrue(validator.validate(new ReminderReadRequest(true)).isEmpty());
        assertTrue(validator.validate(new ReminderReadRequest(false)).isEmpty());
    }

    @Test
    void rejectsAMissingValue() {
        assertFalse(validator.validate(new ReminderReadRequest(null)).isEmpty());
    }
}
