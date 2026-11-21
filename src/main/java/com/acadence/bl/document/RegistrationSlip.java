package com.acadence.bl.document;

import com.acadence.bl.model.Enrollment;
import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.VoucherLineItem;
import java.util.ArrayList;
import java.util.List;

public class RegistrationSlip implements Printable {
    private Student student;
    private FeeVoucher voucher;

    public RegistrationSlip(Student student, FeeVoucher voucher) {
        this.student = student;
        this.voucher = voucher;
    }

    @Override
    public String getTitle() {
        return "Acadence Academy - Registration Slip";
    }

    @Override
    public String[] getHeaders() {
        return new String[] {"Item", "Details"};
    }

    @Override
    public List<String[]> getRows() {
        List<String[]> rows = new ArrayList<>();
        Enrollment enrollment = student.getEnrollments().get(student.getEnrollments().size() - 1);
        rows.add(new String[] {"Roll number", student.getRollNo()});
        rows.add(new String[] {"Student name", student.getName()});
        rows.add(new String[] {"Father's name", student.getFatherName()});
        rows.add(new String[] {"Date of birth", String.valueOf(student.getDateOfBirth())});
        rows.add(new String[] {"Target test", student.getTargetTest()});
        rows.add(new String[] {"Branch", enrollment.getBatch().getBranch().getName()});
        rows.add(new String[] {"Batch", enrollment.getBatch().getBatchCode() + " - " + enrollment.getBatch().getName()});
        rows.add(new String[] {"Enrolled on", String.valueOf(enrollment.getEnrolledOn())});
        rows.add(new String[] {"Discount", enrollment.getDiscountPercent() + "%"});
        rows.add(new String[] {"Guardian", student.getGuardian().getName() + " (" + student.getGuardian().getRelationship() + ")"});
        rows.add(new String[] {"Admission voucher", voucher.getVoucherNo()});
        for (VoucherLineItem item : voucher.getLineItems()) {
            rows.add(new String[] {item.getDescription(), "Rs " + item.getAmount()});
        }
        rows.add(new String[] {"Total due", "Rs " + voucher.getTotalAmount() + " by " + voucher.getDueDate()});
        return rows;
    }
}
