package com.acadence.bl.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ContactLog {
    private int logId;
    private LocalDateTime calledAt;
    private NotificationType reason;
    private CallOutcome outcome;
    private String notes;
    private List<Notification> notifications = new ArrayList<>();
    private Guardian guardian;
    private StaffAccount loggedBy;

    public void resolve(List<Notification> notifications) {
        this.notifications = new ArrayList<>(notifications);
        for (Notification notification : this.notifications) {
            if (outcome == CallOutcome.Reached) {
                notification.resolve();
            } else {
                notification.scheduleFollowUp(LocalDate.now().plusDays(1));
            }
        }
    }

    public int getLogId() {
        return logId;
    }

    public void setLogId(int logId) {
        this.logId = logId;
    }

    public LocalDateTime getCalledAt() {
        return calledAt;
    }

    public void setCalledAt(LocalDateTime calledAt) {
        this.calledAt = calledAt;
    }

    public NotificationType getReason() {
        return reason;
    }

    public void setReason(NotificationType reason) {
        this.reason = reason;
    }

    public CallOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(CallOutcome outcome) {
        this.outcome = outcome;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public List<Notification> getNotifications() {
        return notifications;
    }

    public void setNotifications(List<Notification> notifications) {
        this.notifications = notifications;
    }

    public Guardian getGuardian() {
        return guardian;
    }

    public void setGuardian(Guardian guardian) {
        this.guardian = guardian;
    }

    public StaffAccount getLoggedBy() {
        return loggedBy;
    }

    public void setLoggedBy(StaffAccount loggedBy) {
        this.loggedBy = loggedBy;
    }
}
