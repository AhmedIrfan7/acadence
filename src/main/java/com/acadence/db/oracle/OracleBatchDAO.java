package com.acadence.db.oracle;

import com.acadence.bl.model.AttendanceRecord;
import com.acadence.bl.model.AttendanceStatus;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.BatchStatus;
import com.acadence.bl.model.BatchType;
import com.acadence.bl.model.ClassSession;
import com.acadence.bl.model.Course;
import com.acadence.bl.model.FeePlanType;
import com.acadence.bl.model.Role;
import com.acadence.bl.model.SessionStatus;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.Subject;
import com.acadence.bl.model.TimetableSlot;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.BatchDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class OracleBatchDAO extends BaseDAO implements BatchDAO {

    private static final String BATCH_COLUMNS = "SELECT b.BATCH_CODE, b.NAME AS BATCH_NAME, b.TYPE, b.START_DATE, "
            + "b.END_DATE, b.CAPACITY, b.FEE_PLAN, b.ADMISSION_FEE, b.MONTHLY_FEE, b.STATUS AS BATCH_STATUS, "
            + "b.COURSE_CODE, (SELECT COUNT(*) FROM ENROLLMENT e WHERE e.BATCH_CODE = b.BATCH_CODE "
            + "AND e.STATUS = 'Active') AS ACTIVE_STUDENTS, br.BRANCH_CODE, br.NAME, br.CITY, br.ADDRESS, br.PHONE, "
            + "br.OPENING_DATE, br.STATUS, br.CREATED_BY, br.CREATED_AT "
            + "FROM BATCH b JOIN BRANCH br ON br.BRANCH_CODE = b.BRANCH_CODE ";

    private static final String SLOT_COLUMNS = "SELECT ts.SLOT_ID, ts.BATCH_CODE AS SLOT_BATCH, ts.DAY, ts.START_TIME AS SLOT_START, "
            + "ts.END_TIME, ts.ROOM, s.SUBJECT_ID, s.NAME AS SUBJECT_NAME, a.USERNAME, a.FULL_NAME, a.ROLE "
            + "FROM TIMETABLE_SLOT ts JOIN SUBJECT s ON s.SUBJECT_ID = ts.SUBJECT_ID "
            + "JOIN STAFF_ACCOUNT a ON a.USERNAME = ts.TEACHER_USERNAME ";

    private static final String ACTIVE_SLOT = "(NOT EXISTS (SELECT 1 FROM CLASS_SESSION c WHERE c.SLOT_ID = ts.SLOT_ID) "
            + "OR EXISTS (SELECT 1 FROM CLASS_SESSION c WHERE c.SLOT_ID = ts.SLOT_ID AND c.SESSION_DATE >= TRUNC(SYSDATE))) ";

    private static final String DAY_ORDER = "CASE ts.DAY WHEN 'MONDAY' THEN 1 WHEN 'TUESDAY' THEN 2 WHEN 'WEDNESDAY' THEN 3 "
            + "WHEN 'THURSDAY' THEN 4 WHEN 'FRIDAY' THEN 5 WHEN 'SATURDAY' THEN 6 ELSE 7 END";

    private static final String MANAGER_OF_BRANCH = "EXISTS (SELECT 1 FROM STAFF_ACCOUNT m JOIN STAFF_BRANCH sb "
            + "ON sb.USERNAME = m.USERNAME WHERE m.USERNAME = ? AND m.ROLE IN ('BranchManager', 'Administrator') "
            + "AND sb.BRANCH_CODE = b.BRANCH_CODE)";

    @Override
    public Batch find(String batchCode) {
        List<Object> params = new ArrayList<>();
        params.add(batchCode);
        List<Batch> found = queryBatches("WHERE b.BATCH_CODE = ?", params, true);
        if (found.isEmpty()) {
            return null;
        }
        return found.get(0);
    }

    @Override
    public List<Batch> findByCodes(List<String> batchCodes) {
        if (batchCodes.isEmpty()) {
            return new ArrayList<>();
        }
        return queryBatches("WHERE b.BATCH_CODE IN (" + placeholders(batchCodes) + ") ORDER BY b.BATCH_CODE",
                new ArrayList<Object>(batchCodes), true);
    }

    @Override
    public List<Batch> findOpenBatches(String branchCode, String targetTest) {
        List<Object> params = new ArrayList<>();
        params.add(branchCode);
        String where = "WHERE b.STATUS = 'OpenForEnrollment' AND b.BRANCH_CODE = ? ";
        if (targetTest != null) {
            where = where + "AND EXISTS (SELECT 1 FROM COURSE c WHERE c.CODE = b.COURSE_CODE AND c.TARGET_TEST = ?) ";
            params.add(targetTest);
        }
        return queryBatches(where + "ORDER BY b.BATCH_CODE", params, false);
    }

    @Override
    public List<Batch> findBatchesOfTeacher(String username) {
        List<Object> params = new ArrayList<>();
        params.add(username);
        params.add(username);
        String where = "WHERE b.STATUS <> 'Closed' AND (EXISTS (SELECT 1 FROM TIMETABLE_SLOT t WHERE t.BATCH_CODE = b.BATCH_CODE "
                + "AND t.TEACHER_USERNAME = ?) OR " + MANAGER_OF_BRANCH + ") ORDER BY b.BATCH_CODE";
        return queryBatches(where, params, true);
    }

    @Override
    public List<TimetableSlot> findClashCandidates(DayOfWeek day, StaffAccount teacher, String room, String branchCode) {
        String sql = SLOT_COLUMNS + "JOIN BATCH b ON b.BATCH_CODE = ts.BATCH_CODE WHERE ts.DAY = ? AND b.STATUS <> 'Closed' "
                + "AND (ts.TEACHER_USERNAME = ? OR (UPPER(ts.ROOM) = UPPER(?) AND b.BRANCH_CODE = ?)) AND " + ACTIVE_SLOT;
        List<TimetableSlot> slots = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, day.name());
            statement.setString(2, teacher.getUsername());
            statement.setString(3, room);
            statement.setString(4, branchCode);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    slots.add(readSlot(rs));
                }
            }
            for (TimetableSlot slot : slots) {
                slot.setBatch(findLightBatch(connection, slot.getBatch().getBatchCode()));
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return slots;
    }

    @Override
    public boolean isNameUsed(String branchCode, String name) {
        String sql = "SELECT COUNT(*) FROM BATCH WHERE BRANCH_CODE = ? AND UPPER(NAME) = UPPER(?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, branchCode);
            statement.setString(2, name.trim());
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public List<ClassSession> findTodaySessions(String username, LocalDate date) {
        String sql = "SELECT c.SESSION_ID, c.SESSION_DATE, c.START_TIME, c.STATUS, ts.SLOT_ID, ts.BATCH_CODE AS SLOT_BATCH, "
                + "ts.DAY, ts.START_TIME AS SLOT_START, ts.END_TIME, ts.ROOM, s.SUBJECT_ID, s.NAME AS SUBJECT_NAME, "
                + "a.USERNAME, a.FULL_NAME, a.ROLE FROM CLASS_SESSION c "
                + "JOIN TIMETABLE_SLOT ts ON ts.SLOT_ID = c.SLOT_ID JOIN SUBJECT s ON s.SUBJECT_ID = ts.SUBJECT_ID "
                + "JOIN STAFF_ACCOUNT a ON a.USERNAME = ts.TEACHER_USERNAME JOIN BATCH b ON b.BATCH_CODE = ts.BATCH_CODE "
                + "WHERE c.SESSION_DATE = ? AND (ts.TEACHER_USERNAME = ? OR " + MANAGER_OF_BRANCH + ") "
                + "ORDER BY c.START_TIME, ts.BATCH_CODE";
        List<ClassSession> sessions = new ArrayList<>();
        try (Connection connection = getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setDate(1, toSqlDate(date));
                statement.setString(2, username);
                statement.setString(3, username);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        sessions.add(readSession(rs));
                    }
                }
            }
            for (ClassSession session : sessions) {
                TimetableSlot slot = session.getSlot();
                slot.setBatch(findLightBatch(connection, slot.getBatch().getBatchCode()));
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return sessions;
    }

    @Override
    public ClassSession findSession(int sessionId) {
        String sql = "SELECT c.SESSION_ID, c.SESSION_DATE, c.START_TIME, c.STATUS, ts.SLOT_ID, ts.BATCH_CODE AS SLOT_BATCH, "
                + "ts.DAY, ts.START_TIME AS SLOT_START, ts.END_TIME, ts.ROOM, s.SUBJECT_ID, s.NAME AS SUBJECT_NAME, "
                + "a.USERNAME, a.FULL_NAME, a.ROLE FROM CLASS_SESSION c "
                + "JOIN TIMETABLE_SLOT ts ON ts.SLOT_ID = c.SLOT_ID JOIN SUBJECT s ON s.SUBJECT_ID = ts.SUBJECT_ID "
                + "JOIN STAFF_ACCOUNT a ON a.USERNAME = ts.TEACHER_USERNAME WHERE c.SESSION_ID = ?";
        String recordSql = "SELECT r.RECORD_ID, r.STATUS, r.MARKED_AT, r.MARKED_BY, st.ROLL_NO, st.NAME, st.FATHER_NAME "
                + "FROM ATTENDANCE_RECORD r JOIN STUDENT st ON st.ROLL_NO = r.ROLL_NO WHERE r.SESSION_ID = ? ORDER BY st.ROLL_NO";
        try (Connection connection = getConnection()) {
            ClassSession session = null;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, sessionId);
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        session = readSession(rs);
                    }
                }
            }
            if (session == null) {
                return null;
            }
            session.getSlot().setBatch(findLightBatch(connection, session.getSlot().getBatch().getBatchCode()));
            try (PreparedStatement statement = connection.prepareStatement(recordSql)) {
                statement.setInt(1, sessionId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        Student student = new Student();
                        student.setRollNo(rs.getString("ROLL_NO"));
                        student.setName(rs.getString("NAME"));
                        student.setFatherName(rs.getString("FATHER_NAME"));
                        AttendanceRecord record = session.createRecord(student, AttendanceStatus.valueOf(rs.getString("STATUS")));
                        record.setRecordId(rs.getInt("RECORD_ID"));
                        record.setMarkedAt(toLocalDateTime(rs.getTimestamp("MARKED_AT")));
                        record.setMarkedBy(rs.getString("MARKED_BY"));
                    }
                }
            }
            return session;
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public void save(Batch batch) {
        String sql = "INSERT INTO BATCH (BATCH_CODE, BRANCH_CODE, COURSE_CODE, NAME, TYPE, START_DATE, END_DATE, CAPACITY, "
                + "FEE_PLAN, ADMISSION_FEE, MONTHLY_FEE, STATUS) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, batch.getBatchCode());
                statement.setString(2, batch.getBranch().getBranchCode());
                statement.setString(3, batch.getCourse().getCode());
                statement.setString(4, batch.getName());
                statement.setString(5, batch.getType().name());
                statement.setDate(6, toSqlDate(batch.getStartDate()));
                statement.setDate(7, toSqlDate(batch.getEndDate()));
                statement.setInt(8, batch.getCapacity());
                statement.setString(9, batch.getFeePlan().name());
                statement.setInt(10, batch.getAdmissionFee());
                statement.setInt(11, batch.getMonthlyFee());
                statement.setString(12, batch.getStatus().name());
                statement.executeUpdate();
            }
            for (TimetableSlot slot : batch.getSlots()) {
                insertSlot(connection, batch, slot);
                insertSessions(connection, slot, null);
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
    public void update(Batch batch) {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            String sql = "UPDATE BATCH SET NAME = ?, START_DATE = ?, END_DATE = ?, CAPACITY = ?, ADMISSION_FEE = ?, "
                    + "MONTHLY_FEE = ?, STATUS = ? WHERE BATCH_CODE = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, batch.getName());
                statement.setDate(2, toSqlDate(batch.getStartDate()));
                statement.setDate(3, toSqlDate(batch.getEndDate()));
                statement.setInt(4, batch.getCapacity());
                statement.setInt(5, batch.getAdmissionFee());
                statement.setInt(6, batch.getMonthlyFee());
                statement.setString(7, batch.getStatus().name());
                statement.setString(8, batch.getBatchCode());
                statement.executeUpdate();
            }
            String deleteFuture = "DELETE FROM CLASS_SESSION c WHERE c.SESSION_DATE >= TRUNC(SYSDATE) "
                    + "AND c.SLOT_ID IN (SELECT SLOT_ID FROM TIMETABLE_SLOT WHERE BATCH_CODE = ?) "
                    + "AND NOT EXISTS (SELECT 1 FROM ATTENDANCE_RECORD r WHERE r.SESSION_ID = c.SESSION_ID)";
            try (PreparedStatement statement = connection.prepareStatement(deleteFuture)) {
                statement.setString(1, batch.getBatchCode());
                statement.executeUpdate();
            }
            List<Integer> keptIds = new ArrayList<>();
            String updateSlot = "UPDATE TIMETABLE_SLOT SET SUBJECT_ID = ?, TEACHER_USERNAME = ?, DAY = ?, START_TIME = ?, "
                    + "END_TIME = ?, ROOM = ? WHERE SLOT_ID = ?";
            for (TimetableSlot slot : batch.getSlots()) {
                if (slot.getSlotId() == 0) {
                    insertSlot(connection, batch, slot);
                } else {
                    try (PreparedStatement statement = connection.prepareStatement(updateSlot)) {
                        statement.setInt(1, slot.getSubject().getSubjectId());
                        statement.setString(2, slot.getTeacher().getUsername());
                        statement.setString(3, slot.getDay().name());
                        statement.setString(4, slot.getStartTime().toString());
                        statement.setString(5, slot.getEndTime().toString());
                        statement.setString(6, slot.getRoom());
                        statement.setInt(7, slot.getSlotId());
                        statement.executeUpdate();
                    }
                }
                keptIds.add(slot.getSlotId());
                insertSessions(connection, slot, LocalDate.now());
            }
            String deleteSlots = "DELETE FROM TIMETABLE_SLOT ts WHERE ts.BATCH_CODE = ? "
                    + "AND NOT EXISTS (SELECT 1 FROM CLASS_SESSION c WHERE c.SLOT_ID = ts.SLOT_ID)";
            if (!keptIds.isEmpty()) {
                deleteSlots = deleteSlots + " AND ts.SLOT_ID NOT IN (" + placeholders(keptIds) + ")";
            }
            try (PreparedStatement statement = connection.prepareStatement(deleteSlots)) {
                statement.setString(1, batch.getBatchCode());
                for (int i = 0; i < keptIds.size(); i++) {
                    statement.setInt(i + 2, keptIds.get(i));
                }
                statement.executeUpdate();
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    private void insertSlot(Connection connection, Batch batch, TimetableSlot slot) throws SQLException {
        String sql = "INSERT INTO TIMETABLE_SLOT (BATCH_CODE, SUBJECT_ID, TEACHER_USERNAME, DAY, START_TIME, END_TIME, ROOM) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"SLOT_ID"})) {
            statement.setString(1, batch.getBatchCode());
            statement.setInt(2, slot.getSubject().getSubjectId());
            statement.setString(3, slot.getTeacher().getUsername());
            statement.setString(4, slot.getDay().name());
            statement.setString(5, slot.getStartTime().toString());
            statement.setString(6, slot.getEndTime().toString());
            statement.setString(7, slot.getRoom());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                slot.setSlotId(keys.getInt(1));
            }
        }
    }

    private void insertSessions(Connection connection, TimetableSlot slot, LocalDate from) throws SQLException {
        String sql = "INSERT INTO CLASS_SESSION (SLOT_ID, SESSION_DATE, START_TIME, STATUS) SELECT ?, ?, ?, ? FROM DUAL "
                + "WHERE NOT EXISTS (SELECT 1 FROM CLASS_SESSION WHERE SLOT_ID = ? AND SESSION_DATE = ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (ClassSession session : slot.getSessions()) {
                if (from == null || !session.getSessionDate().isBefore(from)) {
                    statement.setInt(1, slot.getSlotId());
                    statement.setDate(2, toSqlDate(session.getSessionDate()));
                    statement.setString(3, session.getStartTime().toString());
                    statement.setString(4, session.getStatus().name());
                    statement.setInt(5, slot.getSlotId());
                    statement.setDate(6, toSqlDate(session.getSessionDate()));
                    statement.addBatch();
                }
            }
            statement.executeBatch();
        }
    }

    private List<Batch> queryBatches(String where, List<Object> params, boolean withSlots) {
        List<Batch> batches = new ArrayList<>();
        try (Connection connection = getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(BATCH_COLUMNS + where)) {
                for (int i = 0; i < params.size(); i++) {
                    statement.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        batches.add(readBatch(rs));
                    }
                }
            }
            for (Batch batch : batches) {
                batch.setCourse(readCourse(connection, batch.getCourse().getCode()));
                if (withSlots) {
                    loadSlots(connection, batch);
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return batches;
    }

    private void loadSlots(Connection connection, Batch batch) throws SQLException {
        String sql = SLOT_COLUMNS + "WHERE ts.BATCH_CODE = ? AND " + ACTIVE_SLOT + "ORDER BY " + DAY_ORDER + ", ts.START_TIME";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, batch.getBatchCode());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    TimetableSlot slot = readSlot(rs);
                    slot.setBatch(batch);
                    batch.getSlots().add(slot);
                }
            }
        }
    }

    static Batch findLightBatch(Connection connection, String batchCode) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(BATCH_COLUMNS + "WHERE b.BATCH_CODE = ?")) {
            statement.setString(1, batchCode);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    Batch batch = readBatch(rs);
                    batch.setCourse(readCourse(connection, batch.getCourse().getCode()));
                    return batch;
                }
            }
        }
        return null;
    }

    static Course readCourse(Connection connection, String courseCode) throws SQLException {
        Course course = new Course();
        try (PreparedStatement statement = connection.prepareStatement("SELECT CODE, NAME, TARGET_TEST FROM COURSE WHERE CODE = ?")) {
            statement.setString(1, courseCode);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    course.setCode(rs.getString("CODE"));
                    course.setName(rs.getString("NAME"));
                    course.setTargetTest(rs.getString("TARGET_TEST"));
                }
            }
        }
        course.setSubjects(OracleCourseDAO.findSubjects(connection, courseCode));
        return course;
    }

    static Batch readBatch(ResultSet rs) throws SQLException {
        Batch batch = new Batch();
        batch.setBatchCode(rs.getString("BATCH_CODE"));
        batch.setName(rs.getString("BATCH_NAME"));
        batch.setType(BatchType.valueOf(rs.getString("TYPE")));
        batch.setStartDate(rs.getDate("START_DATE").toLocalDate());
        batch.setEndDate(rs.getDate("END_DATE").toLocalDate());
        batch.setCapacity(rs.getInt("CAPACITY"));
        batch.setFeePlan(FeePlanType.valueOf(rs.getString("FEE_PLAN")));
        batch.setAdmissionFee(rs.getInt("ADMISSION_FEE"));
        batch.setMonthlyFee(rs.getInt("MONTHLY_FEE"));
        batch.setStatus(BatchStatus.valueOf(rs.getString("BATCH_STATUS")));
        batch.setActiveStudents(rs.getInt("ACTIVE_STUDENTS"));
        batch.setBranch(OracleBranchDAO.read(rs));
        Course course = new Course();
        course.setCode(rs.getString("COURSE_CODE"));
        batch.setCourse(course);
        return batch;
    }

    static TimetableSlot readSlot(ResultSet rs) throws SQLException {
        TimetableSlot slot = new TimetableSlot();
        slot.setSlotId(rs.getInt("SLOT_ID"));
        slot.setDay(DayOfWeek.valueOf(rs.getString("DAY")));
        slot.setStartTime(LocalTime.parse(rs.getString("SLOT_START")));
        slot.setEndTime(LocalTime.parse(rs.getString("END_TIME")));
        slot.setRoom(rs.getString("ROOM"));
        Subject subject = new Subject();
        subject.setSubjectId(rs.getInt("SUBJECT_ID"));
        subject.setName(rs.getString("SUBJECT_NAME"));
        slot.setSubject(subject);
        StaffAccount teacher = new StaffAccount();
        teacher.setUsername(rs.getString("USERNAME"));
        teacher.setFullName(rs.getString("FULL_NAME"));
        teacher.setRole(Role.valueOf(rs.getString("ROLE")));
        slot.setTeacher(teacher);
        Batch batch = new Batch();
        batch.setBatchCode(rs.getString("SLOT_BATCH"));
        slot.setBatch(batch);
        return slot;
    }

    static ClassSession readSession(ResultSet rs) throws SQLException {
        ClassSession session = new ClassSession();
        session.setSessionId(rs.getInt("SESSION_ID"));
        session.setSessionDate(rs.getDate("SESSION_DATE").toLocalDate());
        session.setStartTime(LocalTime.parse(rs.getString("START_TIME")));
        session.setStatus(SessionStatus.valueOf(rs.getString("STATUS")));
        TimetableSlot slot = readSlot(rs);
        slot.getSessions().add(session);
        session.setSlot(slot);
        return session;
    }
}
