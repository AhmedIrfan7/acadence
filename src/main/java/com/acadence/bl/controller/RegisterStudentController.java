package com.acadence.bl.controller;

import com.acadence.bl.document.DocumentExporter;
import com.acadence.bl.document.ExportFormat;
import com.acadence.bl.document.Printable;
import com.acadence.bl.document.RegistrationSlip;
import com.acadence.bl.document.VoucherSlip;
import com.acadence.bl.exception.AcadenceException;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.Enrollment;
import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.Gender;
import com.acadence.bl.model.Guardian;
import com.acadence.bl.model.Role;
import com.acadence.bl.model.Student;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.BatchDAO;
import com.acadence.db.dao.StudentDAO;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RegisterStudentController {
    private static final double FRONT_DESK_DISCOUNT_LIMIT = 25;

    private StudentDAO studentDAO = DAOFactory.getStudentDAO();
    private BatchDAO batchDAO = DAOFactory.getBatchDAO();
    private DocumentExporter exporter = ExportFormat.PDF.createExporter();
    private Student student;
    private Batch batch;
    private double discountPercent;
    private String branchCode;
    private Guardian existingGuardian;
    private List<Student> duplicates = new ArrayList<>();
    private FeeVoucher voucher;
    private File slipFile;

    public RegisterStudentController() {
        UserSession.getInstance().checkPermission("UC-04");
        branchCode = UserSession.getInstance().getBranchCodes().get(0);
    }

    public void setBranchCode(String branchCode) {
        if (!UserSession.getInstance().getBranchCodes().contains(branchCode)) {
            throw new BusinessRuleException("You can only register students in your own branch.");
        }
        this.branchCode = branchCode;
    }

    public void enterStudentDetails(String name, String fatherName, LocalDate dateOfBirth, Gender gender, String address,
                                    String previousQualification, String targetTest, String bFormOrCnic) {
        Validator.validateStudent(name, fatherName, dateOfBirth, gender, address, previousQualification, targetTest, bFormOrCnic);
        student = new Student();
        student.setName(name.trim());
        student.setFatherName(fatherName.trim());
        student.setDateOfBirth(dateOfBirth);
        student.setGender(gender);
        student.setAddress(address.trim());
        student.setPreviousQualification(previousQualification.trim());
        student.setTargetTest(targetTest);
        if (bFormOrCnic != null && !bFormOrCnic.isBlank()) {
            student.setBFormOrCnic(Validator.normalizeCnic(bFormOrCnic));
        }
        batch = null;
        voucher = null;
        discountPercent = 0;
        duplicates = new ArrayList<>();
        existingGuardian = null;
    }

    public List<Batch> enterGuardian(String name, String relationship, String phone) {
        if (student == null) {
            throw new BusinessRuleException("Enter the student details first.");
        }
        Validator.validateGuardian(name, relationship, phone);
        String storedPhone = Validator.normalizePhone(phone);
        Guardian guardian = studentDAO.findGuardianByPhone(storedPhone);
        existingGuardian = guardian;
        if (guardian == null) {
            guardian = new Guardian();
            guardian.setName(name.trim());
            guardian.setRelationship(relationship.trim());
            guardian.setPhone(storedPhone);
            guardian.setConsentGiven(true);
        }
        student.setGuardian(guardian);
        duplicates = studentDAO.findPossibleDuplicates(student);
        if (!duplicates.isEmpty()) {
            return new ArrayList<>();
        }
        return getOpenBatches();
    }

    public List<Student> getDuplicates() {
        return duplicates;
    }

    public Guardian getExistingGuardian() {
        return existingGuardian;
    }

    public List<Batch> getOpenBatches() {
        List<Batch> batches = batchDAO.findOpenBatches(branchCode, student.getTargetTest());
        if (batches.isEmpty()) {
            throw new BusinessRuleException("No batch is open for " + student.getTargetTest() + " in branch " + branchCode
                    + ". The registration cannot continue.");
        }
        return batches;
    }

    public Batch selectBatch(String batchCode) {
        if (student == null || student.getGuardian() == null) {
            throw new BusinessRuleException("Enter the student and guardian details first.");
        }
        if (!duplicates.isEmpty()) {
            throw new BusinessRuleException("Resolve the possible duplicate first: use the existing record or confirm it is not a duplicate.");
        }
        if (batchCode == null) {
            throw new ValidationException("batch", "Select a batch.");
        }
        Batch chosen = batchDAO.find(batchCode);
        int seats = chosen.getSeatsLeft();
        if (seats <= 0) {
            List<String> others = new ArrayList<>();
            for (Batch other : batchDAO.findOpenBatches(branchCode, student.getTargetTest())) {
                if (other.getCourse().getCode().equals(chosen.getCourse().getCode()) && other.getSeatsLeft() > 0) {
                    others.add(other.getBatchCode() + " (" + other.getSeatsLeft() + " seats)");
                }
            }
            throw new BusinessRuleException("Batch " + batchCode + " is full. Other open batches of the same course: "
                    + (others.isEmpty() ? "none" : String.join(", ", others)) + ".");
        }
        batch = chosen;
        return batch;
    }

    public void applyDiscount(double percent) {
        if (percent < 0 || percent > 100) {
            throw new ValidationException("discount", "The discount must be between 0 and 100 percent.");
        }
        Role role = UserSession.getInstance().getCurrentUser().getRole();
        if (role == Role.FrontDeskOfficer && percent > FRONT_DESK_DISCOUNT_LIMIT) {
            throw new BusinessRuleException("A Front-Desk Officer can give at most " + (int) FRONT_DESK_DISCOUNT_LIMIT
                    + "% discount. A larger discount needs a Branch Manager.");
        }
        discountPercent = percent;
    }

    public String confirmRegistration() {
        if (batch == null) {
            throw new BusinessRuleException("Select a batch first.");
        }
        Enrollment enrollment = student.enroll(batch, discountPercent);
        FeeVoucher admission = student.createAdmissionVoucher(enrollment);
        String rollNo;
        try {
            rollNo = studentDAO.register(student, enrollment, admission);
        } catch (AcadenceException e) {
            student.getEnrollments().remove(enrollment);
            throw e;
        }
        voucher = admission;
        RegistrationSlip slip = new RegistrationSlip(student, admission);
        List<Printable> documents = new ArrayList<>();
        documents.add(slip);
        documents.add(new VoucherSlip(admission, 0));
        slipFile = new File("output", "registration-" + rollNo + ".pdf");
        exporter.export(documents, slipFile);
        return rollNo;
    }

    public void useExistingStudent(String rollNo) {
        Student existing = studentDAO.find(rollNo);
        if (existing == null) {
            throw new BusinessRuleException("Student " + rollNo + " was not found.");
        }
        student = existing;
        duplicates = new ArrayList<>();
    }

    public List<Batch> confirmNotDuplicate() {
        if (student == null) {
            throw new BusinessRuleException("Enter the student details first.");
        }
        duplicates = new ArrayList<>();
        return getOpenBatches();
    }

    public void linkGuardian(int guardianId) {
        if (existingGuardian == null || existingGuardian.getGuardianId() != guardianId) {
            throw new BusinessRuleException("No existing guardian with this phone number to link.");
        }
        student.setGuardian(existingGuardian);
    }

    public FeeVoucher getVoucher() {
        return voucher;
    }

    public File getSlipFile() {
        return slipFile;
    }
}
