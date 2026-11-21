package com.acadence.bl.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class Batch {
    private String batchCode;
    private String name;
    private BatchType type;
    private LocalDate startDate;
    private LocalDate endDate;
    private int capacity;
    private FeePlanType feePlan;
    private int admissionFee;
    private int monthlyFee;
    private BatchStatus status;
    private int activeStudents;
    private Branch branch;
    private Course course;
    private List<TimetableSlot> slots = new ArrayList<>();

    public String generateBatchCode() {
        String year = String.valueOf(LocalDate.now().getYear()).substring(2);
        batchCode = branch.getBranchCode() + "-" + course.getCode() + "-" + type.name().charAt(0) + "-" + year;
        return batchCode;
    }

    public void setDetails(String name, LocalDate startDate, LocalDate endDate, int capacity,
                           int admissionFee, int monthlyFee) {
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.capacity = capacity;
        this.admissionFee = admissionFee;
        this.monthlyFee = monthlyFee;
    }

    public TimetableSlot addTimetableSlot(DayOfWeek day, LocalTime startTime, LocalTime endTime,
                                          Subject subject, StaffAccount teacher, String room) {
        TimetableSlot slot = new TimetableSlot();
        slot.setBatch(this);
        slot.setDay(day);
        slot.setStartTime(startTime);
        slot.setEndTime(endTime);
        slot.setSubject(subject);
        slot.setTeacher(teacher);
        slot.setRoom(room);
        slots.add(slot);
        return slot;
    }

    public int countSessionsToCreate() {
        int count = 0;
        for (TimetableSlot slot : slots) {
            count = count + slot.countSessions(startDate, endDate);
        }
        return count;
    }

    public void generateSessions() {
        for (TimetableSlot slot : slots) {
            slot.generateSessions(startDate, endDate);
        }
    }

    public void openForEnrollment() {
        status = BatchStatus.OpenForEnrollment;
    }

    public int getSeatsLeft() {
        return capacity - activeStudents;
    }

    public List<StaffAccount> getTeachers() {
        List<StaffAccount> teachers = new ArrayList<>();
        List<String> usernames = new ArrayList<>();
        for (TimetableSlot slot : slots) {
            if (!usernames.contains(slot.getTeacher().getUsername())) {
                usernames.add(slot.getTeacher().getUsername());
                teachers.add(slot.getTeacher());
            }
        }
        return teachers;
    }

    public String getBatchCode() {
        return batchCode;
    }

    public void setBatchCode(String batchCode) {
        this.batchCode = batchCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BatchType getType() {
        return type;
    }

    public void setType(BatchType type) {
        this.type = type;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public FeePlanType getFeePlan() {
        return feePlan;
    }

    public void setFeePlan(FeePlanType feePlan) {
        this.feePlan = feePlan;
    }

    public int getAdmissionFee() {
        return admissionFee;
    }

    public void setAdmissionFee(int admissionFee) {
        this.admissionFee = admissionFee;
    }

    public int getMonthlyFee() {
        return monthlyFee;
    }

    public void setMonthlyFee(int monthlyFee) {
        this.monthlyFee = monthlyFee;
    }

    public BatchStatus getStatus() {
        return status;
    }

    public void setStatus(BatchStatus status) {
        this.status = status;
    }

    public int getActiveStudents() {
        return activeStudents;
    }

    public void setActiveStudents(int activeStudents) {
        this.activeStudents = activeStudents;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public List<TimetableSlot> getSlots() {
        return slots;
    }

    public void setSlots(List<TimetableSlot> slots) {
        this.slots = slots;
    }

    @Override
    public String toString() {
        return batchCode + " - " + name;
    }
}
