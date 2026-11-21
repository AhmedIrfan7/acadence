package com.acadence.bl.report;

public class ReportFactory {

    public static Report create(ReportType type) {
        if (type == ReportType.AttendanceSummary) {
            return new AttendanceReport();
        }
        if (type == ReportType.TestResultAnalysis) {
            return new ResultReport();
        }
        return new FeeReport();
    }
}
