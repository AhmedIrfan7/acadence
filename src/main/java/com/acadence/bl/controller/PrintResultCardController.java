package com.acadence.bl.controller;

import com.acadence.bl.document.DocumentExporter;
import com.acadence.bl.document.ExportFormat;
import com.acadence.bl.document.Printable;
import com.acadence.bl.document.ResultCard;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.AttendanceRecord;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.RankScope;
import com.acadence.bl.model.ResultCardIssue;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestResult;
import com.acadence.bl.model.TestStatus;
import com.acadence.bl.security.UserSession;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.AttendanceDAO;
import com.acadence.db.dao.MarksDAO;
import com.acadence.db.dao.ResultCardDAO;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PrintResultCardController {
    private MarksDAO marksDAO = DAOFactory.getMarksDAO();
    private AttendanceDAO attendanceDAO = DAOFactory.getAttendanceDAO();
    private ResultCardDAO resultCardDAO = DAOFactory.getResultCardDAO();
    private DocumentExporter exporter = ExportFormat.PDF.createExporter();
    private Student student;
    private ResultCard card;

    public PrintResultCardController() {
        UserSession.getInstance().checkPermission("UC-09");
    }

    public void printResultCard() {
        student = null;
        card = null;
    }

    public List<TestResult> listStudentTests(Student student) {
        this.student = student;
        card = null;
        List<TestResult> results = marksDAO.findResultsOfStudent(student.getRollNo());
        boolean anyFinalized = false;
        for (TestResult result : results) {
            anyFinalized = anyFinalized || result.getSheet().getTest().getStatus() == TestStatus.Finalized;
        }
        if (!anyFinalized) {
            throw new BusinessRuleException(student.getName() + " has no finalized test results yet.");
        }
        return results;
    }

    public ResultCard selectTest(int testId) {
        if (student == null) {
            throw new BusinessRuleException("Find the student first.");
        }
        TestResult result = marksDAO.findResult(testId, student.getRollNo());
        if (result == null) {
            throw new BusinessRuleException("No result for this test.");
        }
        if (result.getSheet().getTest().getStatus() != TestStatus.Finalized) {
            throw new BusinessRuleException("This test is Pending (not finalized or reopened for correction), so its card cannot be printed.");
        }
        result.setStudent(student);
        card = makeCard(result);
        double percentage = card.calculatePercentage();
        return card;
    }

    public File printCard() {
        if (card == null) {
            throw new BusinessRuleException("Select a test and preview the card first.");
        }
        ResultCardIssue issue = card.createIssue(UserSession.getInstance().getCurrentUser().getUsername());
        resultCardDAO.save(issue);
        File file = new File("output", "result-card-" + student.getRollNo() + "-test" + card.getResult().getSheet().getTest().getTestId() + ".pdf");
        List<Printable> documents = new ArrayList<>();
        documents.add(card);
        exporter.export(documents, file);
        return file;
    }

    public List<Test> getFinalizedTests() {
        List<Test> tests = new ArrayList<>();
        List<Integer> ids = new ArrayList<>();
        for (String branchCode : UserSession.getInstance().getBranchCodes()) {
            for (Test test : DAOFactory.getTestDAO().findTestsOfBranch(branchCode)) {
                if (test.getStatus() == TestStatus.Finalized && !ids.contains(test.getTestId())) {
                    ids.add(test.getTestId());
                    tests.add(test);
                }
            }
        }
        return tests;
    }

    public File selectBatchForPrint(int testId, String batchCode) {
        if (batchCode == null) {
            throw new BusinessRuleException("Select a batch.");
        }
        MarksSheet sheet = marksDAO.findSheet(testId, batchCode);
        if (sheet == null || sheet.getTest().getStatus() != TestStatus.Finalized) {
            throw new BusinessRuleException("This test has no finalized results for " + batchCode + ".");
        }
        List<Printable> cards = new ArrayList<>();
        String username = UserSession.getInstance().getCurrentUser().getUsername();
        for (TestResult result : sheet.getResults()) {
            ResultCard batchCard = makeCard(result);
            ResultCardIssue issue = batchCard.createIssue(username);
            resultCardDAO.save(issue);
            cards.add(batchCard);
        }
        File file = new File("output", "result-cards-" + batchCode + "-test" + testId + ".pdf");
        exporter.export(cards, file);
        return file;
    }

    private ResultCard makeCard(TestResult result) {
        Test test = result.getSheet().getTest();
        LocalDate monthStart = test.getTestDate().withDayOfMonth(1);
        LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);
        List<AttendanceRecord> records = attendanceDAO.findRecords(result.getStudent().getRollNo(), monthStart, monthEnd);
        double percent = result.getStudent().calculateAttendancePercent(records);
        return new ResultCard(result, percent, headlineScope(test));
    }

    private RankScope headlineScope(Test test) {
        List<String> branches = new ArrayList<>();
        for (Batch batch : test.getBatches()) {
            if (!branches.contains(batch.getBranch().getBranchCode())) {
                branches.add(batch.getBranch().getBranchCode());
            }
        }
        if (branches.size() > 1) {
            return RankScope.Academy;
        }
        return RankScope.Branch;
    }
}
