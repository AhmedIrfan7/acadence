package com.acadence.bl.report;

import com.acadence.db.dao.ReportDAO;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResultReport extends Report {

    public ResultReport() {
        title = "Test Result Analysis";
    }

    @Override
    protected void loadRows(ReportDAO reportDAO) {
        rows.addAll(reportDAO.findResultRows(branchCode, testId, batchCode));
    }

    @Override
    protected void calculateTotals() {
        int appeared = 0;
        int absent = 0;
        double highest = 0;
        double lowest = 0;
        double sum = 0;
        for (String[] row : rows) {
            if (row[3].equals("Absent")) {
                absent++;
            } else {
                double total = Double.parseDouble(row[3]);
                if (appeared == 0 || total > highest) {
                    highest = total;
                }
                if (appeared == 0 || total < lowest) {
                    lowest = total;
                }
                sum = sum + total;
                appeared++;
            }
        }
        totals = "appeared " + appeared + ", absent " + absent;
        if (appeared > 0) {
            totals = totals + ", highest " + highest + ", lowest " + lowest + ", average " + Math.round(sum / appeared * 100) / 100.0;
        }
    }

    @Override
    protected void findHighlights() {
        Map<String, Double> scored = new HashMap<>();
        Map<String, Double> possible = new HashMap<>();
        for (String[] row : rows) {
            if (row[8] == null) {
                continue;
            }
            for (String part : row[8].split("; ")) {
                int space = part.lastIndexOf(' ');
                String subject = part.substring(0, space);
                String[] marks = part.substring(space + 1).split("/");
                scored.put(subject, scored.getOrDefault(subject, 0.0) + Double.parseDouble(marks[0]));
                possible.put(subject, possible.getOrDefault(subject, 0.0) + Double.parseDouble(marks[1]));
            }
        }
        String weakest = null;
        double weakestPercent = 101;
        for (String subject : scored.keySet()) {
            double percent = scored.get(subject) * 100 / possible.get(subject);
            if (percent < weakestPercent) {
                weakestPercent = percent;
                weakest = subject;
            }
        }
        if (weakest != null) {
            highlights.add("Weakest subject: " + weakest + " (average " + Math.round(weakestPercent * 10) / 10.0 + "% of marks)");
        }
        if (!rows.isEmpty() && !rows.get(0)[3].equals("Absent")) {
            highlights.add("Top of the merit list: " + rows.get(0)[0] + " " + rows.get(0)[1] + " (" + rows.get(0)[3] + ")");
        }
        highlights.add("Only finalized tests are included; tests that are not finalized are left out.");
    }

    @Override
    public List<String> getFilters() {
        List<String> filters = new ArrayList<>();
        filters.add("batch");
        filters.add("test");
        return filters;
    }

    @Override
    public String[] getHeaders() {
        return new String[] {"Roll number", "Name", "Batch", "Total", "Batch rank", "Branch rank", "Academy rank", "Percentile",
            "Subjects"};
    }
}
