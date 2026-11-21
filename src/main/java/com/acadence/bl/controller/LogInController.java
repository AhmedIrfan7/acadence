package com.acadence.bl.controller;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.DataAccessException;
import com.acadence.bl.model.AccountStatus;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.security.PasswordHasher;
import com.acadence.bl.security.Pbkdf2PasswordHasher;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DBConnection;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.StaffAccountDAO;
import java.util.ArrayList;
import java.util.List;

public class LogInController {
    private StaffAccountDAO staffAccountDAO = DAOFactory.getStaffAccountDAO();
    private NotificationDAO notificationDAO = DAOFactory.getNotificationDAO();
    private PasswordHasher hasher = new Pbkdf2PasswordHasher();

    public void startAcadence() {
        DBConnection db = DBConnection.getInstance();
        boolean ok = db.testConnection();
        if (!ok) {
            throw new DataAccessException("The database server cannot be reached. Check that Oracle is running, then press Retry.", null);
        }
    }

    public int logIn(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new BusinessRuleException("Enter your username and password.");
        }
        StaffAccount account = staffAccountDAO.find(username.trim().toLowerCase());
        if (account == null) {
            throw new BusinessRuleException("The username or password is wrong.");
        }
        boolean ok = account.canLogIn();
        if (!ok) {
            throw new BusinessRuleException("This account is " + account.getStatus()
                    + ". Please contact the Administrator.");
        }
        ok = account.checkPassword(password, hasher);
        if (!ok) {
            account.recordFailedLogin();
            staffAccountDAO.update(account);
            if (account.getStatus() == AccountStatus.Locked) {
                throw new BusinessRuleException("Too many wrong attempts. The account is locked for 15 minutes. "
                        + "Please contact the Administrator.");
            }
            throw new BusinessRuleException("The username or password is wrong.");
        }
        staffAccountDAO.update(account);
        List<String> permissions = staffAccountDAO.findPermissions(account.getRole());
        UserSession session = UserSession.getInstance();
        session.start(account, permissions);
        List<String> branchCodes = new ArrayList<>();
        if (session.hasPermission("UC-12")) {
            branchCodes = session.getBranchCodes();
        }
        return notificationDAO.countOpen(account.getUsername(), branchCodes);
    }

    public void changePassword(String newPassword) {
        Validator.validatePassword(newPassword);
        StaffAccount user = UserSession.getInstance().getCurrentUser();
        if (user == null) {
            throw new BusinessRuleException("Please log in first.");
        }
        user.changePassword(newPassword, hasher);
        staffAccountDAO.update(user);
    }

    public void logOut() {
        UserSession.getInstance().end();
    }
}
