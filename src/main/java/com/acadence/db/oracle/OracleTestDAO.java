package com.acadence.db.oracle;

import com.acadence.bl.model.Batch;
import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.Ranking;
import com.acadence.bl.model.RankScope;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.Subject;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestResult;
import com.acadence.bl.model.TestStatus;
import com.acadence.bl.model.TestSubject;
import com.acadence.bl.model.TestType;
import com.acadence.db.BaseDAO;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.TestDAO;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class OracleTestDAO extends BaseDAO implements TestDAO {

    private static final String TEST_COLUMNS = "SELECT t.TEST_ID, t.TITLE, t.TYPE, t.TEST_DATE, t.START_TIME, t.DURATION_MINUTES, "
            + "t.SYLLABUS, t.MARKS_PER_CORRECT, t.DEDUCTION_PER_WRONG, t.STATUS, t.CREATED_BY FROM TEST t ";

    private static final String CAN_MARK = "EXISTS (SELECT 1 FROM TEST_BATCH tb JOIN BATCH b ON b.BATCH_CODE = tb.BATCH_CODE "
            + "WHERE tb.TEST_ID = t.TEST_ID AND (EXISTS (SELECT 1 FROM TIMETABLE_SLOT s WHERE s.BATCH_CODE = b.BATCH_CODE "
            + "AND s.TEACHER_USERNAME = ?) OR EXISTS (SELECT 1 FROM STAFF_ACCOUNT m JOIN STAFF_BRANCH sb ON sb.USERNAME = m.USERNAME "
            + "WHERE m.USERNAME = ? AND m.ROLE IN ('BranchManager', 'Administrator') AND sb.BRANCH_CODE = b.BRANCH_CODE)))";

    @Override
    public Test find(int testId) {
        List<Object> params = new ArrayList<>();
        params.add(testId);
        List<Test> found = queryTests("WHERE t.TEST_ID = ?", params);
        if (found.isEmpty()) {
            return null;
        }
        return found.get(0);
    }

    @Override
    public List<Test> findReadyForMarks(String username, LocalDate date) {
        List<Object> params = new ArrayList<>();
        params.add(toSqlDate(date));
        params.add(username);
        params.add(username);
        return queryTests("WHERE t.STATUS IN ('Scheduled', 'Held') AND t.TEST_DATE <= ? AND " + CAN_MARK
                + " ORDER BY t.TEST_DATE DESC, t.TEST_ID DESC", params);
    }

    @Override
    public List<Test> findTestsOfBranch(String branchCode) {
        List<Object> params = new ArrayList<>();
        params.add(branchCode);
        return queryTests("WHERE t.STATUS <> 'Cancelled' AND EXISTS (SELECT 1 FROM TEST_BATCH tb JOIN BATCH b "
                + "ON b.BATCH_CODE = tb.BATCH_CODE WHERE tb.TEST_ID = t.TEST_ID AND b.BRANCH_CODE = ?) "
                + "ORDER BY t.TEST_DATE DESC, t.TEST_ID DESC", params);
    }

    @Override
    public boolean hasClash(List<String> batchCodes, LocalDate date) {
        if (batchCodes.isEmpty()) {
            return false;
        }
        String sql = "SELECT COUNT(*) FROM TEST t JOIN TEST_BATCH tb ON tb.TEST_ID = t.TEST_ID WHERE t.STATUS <> 'Cancelled' "
                + "AND t.TEST_DATE = ? AND tb.BATCH_CODE IN (" + placeholders(batchCodes) + ")";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, toSqlDate(date));
            for (int i = 0; i < batchCodes.size(); i++) {
                statement.setString(i + 2, batchCodes.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public void save(Test test) {
        String sql = "INSERT INTO TEST (TITLE, TYPE, TEST_DATE, START_TIME, DURATION_MINUTES, SYLLABUS, MARKS_PER_CORRECT, "
                + "DEDUCTION_PER_WRONG, STATUS, CREATED_BY) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"TEST_ID"})) {
                statement.setString(1, test.getTitle());
                statement.setString(2, test.getType().name());
                statement.setDate(3, toSqlDate(test.getTestDate()));
                statement.setString(4, test.getStartTime().toString());
                statement.setInt(5, test.getDurationMinutes());
                statement.setString(6, test.getSyllabus());
                statement.setDouble(7, test.getMarksPerCorrect());
                statement.setDouble(8, test.getDeductionPerWrong());
                statement.setString(9, test.getStatus().name());
                statement.setString(10, test.getCreatedBy());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    test.setTestId(keys.getInt(1));
                }
            }
            insertBatchesAndSubjects(connection, test);
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            test.setTestId(0);
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    @Override
    public void update(Test test) {
        boolean reopened = false;
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            String oldStatus = "";
            try (PreparedStatement statement = connection.prepareStatement("SELECT STATUS FROM TEST WHERE TEST_ID = ? FOR UPDATE")) {
                statement.setInt(1, test.getTestId());
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        oldStatus = rs.getString(1);
                    }
                }
            }
            reopened = oldStatus.equals("Finalized") && test.getStatus() != TestStatus.Finalized;
            boolean marksStarted = false;
            try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM MARKS_SHEET WHERE TEST_ID = ?")) {
                statement.setInt(1, test.getTestId());
                try (ResultSet rs = statement.executeQuery()) {
                    rs.next();
                    marksStarted = rs.getInt(1) > 0;
                }
            }
            if (marksStarted) {
                String sql = "UPDATE TEST SET TITLE = ?, SYLLABUS = ?, STATUS = ? WHERE TEST_ID = ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, test.getTitle());
                    statement.setString(2, test.getSyllabus());
                    statement.setString(3, test.getStatus().name());
                    statement.setInt(4, test.getTestId());
                    statement.executeUpdate();
                }
            } else {
                String sql = "UPDATE TEST SET TITLE = ?, TEST_DATE = ?, START_TIME = ?, DURATION_MINUTES = ?, SYLLABUS = ?, "
                        + "MARKS_PER_CORRECT = ?, DEDUCTION_PER_WRONG = ?, STATUS = ?, TYPE = ? WHERE TEST_ID = ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, test.getTitle());
                    statement.setDate(2, toSqlDate(test.getTestDate()));
                    statement.setString(3, test.getStartTime().toString());
                    statement.setInt(4, test.getDurationMinutes());
                    statement.setString(5, test.getSyllabus());
                    statement.setDouble(6, test.getMarksPerCorrect());
                    statement.setDouble(7, test.getDeductionPerWrong());
                    statement.setString(8, test.getStatus().name());
                    statement.setString(9, test.getType().name());
                    statement.setInt(10, test.getTestId());
                    statement.executeUpdate();
                }
            }
            if (!marksStarted) {
                try (PreparedStatement statement = connection.prepareStatement("DELETE FROM TEST_SUBJECT WHERE TEST_ID = ?")) {
                    statement.setInt(1, test.getTestId());
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement("DELETE FROM TEST_BATCH WHERE TEST_ID = ?")) {
                    statement.setInt(1, test.getTestId());
                    statement.executeUpdate();
                }
                insertBatchesAndSubjects(connection, test);
            } else {
                List<String> codes = new ArrayList<>();
                for (Batch batch : test.getBatches()) {
                    codes.add(batch.getBatchCode());
                }
                String delete = "DELETE FROM TEST_BATCH tb WHERE tb.TEST_ID = ? AND NOT EXISTS (SELECT 1 FROM MARKS_SHEET ms "
                        + "WHERE ms.TEST_ID = tb.TEST_ID AND ms.BATCH_CODE = tb.BATCH_CODE)";
                if (!codes.isEmpty()) {
                    delete = delete + " AND tb.BATCH_CODE NOT IN (" + placeholders(codes) + ")";
                }
                try (PreparedStatement statement = connection.prepareStatement(delete)) {
                    statement.setInt(1, test.getTestId());
                    for (int i = 0; i < codes.size(); i++) {
                        statement.setString(i + 2, codes.get(i));
                    }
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
        if (reopened) {
            DAOFactory.getResultCardDAO().markSuperseded(test.getTestId());
        }
    }

    @Override
    public void finalizeTest(int testId) {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try (CallableStatement statement = connection.prepareCall("{call FINALIZE_TEST(?)}")) {
                statement.setInt(1, testId);
                statement.execute();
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
    public List<TestResult> getMeritList(int testId) {
        String sql = "SELECT tr.RESULT_ID, tr.TOTAL_SCORE, tr.ABSENT, st.ROLL_NO, st.NAME, st.FATHER_NAME, ms.SHEET_ID, ms.BATCH_CODE, "
                + "(SELECT r.RANK FROM RANKING r WHERE r.RESULT_ID = tr.RESULT_ID AND r.SCOPE = 'Academy') AS ACADEMY_RANK "
                + "FROM TEST_RESULT tr JOIN MARKS_SHEET ms ON ms.SHEET_ID = tr.SHEET_ID JOIN STUDENT st ON st.ROLL_NO = tr.ROLL_NO "
                + "WHERE ms.TEST_ID = ? AND tr.ABSENT = 'N' ORDER BY ACADEMY_RANK, st.ROLL_NO";
        List<TestResult> results = new ArrayList<>();
        try (Connection connection = getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, testId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        TestResult result = new TestResult();
                        result.setResultId(rs.getInt("RESULT_ID"));
                        result.setTotalScore(rs.getDouble("TOTAL_SCORE"));
                        Student student = new Student();
                        student.setRollNo(rs.getString("ROLL_NO"));
                        student.setName(rs.getString("NAME"));
                        student.setFatherName(rs.getString("FATHER_NAME"));
                        result.setStudent(student);
                        MarksSheet sheet = new MarksSheet();
                        sheet.setSheetId(rs.getInt("SHEET_ID"));
                        Batch batch = new Batch();
                        batch.setBatchCode(rs.getString("BATCH_CODE"));
                        sheet.setBatch(batch);
                        result.setSheet(sheet);
                        results.add(result);
                    }
                }
            }
            for (TestResult result : results) {
                loadRankings(connection, result);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return results;
    }

    private void insertBatchesAndSubjects(Connection connection, Test test) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO TEST_BATCH (TEST_ID, BATCH_CODE) VALUES (?, ?)")) {
            for (Batch batch : test.getBatches()) {
                statement.setInt(1, test.getTestId());
                statement.setString(2, batch.getBatchCode());
                statement.executeUpdate();
            }
        }
        String sql = "INSERT INTO TEST_SUBJECT (TEST_ID, SUBJECT_ID, MCQ_COUNT, MAX_MARKS) VALUES (?, ?, ?, ?)";
        for (TestSubject testSubject : test.getSubjects()) {
            try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"TEST_SUBJECT_ID"})) {
                statement.setInt(1, test.getTestId());
                statement.setInt(2, testSubject.getSubject().getSubjectId());
                statement.setInt(3, testSubject.getMcqCount());
                statement.setDouble(4, testSubject.calculateMaxMarks(test.getMarksPerCorrect()));
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    testSubject.setTestSubjectId(keys.getInt(1));
                }
            }
        }
    }

    private List<Test> queryTests(String where, List<Object> params) {
        List<Test> tests = new ArrayList<>();
        try (Connection connection = getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(TEST_COLUMNS + where)) {
                for (int i = 0; i < params.size(); i++) {
                    statement.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        tests.add(readTest(rs));
                    }
                }
            }
            for (Test test : tests) {
                loadBatchesAndSubjects(connection, test);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return tests;
    }

    static Test findWith(Connection connection, int testId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(TEST_COLUMNS + "WHERE t.TEST_ID = ?")) {
            statement.setInt(1, testId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Test test = readTest(rs);
                rs.close();
                loadBatchesAndSubjects(connection, test);
                return test;
            }
        }
    }

    static void loadBatchesAndSubjects(Connection connection, Test test) throws SQLException {
        List<String> codes = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT BATCH_CODE FROM TEST_BATCH WHERE TEST_ID = ? ORDER BY BATCH_CODE")) {
            statement.setInt(1, test.getTestId());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    codes.add(rs.getString(1));
                }
            }
        }
        for (String code : codes) {
            test.getBatches().add(OracleBatchDAO.findLightBatch(connection, code));
        }
        String sql = "SELECT ts.TEST_SUBJECT_ID, ts.MCQ_COUNT, ts.MAX_MARKS, s.SUBJECT_ID, s.NAME FROM TEST_SUBJECT ts "
                + "JOIN SUBJECT s ON s.SUBJECT_ID = ts.SUBJECT_ID WHERE ts.TEST_ID = ? ORDER BY ts.TEST_SUBJECT_ID";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, test.getTestId());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Subject subject = new Subject();
                    subject.setSubjectId(rs.getInt("SUBJECT_ID"));
                    subject.setName(rs.getString("NAME"));
                    TestSubject testSubject = new TestSubject();
                    testSubject.setTestSubjectId(rs.getInt("TEST_SUBJECT_ID"));
                    testSubject.setMcqCount(rs.getInt("MCQ_COUNT"));
                    testSubject.setMaxMarks(rs.getDouble("MAX_MARKS"));
                    testSubject.setSubject(subject);
                    test.getSubjects().add(testSubject);
                }
            }
        }
    }

    static void loadRankings(Connection connection, TestResult result) throws SQLException {
        String sql = "SELECT RANKING_ID, SCOPE, RANK, PERCENTILE FROM RANKING WHERE RESULT_ID = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, result.getResultId());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Ranking ranking = new Ranking();
                    ranking.setRankingId(rs.getInt("RANKING_ID"));
                    ranking.setScope(RankScope.valueOf(rs.getString("SCOPE")));
                    ranking.setRank(rs.getInt("RANK"));
                    ranking.setPercentile(rs.getDouble("PERCENTILE"));
                    result.getRankings().add(ranking);
                }
            }
        }
    }

    static Test readTest(ResultSet rs) throws SQLException {
        Test test = new Test();
        test.setTestId(rs.getInt("TEST_ID"));
        test.setTitle(rs.getString("TITLE"));
        test.setType(TestType.valueOf(rs.getString("TYPE")));
        test.setTestDate(rs.getDate("TEST_DATE").toLocalDate());
        test.setStartTime(LocalTime.parse(rs.getString("START_TIME")));
        test.setDurationMinutes(rs.getInt("DURATION_MINUTES"));
        test.setSyllabus(rs.getString("SYLLABUS"));
        test.setMarksPerCorrect(rs.getDouble("MARKS_PER_CORRECT"));
        test.setDeductionPerWrong(rs.getDouble("DEDUCTION_PER_WRONG"));
        test.setStatus(TestStatus.valueOf(rs.getString("STATUS")));
        test.setCreatedBy(rs.getString("CREATED_BY"));
        return test;
    }
}
