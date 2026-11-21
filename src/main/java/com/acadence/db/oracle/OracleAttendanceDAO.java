package com.acadence.db.oracle;

import com.acadence.bl.model.AttendanceRecord;
import com.acadence.bl.model.AttendanceStatus;
import com.acadence.bl.model.ClassSession;
import com.acadence.bl.model.Student;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.AttendanceDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OracleAttendanceDAO extends BaseDAO implements AttendanceDAO {

    @Override
    public void saveSession(ClassSession session) {
        String sessionSql = "UPDATE CLASS_SESSION SET STATUS = ? WHERE SESSION_ID = ?";
        String insertSql = "INSERT INTO ATTENDANCE_RECORD (SESSION_ID, ROLL_NO, STATUS, MARKED_AT, MARKED_BY) "
                + "VALUES (?, ?, ?, SYSTIMESTAMP, NVL(SYS_CONTEXT('USERENV', 'CLIENT_IDENTIFIER'), USER))";
        String updateSql = "UPDATE ATTENDANCE_RECORD SET STATUS = ?, MARKED_AT = SYSTIMESTAMP, "
                + "MARKED_BY = NVL(SYS_CONTEXT('USERENV', 'CLIENT_IDENTIFIER'), USER) WHERE RECORD_ID = ? AND STATUS <> ?";
        List<AttendanceRecord> inserted = new ArrayList<>();
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sessionSql)) {
                statement.setString(1, session.getStatus().name());
                statement.setInt(2, session.getSessionId());
                statement.executeUpdate();
            }
            for (AttendanceRecord record : session.getRecords()) {
                if (record.getRecordId() == 0) {
                    try (PreparedStatement statement = connection.prepareStatement(insertSql, new String[] {"RECORD_ID"})) {
                        statement.setInt(1, session.getSessionId());
                        statement.setString(2, record.getStudent().getRollNo());
                        statement.setString(3, record.getStatus().name());
                        statement.executeUpdate();
                        try (ResultSet keys = statement.getGeneratedKeys()) {
                            keys.next();
                            record.setRecordId(keys.getInt(1));
                            inserted.add(record);
                        }
                    }
                } else {
                    try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                        statement.setString(1, record.getStatus().name());
                        statement.setInt(2, record.getRecordId());
                        statement.setString(3, record.getStatus().name());
                        statement.executeUpdate();
                    }
                }
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            for (AttendanceRecord record : inserted) {
                record.setRecordId(0);
            }
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    @Override
    public List<AttendanceRecord> findRecords(String rollNo, LocalDate from, LocalDate to) {
        String sql = "SELECT r.RECORD_ID, r.STATUS, r.MARKED_AT, r.MARKED_BY FROM ATTENDANCE_RECORD r "
                + "JOIN CLASS_SESSION c ON c.SESSION_ID = r.SESSION_ID "
                + "WHERE r.ROLL_NO = ? AND c.STATUS = 'Held' AND c.SESSION_DATE BETWEEN ? AND ? ORDER BY c.SESSION_DATE";
        List<AttendanceRecord> records = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, rollNo);
            statement.setDate(2, toSqlDate(from));
            statement.setDate(3, toSqlDate(to));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    AttendanceRecord record = new AttendanceRecord();
                    record.setRecordId(rs.getInt("RECORD_ID"));
                    record.setStatus(AttendanceStatus.valueOf(rs.getString("STATUS")));
                    record.setMarkedAt(toLocalDateTime(rs.getTimestamp("MARKED_AT")));
                    record.setMarkedBy(rs.getString("MARKED_BY"));
                    Student student = new Student();
                    student.setRollNo(rollNo);
                    record.setStudent(student);
                    records.add(record);
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return records;
    }
}
