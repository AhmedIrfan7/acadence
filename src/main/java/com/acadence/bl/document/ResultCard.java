package com.acadence.bl.document;

import com.acadence.bl.model.Enrollment;
import com.acadence.bl.model.RankScope;
import com.acadence.bl.model.Ranking;
import com.acadence.bl.model.ResultCardIssue;
import com.acadence.bl.model.SubjectScore;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestResult;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ResultCard implements Printable {
    private double attendancePercent;
    private RankScope rankScope;
    private TestResult result;
    private ResultCardIssue issue;

    public ResultCard(TestResult result, double attendancePercent, RankScope rankScope) {
        this.result = result;
        this.attendancePercent = attendancePercent;
        this.rankScope = rankScope;
    }

    public double calculatePercentage() {
        double max = result.getSheet().getTest().calculateMaxMarks();
        if (max == 0) {
            return 0;
        }
        return Math.round(result.getTotalScore() / max * 10000) / 100.0;
    }

    public ResultCardIssue createIssue(String username) {
        issue = new ResultCardIssue();
        issue.setResult(result);
        issue.setIssuedBy(username);
        issue.setIssuedAt(LocalDateTime.now());
        issue.setRankScope(rankScope);
        issue.setRevised(false);
        issue.setSuperseded(false);
        return issue;
    }

    @Override
    public String getTitle() {
        return "Acadence Academy - " + result.getSheet().getBatch().getBranch().getName() + " - Result Card";
    }

    @Override
    public String[] getHeaders() {
        return new String[] {"Subject", "Correct", "Wrong", "Score"};
    }

    @Override
    public List<String[]> getRows() {
        Test test = result.getSheet().getTest();
        List<String[]> rows = new ArrayList<>();
        String status = "";
        Enrollment enrollment = result.getStudent().getActiveEnrollment();
        if (enrollment != null) {
            status = " - " + enrollment.getStatus();
        }
        rows.add(new String[] {"Student", result.getStudent().getName() + " (" + result.getStudent().getRollNo() + ")", "", ""});
        rows.add(new String[] {"Father's name", result.getStudent().getFatherName(), "", ""});
        rows.add(new String[] {"Batch", result.getSheet().getBatch().getBatchCode() + status, "", ""});
        rows.add(new String[] {"Test", test.getTitle() + " (" + test.getTestDate() + ")", "", ""});
        if (result.isAbsent()) {
            rows.add(new String[] {"Result", "Absent", "", ""});
        } else {
            for (SubjectScore score : result.getScores()) {
                rows.add(new String[] {score.getTestSubject().getSubject().getName(), String.valueOf(score.getCorrect()),
                    String.valueOf(score.getWrong()), String.valueOf(score.getScore())});
            }
            rows.add(new String[] {"Total", "", "", result.getTotalScore() + " / " + test.calculateMaxMarks()
                    + " (" + calculatePercentage() + "%)"});
            Ranking headline = result.getRanking(rankScope);
            Ranking batch = result.getRanking(RankScope.Batch);
            if (headline != null) {
                rows.add(new String[] {rankScope + " rank", String.valueOf(headline.getRank()), "Percentile",
                    String.valueOf(headline.getPercentile())});
            }
            if (batch != null) {
                rows.add(new String[] {"Batch rank", String.valueOf(batch.getRank()), "", ""});
            }
        }
        String attendance = "-";
        if (attendancePercent >= 0) {
            attendance = attendancePercent + "%";
        }
        rows.add(new String[] {"Attendance (month of the test)", attendance, "", ""});
        if (issue != null && issue.isRevised()) {
            rows.add(new String[] {"Card", "REVISED (results were corrected)", "", ""});
        }
        return rows;
    }

    public double getAttendancePercent() {
        return attendancePercent;
    }

    public RankScope getRankScope() {
        return rankScope;
    }

    public TestResult getResult() {
        return result;
    }
}
