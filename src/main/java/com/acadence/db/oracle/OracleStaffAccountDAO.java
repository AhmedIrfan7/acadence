package com.acadence.db.oracle;

import com.acadence.bl.model.AccountStatus;
import com.acadence.bl.model.Branch;
import com.acadence.bl.model.Role;
import com.acadence.bl.model.StaffAccount;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.StaffAccountDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OracleStaffAccountDAO extends BaseDAO implements StaffAccountDAO {

    private static final String COLUMNS = "SELECT a.USERNAME, a.PASSWORD_HASH, a.FULL_NAME, a.CNIC, a.MOBILE, a.ROLE, "
            + "a.STATUS, a.MUST_CHANGE_PASSWORD, a.FAILED_ATTEMPTS, a.LOCKED_UNTIL FROM STAFF_ACCOUNT a ";

    @Override
    public List<StaffAccount> findAll() {
        return query(COLUMNS + "ORDER BY a.ROLE, a.USERNAME", null);
    }

    @Override
    public StaffAccount find(String username) {
        List<StaffAccount> found = query(COLUMNS + "WHERE a.USERNAME = ?", username);
        if (found.isEmpty()) {
            return null;
        }
        return found.get(0);
    }

    @Override
    public boolean existsCnic(String cnic) {
        return !query(COLUMNS + "WHERE a.CNIC = ?", cnic).isEmpty();
    }

    @Override
    public List<String> findUsernamesLike(String base) {
        List<String> usernames = new ArrayList<>();
        String sql = "SELECT USERNAME FROM STAFF_ACCOUNT WHERE USERNAME LIKE ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, base + "%");
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    usernames.add(rs.getString(1));
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return usernames;
    }

    @Override
    public List<StaffAccount> findTeachers(String branchCode) {
        return query(COLUMNS + "WHERE a.STATUS = 'Active' AND a.ROLE IN ('Teacher', 'BranchManager') "
                + "AND EXISTS (SELECT 1 FROM STAFF_BRANCH sb WHERE sb.USERNAME = a.USERNAME AND sb.BRANCH_CODE = ?) "
                + "ORDER BY a.FULL_NAME", branchCode);
    }

    @Override
    public List<String> findPermissions(Role role) {
        List<String> permissions = new ArrayList<>();
        String sql = "SELECT USE_CASE_ID FROM ROLE_PERMISSION WHERE ROLE = ? ORDER BY USE_CASE_ID";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, role.name());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    permissions.add(rs.getString(1));
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return permissions;
    }

    @Override
    public void save(StaffAccount account) {
        String sql = "INSERT INTO STAFF_ACCOUNT (USERNAME, PASSWORD_HASH, FULL_NAME, CNIC, MOBILE, ROLE, STATUS, "
                + "MUST_CHANGE_PASSWORD, FAILED_ATTEMPTS, LOCKED_UNTIL) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, account.getUsername());
                statement.setString(2, account.getPasswordHash());
                statement.setString(3, account.getFullName());
                statement.setString(4, account.getCnic());
                statement.setString(5, account.getMobile());
                statement.setString(6, account.getRole().name());
                statement.setString(7, account.getStatus().name());
                statement.setString(8, yesNo(account.isMustChangePassword()));
                statement.setInt(9, account.getFailedAttempts());
                statement.setTimestamp(10, toTimestamp(account.getLockedUntil()));
                statement.executeUpdate();
            }
            saveBranches(connection, account);
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    @Override
    public void update(StaffAccount account) {
        String sql = "UPDATE STAFF_ACCOUNT SET PASSWORD_HASH = ?, FULL_NAME = ?, MOBILE = ?, ROLE = ?, STATUS = ?, "
                + "MUST_CHANGE_PASSWORD = ?, FAILED_ATTEMPTS = ?, LOCKED_UNTIL = ? WHERE USERNAME = ?";
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, account.getPasswordHash());
                statement.setString(2, account.getFullName());
                statement.setString(3, account.getMobile());
                statement.setString(4, account.getRole().name());
                statement.setString(5, account.getStatus().name());
                statement.setString(6, yesNo(account.isMustChangePassword()));
                statement.setInt(7, account.getFailedAttempts());
                statement.setTimestamp(8, toTimestamp(account.getLockedUntil()));
                statement.setString(9, account.getUsername());
                statement.executeUpdate();
            }
            List<String> codes = new ArrayList<>();
            for (Branch branch : account.getBranches()) {
                codes.add(branch.getBranchCode());
            }
            String delete = "DELETE FROM STAFF_BRANCH WHERE USERNAME = ?";
            if (!codes.isEmpty()) {
                delete = delete + " AND BRANCH_CODE NOT IN (" + placeholders(codes) + ")";
            }
            try (PreparedStatement statement = connection.prepareStatement(delete)) {
                statement.setString(1, account.getUsername());
                for (int i = 0; i < codes.size(); i++) {
                    statement.setString(i + 2, codes.get(i));
                }
                statement.executeUpdate();
            }
            saveBranches(connection, account);
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    private void saveBranches(Connection connection, StaffAccount account) throws SQLException {
        String sql = "INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) SELECT ?, ? FROM DUAL WHERE NOT EXISTS "
                + "(SELECT 1 FROM STAFF_BRANCH WHERE USERNAME = ? AND BRANCH_CODE = ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Branch branch : account.getBranches()) {
                statement.setString(1, account.getUsername());
                statement.setString(2, branch.getBranchCode());
                statement.setString(3, account.getUsername());
                statement.setString(4, branch.getBranchCode());
                statement.executeUpdate();
            }
        }
    }

    private List<StaffAccount> query(String sql, String parameter) {
        List<StaffAccount> accounts = new ArrayList<>();
        try (Connection connection = getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (parameter != null) {
                    statement.setString(1, parameter);
                }
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        accounts.add(read(rs));
                    }
                }
            }
            String branchSql = "SELECT b.BRANCH_CODE, b.NAME, b.CITY, b.ADDRESS, b.PHONE, b.OPENING_DATE, b.STATUS, "
                    + "b.CREATED_BY, b.CREATED_AT FROM STAFF_BRANCH sb JOIN BRANCH b ON b.BRANCH_CODE = sb.BRANCH_CODE "
                    + "WHERE sb.USERNAME = ? ORDER BY b.BRANCH_CODE";
            try (PreparedStatement statement = connection.prepareStatement(branchSql)) {
                for (StaffAccount account : accounts) {
                    statement.setString(1, account.getUsername());
                    List<Branch> branches = new ArrayList<>();
                    try (ResultSet rs = statement.executeQuery()) {
                        while (rs.next()) {
                            branches.add(OracleBranchDAO.read(rs));
                        }
                    }
                    account.getBranches().addAll(branches);
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return accounts;
    }

    static StaffAccount read(ResultSet rs) throws SQLException {
        StaffAccount account = new StaffAccount();
        account.setUsername(rs.getString("USERNAME"));
        account.setPasswordHash(rs.getString("PASSWORD_HASH"));
        account.setFullName(rs.getString("FULL_NAME"));
        account.setCnic(rs.getString("CNIC"));
        account.setMobile(rs.getString("MOBILE"));
        account.setRole(Role.valueOf(rs.getString("ROLE")));
        account.setStatus(AccountStatus.valueOf(rs.getString("STATUS")));
        account.setMustChangePassword("Y".equals(rs.getString("MUST_CHANGE_PASSWORD")));
        account.setFailedAttempts(rs.getInt("FAILED_ATTEMPTS"));
        if (rs.getTimestamp("LOCKED_UNTIL") != null) {
            account.setLockedUntil(rs.getTimestamp("LOCKED_UNTIL").toLocalDateTime());
        }
        return account;
    }
}
