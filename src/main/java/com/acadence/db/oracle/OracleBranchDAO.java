package com.acadence.db.oracle;

import com.acadence.bl.model.Branch;
import com.acadence.bl.model.BranchStatus;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.BranchDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OracleBranchDAO extends BaseDAO implements BranchDAO {

    private static final String COLUMNS = "SELECT BRANCH_CODE, NAME, CITY, ADDRESS, PHONE, OPENING_DATE, STATUS, "
            + "CREATED_BY, CREATED_AT FROM BRANCH ";

    @Override
    public List<Branch> findAll() {
        return query(COLUMNS + "ORDER BY BRANCH_CODE", null);
    }

    @Override
    public List<Branch> findActive() {
        return query(COLUMNS + "WHERE STATUS = 'Active' ORDER BY BRANCH_CODE", null);
    }

    @Override
    public Branch find(String branchCode) {
        List<Branch> found = query(COLUMNS + "WHERE BRANCH_CODE = ?", branchCode);
        if (found.isEmpty()) {
            return null;
        }
        return found.get(0);
    }

    @Override
    public boolean existsCode(String branchCode) {
        return find(branchCode) != null;
    }

    @Override
    public int[] countOpenItems(String branchCode) {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM BATCH WHERE BRANCH_CODE = ? AND STATUS <> 'Closed'), "
                + "(SELECT COUNT(*) FROM ENROLLMENT e JOIN BATCH b ON b.BATCH_CODE = e.BATCH_CODE "
                + "  WHERE b.BRANCH_CODE = ? AND e.STATUS = 'Active'), "
                + "(SELECT COUNT(*) FROM FEE_VOUCHER WHERE VOUCHER_NO LIKE ? AND STATUS <> 'Paid') FROM DUAL";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, branchCode);
            statement.setString(2, branchCode);
            statement.setString(3, branchCode + "-%");
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return new int[] {rs.getInt(1), rs.getInt(2), rs.getInt(3)};
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public void save(Branch branch) {
        String sql = "INSERT INTO BRANCH (BRANCH_CODE, ACADEMY_ID, NAME, CITY, ADDRESS, PHONE, OPENING_DATE, STATUS, "
                + "CREATED_BY, CREATED_AT) VALUES (?, 1, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, branch.getBranchCode());
            statement.setString(2, branch.getName());
            statement.setString(3, branch.getCity());
            statement.setString(4, branch.getAddress());
            statement.setString(5, branch.getPhone());
            statement.setDate(6, toSqlDate(branch.getOpeningDate()));
            statement.setString(7, branch.getStatus().name());
            statement.setString(8, branch.getCreatedBy());
            statement.setTimestamp(9, toTimestamp(branch.getCreatedAt()));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public void update(Branch branch) {
        String sql = "UPDATE BRANCH SET NAME = ?, CITY = ?, ADDRESS = ?, PHONE = ?, OPENING_DATE = ?, STATUS = ? "
                + "WHERE BRANCH_CODE = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, branch.getName());
            statement.setString(2, branch.getCity());
            statement.setString(3, branch.getAddress());
            statement.setString(4, branch.getPhone());
            statement.setDate(5, toSqlDate(branch.getOpeningDate()));
            statement.setString(6, branch.getStatus().name());
            statement.setString(7, branch.getBranchCode());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    private List<Branch> query(String sql, String parameter) {
        List<Branch> branches = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (parameter != null) {
                statement.setString(1, parameter);
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    branches.add(read(rs));
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return branches;
    }

    static Branch read(ResultSet rs) throws SQLException {
        Branch branch = new Branch();
        branch.setBranchCode(rs.getString("BRANCH_CODE"));
        branch.setName(rs.getString("NAME"));
        branch.setCity(rs.getString("CITY"));
        branch.setAddress(rs.getString("ADDRESS"));
        branch.setPhone(rs.getString("PHONE"));
        if (rs.getDate("OPENING_DATE") != null) {
            branch.setOpeningDate(rs.getDate("OPENING_DATE").toLocalDate());
        }
        branch.setStatus(BranchStatus.valueOf(rs.getString("STATUS")));
        branch.setCreatedBy(rs.getString("CREATED_BY"));
        if (rs.getTimestamp("CREATED_AT") != null) {
            branch.setCreatedAt(rs.getTimestamp("CREATED_AT").toLocalDateTime());
        }
        return branch;
    }
}
