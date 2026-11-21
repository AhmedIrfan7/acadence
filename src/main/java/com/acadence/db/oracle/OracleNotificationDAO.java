package com.acadence.db.oracle;

import com.acadence.bl.model.Batch;
import com.acadence.bl.model.ContactLog;
import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.Notification;
import com.acadence.bl.model.NotificationStatus;
import com.acadence.bl.model.NotificationType;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestStatus;
import com.acadence.bl.model.VoucherStatus;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.NotificationDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class OracleNotificationDAO extends BaseDAO implements NotificationDAO {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private static final String COLUMNS = "SELECT n.NOTIFICATION_ID, n.TYPE AS NOTIFICATION_TYPE, n.MESSAGE, n.CREATED_AT, "
            + "n.STATUS AS NOTIFICATION_STATUS, n.FOLLOW_UP_DATE, n.ROLL_NO AS NOTIFICATION_ROLL, n.RECIPIENT_USERNAME, "
            + "st.ROLL_NO, st.NAME AS STUDENT_NAME, st.FATHER_NAME, st.DATE_OF_BIRTH, st.GENDER, st.ADDRESS, "
            + "st.PREVIOUS_QUALIFICATION, st.TARGET_TEST, st.B_FORM_OR_CNIC, g.GUARDIAN_ID, g.NAME AS GUARDIAN_NAME, "
            + "g.RELATIONSHIP, g.PHONE AS GUARDIAN_PHONE, g.CONSENT_GIVEN FROM NOTIFICATION n "
            + "LEFT JOIN STUDENT st ON st.ROLL_NO = n.ROLL_NO LEFT JOIN GUARDIAN g ON g.GUARDIAN_ID = st.GUARDIAN_ID ";

    private static final String OPEN_FOR_BRANCHES = "n.STATUS = 'Open' AND n.ROLL_NO IS NOT NULL "
            + "AND (n.FOLLOW_UP_DATE IS NULL OR n.FOLLOW_UP_DATE <= TRUNC(SYSDATE)) "
            + "AND EXISTS (SELECT 1 FROM ENROLLMENT e JOIN BATCH b ON b.BATCH_CODE = e.BATCH_CODE "
            + "WHERE e.ROLL_NO = n.ROLL_NO AND b.BRANCH_CODE IN ";

    private static final String URGENCY = "CASE n.TYPE WHEN 'Absence' THEN 1 WHEN 'FeeDue' THEN 2 WHEN 'NewResult' THEN 3 ELSE 4 END";

    @Override
    public void notifyTeachers(Batch batch) {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            for (StaffAccount teacher : batch.getTeachers()) {
                insertStaffNotice(connection, teacher.getUsername(), "You are assigned to batch " + batch.getBatchCode()
                        + " (" + batch.getName() + "), starting " + batch.getStartDate().format(DATE) + ".");
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    @Override
    public void notifyStaff(Test test) {
        List<String> codes = new ArrayList<>();
        for (Batch batch : test.getBatches()) {
            codes.add(batch.getBatchCode());
        }
        String heading = "Upcoming test: ";
        if (test.getStatus() == TestStatus.Cancelled) {
            heading = "Test cancelled: ";
        }
        notifyBatchTeachers(codes, heading + test.getTitle() + " on " + test.getTestDate().format(DATE)
                + " at " + test.getStartTime() + " (" + String.join(", ", codes) + ").");
    }

    @Override
    public void notifyBranchManager(MarksSheet sheet) {
        String sql = "SELECT a.USERNAME FROM STAFF_ACCOUNT a JOIN STAFF_BRANCH sb ON sb.USERNAME = a.USERNAME "
                + "JOIN BATCH b ON b.BRANCH_CODE = sb.BRANCH_CODE WHERE a.ROLE = 'BranchManager' AND a.STATUS = 'Active' "
                + "AND b.BATCH_CODE = ?";
        sendToQuery(sql, sheet.getBatch().getBatchCode(), "Marks submitted: " + sheet.getTest().getTitle() + " for "
                + sheet.getBatch().getBatchCode() + ". Ready to finalize.");
    }

    @Override
    public void notifyTeacher(MarksSheet sheet, String comment) {
        List<String> codes = new ArrayList<>();
        codes.add(sheet.getBatch().getBatchCode());
        notifyBatchTeachers(codes, "Marks returned: " + sheet.getTest().getTitle() + " (" + sheet.getBatch().getBatchCode()
                + "). " + comment);
    }

    @Override
    public void createAbsenceNotifications(List<Student> students) {
        List<String[]> rows = new ArrayList<>();
        for (Student student : students) {
            rows.add(new String[] {student.getRollNo(), "Absent from class on " + LocalDate.now().format(DATE)});
        }
        insertStudentNotices(NotificationType.Absence, rows);
    }

    @Override
    public void createResultNotifications(int testId) {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            String title = "";
            List<String> codes = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT t.TITLE, tb.BATCH_CODE FROM TEST t JOIN TEST_BATCH tb ON tb.TEST_ID = t.TEST_ID WHERE t.TEST_ID = ?")) {
                statement.setInt(1, testId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        title = rs.getString(1);
                        codes.add(rs.getString(2));
                    }
                }
            }
            String sql = "INSERT INTO NOTIFICATION (TYPE, ROLL_NO, MESSAGE, CREATED_AT, STATUS) "
                    + "SELECT 'NewResult', tr.ROLL_NO, ?, SYSTIMESTAMP, 'Open' FROM TEST_RESULT tr "
                    + "JOIN MARKS_SHEET ms ON ms.SHEET_ID = tr.SHEET_ID WHERE ms.TEST_ID = ? AND tr.ABSENT = 'N'";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, "Result of " + title + " is ready");
                statement.setInt(2, testId);
                statement.executeUpdate();
            }
            for (String username : findTeachers(connection, codes)) {
                insertStaffNotice(connection, username, "Result of " + title + " is finalized (" + String.join(", ", codes) + ").");
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    @Override
    public void createFeeDueNotifications(List<FeeVoucher> vouchers) {
        List<String[]> rows = new ArrayList<>();
        for (FeeVoucher voucher : vouchers) {
            rows.add(new String[] {voucher.getStudent().getRollNo(), "Fee voucher " + voucher.getVoucherNo() + " of Rs "
                    + voucher.getTotalAmount() + " is due on " + voucher.getDueDate().format(DATE)});
        }
        insertStudentNotices(NotificationType.FeeDue, rows);
    }

    @Override
    public void clearFeeDue(List<FeeVoucher> vouchers) {
        String sql = "UPDATE NOTIFICATION SET STATUS = 'Resolved' WHERE TYPE = 'FeeDue' AND STATUS = 'Open' "
                + "AND ROLL_NO = ? AND MESSAGE LIKE ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (FeeVoucher voucher : vouchers) {
                if (voucher.getStatus() == VoucherStatus.Paid) {
                    statement.setString(1, voucher.getStudent().getRollNo());
                    statement.setString(2, "%" + voucher.getVoucherNo() + "%");
                    statement.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public List<Notification> findOpen(List<String> branchCodes) {
        if (branchCodes.isEmpty()) {
            return new ArrayList<>();
        }
        String sql = COLUMNS + "WHERE " + OPEN_FOR_BRANCHES + "(" + placeholders(branchCodes) + ")) "
                + "ORDER BY " + URGENCY + ", n.CREATED_AT, n.NOTIFICATION_ID";
        return query(sql, new ArrayList<Object>(branchCodes));
    }

    @Override
    public Notification find(int notificationId) {
        List<Object> params = new ArrayList<>();
        params.add(notificationId);
        List<Notification> found = query(COLUMNS + "WHERE n.NOTIFICATION_ID = ?", params);
        if (found.isEmpty()) {
            return null;
        }
        return found.get(0);
    }

    @Override
    public void saveContactLog(ContactLog log) {
        String sql = "INSERT INTO CONTACT_LOG (GUARDIAN_ID, LOGGED_BY, CALLED_AT, REASON, OUTCOME, NOTES) VALUES (?, ?, ?, ?, ?, ?)";
        String update = "UPDATE NOTIFICATION SET STATUS = ?, FOLLOW_UP_DATE = ?, CONTACT_LOG_ID = ? WHERE NOTIFICATION_ID = ?";
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"LOG_ID"})) {
                statement.setInt(1, log.getGuardian().getGuardianId());
                statement.setString(2, log.getLoggedBy().getUsername());
                statement.setTimestamp(3, toTimestamp(log.getCalledAt()));
                statement.setString(4, log.getReason().name());
                statement.setString(5, log.getOutcome().name());
                statement.setString(6, log.getNotes());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    log.setLogId(keys.getInt(1));
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(update)) {
                for (Notification notification : log.getNotifications()) {
                    statement.setString(1, notification.getStatus().name());
                    statement.setDate(2, toSqlDate(notification.getFollowUpDate()));
                    statement.setInt(3, log.getLogId());
                    statement.setInt(4, notification.getNotificationId());
                    statement.executeUpdate();
                }
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            log.setLogId(0);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    @Override
    public Notification findNextOpen(List<String> branchCodes) {
        List<Notification> open = findOpen(branchCodes);
        if (open.isEmpty()) {
            return null;
        }
        return open.get(0);
    }

    @Override
    public int countOpen(String username, List<String> branchCodes) {
        String sql = "SELECT COUNT(*) FROM NOTIFICATION n WHERE (n.STATUS = 'Open' AND n.RECIPIENT_USERNAME = ?)";
        if (!branchCodes.isEmpty()) {
            sql = sql + " OR (" + OPEN_FOR_BRANCHES + "(" + placeholders(branchCodes) + ")))";
        }
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            for (int i = 0; i < branchCodes.size(); i++) {
                statement.setString(i + 2, branchCodes.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    private void notifyBatchTeachers(List<String> batchCodes, String message) {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            for (String username : findTeachers(connection, batchCodes)) {
                insertStaffNotice(connection, username, message);
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    private void sendToQuery(String sql, String parameter, String message) {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            List<String> usernames = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, parameter);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        usernames.add(rs.getString(1));
                    }
                }
            }
            for (String username : usernames) {
                insertStaffNotice(connection, username, message);
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    private List<String> findTeachers(Connection connection, List<String> batchCodes) throws SQLException {
        List<String> usernames = new ArrayList<>();
        if (batchCodes.isEmpty()) {
            return usernames;
        }
        String sql = "SELECT DISTINCT TEACHER_USERNAME FROM TIMETABLE_SLOT WHERE BATCH_CODE IN (" + placeholders(batchCodes) + ")";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < batchCodes.size(); i++) {
                statement.setString(i + 1, batchCodes.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    usernames.add(rs.getString(1));
                }
            }
        }
        return usernames;
    }

    private void insertStaffNotice(Connection connection, String username, String message) throws SQLException {
        String sql = "INSERT INTO NOTIFICATION (TYPE, RECIPIENT_USERNAME, MESSAGE, CREATED_AT, STATUS) "
                + "VALUES ('StaffNotice', ?, ?, SYSTIMESTAMP, 'Open')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, message);
            statement.executeUpdate();
        }
    }

    private void insertStudentNotices(NotificationType type, List<String[]> rows) {
        String sql = "INSERT INTO NOTIFICATION (TYPE, ROLL_NO, MESSAGE, CREATED_AT, STATUS) VALUES (?, ?, ?, SYSTIMESTAMP, 'Open')";
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (String[] row : rows) {
                    statement.setString(1, type.name());
                    statement.setString(2, row[0]);
                    statement.setString(3, row[1]);
                    statement.executeUpdate();
                }
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    private List<Notification> query(String sql, List<Object> params) {
        List<Notification> notifications = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Notification notification = new Notification();
                    notification.setNotificationId(rs.getInt("NOTIFICATION_ID"));
                    notification.setType(NotificationType.valueOf(rs.getString("NOTIFICATION_TYPE")));
                    notification.setMessage(rs.getString("MESSAGE"));
                    notification.setCreatedAt(toLocalDateTime(rs.getTimestamp("CREATED_AT")));
                    notification.setStatus(NotificationStatus.valueOf(rs.getString("NOTIFICATION_STATUS")));
                    notification.setFollowUpDate(toLocalDate(rs.getDate("FOLLOW_UP_DATE")));
                    if (rs.getString("NOTIFICATION_ROLL") != null) {
                        notification.setStudent(OracleStudentDAO.readStudent(rs));
                    }
                    if (rs.getString("RECIPIENT_USERNAME") != null) {
                        StaffAccount recipient = new StaffAccount();
                        recipient.setUsername(rs.getString("RECIPIENT_USERNAME"));
                        notification.setRecipient(recipient);
                    }
                    notifications.add(notification);
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return notifications;
    }
}
