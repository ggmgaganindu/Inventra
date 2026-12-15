package com.inventra.inventory;

import jakarta.persistence.*;

@Entity
@Table(name="notifications")
@AttributeOverride(name="id", column=@Column(name="notification_id"))
public class Notification extends BaseEntity {
    public Long productId;
    public String alertType;
    public String message;
    public boolean isRead;
    public java.time.Instant createdAt = java.time.Instant.now();
}
