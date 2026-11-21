package com.acadence.bl.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Student {
    private String rollNo;
    private String name;
    private String fatherName;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String address;
    private String previousQualification;
    private String targetTest;
    private String bFormOrCnic;
    private Guardian guardian;
    private List<Enrollment> enrollments = new ArrayList<>();

    public Enrollment enroll(Batch batch, double discountPercent) {
        Enrollment enrollment = new Enrollment();
        enrollment.setBatch(batch);
        enrollment.setEnrolledOn(LocalDate.now());
        enrollment.setStatus(EnrollmentStatus.Active);
        enrollment.setDiscountPercent(discountPercent);
        enrollments.add(enrollment);
        return enrollment;
    }

    public FeeVoucher createAdmissionVoucher(Enrollment enrollment) {
        LocalDate today = LocalDate.now();
        FeeVoucher voucher = new FeeVoucher();
        voucher.setStudent(this);
        voucher.setBillingMonth(today.withDayOfMonth(1));
        voucher.setIssueDate(today);
        voucher.setDueDate(today.plusDays(7));
        voucher.setStatus(VoucherStatus.Unpaid);
        voucher.addLineItem("Admission fee", enrollment.getBatch().getAdmissionFee());
        int fee = enrollment.getMonthlyFeeAfterDiscount();
        voucher.addLineItem("Monthly fee", fee);
        return voucher;
    }

    public FeeVoucher createMonthlyVoucher(LocalDate month, LocalDate issueDate, LocalDate dueDate) {
        FeeVoucher voucher = new FeeVoucher();
        voucher.setStudent(this);
        voucher.setBillingMonth(month.withDayOfMonth(1));
        voucher.setIssueDate(issueDate);
        voucher.setDueDate(dueDate);
        voucher.setStatus(VoucherStatus.Unpaid);
        for (Enrollment enrollment : enrollments) {
            int fee = enrollment.getMonthlyFeeAfterDiscount();
            if (enrollment.getStatus() == EnrollmentStatus.Active && fee > 0) {
                String description = "Monthly fee " + enrollment.getBatch().getBatchCode();
                if (enrollment.getDiscountPercent() > 0) {
                    description = description + " (" + enrollment.getDiscountPercent() + "% discount)";
                }
                voucher.addLineItem(description, fee);
            }
        }
        return voucher;
    }

    public int calculateMonthlyFee() {
        int total = 0;
        for (Enrollment enrollment : enrollments) {
            if (enrollment.getStatus() == EnrollmentStatus.Active) {
                total = total + enrollment.getMonthlyFeeAfterDiscount();
            }
        }
        return total;
    }

    public int calculateArrears(List<FeeVoucher> outstanding, LocalDate today, Academy academy) {
        int arrears = 0;
        for (FeeVoucher voucher : outstanding) {
            arrears = arrears + voucher.getAmountDue(today, academy);
        }
        return arrears;
    }

    public double calculateAttendancePercent(List<AttendanceRecord> records) {
        int attended = 0;
        int leave = 0;
        for (AttendanceRecord record : records) {
            if (record.getStatus() == AttendanceStatus.Present || record.getStatus() == AttendanceStatus.Late) {
                attended++;
            } else if (record.getStatus() == AttendanceStatus.Leave) {
                leave++;
            }
        }
        int held = records.size() - leave;
        if (held == 0) {
            return -1;
        }
        return Math.round(attended * 1000.0 / held) / 10.0;
    }

    public Enrollment getActiveEnrollment() {
        for (Enrollment enrollment : enrollments) {
            if (enrollment.getStatus() == EnrollmentStatus.Active) {
                return enrollment;
            }
        }
        if (enrollments.isEmpty()) {
            return null;
        }
        return enrollments.get(enrollments.size() - 1);
    }

    public String getRollNo() {
        return rollNo;
    }

    public void setRollNo(String rollNo) {
        this.rollNo = rollNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFatherName() {
        return fatherName;
    }

    public void setFatherName(String fatherName) {
        this.fatherName = fatherName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPreviousQualification() {
        return previousQualification;
    }

    public void setPreviousQualification(String previousQualification) {
        this.previousQualification = previousQualification;
    }

    public String getTargetTest() {
        return targetTest;
    }

    public void setTargetTest(String targetTest) {
        this.targetTest = targetTest;
    }

    public String getBFormOrCnic() {
        return bFormOrCnic;
    }

    public void setBFormOrCnic(String bFormOrCnic) {
        this.bFormOrCnic = bFormOrCnic;
    }

    public Guardian getGuardian() {
        return guardian;
    }

    public void setGuardian(Guardian guardian) {
        this.guardian = guardian;
    }

    public List<Enrollment> getEnrollments() {
        return enrollments;
    }

    public void setEnrollments(List<Enrollment> enrollments) {
        this.enrollments = enrollments;
    }

    @Override
    public String toString() {
        return rollNo + " - " + name;
    }
}
