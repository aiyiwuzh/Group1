-- In-app payment reminders. A member who is owed money can remind the
-- member who owes them. The amount is a snapshot of the debt at send time,
-- so the reminder still makes sense after later expenses or settlements.
CREATE TABLE payment_reminders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    recipient_id BIGINT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    is_read BIT(1) NOT NULL DEFAULT b'0',
    created_at DATETIME(6) NOT NULL,

    CONSTRAINT chk_reminder_amount_positive
        CHECK (amount > 0),
    CONSTRAINT chk_reminder_distinct_users
        CHECK (sender_id <> recipient_id),
    CONSTRAINT fk_reminder_group
        FOREIGN KEY (group_id) REFERENCES `groups`(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_reminder_sender
        FOREIGN KEY (sender_id) REFERENCES users(id),
    CONSTRAINT fk_reminder_recipient
        FOREIGN KEY (recipient_id) REFERENCES users(id)
);

-- Inbox lookups (received reminders, newest first).
CREATE INDEX idx_reminders_recipient_created
    ON payment_reminders (recipient_id, created_at);

-- Cooldown check for repeat reminders between the same two members.
CREATE INDEX idx_reminders_pair_created
    ON payment_reminders (group_id, sender_id, recipient_id, created_at);
