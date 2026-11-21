package com.acadence.db.dao;

import com.acadence.bl.document.ExportFormat;
import java.time.LocalDate;
import java.util.List;

public interface ReportDAO {

    List<String[]> findAttendanceRows(String branchCode, String batchCode, LocalDate from, LocalDate to);

    List<String[]> findResultRows(String branchCode, int testId, String batchCode);

    List<String[]> findFeeRows(String branchCode, String batchCode, LocalDate from, LocalDate to);

    void logExport(String title, ExportFormat format, String username);
}
