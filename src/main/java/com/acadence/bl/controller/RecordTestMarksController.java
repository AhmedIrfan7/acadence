package com.acadence.bl.controller;

import com.acadence.bl.exception.AcadenceException;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.MarksStatus;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestStatus;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.MarksFileImporter;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.MarksDAO;
import com.acadence.db.dao.NotificationDAO;
import com.acadence.db.dao.StudentDAO;
import com.acadence.db.dao.TestDAO;
import java.io.File;
import java.time.LocalDate;
import java.util.List;

public class RecordTestMarksController {
    private TestDAO testDAO = DAOFactory.getTestDAO();
    private MarksDAO marksDAO = DAOFactory.getMarksDAO();
    private StudentDAO studentDAO = DAOFactory.getStudentDAO();
    private NotificationDAO notificationDAO = DAOFactory.getNotificationDAO();
    private MarksFileImporter importer = new MarksFileImporter();
    private Test test;
    private MarksSheet sheet;

    public RecordTestMarksController() {
        UserSession.getInstance().checkPermission("UC-07");
    }

    public List<Test> recordMarks() {
        return testDAO.findReadyForMarks(UserSession.getInstance().getCurrentUser().getUsername(), LocalDate.now());
    }

    public MarksSheet selectTestBatch(int testId, String batchCode) {
        if (batchCode == null) {
            throw new BusinessRuleException("Select one of the test's batches.");
        }
        boolean myBatch = false;
        for (Batch batch : DAOFactory.getBatchDAO().findBatchesOfTeacher(UserSession.getInstance().getCurrentUser().getUsername())) {
            myBatch = myBatch || batch.getBatchCode().equals(batchCode);
        }
        if (!myBatch) {
            throw new BusinessRuleException("You can only record marks for your own batches.");
        }
        test = testDAO.find(testId);
        sheet = marksDAO.findSheet(testId, batchCode);
        if (sheet == null) {
            sheet = test.createSheet(batchCode);
            List<Student> students = studentDAO.findRoster(batchCode);
            for (Student student : students) {
                sheet.addResult(student);
            }
        }
        return sheet;
    }

    public boolean isReadOnly() {
        return sheet == null || sheet.getStatus() == MarksStatus.Submitted || sheet.getTest().getStatus() == TestStatus.Finalized;
    }

    public double enterCounts(String rollNo, int[] correctPerSubject, int[] wrongPerSubject) {
        checkOpen();
        double total = sheet.enterCounts(rollNo, correctPerSubject, wrongPerSubject);
        return total;
    }

    public void markAbsent(String rollNo) {
        checkOpen();
        sheet.markAbsent(rollNo);
    }

    public void saveSheet() {
        checkOpen();
        marksDAO.saveSheet(sheet);
    }

    public void submitMarks() {
        checkOpen();
        MarksStatus before = sheet.getStatus();
        sheet.submit();
        try {
            marksDAO.saveSheet(sheet);
        } catch (AcadenceException e) {
            sheet.setStatus(before);
            sheet.setSubmittedAt(null);
            throw e;
        }
        notificationDAO.notifyBranchManager(sheet);
    }

    public List<String> importMarks(File file) {
        checkOpen();
        if (file == null || !file.exists()) {
            throw new BusinessRuleException("Choose a CSV file to import.");
        }
        return importer.importRows(file, sheet);
    }

    public void acceptImportedRows() {
        checkOpen();
        importer.applyValidRows(sheet);
    }

    public MarksSheet getSheet() {
        return sheet;
    }

    private void checkOpen() {
        if (sheet == null) {
            throw new BusinessRuleException("Select a test and batch first.");
        }
        if (isReadOnly()) {
            throw new BusinessRuleException("These marks are read-only (Submitted or Finalized). The Branch Manager must return them for a correction.");
        }
    }
}
