package com.acadence.bl.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Academy {
    private int academyId;
    private String name;
    private int feeDueDay;
    private int lateFine;
    private boolean partialPaymentAllowed;
    private int attendanceEditHours;
    private int absenceAlertLimit;
    private List<Branch> branches = new ArrayList<>();
    private List<Course> courses = new ArrayList<>();

    public Branch createBranch(String name, String branchCode, String city, String address,
                               String phone, LocalDate openingDate) {
        Branch branch = new Branch();
        branch.setName(name);
        branch.setBranchCode(branchCode);
        branch.setCity(city);
        branch.setAddress(address);
        branch.setPhone(phone);
        branch.setOpeningDate(openingDate);
        branch.setStatus(BranchStatus.Active);
        branch.setCreatedAt(LocalDateTime.now());
        branches.add(branch);
        return branch;
    }

    public int getAcademyId() {
        return academyId;
    }

    public void setAcademyId(int academyId) {
        this.academyId = academyId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getFeeDueDay() {
        return feeDueDay;
    }

    public void setFeeDueDay(int feeDueDay) {
        this.feeDueDay = feeDueDay;
    }

    public int getLateFine() {
        return lateFine;
    }

    public void setLateFine(int lateFine) {
        this.lateFine = lateFine;
    }

    public boolean isPartialPaymentAllowed() {
        return partialPaymentAllowed;
    }

    public void setPartialPaymentAllowed(boolean partialPaymentAllowed) {
        this.partialPaymentAllowed = partialPaymentAllowed;
    }

    public int getAttendanceEditHours() {
        return attendanceEditHours;
    }

    public void setAttendanceEditHours(int attendanceEditHours) {
        this.attendanceEditHours = attendanceEditHours;
    }

    public int getAbsenceAlertLimit() {
        return absenceAlertLimit;
    }

    public void setAbsenceAlertLimit(int absenceAlertLimit) {
        this.absenceAlertLimit = absenceAlertLimit;
    }

    public List<Branch> getBranches() {
        return branches;
    }

    public void setBranches(List<Branch> branches) {
        this.branches = branches;
    }

    public List<Course> getCourses() {
        return courses;
    }

    public void setCourses(List<Course> courses) {
        this.courses = courses;
    }
}
