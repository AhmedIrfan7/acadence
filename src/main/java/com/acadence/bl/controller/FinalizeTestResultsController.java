package com.acadence.bl.controller;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.MarksStatus;
import com.acadence.bl.model.Role;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestResult;
import com.acadence.bl.model.TestStatus;
import com.acadence.bl.security.UserSession;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.MarksDAO;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.TestDAO;
import java.util.ArrayList;
import java.util.List;

public class FinalizeTestResultsController {
    private TestDAO testDAO = DAOFactory.getTestDAO();
    private MarksDAO marksDAO = DAOFactory.getMarksDAO();
    private NotificationDAO notificationDAO = DAOFactory.getNotificationDAO();
    private Test test;
    private boolean ready;

    public FinalizeTestResultsController() {
        UserSession.getInstance().checkPermission("UC-08");
    }

    public List<Test> finalizeResults() {
        List<Test> tests = new ArrayList<>();
        List<Integer> ids = new ArrayList<>();
        for (String branchCode : UserSession.getInstance().getBranchCodes()) {
            for (Test found : testDAO.findTestsOfBranch(branchCode)) {
                if (!ids.contains(found.getTestId())) {
                    ids.add(found.getTestId());
                    tests.add(found);
                }
            }
        }
        return tests;
    }

    public String getBatchStatuses(int testId) {
        Test found = testDAO.find(testId);
        List<MarksSheet> sheets = marksDAO.findSheets(testId);
        List<String> parts = new ArrayList<>();
        for (Batch batch : found.getBatches()) {
            String status = "no marks yet";
            for (MarksSheet sheet : sheets) {
                if (sheet.getBatch().getBatchCode().equals(batch.getBatchCode())) {
                    status = sheet.getStatus().name();
                }
            }
            parts.add(batch.getBatchCode() + ": " + status);
        }
        return String.join(", ", parts);
    }

    public String selectTest(int testId) {
        test = testDAO.find(testId);
        if (test == null) {
            throw new BusinessRuleException("The test was not found.");
        }
        List<MarksSheet> sheets = marksDAO.findSheets(testId);
        ready = test.allSheetsSubmitted(sheets);
        StringBuilder summary = new StringBuilder();
        summary.append(test.getTitle()).append(" on ").append(test.getTestDate()).append(" (").append(test.getStatus())
                .append("), maximum marks ").append(test.calculateMaxMarks()).append("\n\n");
        for (MarksSheet sheet : sheets) {
            summary.append(sheet.getSummary()).append("\n");
        }
        List<String> pending = new ArrayList<>();
        for (Batch batch : test.getBatches()) {
            boolean submitted = false;
            for (MarksSheet sheet : sheets) {
                if (sheet.getBatch().getBatchCode().equals(batch.getBatchCode()) && sheet.getStatus() == MarksStatus.Submitted) {
                    submitted = true;
                }
            }
            if (!submitted) {
                pending.add(batch.getBatchCode());
            }
        }
        if (!pending.isEmpty()) {
            summary.append("\nNot submitted yet: ").append(String.join(", ", pending)).append(". The test cannot be finalized.");
        }
        return summary.toString();
    }

    public boolean isReady() {
        return ready;
    }

    public List<TestResult> confirmFinalization() {
        checkSelected();
        if (test.getStatus() == TestStatus.Finalized) {
            throw new BusinessRuleException("This test is already Finalized. Reopen it first to finalize again.");
        }
        if (!ready) {
            throw new BusinessRuleException("Some batches are not Submitted yet, so the test cannot be finalized.");
        }
        checkScope();
        testDAO.finalizeTest(test.getTestId());
        List<TestResult> meritList = testDAO.getMeritList(test.getTestId());
        notificationDAO.createResultNotifications(test.getTestId());
        test.setStatus(TestStatus.Finalized);
        return meritList;
    }

    public List<TestResult> getMeritList() {
        checkSelected();
        return testDAO.getMeritList(test.getTestId());
    }

    public void returnMarks(String batchCode, String comment) {
        checkSelected();
        if (batchCode == null) {
            throw new ValidationException("batch", "Select the batch whose marks are returned.");
        }
        if (comment == null || comment.isBlank()) {
            throw new ValidationException("comment", "Enter a comment for the teacher.");
        }
        if (test.getStatus() == TestStatus.Finalized) {
            throw new BusinessRuleException("The test is Finalized. Reopen it first.");
        }
        MarksSheet sheet = marksDAO.findSheet(test.getTestId(), batchCode);
        if (sheet == null || sheet.getStatus() != MarksStatus.Submitted) {
            throw new BusinessRuleException("The marks of " + batchCode + " are not Submitted, so they cannot be returned.");
        }
        sheet.returnToTeacher();
        marksDAO.saveSheet(sheet);
        notificationDAO.notifyTeacher(sheet, comment.trim());
        ready = false;
    }

    public void reopenTest(int testId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("comment", "Enter the reason for reopening the test.");
        }
        Test found = testDAO.find(testId);
        if (found.getStatus() != TestStatus.Finalized) {
            throw new BusinessRuleException("Only a Finalized test can be reopened.");
        }
        test = found;
        checkScope();
        test.reopen();
        testDAO.update(test);
        ready = true;
    }

    public void removeBatch(String batchCode, String reason) {
        checkSelected();
        if (batchCode == null) {
            throw new ValidationException("batch", "Select the batch to remove.");
        }
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("comment", "Enter the reason for removing the batch.");
        }
        if (marksDAO.findSheet(test.getTestId(), batchCode) != null) {
            throw new BusinessRuleException("Marks were entered for " + batchCode + ", so it cannot be removed from the test.");
        }
        if (test.getBatches().size() == 1) {
            throw new BusinessRuleException("A test needs at least one batch.");
        }
        Batch removing = null;
        for (Batch batch : test.getBatches()) {
            if (batch.getBatchCode().equals(batchCode)) {
                removing = batch;
            }
        }
        test.getBatches().remove(removing);
        testDAO.update(test);
    }

    public Test getTest() {
        return test;
    }

    private void checkScope() {
        List<String> branches = new ArrayList<>();
        for (Batch batch : test.getBatches()) {
            if (!branches.contains(batch.getBranch().getBranchCode())) {
                branches.add(batch.getBranch().getBranchCode());
            }
        }
        if (branches.size() > 1 && UserSession.getInstance().getCurrentUser().getRole() != Role.Administrator) {
            throw new BusinessRuleException("This test spans several branches (" + String.join(", ", branches)
                    + "), so only an Administrator can finalize it.");
        }
    }

    private void checkSelected() {
        if (test == null) {
            throw new BusinessRuleException("Select a test first.");
        }
    }
}
