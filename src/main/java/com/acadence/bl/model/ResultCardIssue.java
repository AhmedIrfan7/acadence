package com.acadence.bl.model;

import java.time.LocalDateTime;

public class ResultCardIssue {
    private int issueId;
    private LocalDateTime issuedAt;
    private RankScope rankScope;
    private boolean revised;
    private boolean superseded;
    private String issuedBy;
    private TestResult result;

    public int getIssueId() {
        return issueId;
    }

    public void setIssueId(int issueId) {
        this.issueId = issueId;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(LocalDateTime issuedAt) {
        this.issuedAt = issuedAt;
    }

    public RankScope getRankScope() {
        return rankScope;
    }

    public void setRankScope(RankScope rankScope) {
        this.rankScope = rankScope;
    }

    public boolean isRevised() {
        return revised;
    }

    public void setRevised(boolean revised) {
        this.revised = revised;
    }

    public boolean isSuperseded() {
        return superseded;
    }

    public void setSuperseded(boolean superseded) {
        this.superseded = superseded;
    }

    public String getIssuedBy() {
        return issuedBy;
    }

    public void setIssuedBy(String issuedBy) {
        this.issuedBy = issuedBy;
    }

    public TestResult getResult() {
        return result;
    }

    public void setResult(TestResult result) {
        this.result = result;
    }
}
