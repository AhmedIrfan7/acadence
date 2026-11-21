package com.acadence.bl.report;

import com.acadence.bl.document.Printable;
import com.acadence.db.dao.ReportDAO;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public abstract class Report implements Printable {
    protected String title;
    protected String branchCode;
    protected String batchCode;
    protected LocalDate fromDate;
    protected LocalDate toDate;
    protected int testId;
    protected List<String[]> rows = new ArrayList<>();
    protected String totals = "";
    protected List<String> highlights = new ArrayList<>();

    public void setFilters(String batchCode, LocalDate fromDate, LocalDate toDate, int testId) {
        this.batchCode = batchCode;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.testId = testId;
    }

    public final void run(ReportDAO reportDAO) {
        rows = new ArrayList<>();
        highlights = new ArrayList<>();
        totals = "";
        loadRows(reportDAO);
        calculateTotals();
        findHighlights();
    }

    protected abstract void loadRows(ReportDAO reportDAO);

    protected abstract void calculateTotals();

    protected abstract void findHighlights();

    public abstract List<String> getFilters();

    public abstract String[] getHeaders();

    @Override
    public String getTitle() {
        String scope = "All branches";
        if (branchCode != null) {
            scope = "Branch " + branchCode;
        }
        if (batchCode != null) {
            scope = scope + ", batch " + batchCode;
        }
        return title + " - " + scope;
    }

    @Override
    public List<String[]> getRows() {
        List<String[]> all = new ArrayList<>(rows);
        int columns = getHeaders().length;
        all.add(line(columns, "Totals: " + totals));
        for (String highlight : highlights) {
            all.add(line(columns, "Highlight: " + highlight));
        }
        return all;
    }

    public List<String[]> getDataRows() {
        return rows;
    }

    public String getTotals() {
        return totals;
    }

    public List<String> getHighlights() {
        return highlights;
    }

    public void setBranchCode(String branchCode) {
        this.branchCode = branchCode;
    }

    private String[] line(int columns, String text) {
        String[] line = new String[columns];
        line[0] = text;
        for (int i = 1; i < columns; i++) {
            line[i] = "";
        }
        return line;
    }
}
