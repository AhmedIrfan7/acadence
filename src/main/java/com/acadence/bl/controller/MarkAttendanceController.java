package com.acadence.bl.controller;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.AttendanceRecord;
import com.acadence.bl.model.AttendanceStatus;
import com.acadence.bl.model.ClassSession;
import com.acadence.bl.model.SessionStatus;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.model.Student;
import com.acadence.bl.security.UserSession;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.AttendanceDAO;
import com.acadence.db.dao.BatchDAO;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.StudentDAO;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MarkAttendanceController {
    private BatchDAO batchDAO = DAOFactory.getBatchDAO();
    private StudentDAO studentDAO = DAOFactory.getStudentDAO();
    private AttendanceDAO attendanceDAO = DAOFactory.getAttendanceDAO();
    private NotificationDAO notificationDAO = DAOFactory.getNotificationDAO();
    private ClassSession session;
    private Map<String, AttendanceStatus> savedStatus = new HashMap<>();

    public MarkAttendanceController() {
        UserSession.getInstance().checkPermission("UC-05");
    }

    public List<ClassSession> markAttendance() {
        return listSessionsOn(LocalDate.now());
    }

    public List<ClassSession> listSessionsOn(LocalDate date) {
        if (date == null || date.isAfter(LocalDate.now())) {
            throw new BusinessRuleException("Choose today or an earlier day.");
        }
        String username = UserSession.getInstance().getCurrentUser().getUsername();
        return batchDAO.findTodaySessions(username, date);
    }

    public List<AttendanceRecord> selectSession(int sessionId) {
        ClassSession found = batchDAO.findSession(sessionId);
        if (found == null) {
            throw new BusinessRuleException("The session was not found.");
        }
        if (found.getStatus() == SessionStatus.Cancelled) {
            throw new BusinessRuleException("This session was cancelled, so no attendance is recorded.");
        }
        StaffAccount user = UserSession.getInstance().getCurrentUser();
        int editHours = DAOFactory.getAcademyDAO().getAcademy().getAttendanceEditHours();
        if (!found.canBeEditedBy(user, editHours)) {
            throw new BusinessRuleException("The edit window of " + editHours + " hours for this session has passed. "
                    + "Only a Branch Manager can change it now.");
        }
        session = found;
        savedStatus = new HashMap<>();
        for (AttendanceRecord record : session.getRecords()) {
            savedStatus.put(record.getStudent().getRollNo(), record.getStatus());
        }
        if (session.getRecords().isEmpty()) {
            List<Student> students = studentDAO.findRoster(session.getSlot().getBatch().getBatchCode());
            for (Student student : students) {
                session.createRecord(student, AttendanceStatus.Present);
            }
        }
        return session.getRecords();
    }

    public boolean isCorrection() {
        return !savedStatus.isEmpty();
    }

    public void setStatus(String rollNo, AttendanceStatus status) {
        if (session == null) {
            throw new BusinessRuleException("Select a session first.");
        }
        session.markStudent(rollNo, status);
    }

    public String submitAttendance() {
        if (session == null) {
            throw new BusinessRuleException("Select a session first.");
        }
        if (session.getRecords().isEmpty()) {
            throw new BusinessRuleException("No students are enrolled in this batch.");
        }
        session.markHeld();
        attendanceDAO.saveSession(session);
        String summary = session.getSummary();
        List<Student> absent = session.getAbsentStudents();
        List<Student> newlyAbsent = new ArrayList<>();
        for (Student student : absent) {
            if (savedStatus.get(student.getRollNo()) != AttendanceStatus.Absent) {
                newlyAbsent.add(student);
            }
        }
        notificationDAO.createAbsenceNotifications(newlyAbsent);
        for (AttendanceRecord record : session.getRecords()) {
            savedStatus.put(record.getStudent().getRollNo(), record.getStatus());
        }
        return summary + ". Absence notifications created: " + newlyAbsent.size() + ".";
    }

    public double getAttendancePercent(Student student) {
        LocalDate start = session.getSlot().getBatch().getStartDate();
        return student.calculateAttendancePercent(attendanceDAO.findRecords(student.getRollNo(), start, LocalDate.now()));
    }

    public void cancelSession(int sessionId) {
        ClassSession found = batchDAO.findSession(sessionId);
        if (found == null) {
            throw new BusinessRuleException("The session was not found.");
        }
        if (!found.getRecords().isEmpty()) {
            throw new BusinessRuleException("Attendance is already saved for this session, so it cannot be cancelled.");
        }
        found.cancel();
        attendanceDAO.saveSession(found);
        session = null;
    }
}
