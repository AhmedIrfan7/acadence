package com.acadence.db.oracle;

import com.acadence.bl.document.ExportFormat;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.ReportDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OracleReportDAO extends BaseDAO implements ReportDAO {

    @Override
    public List<String[]> findAttendanceRows(String branchCode, String batchCode, LocalDate from, LocalDate to) {
        String sql = "SELECT st.ROLL_NO, st.NAME, e.BATCH_CODE, COUNT(a.STATUS), "
                + "SUM(CASE WHEN a.STATUS = 'Present' THEN 1 ELSE 0 END), SUM(CASE WHEN a.STATUS = 'Late' THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN a.STATUS = 'Absent' THEN 1 ELSE 0 END), SUM(CASE WHEN a.STATUS = 'Leave' THEN 1 ELSE 0 END) "
                + "FROM ENROLLMENT e JOIN STUDENT st ON st.ROLL_NO = e.ROLL_NO JOIN BATCH b ON b.BATCH_CODE = e.BATCH_CODE "
                + "LEFT JOIN (SELECT r.ROLL_NO, ts.BATCH_CODE, r.STATUS FROM ATTENDANCE_RECORD r "
                + "JOIN CLASS_SESSION c ON c.SESSION_ID = r.SESSION_ID JOIN TIMETABLE_SLOT ts ON ts.SLOT_ID = c.SLOT_ID "
                + "WHERE c.STATUS = 'Held' AND c.SESSION_DATE BETWEEN ? AND ?) a "
                + "ON a.ROLL_NO = e.ROLL_NO AND a.BATCH_CODE = e.BATCH_CODE WHERE e.STATUS = 'Active' ";
        List<Object> params = new ArrayList<>();
        params.add(toSqlDate(from));
        params.add(toSqlDate(to));
        sql = sql + filters("b.BRANCH_CODE", branchCode, "e.BATCH_CODE", batchCode, params);
        sql = sql + "GROUP BY st.ROLL_NO, st.NAME, e.BATCH_CODE ORDER BY e.BATCH_CODE, st.ROLL_NO";
        return query(sql, params, 8);
    }

    @Override
    public List<String[]> findResultRows(String branchCode, int testId, String batchCode) {
        String sql = "SELECT st.ROLL_NO, st.NAME, ms.BATCH_CODE, "
                + "CASE WHEN tr.ABSENT = 'Y' THEN 'Absent' ELSE TO_CHAR(tr.TOTAL_SCORE) END, "
                + "(SELECT TO_CHAR(r.RANK) FROM RANKING r WHERE r.RESULT_ID = tr.RESULT_ID AND r.SCOPE = 'Batch'), "
                + "(SELECT TO_CHAR(r.RANK) FROM RANKING r WHERE r.RESULT_ID = tr.RESULT_ID AND r.SCOPE = 'Branch'), "
                + "(SELECT TO_CHAR(r.RANK) FROM RANKING r WHERE r.RESULT_ID = tr.RESULT_ID AND r.SCOPE = 'Academy'), "
                + "(SELECT TO_CHAR(r.PERCENTILE, 'FM990.00') FROM RANKING r WHERE r.RESULT_ID = tr.RESULT_ID AND r.SCOPE = 'Academy'), "
                + "(SELECT LISTAGG(s.NAME || ' ' || ss.SCORE || '/' || ts.MAX_MARKS, '; ') WITHIN GROUP (ORDER BY ts.TEST_SUBJECT_ID) "
                + " FROM SUBJECT_SCORE ss JOIN TEST_SUBJECT ts ON ts.TEST_SUBJECT_ID = ss.TEST_SUBJECT_ID "
                + " JOIN SUBJECT s ON s.SUBJECT_ID = ts.SUBJECT_ID WHERE ss.RESULT_ID = tr.RESULT_ID) "
                + "FROM TEST_RESULT tr JOIN MARKS_SHEET ms ON ms.SHEET_ID = tr.SHEET_ID JOIN TEST t ON t.TEST_ID = ms.TEST_ID "
                + "JOIN BATCH b ON b.BATCH_CODE = ms.BATCH_CODE JOIN STUDENT st ON st.ROLL_NO = tr.ROLL_NO "
                + "WHERE t.STATUS = 'Finalized' AND ms.TEST_ID = ? ";
        List<Object> params = new ArrayList<>();
        params.add(testId);
        sql = sql + filters("b.BRANCH_CODE", branchCode, "ms.BATCH_CODE", batchCode, params);
        sql = sql + "ORDER BY tr.ABSENT, tr.TOTAL_SCORE DESC, st.ROLL_NO";
        return query(sql, params, 9);
    }

    @Override
    public List<String[]> findFeeRows(String branchCode, String batchCode, LocalDate from, LocalDate to) {
        String sql = "SELECT st.ROLL_NO, st.NAME, (SELECT MIN(e.BATCH_CODE) FROM ENROLLMENT e WHERE e.ROLL_NO = st.ROLL_NO), "
                + "COUNT(*), SUM(v.TOTAL_AMOUNT), SUM(NVL(p.PAID, 0)), SUM(GREATEST(v.TOTAL_AMOUNT - NVL(p.PAID, 0), 0)), "
                + "SUM(CASE WHEN v.STATUS <> 'Paid' AND v.DUE_DATE < TRUNC(SYSDATE) THEN 1 ELSE 0 END) "
                + "FROM FEE_VOUCHER v JOIN STUDENT st ON st.ROLL_NO = v.ROLL_NO "
                + "LEFT JOIN (SELECT VOUCHER_NO, SUM(AMOUNT_APPLIED) AS PAID FROM PAYMENT_VOUCHER GROUP BY VOUCHER_NO) p "
                + "ON p.VOUCHER_NO = v.VOUCHER_NO WHERE v.BILLING_MONTH BETWEEN TRUNC(?, 'MM') AND ? ";
        List<Object> params = new ArrayList<>();
        params.add(toSqlDate(from));
        params.add(toSqlDate(to));
        if (branchCode != null) {
            sql = sql + "AND v.VOUCHER_NO LIKE ? ";
            params.add(branchCode + "-%");
        }
        if (batchCode != null) {
            sql = sql + "AND EXISTS (SELECT 1 FROM ENROLLMENT e WHERE e.ROLL_NO = st.ROLL_NO AND e.BATCH_CODE = ?) ";
            params.add(batchCode);
        }
        sql = sql + "GROUP BY st.ROLL_NO, st.NAME ORDER BY 3, 1";
        return query(sql, params, 8);
    }

    @Override
    public void logExport(String title, ExportFormat format, String username) {
        String sql = "INSERT INTO AUDIT_LOG (TABLE_NAME, RECORD_KEY, ACTION, OLD_VALUE, NEW_VALUE, CHANGED_BY, CHANGED_AT) "
                + "VALUES ('REPORT', ?, 'EXPORT', NULL, ?, ?, SYSTIMESTAMP)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title.length() > 60 ? title.substring(0, 60) : title);
            statement.setString(2, format.name());
            statement.setString(3, username);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    private String filters(String branchColumn, String branchCode, String batchColumn, String batchCode, List<Object> params) {
        String sql = "";
        if (branchCode != null) {
            sql = sql + "AND " + branchColumn + " = ? ";
            params.add(branchCode);
        }
        if (batchCode != null) {
            sql = sql + "AND " + batchColumn + " = ? ";
            params.add(batchCode);
        }
        return sql;
    }

    private List<String[]> query(String sql, List<Object> params, int columns) {
        List<String[]> rows = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String[] row = new String[columns];
                    for (int i = 0; i < columns; i++) {
                        row[i] = rs.getString(i + 1);
                    }
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return rows;
    }
}
