package com.acadence.bl.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ClassSession {
    private int sessionId;
    private LocalDate sessionDate;
    private LocalTime startTime;
    private SessionStatus status;
    private TimetableSlot slot;
    private List<AttendanceRecord> records = new ArrayList<>();

    public AttendanceRecord createRecord(Student student, AttendanceStatus status) {
        AttendanceRecord record = new AttendanceRecord();
        record.setStudent(student);
        record.setStatus(status);
        records.add(record);
        return record;
    }

    public void markStudent(String rollNo, AttendanceStatus status) {
        for (AttendanceRecord record : records) {
            if (record.getStudent().getRollNo().equals(rollNo)) {
                record.setStatus(status);
            }
        }
    }

    public void markHeld() {
        status = SessionStatus.Held;
    }

    public void cancel() {
        status = SessionStatus.Cancelled;
    }

    public String getSummary() {
        int present = 0;
        int absent = 0;
        int late = 0;
        int leave = 0;
        for (AttendanceRecord record : records) {
            if (record.getStatus() == AttendanceStatus.Present) {
                present++;
            } else if (record.getStatus() == AttendanceStatus.Absent) {
                absent++;
            } else if (record.getStatus() == AttendanceStatus.Late) {
                late++;
            } else {
                leave++;
            }
        }
        return "Present " + present + ", Absent " + absent + ", Late " + late + ", Leave " + leave;
    }

    public List<Student> getAbsentStudents() {
        List<Student> absent = new ArrayList<>();
        for (AttendanceRecord record : records) {
            if (record.getStatus() == AttendanceStatus.Absent) {
                absent.add(record.getStudent());
            }
        }
        return absent;
    }

    public boolean canBeEditedBy(StaffAccount staff, int editHours) {
        if (sessionDate.isAfter(LocalDate.now())) {
            return false;
        }
        if (staff.getRole() == Role.BranchManager || staff.getRole() == Role.Administrator) {
            return true;
        }
        LocalDateTime start = LocalDateTime.of(sessionDate, startTime);
        return !LocalDateTime.now().isAfter(start.plusHours(editHours));
    }

    public int getSessionId() {
        return sessionId;
    }

    public void setSessionId(int sessionId) {
        this.sessionId = sessionId;
    }

    public LocalDate getSessionDate() {
        return sessionDate;
    }

    public void setSessionDate(LocalDate sessionDate) {
        this.sessionDate = sessionDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public void setStatus(SessionStatus status) {
        this.status = status;
    }

    public TimetableSlot getSlot() {
        return slot;
    }

    public void setSlot(TimetableSlot slot) {
        this.slot = slot;
    }

    public List<AttendanceRecord> getRecords() {
        return records;
    }

    public void setRecords(List<AttendanceRecord> records) {
        this.records = records;
    }

    @Override
    public String toString() {
        return sessionDate + " " + startTime + " " + slot.getBatch().getBatchCode() + " " + slot.getSubject().getName() + " (" + status + ")";
    }
}
