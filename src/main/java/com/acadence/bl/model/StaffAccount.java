package com.acadence.bl.model;

import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.security.PasswordHasher;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class StaffAccount {
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;
    private String username;
    private String passwordHash;
    private String fullName;
    private String cnic;
    private String mobile;
    private Role role;
    private AccountStatus status;
    private boolean mustChangePassword;
    private int failedAttempts;
    private LocalDateTime lockedUntil;
    private List<Branch> branches = new ArrayList<>();

    public List<Branch> getAllowedBranches(List<Branch> active) {
        return new ArrayList<>(active);
    }

    public void setBranchScope(List<Branch> branches) {
        if (branches == null || branches.isEmpty()) {
            throw new ValidationException("branches", "Select at least one branch.");
        }
        if ((role == Role.BranchManager || role == Role.FrontDeskOfficer) && branches.size() != 1) {
            throw new ValidationException("branches", "A " + role + " works in exactly one branch.");
        }
        this.branches = new ArrayList<>(branches);
    }

    public String generateUsername(List<String> taken) {
        String[] words = fullName.trim().toLowerCase().replaceAll("[^a-z ]", "").split("\\s+");
        String base = words[0];
        if (words.length > 1) {
            base = words[0] + "." + words[words.length - 1];
        }
        String candidate = base;
        int number = 2;
        while (taken.contains(candidate)) {
            candidate = base + number;
            number++;
        }
        username = candidate;
        return username;
    }

    public String assignTemporaryPassword(PasswordHasher hasher) {
        String letters = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ";
        String digits = "23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            password.append(letters.charAt(random.nextInt(letters.length())));
        }
        for (int i = 0; i < 4; i++) {
            password.append(digits.charAt(random.nextInt(digits.length())));
        }
        passwordHash = hasher.hash(password.toString());
        mustChangePassword = true;
        failedAttempts = 0;
        lockedUntil = null;
        if (status != AccountStatus.Inactive) {
            status = AccountStatus.Active;
        }
        return password.toString();
    }

    public void changePassword(String newPassword, PasswordHasher hasher) {
        passwordHash = hasher.hash(newPassword);
        mustChangePassword = false;
    }

    public boolean canLogIn() {
        if (status == AccountStatus.Locked && lockedUntil != null && LocalDateTime.now().isAfter(lockedUntil)) {
            status = AccountStatus.Active;
            failedAttempts = 0;
            lockedUntil = null;
        }
        return status == AccountStatus.Active;
    }

    public boolean checkPassword(String password, PasswordHasher hasher) {
        boolean ok = hasher.matches(password, passwordHash);
        if (ok) {
            failedAttempts = 0;
        }
        return ok;
    }

    public void recordFailedLogin() {
        failedAttempts++;
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            status = AccountStatus.Locked;
            lockedUntil = LocalDateTime.now().plusMinutes(LOCK_MINUTES);
        }
    }

    public void deactivate() {
        status = AccountStatus.Inactive;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getCnic() {
        return cnic;
    }

    public void setCnic(String cnic) {
        this.cnic = cnic;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public void setStatus(AccountStatus status) {
        this.status = status;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public void setFailedAttempts(int failedAttempts) {
        this.failedAttempts = failedAttempts;
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(LocalDateTime lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public List<Branch> getBranches() {
        return branches;
    }

    @Override
    public String toString() {
        return fullName + " (" + username + ")";
    }
}
