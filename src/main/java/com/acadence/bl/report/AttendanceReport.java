package com.acadence.bl.report;

import com.acadence.db.dao.ReportDAO;
import java.util.ArrayList;
import java.util.List;

public class AttendanceReport extends Report {
    private static final double LOW_ATTENDANCE = 75;

    public AttendanceReport() {
        title = "Attendance Summary";
    }

    @Override
    protected void loadRows(ReportDAO reportDAO) {
        for (String[] row : reportDAO.findAttendanceRows(branchCode, batchCode, fromDate, toDate)) {
            int held = Integer.parseInt(row[3]);
            int present = Integer.parseInt(row[4]);
            int late = Integer.parseInt(row[5]);
            int leave = Integer.parseInt(row[7]);
            String percent = "-";
            if (held - leave > 0) {
                percent = String.valueOf(Math.round((present + late) * 1000.0 / (held - leave)) / 10.0);
            }
            rows.add(new String[] {row[0], row[1], row[2], row[3], row[4], row[5], row[6], row[7], percent});
        }
    }

    @Override
    protected void calculateTotals() {
        int held = 0;
        int attended = 0;
        int leave = 0;
        for (String[] row : rows) {
            held = held + Integer.parseInt(row[3]);
            attended = attended + Integer.parseInt(row[4]) + Integer.parseInt(row[5]);
            leave = leave + Integer.parseInt(row[7]);
        }
        String percent = "-";
        if (held - leave > 0) {
            percent = Math.round(attended * 1000.0 / (held - leave)) / 10.0 + "%";
        }
        totals = rows.size() + " students, " + held + " attendance records, overall attendance " + percent;
    }

    @Override
    protected void findHighlights() {
        for (String[] row : rows) {
            if (!row[8].equals("-") && Double.parseDouble(row[8]) < LOW_ATTENDANCE) {
                highlights.add("Low attendance: " + row[0] + " " + row[1] + " (" + row[8] + "%)");
            }
        }
    }

    @Override
    public List<String> getFilters() {
        List<String> filters = new ArrayList<>();
        filters.add("batch");
        filters.add("dateRange");
        return filters;
    }

    @Override
    public String[] getHeaders() {
        return new String[] {"Roll number", "Name", "Batch", "Held", "Present", "Late", "Absent", "Leave", "Attendance %"};
    }
}
