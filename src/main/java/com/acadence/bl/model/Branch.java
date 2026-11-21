package com.acadence.bl.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Branch {
    private String branchCode;
    private String name;
    private String city;
    private String address;
    private String phone;
    private LocalDate openingDate;
    private BranchStatus status;
    private String createdBy;
    private LocalDateTime createdAt;

    public Batch createBatch(Course course, BatchType type) {
        Batch batch = new Batch();
        batch.setBranch(this);
        batch.setCourse(course);
        batch.setType(type);
        batch.setFeePlan(FeePlanType.Monthly);
        batch.setStatus(BatchStatus.Draft);
        return batch;
    }

    public boolean canBeClosed(int openBatches, int activeStudents, int unpaidVouchers) {
        return openBatches == 0 && activeStudents == 0 && unpaidVouchers == 0;
    }

    public void deactivate() {
        status = BranchStatus.Inactive;
    }

    public String getBranchCode() {
        return branchCode;
    }

    public void setBranchCode(String branchCode) {
        this.branchCode = branchCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDate getOpeningDate() {
        return openingDate;
    }

    public void setOpeningDate(LocalDate openingDate) {
        this.openingDate = openingDate;
    }

    public BranchStatus getStatus() {
        return status;
    }

    public void setStatus(BranchStatus status) {
        this.status = status;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return branchCode + " - " + name;
    }
}
