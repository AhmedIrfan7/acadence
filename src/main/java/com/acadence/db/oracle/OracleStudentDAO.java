package com.acadence.db.oracle;

import com.acadence.bl.model.Batch;
import com.acadence.bl.model.Enrollment;
import com.acadence.bl.model.EnrollmentStatus;
import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.Gender;
import com.acadence.bl.model.Guardian;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.VoucherLineItem;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.StudentDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class OracleStudentDAO extends BaseDAO implements StudentDAO {

    private static final String STUDENT_COLUMNS = "SELECT st.ROLL_NO, st.NAME AS STUDENT_NAME, st.FATHER_NAME, st.DATE_OF_BIRTH, "
            + "st.GENDER, st.ADDRESS, st.PREVIOUS_QUALIFICATION, st.TARGET_TEST, st.B_FORM_OR_CNIC, g.GUARDIAN_ID, "
            + "g.NAME AS GUARDIAN_NAME, g.RELATIONSHIP, g.PHONE AS GUARDIAN_PHONE, g.CONSENT_GIVEN "
            + "FROM STUDENT st JOIN GUARDIAN g ON g.GUARDIAN_ID = st.GUARDIAN_ID ";

    @Override
    public Guardian findGuardianByPhone(String phone) {
        String sql = "SELECT GUARDIAN_ID, NAME AS GUARDIAN_NAME, RELATIONSHIP, PHONE AS GUARDIAN_PHONE, CONSENT_GIVEN "
                + "FROM GUARDIAN WHERE PHONE = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, phone);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return readGuardian(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public List<Student> findPossibleDuplicates(Student student) {
        List<Object> params = new ArrayList<>();
        params.add(student.getName().trim());
        params.add(student.getFatherName().trim());
        String where = "WHERE (UPPER(st.NAME) = UPPER(?) AND UPPER(st.FATHER_NAME) = UPPER(?))";
        if (student.getBFormOrCnic() != null) {
            where = where + " OR st.B_FORM_OR_CNIC = ?";
            params.add(student.getBFormOrCnic());
        }
        return queryStudents(where + " ORDER BY st.ROLL_NO", params);
    }

    @Override
    public String register(Student student, Enrollment enrollment, FeeVoucher voucher) {
        Guardian guardian = student.getGuardian();
        boolean newStudent = student.getRollNo() == null;
        boolean newGuardian = guardian.getGuardianId() == 0;
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            String branchCode = enrollment.getBatch().getBranch().getBranchCode();
            if (guardian.getGuardianId() == 0) {
                String sql = "INSERT INTO GUARDIAN (NAME, RELATIONSHIP, PHONE, CONSENT_GIVEN) VALUES (?, ?, ?, ?)";
                try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"GUARDIAN_ID"})) {
                    statement.setString(1, guardian.getName());
                    statement.setString(2, guardian.getRelationship());
                    statement.setString(3, guardian.getPhone());
                    statement.setString(4, yesNo(guardian.isConsentGiven()));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        keys.next();
                        guardian.setGuardianId(keys.getInt(1));
                    }
                }
            }
            if (student.getRollNo() == null) {
                String rollNo = branchCode + "-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yy")) + "-"
                        + String.format("%05d", nextValue(connection, "ROLL_NO_SEQ"));
                String sql = "INSERT INTO STUDENT (ROLL_NO, GUARDIAN_ID, NAME, FATHER_NAME, DATE_OF_BIRTH, GENDER, ADDRESS, "
                        + "PREVIOUS_QUALIFICATION, TARGET_TEST, B_FORM_OR_CNIC) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, rollNo);
                    statement.setInt(2, guardian.getGuardianId());
                    statement.setString(3, student.getName());
                    statement.setString(4, student.getFatherName());
                    statement.setDate(5, toSqlDate(student.getDateOfBirth()));
                    statement.setString(6, student.getGender().name());
                    statement.setString(7, student.getAddress());
                    statement.setString(8, student.getPreviousQualification());
                    statement.setString(9, student.getTargetTest());
                    statement.setString(10, student.getBFormOrCnic());
                    statement.executeUpdate();
                }
                student.setRollNo(rollNo);
            }
            String sql = "INSERT INTO ENROLLMENT (ROLL_NO, BATCH_CODE, ENROLLED_ON, STATUS, DISCOUNT_PERCENT) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"ENROLLMENT_ID"})) {
                statement.setString(1, student.getRollNo());
                statement.setString(2, enrollment.getBatch().getBatchCode());
                statement.setDate(3, toSqlDate(enrollment.getEnrolledOn()));
                statement.setString(4, enrollment.getStatus().name());
                statement.setDouble(5, enrollment.getDiscountPercent());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    enrollment.setEnrollmentId(keys.getInt(1));
                }
            }
            insertVoucher(connection, voucher, branchCode);
            connection.commit();
            return student.getRollNo();
        } catch (SQLException e) {
            rollback(connection);
            if (newStudent) {
                student.setRollNo(null);
            }
            if (newGuardian) {
                guardian.setGuardianId(0);
            }
            enrollment.setEnrollmentId(0);
            voucher.setVoucherNo(null);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    @Override
    public List<Student> findRoster(String batchCode) {
        List<Object> params = new ArrayList<>();
        params.add(batchCode);
        return queryStudents("WHERE EXISTS (SELECT 1 FROM ENROLLMENT e WHERE e.ROLL_NO = st.ROLL_NO AND e.BATCH_CODE = ? "
                + "AND e.STATUS = 'Active') ORDER BY st.ROLL_NO", params);
    }

    @Override
    public List<Student> search(String text, List<String> branchCodes) {
        if (branchCodes.isEmpty()) {
            return new ArrayList<>();
        }
        String value = text.trim().toUpperCase();
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.startsWith("92")) {
            digits = digits.substring(2);
        } else if (digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        List<Object> params = new ArrayList<>();
        params.add("%" + value + "%");
        params.add("%" + value + "%");
        params.add("%" + value + "%");
        String where = "WHERE (UPPER(st.ROLL_NO) LIKE ? OR UPPER(st.NAME) LIKE ? OR UPPER(st.FATHER_NAME) LIKE ?";
        if (digits.length() >= 4) {
            where = where + " OR g.PHONE LIKE ?";
            params.add("%" + digits + "%");
        }
        where = where + ") AND EXISTS (SELECT 1 FROM ENROLLMENT e JOIN BATCH b ON b.BATCH_CODE = e.BATCH_CODE "
                + "WHERE e.ROLL_NO = st.ROLL_NO AND b.BRANCH_CODE IN (" + placeholders(branchCodes) + ")) "
                + "AND ROWNUM <= 51 ORDER BY st.ROLL_NO";
        params.addAll(branchCodes);
        return queryStudents(where, params);
    }

    @Override
    public Student find(String rollNo) {
        List<Object> params = new ArrayList<>();
        params.add(rollNo.trim().toUpperCase());
        List<Student> found = queryStudents("WHERE st.ROLL_NO = ?", params);
        if (found.isEmpty()) {
            return null;
        }
        return found.get(0);
    }

    @Override
    public List<Student> findStudentsDue(LocalDate month, List<String> batchCodes) {
        if (batchCodes.isEmpty()) {
            return new ArrayList<>();
        }
        List<Object> params = new ArrayList<>(batchCodes);
        params.add(toSqlDate(month.withDayOfMonth(1)));
        String where = "WHERE EXISTS (SELECT 1 FROM ENROLLMENT e WHERE e.ROLL_NO = st.ROLL_NO AND e.STATUS = 'Active' "
                + "AND e.BATCH_CODE IN (" + placeholders(batchCodes) + ")) "
                + "AND NOT EXISTS (SELECT 1 FROM FEE_VOUCHER v WHERE v.ROLL_NO = st.ROLL_NO AND v.BILLING_MONTH = ?) "
                + "ORDER BY st.ROLL_NO";
        return queryStudents(where, params);
    }

    @Override
    public String getStudentSummary(String rollNo) {
        Student student = find(rollNo);
        if (student == null) {
            return "Student " + rollNo + " was not found.";
        }
        StringBuilder text = new StringBuilder();
        Enrollment enrollment = student.getActiveEnrollment();
        String relation = "son of ";
        if (student.getGender() == Gender.Female) {
            relation = "daughter of ";
        }
        text.append(student.getName()).append(" (").append(student.getRollNo()).append("), ").append(relation)
                .append(student.getFatherName()).append("\n");
        if (enrollment != null) {
            text.append("Batch: ").append(enrollment.getBatch().getBatchCode()).append(" (").append(enrollment.getStatus())
                    .append(")\n");
        }
        try (Connection connection = getConnection()) {
            String attendance = "SELECT COUNT(*), SUM(CASE WHEN r.STATUS IN ('Present', 'Late') THEN 1 ELSE 0 END), "
                    + "SUM(CASE WHEN r.STATUS = 'Absent' THEN 1 ELSE 0 END), SUM(CASE WHEN r.STATUS = 'Leave' THEN 1 ELSE 0 END) "
                    + "FROM ATTENDANCE_RECORD r JOIN CLASS_SESSION c ON c.SESSION_ID = r.SESSION_ID "
                    + "WHERE r.ROLL_NO = ? AND c.SESSION_DATE >= TRUNC(SYSDATE) - 30";
            try (PreparedStatement statement = connection.prepareStatement(attendance)) {
                statement.setString(1, student.getRollNo());
                try (ResultSet rs = statement.executeQuery()) {
                    rs.next();
                    int held = rs.getInt(1) - rs.getInt(4);
                    String percent = "-";
                    if (held > 0) {
                        percent = Math.round(rs.getInt(2) * 1000.0 / held) / 10.0 + "%";
                    }
                    text.append("Attendance (last 30 days): ").append(percent).append(", absent ").append(rs.getInt(3))
                            .append(" times\n");
                }
            }
            String result = "SELECT * FROM (SELECT t.TITLE, t.TEST_DATE, tr.TOTAL_SCORE, tr.ABSENT, "
                    + "(SELECT r.RANK FROM RANKING r WHERE r.RESULT_ID = tr.RESULT_ID AND r.SCOPE = 'Batch') AS BATCH_RANK "
                    + "FROM TEST_RESULT tr JOIN MARKS_SHEET ms ON ms.SHEET_ID = tr.SHEET_ID JOIN TEST t ON t.TEST_ID = ms.TEST_ID "
                    + "WHERE tr.ROLL_NO = ? AND t.STATUS = 'Finalized' ORDER BY t.TEST_DATE DESC) WHERE ROWNUM = 1";
            try (PreparedStatement statement = connection.prepareStatement(result)) {
                statement.setString(1, student.getRollNo());
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        text.append("Latest result: ").append(rs.getString("TITLE")).append(" - ");
                        if ("Y".equals(rs.getString("ABSENT"))) {
                            text.append("Absent\n");
                        } else {
                            text.append(rs.getDouble("TOTAL_SCORE")).append(" marks, batch rank ").append(rs.getInt("BATCH_RANK"))
                                    .append("\n");
                        }
                    } else {
                        text.append("Latest result: none\n");
                    }
                }
            }
            String dues = "SELECT COUNT(*), NVL(SUM(v.TOTAL_AMOUNT - NVL((SELECT SUM(pv.AMOUNT_APPLIED) FROM PAYMENT_VOUCHER pv "
                    + "WHERE pv.VOUCHER_NO = v.VOUCHER_NO), 0)), 0) FROM FEE_VOUCHER v WHERE v.ROLL_NO = ? AND v.STATUS <> 'Paid'";
            try (PreparedStatement statement = connection.prepareStatement(dues)) {
                statement.setString(1, student.getRollNo());
                try (ResultSet rs = statement.executeQuery()) {
                    rs.next();
                    text.append("Dues: Rs ").append(rs.getInt(2)).append(" on ").append(rs.getInt(1)).append(" voucher(s)\n");
                }
            }
            String history = "SELECT * FROM (SELECT l.CALLED_AT, l.REASON, l.OUTCOME, l.NOTES, l.LOGGED_BY FROM CONTACT_LOG l "
                    + "WHERE l.GUARDIAN_ID = ? ORDER BY l.CALLED_AT DESC) WHERE ROWNUM <= 3";
            try (PreparedStatement statement = connection.prepareStatement(history)) {
                statement.setInt(1, student.getGuardian().getGuardianId());
                try (ResultSet rs = statement.executeQuery()) {
                    text.append("Contact history:");
                    boolean any = false;
                    while (rs.next()) {
                        any = true;
                        text.append("\n  ").append(rs.getTimestamp("CALLED_AT").toLocalDateTime().toLocalDate()).append(" ")
                                .append(rs.getString("REASON")).append(", ").append(rs.getString("OUTCOME")).append(": ")
                                .append(rs.getString("NOTES")).append(" (").append(rs.getString("LOGGED_BY")).append(")");
                    }
                    if (!any) {
                        text.append(" none");
                    }
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        text.append("\nGuardian: ").append(student.getGuardian().getName()).append(" (")
                .append(student.getGuardian().getRelationship()).append(")");
        return text.toString();
    }

    @Override
    public void updateEnrollment(Enrollment enrollment) {
        String sql = "UPDATE ENROLLMENT SET STATUS = ?, DISCOUNT_PERCENT = ? WHERE ENROLLMENT_ID = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, enrollment.getStatus().name());
            statement.setDouble(2, enrollment.getDiscountPercent());
            statement.setInt(3, enrollment.getEnrollmentId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    static void insertVoucher(Connection connection, FeeVoucher voucher, String branchCode) throws SQLException {
        String voucherNo = branchCode + "-" + voucher.getBillingMonth().format(DateTimeFormatter.ofPattern("yyyyMM")) + "-"
                + String.format("%04d", nextValue(connection, "VOUCHER_NO_SEQ"));
        String sql = "INSERT INTO FEE_VOUCHER (VOUCHER_NO, ROLL_NO, BILLING_MONTH, ISSUE_DATE, DUE_DATE, TOTAL_AMOUNT, STATUS) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, voucherNo);
            statement.setString(2, voucher.getStudent().getRollNo());
            statement.setDate(3, java.sql.Date.valueOf(voucher.getBillingMonth()));
            statement.setDate(4, java.sql.Date.valueOf(voucher.getIssueDate()));
            statement.setDate(5, java.sql.Date.valueOf(voucher.getDueDate()));
            statement.setInt(6, voucher.getTotalAmount());
            statement.setString(7, voucher.getStatus().name());
            statement.executeUpdate();
        }
        String lineSql = "INSERT INTO VOUCHER_LINE_ITEM (VOUCHER_NO, DESCRIPTION, AMOUNT) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(lineSql)) {
            for (VoucherLineItem item : voucher.getLineItems()) {
                statement.setString(1, voucherNo);
                statement.setString(2, item.getDescription());
                statement.setInt(3, item.getAmount());
                statement.executeUpdate();
            }
        }
        voucher.setVoucherNo(voucherNo);
    }

    static int nextValue(Connection connection, String sequence) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT " + sequence + ".NEXTVAL FROM DUAL");
             ResultSet rs = statement.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private List<Student> queryStudents(String where, List<Object> params) {
        List<Student> students = new ArrayList<>();
        try (Connection connection = getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(STUDENT_COLUMNS + where)) {
                for (int i = 0; i < params.size(); i++) {
                    statement.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        students.add(readStudent(rs));
                    }
                }
            }
            for (Student student : students) {
                loadEnrollments(connection, student);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return students;
    }

    static void loadEnrollments(Connection connection, Student student) throws SQLException {
        String sql = "SELECT ENROLLMENT_ID, BATCH_CODE, ENROLLED_ON, STATUS, DISCOUNT_PERCENT FROM ENROLLMENT "
                + "WHERE ROLL_NO = ? ORDER BY ENROLLED_ON, ENROLLMENT_ID";
        List<Enrollment> enrollments = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, student.getRollNo());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Enrollment enrollment = new Enrollment();
                    enrollment.setEnrollmentId(rs.getInt("ENROLLMENT_ID"));
                    enrollment.setEnrolledOn(rs.getDate("ENROLLED_ON").toLocalDate());
                    enrollment.setStatus(EnrollmentStatus.valueOf(rs.getString("STATUS")));
                    enrollment.setDiscountPercent(rs.getDouble("DISCOUNT_PERCENT"));
                    Batch batch = new Batch();
                    batch.setBatchCode(rs.getString("BATCH_CODE"));
                    enrollment.setBatch(batch);
                    enrollments.add(enrollment);
                }
            }
        }
        for (Enrollment enrollment : enrollments) {
            enrollment.setBatch(OracleBatchDAO.findLightBatch(connection, enrollment.getBatch().getBatchCode()));
        }
        student.setEnrollments(enrollments);
    }

    static Student readStudent(ResultSet rs) throws SQLException {
        Student student = new Student();
        student.setRollNo(rs.getString("ROLL_NO"));
        student.setName(rs.getString("STUDENT_NAME"));
        student.setFatherName(rs.getString("FATHER_NAME"));
        student.setDateOfBirth(rs.getDate("DATE_OF_BIRTH").toLocalDate());
        student.setGender(Gender.valueOf(rs.getString("GENDER")));
        student.setAddress(rs.getString("ADDRESS"));
        student.setPreviousQualification(rs.getString("PREVIOUS_QUALIFICATION"));
        student.setTargetTest(rs.getString("TARGET_TEST"));
        student.setBFormOrCnic(rs.getString("B_FORM_OR_CNIC"));
        student.setGuardian(readGuardian(rs));
        return student;
    }

    static Guardian readGuardian(ResultSet rs) throws SQLException {
        Guardian guardian = new Guardian();
        guardian.setGuardianId(rs.getInt("GUARDIAN_ID"));
        guardian.setName(rs.getString("GUARDIAN_NAME"));
        guardian.setRelationship(rs.getString("RELATIONSHIP"));
        guardian.setPhone(rs.getString("GUARDIAN_PHONE"));
        guardian.setConsentGiven("Y".equals(rs.getString("CONSENT_GIVEN")));
        return guardian;
    }
}
