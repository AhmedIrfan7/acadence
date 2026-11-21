package com.acadence.bl.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Notification {
    private int notificationId;
    private NotificationType type;
    private String message;
    private LocalDateTime createdAt;
    private NotificationStatus status;
    private LocalDate followUpDate;
    private Student student;
    private StaffAccount recipient;

    public void resolve() {
        status = NotificationStatus.Resolved;
    }

    public void scheduleFollowUp(LocalDate date) {
        followUpDate = date;
    }

    public int getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(int notificationId) {
        this.notificationId = notificationId;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public void setStatus(NotificationStatus status) {
        this.status = status;
    }

    public LocalDate getFollowUpDate() {
        return followUpDate;
    }

    public void setFollowUpDate(LocalDate followUpDate) {
        this.followUpDate = followUpDate;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public StaffAccount getRecipient() {
        return recipient;
    }

    public void setRecipient(StaffAccount recipient) {
        this.recipient = recipient;
    }

    @Override
    public String toString() {
        return type + ": " + message;
    }
}
