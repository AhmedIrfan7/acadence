package com.acadence.bl.model;

import java.util.ArrayList;
import java.util.List;

public class TestResult {
    private int resultId;
    private double totalScore;
    private boolean absent;
    private MarksSheet sheet;
    private Student student;
    private List<SubjectScore> scores = new ArrayList<>();
    private List<Ranking> rankings = new ArrayList<>();

    public SubjectScore addSubjectScore(TestSubject testSubject, int correct, int wrong, double score) {
        absent = false;
        for (SubjectScore existing : scores) {
            if (isSame(existing.getTestSubject(), testSubject)) {
                existing.setCorrect(correct);
                existing.setWrong(wrong);
                existing.setScore(score);
                return existing;
            }
        }
        SubjectScore subjectScore = new SubjectScore();
        subjectScore.setTestSubject(testSubject);
        subjectScore.setCorrect(correct);
        subjectScore.setWrong(wrong);
        subjectScore.setScore(score);
        scores.add(subjectScore);
        return subjectScore;
    }

    public double calculateTotal() {
        double total = 0;
        for (SubjectScore score : scores) {
            total = total + score.getScore();
        }
        totalScore = Math.round(total * 100) / 100.0;
        return totalScore;
    }

    public void markAbsent() {
        absent = true;
        scores.clear();
        totalScore = 0;
    }

    public double getScoreFor(TestSubject testSubject) {
        for (SubjectScore score : scores) {
            if (isSame(score.getTestSubject(), testSubject)) {
                return score.getScore();
            }
        }
        return 0;
    }

    private boolean isSame(TestSubject a, TestSubject b) {
        return a == b || (a.getTestSubjectId() != 0 && a.getTestSubjectId() == b.getTestSubjectId());
    }

    public Ranking getRanking(RankScope scope) {
        for (Ranking ranking : rankings) {
            if (ranking.getScope() == scope) {
                return ranking;
            }
        }
        return null;
    }

    public int getResultId() {
        return resultId;
    }

    public void setResultId(int resultId) {
        this.resultId = resultId;
    }

    public double getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(double totalScore) {
        this.totalScore = totalScore;
    }

    public boolean isAbsent() {
        return absent;
    }

    public void setAbsent(boolean absent) {
        this.absent = absent;
    }

    public MarksSheet getSheet() {
        return sheet;
    }

    public void setSheet(MarksSheet sheet) {
        this.sheet = sheet;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public List<SubjectScore> getScores() {
        return scores;
    }

    public void setScores(List<SubjectScore> scores) {
        this.scores = scores;
    }

    public List<Ranking> getRankings() {
        return rankings;
    }

    public void setRankings(List<Ranking> rankings) {
        this.rankings = rankings;
    }
}
