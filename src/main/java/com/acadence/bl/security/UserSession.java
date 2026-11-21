package com.acadence.bl.security;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Branch;
import com.acadence.bl.model.StaffAccount;
import java.util.ArrayList;
import java.util.List;

public class UserSession {
    private static UserSession instance;
    private List<String> permissions = new ArrayList<>();
    private StaffAccount currentUser;

    private UserSession() {
    }

    public static UserSession getInstance() {
        if (instance == null) {
            instance = new UserSession();
        }
        return instance;
    }

    public void start(StaffAccount user, List<String> permissions) {
        this.currentUser = user;
        this.permissions = new ArrayList<>(permissions);
    }

    public boolean hasPermission(String useCaseId) {
        return currentUser != null && permissions.contains(useCaseId);
    }

    public void checkPermission(String useCaseId) {
        if (!hasPermission(useCaseId)) {
            throw new BusinessRuleException("Your role is not allowed to use " + useCaseId + ".");
        }
    }

    public List<String> getBranchCodes() {
        List<String> codes = new ArrayList<>();
        if (currentUser != null) {
            for (Branch branch : currentUser.getBranches()) {
                codes.add(branch.getBranchCode());
            }
        }
        return codes;
    }

    public void end() {
        currentUser = null;
        permissions = new ArrayList<>();
    }

    public StaffAccount getCurrentUser() {
        return currentUser;
    }

    public List<String> getPermissions() {
        return permissions;
    }
}
