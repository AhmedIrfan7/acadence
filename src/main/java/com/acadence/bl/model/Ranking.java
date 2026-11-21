package com.acadence.bl.model;

public class Ranking {
    private int rankingId;
    private RankScope scope;
    private int rank;
    private double percentile;

    public int getRankingId() {
        return rankingId;
    }

    public void setRankingId(int rankingId) {
        this.rankingId = rankingId;
    }

    public RankScope getScope() {
        return scope;
    }

    public void setScope(RankScope scope) {
        this.scope = scope;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public double getPercentile() {
        return percentile;
    }

    public void setPercentile(double percentile) {
        this.percentile = percentile;
    }
}
