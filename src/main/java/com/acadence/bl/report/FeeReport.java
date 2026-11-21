package com.acadence.bl.report;

import com.acadence.db.dao.ReportDAO;
import java.util.ArrayList;
import java.util.List;

public class FeeReport extends Report {

    public FeeReport() {
        title = "Fee Collection and Dues";
    }

    @Override
    protected void loadRows(ReportDAO reportDAO) {
        rows.addAll(reportDAO.findFeeRows(branchCode, batchCode, fromDate, toDate));
    }

    @Override
    protected void calculateTotals() {
        int billed = 0;
        int collected = 0;
        int outstanding = 0;
        for (String[] row : rows) {
            billed = billed + Integer.parseInt(row[4]);
            collected = collected + Integer.parseInt(row[5]);
            outstanding = outstanding + Integer.parseInt(row[6]);
        }
        totals = "billed Rs " + billed + ", collected Rs " + collected + ", outstanding Rs " + outstanding;
    }

    @Override
    protected void findHighlights() {
        for (String[] row : rows) {
            if (Integer.parseInt(row[7]) > 0) {
                highlights.add("Defaulter: " + row[0] + " " + row[1] + " owes Rs " + row[6] + " on " + row[7] + " overdue voucher(s)");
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
        return new String[] {"Roll number", "Name", "Batch", "Vouchers", "Billed", "Collected", "Outstanding", "Overdue vouchers"};
    }
}
