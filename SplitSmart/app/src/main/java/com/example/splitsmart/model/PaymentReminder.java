package com.example.splitsmart.model;

import java.math.BigDecimal;

public class PaymentReminder {

    private Long id;
    private Long groupId;
    private String groupName;
    private Member sender;
    private Member recipient;
    private BigDecimal amount;
    private boolean read;
    private String createdAt;

    public Long getId() { return id; }
    public Long getGroupId() { return groupId; }
    public String getGroupName() { return groupName; }
    public Member getSender() { return sender; }
    public Member getRecipient() { return recipient; }
    public BigDecimal getAmount() { return amount; }
    public boolean isRead() { return read; }
    public String getCreatedAt() { return createdAt; }
}
