package com.acadence.bl.controller;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.Subject;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestStatus;
import com.acadence.bl.model.TestSubject;
import com.acadence.bl.model.TestType;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.BatchDAO;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.TestDAO;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ScheduleTestController {
    private BatchDAO batchDAO = DAOFactory.getBatchDAO();
    private TestDAO testDAO = DAOFactory.getTestDAO();
    private NotificationDAO notificationDAO = DAOFactory.getNotificationDAO();
    private Test test;
    private boolean editing;
    private boolean marksStarted;
    private LocalDate originalDate;

    public ScheduleTestController() {
        UserSession.getInstance().checkPermission("UC-06");
    }

    public List<Batch> scheduleTest() {
        test = null;
        editing = false;
        marksStarted = false;
        return batchDAO.findBatchesOfTeacher(UserSession.getInstance().getCurrentUser().getUsername());
    }

    public void selectBatches(List<String> batchCodes, TestType testType) {
        if (batchCodes == null || batchCodes.isEmpty()) {
            throw new ValidationException("batches", "Select at least one batch.");
        }
        if (testType == null) {
            throw new ValidationException("testType", "Select the test type.");
        }
        checkNotLocked();
        List<Batch> selected = batchDAO.findByCodes(batchCodes);
        Test newTest = new Test();
        if (editing) {
            newTest = test;
            newTest.getBatches().clear();
        } else {
            newTest.setStatus(TestStatus.Scheduled);
            newTest.setCreatedBy(UserSession.getInstance().getCurrentUser().getUsername());
        }
        newTest.setType(testType);
        for (Batch batch : selected) {
            newTest.addBatch(batch);
        }
        test = newTest;
    }

    public List<Subject> enterTestDetails(String title, LocalDate date, LocalTime time, int duration, String syllabus) {
        checkStarted();
        Validator.validateTest(title, date, time, duration, syllabus);
        if (marksStarted && (!date.equals(test.getTestDate()) || !time.equals(test.getStartTime())
                || duration != test.getDurationMinutes())) {
            throw new BusinessRuleException("Marks entry has started, so only the title and syllabus can change.");
        }
        test.setDetails(title.trim(), date, time, duration, syllabus.trim());
        return test.getCourse().getSubjects();
    }

    public void addSubject(int subjectId, int mcqCount) {
        checkStarted();
        checkNotLocked();
        if (mcqCount < 1 || mcqCount > 200) {
            throw new ValidationException("mcqCount", "The number of MCQs must be between 1 and 200.");
        }
        Subject subject = null;
        for (Subject courseSubject : test.getCourse().getSubjects()) {
            if (courseSubject.getSubjectId() == subjectId) {
                subject = courseSubject;
            }
        }
        if (subject == null) {
            throw new ValidationException("subject", "Select a subject of the course.");
        }
        test.addSubject(subject, mcqCount);
    }

    public void removeSubject(TestSubject testSubject) {
        checkStarted();
        checkNotLocked();
        test.getSubjects().remove(testSubject);
    }

    public double setMarkingScheme(double marksPerCorrect, double deductionPerWrong) {
        checkStarted();
        if (test.getTestDate() == null) {
            throw new BusinessRuleException("Enter the test details first.");
        }
        if (test.getSubjects().isEmpty()) {
            throw new BusinessRuleException("Add at least one subject with its number of MCQs.");
        }
        Validator.validateMarkingScheme(marksPerCorrect, deductionPerWrong);
        if (marksStarted && (marksPerCorrect != test.getMarksPerCorrect() || deductionPerWrong != test.getDeductionPerWrong())) {
            throw new BusinessRuleException("Marks entry has started, so the marking scheme is locked.");
        }
        test.setMarkingScheme(marksPerCorrect, deductionPerWrong);
        double max = test.calculateMaxMarks();
        boolean dateChanged = !editing || !test.getTestDate().equals(originalDate);
        if (dateChanged) {
            boolean clash = testDAO.hasClash(getBatchCodes(), test.getTestDate());
            if (clash) {
                throw new BusinessRuleException("Another test of these batches is already on " + test.getTestDate()
                        + ". Please change the date.");
            }
        }
        return max;
    }

    public Test confirmTest() {
        checkStarted();
        if (test.getMarksPerCorrect() <= 0) {
            throw new BusinessRuleException("Set the marking scheme first.");
        }
        if (test.getStatus() == TestStatus.Scheduled && test.getTestDate().isBefore(LocalDate.now())) {
            test.setStatus(TestStatus.Held);
        }
        if (editing) {
            testDAO.update(test);
        } else {
            testDAO.save(test);
        }
        notificationDAO.notifyStaff(test);
        Test saved = test;
        test = null;
        editing = false;
        marksStarted = false;
        return saved;
    }

    public List<Test> getTests() {
        List<Test> tests = new ArrayList<>();
        List<Integer> ids = new ArrayList<>();
        List<String> myBatches = new ArrayList<>();
        for (Batch batch : batchDAO.findBatchesOfTeacher(UserSession.getInstance().getCurrentUser().getUsername())) {
            myBatches.add(batch.getBatchCode());
        }
        for (String branchCode : UserSession.getInstance().getBranchCodes()) {
            for (Test found : testDAO.findTestsOfBranch(branchCode)) {
                boolean open = found.getStatus() == TestStatus.Scheduled || found.getStatus() == TestStatus.Held;
                boolean mine = false;
                for (Batch batch : found.getBatches()) {
                    mine = mine || myBatches.contains(batch.getBatchCode());
                }
                if (open && mine && !ids.contains(found.getTestId())) {
                    ids.add(found.getTestId());
                    tests.add(found);
                }
            }
        }
        return tests;
    }

    public void editTest(int testId) {
        Test found = testDAO.find(testId);
        if (found == null) {
            throw new BusinessRuleException("The test was not found.");
        }
        if (found.getStatus() != TestStatus.Scheduled && found.getStatus() != TestStatus.Held) {
            throw new BusinessRuleException("A " + found.getStatus() + " test cannot be edited.");
        }
        test = found;
        editing = true;
        originalDate = found.getTestDate();
        marksStarted = !DAOFactory.getMarksDAO().findSheets(testId).isEmpty();
    }

    public boolean isMarksStarted() {
        return marksStarted;
    }

    public Test getTest() {
        return test;
    }

    public void cancelTest(int testId) {
        Test found = testDAO.find(testId);
        if (found == null) {
            throw new BusinessRuleException("The test was not found.");
        }
        if (!DAOFactory.getMarksDAO().findSheets(testId).isEmpty()) {
            throw new BusinessRuleException("Marks entry has started for this test, so it cannot be cancelled.");
        }
        found.setStatus(TestStatus.Cancelled);
        testDAO.update(found);
        notificationDAO.notifyStaff(found);
        test = null;
        editing = false;
    }

    private List<String> getBatchCodes() {
        List<String> codes = new ArrayList<>();
        for (Batch batch : test.getBatches()) {
            codes.add(batch.getBatchCode());
        }
        return codes;
    }

    private void checkStarted() {
        if (test == null) {
            throw new BusinessRuleException("Select the batches and test type first.");
        }
    }

    private void checkNotLocked() {
        if (marksStarted) {
            throw new BusinessRuleException("Marks entry has started, so the batches, subjects and MCQ counts are locked.");
        }
    }
}
