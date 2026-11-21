package com.acadence.bl.model;

import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MarksSheet {
    private int sheetId;
    private MarksStatus status;
    private LocalDateTime submittedAt;
    private Test test;
    private Batch batch;
    private List<TestResult> results = new ArrayList<>();

    public TestResult addResult(Student student) {
        TestResult result = new TestResult();
        result.setSheet(this);
        result.setStudent(student);
        results.add(result);
        return result;
    }

    public double enterCounts(String rollNo, int[] correct, int[] wrong) {
        checkEditable();
        TestResult result = findResult(rollNo);
        List<TestSubject> subjects = test.getSubjects();
        for (int i = 0; i < subjects.size(); i++) {
            TestSubject ts = subjects.get(i);
            if (!ts.isValidCounts(correct[i], wrong[i])) {
                throw new ValidationException(rollNo, rollNo + ": " + ts.getSubject().getName()
                        + " counts are invalid (correct + wrong must be 0 to " + ts.getMcqCount() + ").");
            }
        }
        for (int i = 0; i < subjects.size(); i++) {
            TestSubject ts = subjects.get(i);
            double score = test.calculateScore(correct[i], wrong[i]);
            result.addSubjectScore(ts, correct[i], wrong[i], score);
        }
        return result.calculateTotal();
    }

    public void markAbsent(String rollNo) {
        checkEditable();
        findResult(rollNo).markAbsent();
    }

    public boolean isComplete() {
        return getIncompleteRollNos().isEmpty();
    }

    private List<String> getIncompleteRollNos() {
        List<String> missing = new ArrayList<>();
        for (TestResult result : results) {
            if (!result.isAbsent() && result.getScores().size() < test.getSubjects().size()) {
                missing.add(result.getStudent().getRollNo());
            }
        }
        return missing;
    }

    public void submit() {
        checkEditable();
        if (!isComplete()) {
            throw new BusinessRuleException("These students have neither marks nor Absent: "
                    + String.join(", ", getIncompleteRollNos()));
        }
        status = MarksStatus.Submitted;
        submittedAt = LocalDateTime.now();
    }

    public void returnToTeacher() {
        status = MarksStatus.Returned;
        submittedAt = null;
    }

    public String getSummary() {
        int appeared = 0;
        int absent = 0;
        double highest = 0;
        double lowest = 0;
        double sum = 0;
        double max = test.calculateMaxMarks();
        List<String> anomalies = new ArrayList<>();
        for (TestResult result : results) {
            if (result.isAbsent()) {
                absent++;
            } else {
                double total = result.getTotalScore();
                if (appeared == 0 || total > highest) {
                    highest = total;
                }
                if (appeared == 0 || total < lowest) {
                    lowest = total;
                }
                sum = sum + total;
                appeared++;
                if (total <= 0 || total >= max) {
                    anomalies.add(result.getStudent().getRollNo() + " (" + total + ")");
                }
            }
        }
        String text = batch.getBatchCode() + " [" + status + "]: appeared " + appeared + ", absent " + absent;
        if (appeared > 0) {
            text = text + ", highest " + highest + ", lowest " + lowest + ", average " + Math.round(sum / appeared * 100) / 100.0;
            for (TestSubject ts : test.getSubjects()) {
                double subjectSum = 0;
                for (TestResult result : results) {
                    if (!result.isAbsent()) {
                        subjectSum = subjectSum + result.getScoreFor(ts);
                    }
                }
                text = text + "\n    " + ts.getSubject().getName() + " average " + Math.round(subjectSum / appeared * 100) / 100.0
                        + " of " + ts.getMaxMarks();
            }
        }
        if (!anomalies.isEmpty()) {
            text = text + "\n    Anomalies (zero or full total): " + String.join(", ", anomalies);
        }
        return text;
    }

    private TestResult findResult(String rollNo) {
        for (TestResult result : results) {
            if (result.getStudent().getRollNo().equals(rollNo)) {
                return result;
            }
        }
        throw new BusinessRuleException("Student " + rollNo + " is not on this marks sheet.");
    }

    private void checkEditable() {
        if (status == MarksStatus.Submitted) {
            throw new BusinessRuleException("These marks are Submitted and locked. The Branch Manager must return them first.");
        }
    }

    public int getSheetId() {
        return sheetId;
    }

    public void setSheetId(int sheetId) {
        this.sheetId = sheetId;
    }

    public MarksStatus getStatus() {
        return status;
    }

    public void setStatus(MarksStatus status) {
        this.status = status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public Test getTest() {
        return test;
    }

    public void setTest(Test test) {
        this.test = test;
    }

    public Batch getBatch() {
        return batch;
    }

    public void setBatch(Batch batch) {
        this.batch = batch;
    }

    public List<TestResult> getResults() {
        return results;
    }

    public void setResults(List<TestResult> results) {
        this.results = results;
    }
}
