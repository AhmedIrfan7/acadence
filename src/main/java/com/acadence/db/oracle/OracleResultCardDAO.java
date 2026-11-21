package com.acadence.db.oracle;

import com.acadence.bl.model.ResultCardIssue;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.ResultCardDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class OracleResultCardDAO extends BaseDAO implements ResultCardDAO {

    @Override
    public void save(ResultCardIssue issue) {
        String sql = "INSERT INTO RESULT_CARD_ISSUE (RESULT_ID, ISSUED_BY, ISSUED_AT, RANK_SCOPE, REVISED, SUPERSEDED) "
                + "SELECT ?, ?, ?, ?, CASE WHEN EXISTS (SELECT 1 FROM RESULT_CARD_ISSUE WHERE RESULT_ID = ? AND SUPERSEDED = 'Y') "
                + "THEN 'Y' ELSE 'N' END, 'N' FROM DUAL";
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"ISSUE_ID"})) {
                statement.setInt(1, issue.getResult().getResultId());
                statement.setString(2, issue.getIssuedBy());
                statement.setTimestamp(3, toTimestamp(issue.getIssuedAt()));
                statement.setString(4, issue.getRankScope().name());
                statement.setInt(5, issue.getResult().getResultId());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    issue.setIssueId(keys.getInt(1));
                }
            }
            try (PreparedStatement statement = connection.prepareStatement("SELECT REVISED FROM RESULT_CARD_ISSUE WHERE ISSUE_ID = ?")) {
                statement.setInt(1, issue.getIssueId());
                try (ResultSet rs = statement.executeQuery()) {
                    rs.next();
                    issue.setRevised("Y".equals(rs.getString(1)));
                }
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            issue.setIssueId(0);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    @Override
    public void markSuperseded(int testId) {
        String sql = "UPDATE RESULT_CARD_ISSUE SET SUPERSEDED = 'Y' WHERE SUPERSEDED = 'N' AND RESULT_ID IN "
                + "(SELECT tr.RESULT_ID FROM TEST_RESULT tr JOIN MARKS_SHEET ms ON ms.SHEET_ID = tr.SHEET_ID WHERE ms.TEST_ID = ?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, testId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }
}
