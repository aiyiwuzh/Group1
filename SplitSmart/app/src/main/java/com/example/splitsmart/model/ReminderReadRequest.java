package com.example.splitsmart.model;

// Body of PUT api/reminders/{id}/read: true marks a reminder read, false unread.
public class ReminderReadRequest {

    private final boolean read;

    public ReminderReadRequest(boolean read) {
        this.read = read;
    }

    public boolean isRead() { return read; }
}
