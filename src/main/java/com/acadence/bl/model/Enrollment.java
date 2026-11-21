package com.acadence.bl.model;

import java.time.LocalDate;

public class Enrollment {
    private int enrollmentId;
    private LocalDate enrolledOn;
    private EnrollmentStatus status;
    private double discountPercent;
    private Batch batch;

    public int getMonthlyFeeAfterDiscount() {
        return (int) Math.round(batch.getMonthlyFee() * (100 - discountPercent) / 100);
    }

    public void deactivate() {
        status = EnrollmentStatus.Inactive;
    }

    public int getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(int enrollmentId) {
        this.enrollmentId = enrollmentId;
    }

    public LocalDate getEnrolledOn() {
        return enrolledOn;
    }

    public void setEnrolledOn(LocalDate enrolledOn) {
        this.enrolledOn = enrolledOn;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
    }

    public double getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(double discountPercent) {
        this.discountPercent = discountPercent;
    }

    public Batch getBatch() {
        return batch;
    }

    public void setBatch(Batch batch) {
        this.batch = batch;
    }
}
