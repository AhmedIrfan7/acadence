package com.acadence.db.oracle;

import com.acadence.bl.model.Batch;
import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.MarksStatus;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.SubjectScore;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestResult;
import com.acadence.bl.model.TestSubject;
import com.acadence.db.BaseDAO;
import com.acadence.db.dao.MarksDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OracleMarksDAO extends BaseDAO implements MarksDAO {

    private static final String SHEET_COLUMNS = "SELECT SHEET_ID, TEST_ID, BATCH_CODE, STATUS, SUBMITTED_AT FROM MARKS_SHEET ";

    @Override
    public MarksSheet findSheet(int testId, String batchCode) {
        try (Connection connection = getConnection()) {
            Test test = OracleTestDAO.findWith(connection, testId);
            List<MarksSheet> sheets = loadSheets(connection, test, "WHERE TEST_ID = ? AND BATCH_CODE = ?", batchCode);
            if (sheets.isEmpty()) {
                return null;
            }
            return sheets.get(0);
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public List<MarksSheet> findSheets(int testId) {
        try (Connection connection = getConnection()) {
            Test test = OracleTestDAO.findWith(connection, testId);
            return loadSheets(connection, test, "WHERE TEST_ID = ? ORDER BY BATCH_CODE", null);
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    @Override
    public void saveSheet(MarksSheet sheet) {
        List<TestResult> newResults = new ArrayList<>();
        List<SubjectScore> newScores = new ArrayList<>();
        boolean newSheet = sheet.getSheetId() == 0;
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            if (newSheet) {
                String sql = "INSERT INTO MARKS_SHEET (TEST_ID, BATCH_CODE, STATUS, SUBMITTED_AT) VALUES (?, ?, ?, ?)";
                try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"SHEET_ID"})) {
                    statement.setInt(1, sheet.getTest().getTestId());
                    statement.setString(2, sheet.getBatch().getBatchCode());
                    statement.setString(3, sheet.getStatus().name());
                    statement.setTimestamp(4, toTimestamp(sheet.getSubmittedAt()));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        keys.next();
                        sheet.setSheetId(keys.getInt(1));
                    }
                }
            } else {
                String sql = "UPDATE MARKS_SHEET SET STATUS = ?, SUBMITTED_AT = ? WHERE SHEET_ID = ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, sheet.getStatus().name());
                    statement.setTimestamp(2, toTimestamp(sheet.getSubmittedAt()));
                    statement.setInt(3, sheet.getSheetId());
                    statement.executeUpdate();
                }
            }
            for (TestResult result : sheet.getResults()) {
                Double total = null;
                if (result.isAbsent() || !result.getScores().isEmpty()) {
                    total = result.getTotalScore();
                }
                if (result.getResultId() == 0) {
                    String sql = "INSERT INTO TEST_RESULT (SHEET_ID, ROLL_NO, TOTAL_SCORE, ABSENT) VALUES (?, ?, ?, ?)";
                    try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"RESULT_ID"})) {
                        statement.setInt(1, sheet.getSheetId());
                        statement.setString(2, result.getStudent().getRollNo());
                        statement.setObject(3, total);
                        statement.setString(4, yesNo(result.isAbsent()));
                        statement.executeUpdate();
                        try (ResultSet keys = statement.getGeneratedKeys()) {
                            keys.next();
                            result.setResultId(keys.getInt(1));
                            newResults.add(result);
                        }
                    }
                } else {
                    String sql = "UPDATE TEST_RESULT SET TOTAL_SCORE = ?, ABSENT = ? WHERE RESULT_ID = ?";
                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        statement.setObject(1, total);
                        statement.setString(2, yesNo(result.isAbsent()));
                        statement.setInt(3, result.getResultId());
                        statement.executeUpdate();
                    }
                }
                List<Integer> keptIds = new ArrayList<>();
                for (SubjectScore score : result.getScores()) {
                    if (score.getScoreId() == 0) {
                        String sql = "INSERT INTO SUBJECT_SCORE (RESULT_ID, TEST_SUBJECT_ID, CORRECT, WRONG, SCORE) VALUES (?, ?, ?, ?, ?)";
                        try (PreparedStatement statement = connection.prepareStatement(sql, new String[] {"SCORE_ID"})) {
                            statement.setInt(1, result.getResultId());
                            statement.setInt(2, score.getTestSubject().getTestSubjectId());
                            statement.setInt(3, score.getCorrect());
                            statement.setInt(4, score.getWrong());
                            statement.setDouble(5, score.getScore());
                            statement.executeUpdate();
                            try (ResultSet keys = statement.getGeneratedKeys()) {
                                keys.next();
                                score.setScoreId(keys.getInt(1));
                                newScores.add(score);
                            }
                        }
                    } else {
                        String sql = "UPDATE SUBJECT_SCORE SET CORRECT = ?, WRONG = ?, SCORE = ? WHERE SCORE_ID = ? "
                                + "AND (CORRECT <> ? OR WRONG <> ? OR SCORE <> ?)";
                        try (PreparedStatement statement = connection.prepareStatement(sql)) {
                            statement.setInt(1, score.getCorrect());
                            statement.setInt(2, score.getWrong());
                            statement.setDouble(3, score.getScore());
                            statement.setInt(4, score.getScoreId());
                            statement.setInt(5, score.getCorrect());
                            statement.setInt(6, score.getWrong());
                            statement.setDouble(7, score.getScore());
                            statement.executeUpdate();
                        }
                    }
                    keptIds.add(score.getScoreId());
                }
                String delete = "DELETE FROM SUBJECT_SCORE WHERE RESULT_ID = ?";
                if (!keptIds.isEmpty()) {
                    delete = delete + " AND SCORE_ID NOT IN (" + placeholders(keptIds) + ")";
                }
                try (PreparedStatement statement = connection.prepareStatement(delete)) {
                    statement.setInt(1, result.getResultId());
                    for (int i = 0; i < keptIds.size(); i++) {
                        statement.setInt(i + 2, keptIds.get(i));
                    }
                    statement.executeUpdate();
                }
            }
            connection.commit();
        } catch (SQLException e) {
            rollback(connection);
            if (newSheet) {
                sheet.setSheetId(0);
            }
            for (TestResult result : newResults) {
                result.setResultId(0);
            }
            for (SubjectScore score : newScores) {
                score.setScoreId(0);
            }
            throw translate(e);
        } finally {
            close(connection);
        }
    }

    @Override
    public List<TestResult> findResultsOfStudent(String rollNo) {
        String sql = "SELECT tr.RESULT_ID, ms.TEST_ID, ms.BATCH_CODE FROM TEST_RESULT tr JOIN MARKS_SHEET ms ON ms.SHEET_ID = tr.SHEET_ID "
                + "JOIN TEST t ON t.TEST_ID = ms.TEST_ID WHERE tr.ROLL_NO = ? AND t.STATUS <> 'Cancelled' ORDER BY t.TEST_DATE DESC";
        List<TestResult> results = new ArrayList<>();
        try (Connection connection = getConnection()) {
            List<int[]> ids = new ArrayList<>();
            List<String> batchCodes = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, rollNo);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        ids.add(new int[] {rs.getInt("RESULT_ID"), rs.getInt("TEST_ID")});
                        batchCodes.add(rs.getString("BATCH_CODE"));
                    }
                }
            }
            for (int i = 0; i < ids.size(); i++) {
                Test test = OracleTestDAO.findWith(connection, ids.get(i)[1]);
                List<MarksSheet> sheets = loadSheets(connection, test, "WHERE TEST_ID = ? AND BATCH_CODE = ?", batchCodes.get(i));
                for (TestResult result : sheets.get(0).getResults()) {
                    if (result.getResultId() == ids.get(i)[0]) {
                        results.add(result);
                    }
                }
            }
        } catch (SQLException e) {
            throw translate(e);
        }
        return results;
    }

    @Override
    public TestResult findResult(int testId, String rollNo) {
        for (TestResult result : findResultsOfStudent(rollNo)) {
            if (result.getSheet().getTest().getTestId() == testId) {
                return result;
            }
        }
        return null;
    }

    private List<MarksSheet> loadSheets(Connection connection, Test test, String where, String batchCode) throws SQLException {
        List<MarksSheet> sheets = new ArrayList<>();
        if (test == null) {
            return sheets;
        }
        try (PreparedStatement statement = connection.prepareStatement(SHEET_COLUMNS + where)) {
            statement.setInt(1, test.getTestId());
            if (batchCode != null) {
                statement.setString(2, batchCode);
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    MarksSheet sheet = new MarksSheet();
                    sheet.setSheetId(rs.getInt("SHEET_ID"));
                    sheet.setStatus(MarksStatus.valueOf(rs.getString("STATUS")));
                    sheet.setSubmittedAt(toLocalDateTime(rs.getTimestamp("SUBMITTED_AT")));
                    sheet.setTest(test);
                    String code = rs.getString("BATCH_CODE");
                    for (Batch batch : test.getBatches()) {
                        if (batch.getBatchCode().equals(code)) {
                            sheet.setBatch(batch);
                        }
                    }
                    if (sheet.getBatch() == null) {
                        Batch batch = new Batch();
                        batch.setBatchCode(code);
                        sheet.setBatch(batch);
                    }
                    sheets.add(sheet);
                }
            }
        }
        for (MarksSheet sheet : sheets) {
            loadResults(connection, sheet);
        }
        return sheets;
    }

    private void loadResults(Connection connection, MarksSheet sheet) throws SQLException {
        String sql = "SELECT tr.RESULT_ID, tr.TOTAL_SCORE, tr.ABSENT, st.ROLL_NO, st.NAME, st.FATHER_NAME FROM TEST_RESULT tr "
                + "JOIN STUDENT st ON st.ROLL_NO = tr.ROLL_NO WHERE tr.SHEET_ID = ? ORDER BY st.ROLL_NO";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, sheet.getSheetId());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Student student = new Student();
                    student.setRollNo(rs.getString("ROLL_NO"));
                    student.setName(rs.getString("NAME"));
                    student.setFatherName(rs.getString("FATHER_NAME"));
                    TestResult result = sheet.addResult(student);
                    result.setResultId(rs.getInt("RESULT_ID"));
                    result.setTotalScore(rs.getDouble("TOTAL_SCORE"));
                    result.setAbsent("Y".equals(rs.getString("ABSENT")));
                }
            }
        }
        String scoreSql = "SELECT SCORE_ID, TEST_SUBJECT_ID, CORRECT, WRONG, SCORE FROM SUBJECT_SCORE WHERE RESULT_ID = ? "
                + "ORDER BY TEST_SUBJECT_ID";
        try (PreparedStatement statement = connection.prepareStatement(scoreSql)) {
            for (TestResult result : sheet.getResults()) {
                statement.setInt(1, result.getResultId());
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        for (TestSubject testSubject : sheet.getTest().getSubjects()) {
                            if (testSubject.getTestSubjectId() == rs.getInt("TEST_SUBJECT_ID")) {
                                SubjectScore score = new SubjectScore();
                                score.setScoreId(rs.getInt("SCORE_ID"));
                                score.setTestSubject(testSubject);
                                score.setCorrect(rs.getInt("CORRECT"));
                                score.setWrong(rs.getInt("WRONG"));
                                score.setScore(rs.getDouble("SCORE"));
                                result.getScores().add(score);
                            }
                        }
                    }
                }
                OracleTestDAO.loadRankings(connection, result);
            }
        }
    }
}
