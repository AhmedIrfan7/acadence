package com.acadence.bl.controller;

import com.acadence.bl.document.DocumentExporter;
import com.acadence.bl.document.ExportFormat;
import com.acadence.bl.document.Printable;
import com.acadence.bl.document.Receipt;
import com.acadence.bl.exception.AcadenceException;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.Academy;
import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.Payment;
import com.acadence.bl.model.PaymentMethod;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.VoucherStatus;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.AcademyDAO;
import com.acadence.db.dao.FeeVoucherDAO;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.PaymentDAO;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RecordFeePaymentController {
    private AcademyDAO academyDAO = DAOFactory.getAcademyDAO();
    private FeeVoucherDAO feeVoucherDAO = DAOFactory.getFeeVoucherDAO();
    private PaymentDAO paymentDAO = DAOFactory.getPaymentDAO();
    private NotificationDAO notificationDAO = DAOFactory.getNotificationDAO();
    private DocumentExporter exporter = ExportFormat.PDF.createExporter();
    private Academy academy;
    private List<FeeVoucher> vouchers = new ArrayList<>();
    private Payment payment;
    private Student student;
    private List<FeeVoucher> selected = new ArrayList<>();
    private int totalDue;
    private int balance;

    public RecordFeePaymentController() {
        UserSession.getInstance().checkPermission("UC-11");
    }

    public void recordPayment() {
        academy = academyDAO.getAcademy();
        vouchers = new ArrayList<>();
        selected = new ArrayList<>();
        payment = null;
        student = null;
    }

    public List<FeeVoucher> listOutstandingVouchers(Student student) {
        if (academy == null) {
            recordPayment();
        }
        this.student = student;
        payment = null;
        selected = new ArrayList<>();
        vouchers = feeVoucherDAO.findOutstanding(student.getRollNo());
        for (FeeVoucher voucher : vouchers) {
            voucher.setStudent(student);
        }
        if (vouchers.isEmpty()) {
            throw new BusinessRuleException(student.getName() + " has no unpaid or partly paid voucher.");
        }
        return vouchers;
    }

    public int getAmountDue(FeeVoucher voucher) {
        return voucher.getAmountDue(LocalDate.now(), academy);
    }

    public void selectVouchers(List<String> voucherNos) {
        if (voucherNos == null || voucherNos.isEmpty()) {
            throw new ValidationException("vouchers", "Select the voucher(s) being paid.");
        }
        selected = new ArrayList<>();
        totalDue = 0;
        for (FeeVoucher voucher : vouchers) {
            if (voucherNos.contains(voucher.getVoucherNo())) {
                selected.add(voucher);
                totalDue = totalDue + getAmountDue(voucher);
            }
        }
        payment = null;
    }

    public int getTotalDue() {
        return totalDue;
    }

    public void enterPayment(int amount, PaymentMethod method, String reference) {
        if (selected.isEmpty()) {
            throw new BusinessRuleException("Select the voucher(s) being paid first.");
        }
        Validator.validatePayment(amount, method, reference);
        String storedReference = null;
        if (method != PaymentMethod.Cash) {
            storedReference = reference.trim();
            boolean used = paymentDAO.isReferenceUsed(storedReference);
            if (used) {
                throw new ValidationException("reference", "The reference " + storedReference + " was already used for an earlier payment.");
            }
        }
        Payment newPayment = new Payment();
        newPayment.setAmount(amount);
        newPayment.setMethod(method);
        newPayment.setReference(storedReference);
        newPayment.setPaidAt(LocalDateTime.now());
        newPayment.setReceivedBy(UserSession.getInstance().getCurrentUser());
        boolean ok = newPayment.checkAmount(totalDue, academy);
        payment = newPayment;
    }

    public File confirmPayment() {
        if (payment == null) {
            throw new BusinessRuleException("Enter and check the payment first.");
        }
        List<int[]> before = new ArrayList<>();
        for (FeeVoucher voucher : selected) {
            before.add(new int[] {voucher.getAmountPaid(), voucher.getStatus().ordinal()});
        }
        payment.applyTo(selected);
        String receiptNo;
        try {
            receiptNo = paymentDAO.save(payment);
        } catch (AcadenceException e) {
            for (int i = 0; i < selected.size(); i++) {
                selected.get(i).setAmountPaid(before.get(i)[0]);
                selected.get(i).setStatus(VoucherStatus.values()[before.get(i)[1]]);
            }
            throw e;
        }
        balance = totalDue - payment.getAmount();
        Receipt receipt = new Receipt(payment, balance);
        File file = new File("output", "receipt-" + receiptNo + ".pdf");
        List<Printable> documents = new ArrayList<>();
        documents.add(receipt);
        exporter.export(documents, file);
        List<FeeVoucher> paid = new ArrayList<>();
        for (FeeVoucher voucher : payment.getVouchers()) {
            if (voucher.getStatus() == VoucherStatus.Paid) {
                paid.add(voucher);
            }
        }
        notificationDAO.clearFeeDue(paid);
        payment = null;
        selected = new ArrayList<>();
        return file;
    }

    public int getBalance() {
        return balance;
    }

    public Student getStudent() {
        return student;
    }

    public void startFromRegistration(String rollNo, String voucherNo) {
        recordPayment();
        Student registered = DAOFactory.getStudentDAO().find(rollNo);
        listOutstandingVouchers(registered);
        List<String> numbers = new ArrayList<>();
        numbers.add(voucherNo);
        selectVouchers(numbers);
    }
}
