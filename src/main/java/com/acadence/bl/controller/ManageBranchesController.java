package com.acadence.bl.controller;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.Academy;
import com.acadence.bl.model.Branch;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.AcademyDAO;
import com.acadence.db.dao.BranchDAO;
import java.time.LocalDate;
import java.util.List;

public class ManageBranchesController {
    private BranchDAO branchDAO = DAOFactory.getBranchDAO();
    private AcademyDAO academyDAO = DAOFactory.getAcademyDAO();
    private Academy academy;
    private Branch branch;
    private boolean editing;

    public ManageBranchesController() {
        UserSession.getInstance().checkPermission("UC-01");
    }

    public List<Branch> manageBranches() {
        return branchDAO.findAll();
    }

    public int[] getOpenItems(String branchCode) {
        return branchDAO.countOpenItems(branchCode);
    }

    public void addBranch() {
        academy = academyDAO.getAcademy();
        branch = null;
        editing = false;
    }

    public void enterBranchDetails(String name, String branchCode, String city, String address, String phone,
                                   LocalDate openingDate) {
        if (academy == null) {
            throw new BusinessRuleException("Choose Add branch or Edit branch first.");
        }
        Validator.validateBranch(name, branchCode, city, address, phone, openingDate);
        String storedPhone = Validator.normalizePhone(phone);
        if (editing) {
            branch.setName(name.trim());
            branch.setCity(city);
            branch.setAddress(address.trim());
            branch.setPhone(storedPhone);
            branch.setOpeningDate(openingDate);
            return;
        }
        boolean used = branchDAO.existsCode(branchCode);
        if (used) {
            throw new ValidationException("branchCode", "Branch code " + branchCode + " is already used.");
        }
        branch = academy.createBranch(name.trim(), branchCode, city, address.trim(), storedPhone, openingDate);
        branch.setCreatedBy(UserSession.getInstance().getCurrentUser().getUsername());
    }

    public Branch confirmBranch() {
        if (branch == null) {
            throw new BusinessRuleException("Enter and check the branch details first.");
        }
        if (editing) {
            branchDAO.update(branch);
        } else {
            branchDAO.save(branch);
        }
        Branch saved = branch;
        branch = null;
        academy = null;
        editing = false;
        return saved;
    }

    public void editBranch(String branchCode) {
        academy = academyDAO.getAcademy();
        branch = branchDAO.find(branchCode);
        if (branch == null) {
            throw new BusinessRuleException("Branch " + branchCode + " was not found.");
        }
        editing = true;
    }

    public void closeBranch(String branchCode, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("reason", "Enter a reason for closing the branch.");
        }
        Branch closing = branchDAO.find(branchCode);
        int[] items = branchDAO.countOpenItems(branchCode);
        if (!closing.canBeClosed(items[0], items[1], items[2])) {
            throw new BusinessRuleException("Branch " + branchCode + " cannot be closed. It still has " + items[0]
                    + " open batch(es), " + items[1] + " active student(s) and " + items[2] + " unpaid voucher(s).");
        }
        closing.deactivate();
        branchDAO.update(closing);
    }

    public Academy getAcademy() {
        return academyDAO.getAcademy();
    }

    public void updateAcademySettings(int feeDueDay, int lateFine, boolean partialPaymentAllowed,
                                      int attendanceEditHours, int absenceAlertLimit) {
        if (feeDueDay < 1 || feeDueDay > 28) {
            throw new ValidationException("feeDueDay", "The fee due day must be between 1 and 28.");
        }
        if (lateFine < 0 || lateFine > 100000) {
            throw new ValidationException("lateFine", "The late fine must be between 0 and 100,000.");
        }
        if (attendanceEditHours < 1 || attendanceEditHours > 720) {
            throw new ValidationException("attendanceEditHours", "The attendance edit window must be 1 to 720 hours.");
        }
        if (absenceAlertLimit < 1 || absenceAlertLimit > 30) {
            throw new ValidationException("absenceAlertLimit", "The absence rule must be 1 to 30 absences.");
        }
        Academy settings = academyDAO.getAcademy();
        settings.setFeeDueDay(feeDueDay);
        settings.setLateFine(lateFine);
        settings.setPartialPaymentAllowed(partialPaymentAllowed);
        settings.setAttendanceEditHours(attendanceEditHours);
        settings.setAbsenceAlertLimit(absenceAlertLimit);
        academyDAO.updateAcademy(settings);
    }
}
