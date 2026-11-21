package com.acadence.bl.controller;

import com.acadence.bl.document.DocumentExporter;
import com.acadence.bl.document.ExportFormat;
import com.acadence.bl.document.Printable;
import com.acadence.bl.document.VoucherSlip;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.Academy;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.Student;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.AcademyDAO;
import com.acadence.db.dao.FeeVoucherDAO;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.StudentDAO;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GenerateFeeVouchersController {
    private AcademyDAO academyDAO = DAOFactory.getAcademyDAO();
    private StudentDAO studentDAO = DAOFactory.getStudentDAO();
    private FeeVoucherDAO feeVoucherDAO = DAOFactory.getFeeVoucherDAO();
    private NotificationDAO notificationDAO = DAOFactory.getNotificationDAO();
    private DocumentExporter exporter = ExportFormat.PDF.createExporter();
    private Academy academy;
    private List<Student> students = new ArrayList<>();
    private List<FeeVoucher> vouchers = new ArrayList<>();
    private LocalDate month;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private Map<String, Integer> arrears = new HashMap<>();
    private Map<String, String> excluded = new HashMap<>();
    private int skipped;

    public GenerateFeeVouchersController() {
        UserSession.getInstance().checkPermission("UC-10");
    }

    public void generateVouchers() {
        academy = academyDAO.getAcademy();
        students = new ArrayList<>();
        vouchers = new ArrayList<>();
        excluded = new HashMap<>();
        arrears = new HashMap<>();
    }

    public Academy getAcademy() {
        return academy;
    }

    public List<Batch> getBatches() {
        List<Batch> batches = new ArrayList<>();
        for (String branchCode : UserSession.getInstance().getBranchCodes()) {
            batches.addAll(DAOFactory.getBatchDAO().findOpenBatches(branchCode, null));
        }
        return batches;
    }

    public List<Student> selectMonthAndScope(LocalDate month, List<String> branchOrBatches) {
        if (academy == null) {
            generateVouchers();
        }
        if (month == null) {
            throw new ValidationException("month", "Select the billing month.");
        }
        if (branchOrBatches == null || branchOrBatches.isEmpty()) {
            throw new ValidationException("scope", "Select the whole branch or at least one batch.");
        }
        this.month = month.withDayOfMonth(1);
        vouchers = new ArrayList<>();
        excluded = new HashMap<>();
        arrears = new HashMap<>();
        students = studentDAO.findStudentsDue(this.month, branchOrBatches);
        LocalDate today = LocalDate.now();
        for (Student student : students) {
            int fee = student.calculateMonthlyFee();
            List<FeeVoucher> outstanding = feeVoucherDAO.findOutstanding(student.getRollNo());
            arrears.put(student.getRollNo(), student.calculateArrears(outstanding, today, academy));
        }
        List<String> active = new ArrayList<>();
        for (String batchCode : branchOrBatches) {
            for (Student student : studentDAO.findRoster(batchCode)) {
                if (!active.contains(student.getRollNo())) {
                    active.add(student.getRollNo());
                }
            }
        }
        skipped = active.size() - students.size();
        return students;
    }

    public int getSkipped() {
        return skipped;
    }

    public int getArrears(String rollNo) {
        Integer value = arrears.get(rollNo);
        if (value == null) {
            return 0;
        }
        return value;
    }

    public String getExclusionReason(String rollNo) {
        return excluded.get(rollNo);
    }

    public void setDates(LocalDate issueDate, LocalDate dueDate) {
        Validator.validateVoucherDates(issueDate, dueDate);
        this.issueDate = issueDate;
        this.dueDate = dueDate;
    }

    public void excludeStudent(String rollNo, String reason) {
        if (rollNo == null) {
            throw new BusinessRuleException("Select a student in the list.");
        }
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("reason", "Enter the reason for leaving the student out.");
        }
        excluded.put(rollNo, reason.trim());
    }

    public int confirmVouchers() {
        if (students.isEmpty()) {
            throw new BusinessRuleException("No students are due a voucher for this month and scope.");
        }
        if (issueDate == null || dueDate == null) {
            throw new BusinessRuleException("Set the issue and due dates first.");
        }
        List<FeeVoucher> created = new ArrayList<>();
        for (Student student : students) {
            if (!excluded.containsKey(student.getRollNo()) && student.calculateMonthlyFee() > 0) {
                FeeVoucher voucher = student.createMonthlyVoucher(month, issueDate, dueDate);
                created.add(voucher);
            }
        }
        if (created.isEmpty()) {
            throw new BusinessRuleException("Every student in the list is waived or left out, so no voucher was made.");
        }
        feeVoucherDAO.saveAll(created);
        notificationDAO.createFeeDueNotifications(created);
        vouchers = created;
        students = new ArrayList<>();
        return vouchers.size();
    }

    public int getTotalAmount() {
        int total = 0;
        for (FeeVoucher voucher : vouchers) {
            total = total + voucher.getTotalAmount();
        }
        return total;
    }

    public File printVouchers() {
        if (vouchers.isEmpty()) {
            throw new BusinessRuleException("Generate the vouchers first.");
        }
        List<Printable> slips = new ArrayList<>();
        for (FeeVoucher voucher : vouchers) {
            slips.add(new VoucherSlip(voucher, getArrears(voucher.getStudent().getRollNo())));
        }
        File file = new File("output", "vouchers-" + month.toString().substring(0, 7) + "-" + System.currentTimeMillis() + ".pdf");
        exporter.export(slips, file);
        return file;
    }
}
