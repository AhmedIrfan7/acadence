package com.acadence.bl.model;

public class TestSubject {
    private int testSubjectId;
    private int mcqCount;
    private double maxMarks;
    private Subject subject;

    public double calculateMaxMarks(double marksPerCorrect) {
        maxMarks = Math.round(mcqCount * marksPerCorrect * 100) / 100.0;
        return maxMarks;
    }

    public boolean isValidCounts(int correct, int wrong) {
        return correct >= 0 && wrong >= 0 && correct + wrong <= mcqCount;
    }

    public int getTestSubjectId() {
        return testSubjectId;
    }

    public void setTestSubjectId(int testSubjectId) {
        this.testSubjectId = testSubjectId;
    }

    public int getMcqCount() {
        return mcqCount;
    }

    public void setMcqCount(int mcqCount) {
        this.mcqCount = mcqCount;
    }

    public double getMaxMarks() {
        return maxMarks;
    }

    public void setMaxMarks(double maxMarks) {
        this.maxMarks = maxMarks;
    }

    public Subject getSubject() {
        return subject;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }
}
