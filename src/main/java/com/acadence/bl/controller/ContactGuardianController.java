package com.acadence.bl.controller;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.CallOutcome;
import com.acadence.bl.model.ContactLog;
import com.acadence.bl.model.Enrollment;
import com.acadence.bl.model.EnrollmentStatus;
import com.acadence.bl.model.Notification;
import com.acadence.bl.model.NotificationType;
import com.acadence.bl.model.Student;
import com.acadence.bl.security.UserSession;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.StudentDAO;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ContactGuardianController {
    private NotificationDAO notificationDAO = DAOFactory.getNotificationDAO();
    private StudentDAO studentDAO = DAOFactory.getStudentDAO();
    private Notification notification;
    private Student student;
    private NotificationType reason = NotificationType.Absence;
    private String leftNote = "";

    public ContactGuardianController() {
        UserSession.getInstance().checkPermission("UC-12");
    }

    public List<Notification> openNotifications() {
        return notificationDAO.findOpen(UserSession.getInstance().getBranchCodes());
    }

    public String selectNotification(int notificationId) {
        notification = notificationDAO.find(notificationId);
        if (notification == null || notification.getStudent() == null) {
            throw new BusinessRuleException("The notification was not found.");
        }
        student = notification.getStudent();
        reason = notification.getType();
        leftNote = "";
        String summary = studentDAO.getStudentSummary(student.getRollNo());
        return "Reason: " + notification.getType() + " - " + notification.getMessage() + "\n\n" + summary;
    }

    public String getGuardianPhone() {
        if (student == null) {
            throw new BusinessRuleException("Select a notification or a student first.");
        }
        return student.getGuardian().getPhone();
    }

    public String getGuardianName() {
        return student.getGuardian().getName() + " (" + student.getGuardian().getRelationship() + ")";
    }

    public Notification recordOutcome(CallOutcome outcome, String notes) {
        if (student == null) {
            throw new BusinessRuleException("Select a notification or a student first.");
        }
        if (outcome == null) {
            throw new ValidationException("outcome", "Select the outcome of the call.");
        }
        if (notes == null || notes.trim().length() < 2) {
            throw new ValidationException("notes", "Enter short notes about the call.");
        }
        ContactLog log = new ContactLog();
        log.setCalledAt(LocalDateTime.now());
        log.setReason(reason);
        log.setOutcome(outcome);
        String text = leftNote + notes.trim();
        if (text.length() > 300) {
            text = text.substring(0, 300);
        }
        log.setNotes(text);
        log.setGuardian(student.getGuardian());
        log.setLoggedBy(UserSession.getInstance().getCurrentUser());
        List<Notification> grouped = new ArrayList<>();
        for (Notification open : openNotifications()) {
            if (open.getStudent().getRollNo().equals(student.getRollNo())) {
                grouped.add(open);
            }
        }
        log.resolve(grouped);
        notificationDAO.saveContactLog(log);
        Notification next = notificationDAO.findNextOpen(UserSession.getInstance().getBranchCodes());
        notification = null;
        student = null;
        leftNote = "";
        return next;
    }

    public String callWithoutNotification(Student student) {
        this.student = student;
        notification = null;
        reason = NotificationType.Absence;
        leftNote = "";
        return "Call without a notification\n\n" + studentDAO.getStudentSummary(student.getRollNo());
    }

    public void setReason(NotificationType reason) {
        if (reason != null) {
            this.reason = reason;
        }
    }

    public void markStudentLeft(String rollNo, String reason) {
        if (rollNo == null) {
            throw new BusinessRuleException("Select a notification or a student first.");
        }
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("notes", "Enter the reason the student left.");
        }
        Student leaving = studentDAO.find(rollNo);
        Enrollment enrollment = leaving.getActiveEnrollment();
        if (enrollment == null || enrollment.getStatus() != EnrollmentStatus.Active) {
            throw new BusinessRuleException(rollNo + " has no active enrollment.");
        }
        enrollment.deactivate();
        studentDAO.updateEnrollment(enrollment);
        leftNote = "Student left (" + reason.trim() + "). ";
    }

    public Student getStudent() {
        return student;
    }
}
