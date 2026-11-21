package com.acadence.bl.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class TimetableSlot {
    private int slotId;
    private DayOfWeek day;
    private LocalTime startTime;
    private LocalTime endTime;
    private String room;
    private Batch batch;
    private Subject subject;
    private StaffAccount teacher;
    private List<ClassSession> sessions = new ArrayList<>();

    public boolean clashesWith(TimetableSlot other) {
        if (other == this || day != other.getDay()) {
            return false;
        }
        boolean overlap = startTime.isBefore(other.getEndTime()) && other.getStartTime().isBefore(endTime);
        if (!overlap) {
            return false;
        }
        boolean sameTeacher = teacher.getUsername().equals(other.getTeacher().getUsername());
        boolean sameBranch = batch.getBranch().getBranchCode().equals(other.getBatch().getBranch().getBranchCode());
        boolean sameRoom = sameBranch && room.equalsIgnoreCase(other.getRoom());
        return sameTeacher || sameRoom;
    }

    public int countSessions(LocalDate from, LocalDate to) {
        int count = 0;
        LocalDate date = from;
        while (!date.isAfter(to)) {
            if (date.getDayOfWeek() == day) {
                count++;
            }
            date = date.plusDays(1);
        }
        return count;
    }

    public List<ClassSession> generateSessions(LocalDate from, LocalDate to) {
        List<ClassSession> created = new ArrayList<>();
        LocalDate date = from;
        while (!date.isAfter(to)) {
            if (date.getDayOfWeek() == day) {
                ClassSession session = new ClassSession();
                session.setSlot(this);
                session.setSessionDate(date);
                session.setStartTime(startTime);
                session.setStatus(SessionStatus.Scheduled);
                sessions.add(session);
                created.add(session);
            }
            date = date.plusDays(1);
        }
        return created;
    }

    public int getSlotId() {
        return slotId;
    }

    public void setSlotId(int slotId) {
        this.slotId = slotId;
    }

    public DayOfWeek getDay() {
        return day;
    }

    public void setDay(DayOfWeek day) {
        this.day = day;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getRoom() {
        return room;
    }

    public void setRoom(String room) {
        this.room = room;
    }

    public Batch getBatch() {
        return batch;
    }

    public void setBatch(Batch batch) {
        this.batch = batch;
    }

    public Subject getSubject() {
        return subject;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }

    public StaffAccount getTeacher() {
        return teacher;
    }

    public void setTeacher(StaffAccount teacher) {
        this.teacher = teacher;
    }

    public List<ClassSession> getSessions() {
        return sessions;
    }

    public void setSessions(List<ClassSession> sessions) {
        this.sessions = sessions;
    }

    @Override
    public String toString() {
        return day + " " + startTime + "-" + endTime + " " + subject.getName() + " (" + teacher.getFullName() + ", " + room + ")";
    }
}
