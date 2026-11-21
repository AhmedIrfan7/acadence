package com.acadence.bl.model;

import com.acadence.bl.exception.BusinessRuleException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Payment {
    private String receiptNo;
    private int amount;
    private PaymentMethod method;
    private String reference;
    private LocalDateTime paidAt;
    private List<FeeVoucher> vouchers = new ArrayList<>();
    private StaffAccount receivedBy;

    public boolean checkAmount(int totalDue, Academy academy) {
        if (amount <= 0) {
            throw new BusinessRuleException("The amount must be more than zero.");
        }
        if (amount > totalDue) {
            throw new BusinessRuleException("The amount Rs " + amount + " is more than the amount due (Rs " + totalDue + ").");
        }
        if (amount < totalDue && !academy.isPartialPaymentAllowed()) {
            throw new BusinessRuleException("Partial payments are not allowed. The amount due is Rs " + totalDue + ".");
        }
        return true;
    }

    public void applyTo(List<FeeVoucher> selected) {
        List<FeeVoucher> oldestFirst = new ArrayList<>(selected);
        oldestFirst.sort((a, b) -> a.getBillingMonth().compareTo(b.getBillingMonth()));
        int remaining = amount;
        vouchers.clear();
        for (FeeVoucher voucher : oldestFirst) {
            int fees = voucher.getTotalAmount() - voucher.getAmountPaid();
            int part = Math.min(remaining, Math.max(0, fees));
            if (part > 0) {
                voucher.applyPayment(part);
                vouchers.add(voucher);
                remaining = remaining - part;
            }
        }
        for (FeeVoucher voucher : oldestFirst) {
            if (remaining > 0 && voucher.getDueDate().isBefore(paidAt.toLocalDate())) {
                voucher.applyPayment(remaining);
                if (!vouchers.contains(voucher)) {
                    vouchers.add(voucher);
                }
                remaining = 0;
            }
        }
    }

    public String getReceiptNo() {
        return receiptNo;
    }

    public void setReceiptNo(String receiptNo) {
        this.receiptNo = receiptNo;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public void setMethod(PaymentMethod method) {
        this.method = method;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public List<FeeVoucher> getVouchers() {
        return vouchers;
    }

    public void setVouchers(List<FeeVoucher> vouchers) {
        this.vouchers = vouchers;
    }

    public StaffAccount getReceivedBy() {
        return receivedBy;
    }

    public void setReceivedBy(StaffAccount receivedBy) {
        this.receivedBy = receivedBy;
    }
}
