package com.acadence.bl.document;

import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.VoucherLineItem;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class VoucherSlip implements Printable {
    private static final String[] COPIES = {"Student copy", "Academy copy", "Bank copy"};

    private FeeVoucher voucher;
    private int arrears;

    public VoucherSlip(FeeVoucher voucher, int arrears) {
        this.voucher = voucher;
        this.arrears = arrears;
    }

    @Override
    public String getTitle() {
        return "Acadence Academy - Fee Voucher " + voucher.getVoucherNo();
    }

    @Override
    public String[] getHeaders() {
        return new String[] {"Copy", "Item", "Amount / details"};
    }

    @Override
    public List<String[]> getRows() {
        List<String[]> rows = new ArrayList<>();
        String month = voucher.getBillingMonth().format(DateTimeFormatter.ofPattern("MMMM yyyy"));
        for (String copy : COPIES) {
            rows.add(new String[] {copy, "Voucher number", voucher.getVoucherNo()});
            rows.add(new String[] {copy, "Student", voucher.getStudent().getRollNo() + " - " + voucher.getStudent().getName()});
            rows.add(new String[] {copy, "Billing month", month});
            for (VoucherLineItem item : voucher.getLineItems()) {
                rows.add(new String[] {copy, item.getDescription(), "Rs " + item.getAmount()});
            }
            rows.add(new String[] {copy, "Total payable", "Rs " + voucher.getTotalAmount()});
            rows.add(new String[] {copy, "Due date", String.valueOf(voucher.getDueDate())});
            if (arrears > 0) {
                rows.add(new String[] {copy, "Unpaid arrears (for information, owed on earlier vouchers)", "Rs " + arrears});
            }
        }
        return rows;
    }
}
