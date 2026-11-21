package com.acadence.bl.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FeeVoucher {
    private String voucherNo;
    private LocalDate billingMonth;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private int totalAmount;
    private VoucherStatus status;
    private int amountPaid;
    private Student student;
    private List<VoucherLineItem> lineItems = new ArrayList<>();

    public VoucherLineItem addLineItem(String description, int amount) {
        VoucherLineItem item = new VoucherLineItem();
        item.setDescription(description);
        item.setAmount(amount);
        lineItems.add(item);
        totalAmount = calculateTotal();
        return item;
    }

    public int calculateTotal() {
        int total = 0;
        for (VoucherLineItem item : lineItems) {
            total = total + item.getAmount();
        }
        return total;
    }

    public int getAmountDue(LocalDate today, Academy academy) {
        if (status == VoucherStatus.Paid) {
            return 0;
        }
        int fine = 0;
        if (today.isAfter(dueDate)) {
            fine = academy.getLateFine();
        }
        return Math.max(0, totalAmount + fine - amountPaid);
    }

    public boolean isOverdue(LocalDate today) {
        return status != VoucherStatus.Paid && today.isAfter(dueDate);
    }

    public void applyPayment(int amount) {
        amountPaid = amountPaid + amount;
        if (amountPaid >= totalAmount) {
            status = VoucherStatus.Paid;
        } else if (amountPaid > 0) {
            status = VoucherStatus.PartlyPaid;
        }
    }

    public String getVoucherNo() {
        return voucherNo;
    }

    public void setVoucherNo(String voucherNo) {
        this.voucherNo = voucherNo;
    }

    public LocalDate getBillingMonth() {
        return billingMonth;
    }

    public void setBillingMonth(LocalDate billingMonth) {
        this.billingMonth = billingMonth;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(LocalDate issueDate) {
        this.issueDate = issueDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public int getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(int totalAmount) {
        this.totalAmount = totalAmount;
    }

    public VoucherStatus getStatus() {
        return status;
    }

    public void setStatus(VoucherStatus status) {
        this.status = status;
    }

    public int getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(int amountPaid) {
        this.amountPaid = amountPaid;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public List<VoucherLineItem> getLineItems() {
        return lineItems;
    }

    public void setLineItems(List<VoucherLineItem> lineItems) {
        this.lineItems = lineItems;
    }
}
