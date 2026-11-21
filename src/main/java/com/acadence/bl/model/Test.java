package com.acadence.bl.model;

import com.acadence.bl.exception.BusinessRuleException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class Test {
    private int testId;
    private String title;
    private TestType type;
    private LocalDate testDate;
    private LocalTime startTime;
    private int durationMinutes;
    private String syllabus;
    private double marksPerCorrect;
    private double deductionPerWrong;
    private TestStatus status;
    private String createdBy;
    private List<Batch> batches = new ArrayList<>();
    private List<TestSubject> subjects = new ArrayList<>();

    public void addBatch(Batch batch) {
        if (!batches.isEmpty() && !batches.get(0).getCourse().getCode().equals(batch.getCourse().getCode())) {
            throw new BusinessRuleException("All batches of a test must follow the same course. "
                    + batch.getBatchCode() + " follows " + batch.getCourse().getName() + ".");
        }
        batches.add(batch);
    }

    public Course getCourse() {
        return batches.get(0).getCourse();
    }

    public void setDetails(String title, LocalDate testDate, LocalTime startTime, int durationMinutes, String syllabus) {
        this.title = title;
        this.testDate = testDate;
        this.startTime = startTime;
        this.durationMinutes = durationMinutes;
        this.syllabus = syllabus;
    }

    public TestSubject addSubject(Subject subject, int mcqCount) {
        for (TestSubject existing : subjects) {
            if (existing.getSubject().getSubjectId() == subject.getSubjectId()) {
                existing.setMcqCount(mcqCount);
                return existing;
            }
        }
        TestSubject testSubject = new TestSubject();
        testSubject.setSubject(subject);
        testSubject.setMcqCount(mcqCount);
        subjects.add(testSubject);
        return testSubject;
    }

    public void setMarkingScheme(double marksPerCorrect, double deductionPerWrong) {
        this.marksPerCorrect = marksPerCorrect;
        this.deductionPerWrong = deductionPerWrong;
    }

    public double calculateMaxMarks() {
        double max = 0;
        for (TestSubject testSubject : subjects) {
            max = max + testSubject.calculateMaxMarks(marksPerCorrect);
        }
        return max;
    }

    public double calculateScore(int correct, int wrong) {
        double score = correct * marksPerCorrect - wrong * deductionPerWrong;
        return Math.round(score * 100) / 100.0;
    }

    public MarksSheet createSheet(String batchCode) {
        MarksSheet sheet = new MarksSheet();
        sheet.setTest(this);
        for (Batch batch : batches) {
            if (batch.getBatchCode().equals(batchCode)) {
                sheet.setBatch(batch);
            }
        }
        sheet.setStatus(MarksStatus.InProgress);
        return sheet;
    }

    public boolean allSheetsSubmitted(List<MarksSheet> sheets) {
        for (Batch batch : batches) {
            boolean submitted = false;
            for (MarksSheet sheet : sheets) {
                if (sheet.getBatch().getBatchCode().equals(batch.getBatchCode()) && sheet.getStatus() == MarksStatus.Submitted) {
                    submitted = true;
                }
            }
            if (!submitted) {
                return false;
            }
        }
        return true;
    }

    public void reopen() {
        status = TestStatus.Held;
    }

    public int getTestId() {
        return testId;
    }

    public void setTestId(int testId) {
        this.testId = testId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public TestType getType() {
        return type;
    }

    public void setType(TestType type) {
        this.type = type;
    }

    public LocalDate getTestDate() {
        return testDate;
    }

    public void setTestDate(LocalDate testDate) {
        this.testDate = testDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public String getSyllabus() {
        return syllabus;
    }

    public void setSyllabus(String syllabus) {
        this.syllabus = syllabus;
    }

    public double getMarksPerCorrect() {
        return marksPerCorrect;
    }

    public void setMarksPerCorrect(double marksPerCorrect) {
        this.marksPerCorrect = marksPerCorrect;
    }

    public double getDeductionPerWrong() {
        return deductionPerWrong;
    }

    public void setDeductionPerWrong(double deductionPerWrong) {
        this.deductionPerWrong = deductionPerWrong;
    }

    public TestStatus getStatus() {
        return status;
    }

    public void setStatus(TestStatus status) {
        this.status = status;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public List<Batch> getBatches() {
        return batches;
    }

    public void setBatches(List<Batch> batches) {
        this.batches = batches;
    }

    public List<TestSubject> getSubjects() {
        return subjects;
    }

    public void setSubjects(List<TestSubject> subjects) {
        this.subjects = subjects;
    }

    @Override
    public String toString() {
        return title + " (" + testDate + ", " + status + ")";
    }
}
