package com.acadence.bl.document;

import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.Payment;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Receipt implements Printable {
    private int balance;
    private Payment payment;

    public Receipt(Payment payment, int balance) {
        this.payment = payment;
        this.balance = balance;
    }

    @Override
    public String getTitle() {
        return "Acadence Academy - Fee Receipt " + payment.getReceiptNo();
    }

    @Override
    public String[] getHeaders() {
        return new String[] {"Item", "Details"};
    }

    @Override
    public List<String[]> getRows() {
        List<String[]> rows = new ArrayList<>();
        FeeVoucher first = payment.getVouchers().get(0);
        rows.add(new String[] {"Receipt number", payment.getReceiptNo()});
        rows.add(new String[] {"Date and time", payment.getPaidAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a"))});
        rows.add(new String[] {"Student", first.getStudent().getRollNo() + " - " + first.getStudent().getName()});
        for (FeeVoucher voucher : payment.getVouchers()) {
            rows.add(new String[] {"Voucher " + voucher.getVoucherNo(), voucher.getBillingMonth().format(DateTimeFormatter.ofPattern("MMMM yyyy"))
                    + ", now " + voucher.getStatus()});
        }
        rows.add(new String[] {"Amount paid", "Rs " + payment.getAmount()});
        rows.add(new String[] {"Method", payment.getMethod().name()});
        if (payment.getReference() != null) {
            rows.add(new String[] {"Reference", payment.getReference()});
        }
        rows.add(new String[] {"Received by", payment.getReceivedBy().getFullName()});
        rows.add(new String[] {"Balance remaining", "Rs " + balance});
        return rows;
    }

    public int getBalance() {
        return balance;
    }
}
