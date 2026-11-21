package com.acadence.bl.controller;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.AccountStatus;
import com.acadence.bl.model.Branch;
import com.acadence.bl.model.Role;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.security.PasswordHasher;
import com.acadence.bl.security.Pbkdf2PasswordHasher;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.BranchDAO;
import com.acadence.db.dao.StaffAccountDAO;
import java.util.ArrayList;
import java.util.List;

public class ManageStaffAccountsController {
    private StaffAccountDAO staffAccountDAO = DAOFactory.getStaffAccountDAO();
    private BranchDAO branchDAO = DAOFactory.getBranchDAO();
    private PasswordHasher hasher = new Pbkdf2PasswordHasher();
    private StaffAccount account;
    private List<Branch> choices = new ArrayList<>();

    public ManageStaffAccountsController() {
        UserSession.getInstance().checkPermission("UC-02");
    }

    public List<StaffAccount> manageStaffAccounts() {
        return staffAccountDAO.findAll();
    }

    public void createAccount() {
        account = null;
        choices = new ArrayList<>();
    }

    public List<Branch> enterStaffDetails(String fullName, String cnic, String mobile, Role role) {
        Validator.validateStaff(fullName, cnic, mobile, role);
        account = new StaffAccount();
        account.setFullName(fullName.trim());
        account.setCnic(Validator.normalizeCnic(cnic));
        account.setMobile(Validator.normalizePhone(mobile));
        account.setRole(role);
        account.setStatus(AccountStatus.Active);
        List<Branch> branches = branchDAO.findActive();
        choices = account.getAllowedBranches(branches);
        return choices;
    }

    public String selectBranchScope(List<String> branchCodes) {
        if (account == null) {
            throw new BusinessRuleException("Enter the staff details first.");
        }
        List<Branch> selected = pickBranches(choices, account.getRole(), branchCodes);
        account.setBranchScope(selected);
        boolean used = staffAccountDAO.existsCnic(account.getCnic());
        if (used) {
            throw new ValidationException("cnic", "This CNIC already belongs to a staff account. Correct the CNIC, "
                    + "or reactivate the existing account instead.");
        }
        String base = account.getFullName().trim().toLowerCase().split("\\s+")[0];
        List<String> taken = staffAccountDAO.findUsernamesLike(base);
        String username = account.generateUsername(taken);
        return username;
    }

    public String confirmAccount() {
        if (account == null || account.getUsername() == null) {
            throw new BusinessRuleException("Select the branch scope first, so a username is generated.");
        }
        String password = account.assignTemporaryPassword(hasher);
        staffAccountDAO.save(account);
        account = null;
        return password;
    }

    public List<Branch> getActiveBranches() {
        return branchDAO.findActive();
    }

    public void changeRoleOrScope(String username, Role role, List<String> branchCodes) {
        StaffAccount changing = find(username);
        if (role == null) {
            throw new ValidationException("changeRole", "Select a role.");
        }
        if (changing.getRole() == Role.Administrator && role != Role.Administrator) {
            checkNotLastAdministrator(changing);
        }
        changing.setRole(role);
        List<Branch> selected = pickBranches(changing.getAllowedBranches(branchDAO.findActive()), role, branchCodes);
        changing.setBranchScope(selected);
        staffAccountDAO.update(changing);
    }

    public String resetPassword(String username) {
        StaffAccount resetting = find(username);
        if (resetting.getStatus() == AccountStatus.Inactive) {
            throw new BusinessRuleException("The account " + username + " is Inactive.");
        }
        String password = resetting.assignTemporaryPassword(hasher);
        staffAccountDAO.update(resetting);
        return password;
    }

    public void deactivateAccount(String username) {
        StaffAccount leaving = find(username);
        if (leaving.getUsername().equals(UserSession.getInstance().getCurrentUser().getUsername())) {
            throw new BusinessRuleException("You cannot deactivate your own account.");
        }
        if (leaving.getRole() == Role.Administrator) {
            checkNotLastAdministrator(leaving);
        }
        leaving.deactivate();
        staffAccountDAO.update(leaving);
    }

    private StaffAccount find(String username) {
        if (username == null) {
            throw new BusinessRuleException("Select an account in the list first.");
        }
        StaffAccount found = staffAccountDAO.find(username);
        if (found == null) {
            throw new BusinessRuleException("Account " + username + " was not found.");
        }
        return found;
    }

    private List<Branch> pickBranches(List<Branch> allowed, Role role, List<String> branchCodes) {
        if (role == Role.Administrator) {
            return allowed;
        }
        List<Branch> selected = new ArrayList<>();
        for (Branch branch : allowed) {
            if (branchCodes.contains(branch.getBranchCode())) {
                selected.add(branch);
            }
        }
        return selected;
    }

    private void checkNotLastAdministrator(StaffAccount account) {
        int activeAdmins = 0;
        for (StaffAccount other : staffAccountDAO.findAll()) {
            if (other.getRole() == Role.Administrator && other.getStatus() == AccountStatus.Active) {
                activeAdmins++;
            }
        }
        if (activeAdmins <= 1 && account.getStatus() == AccountStatus.Active) {
            throw new BusinessRuleException(account.getUsername() + " is the last active Administrator, so this is refused.");
        }
    }
}
