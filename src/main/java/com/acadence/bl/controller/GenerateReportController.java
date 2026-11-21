package com.acadence.bl.controller;

import com.acadence.bl.document.DocumentExporter;
import com.acadence.bl.document.ExportFormat;
import com.acadence.bl.document.Printable;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.exception.ValidationException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.Role;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestStatus;
import com.acadence.bl.report.Report;
import com.acadence.bl.report.ReportFactory;
import com.acadence.bl.report.ReportType;
import com.acadence.bl.security.UserSession;
import com.acadence.bl.util.Validator;
import com.acadence.db.DAOFactory;
import com.acadence.db.dao.ReportDAO;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class GenerateReportController {
    private ReportDAO reportDAO = DAOFactory.getReportDAO();
    private DocumentExporter exporter;
    private Report report;
    private String branchCode;
    private boolean ran;

    public GenerateReportController() {
        UserSession.getInstance().checkPermission("UC-13");
        branchCode = UserSession.getInstance().getBranchCodes().get(0);
        if (isAdministrator()) {
            branchCode = null;
        }
    }

    public ReportType[] generateReport() {
        report = null;
        ran = false;
        return ReportType.values();
    }

    public boolean isAdministrator() {
        return UserSession.getInstance().getCurrentUser().getRole() == Role.Administrator;
    }

    public void setBranch(String branchCode) {
        if (!isAdministrator()) {
            throw new BusinessRuleException("The branch is fixed to your own branch.");
        }
        this.branchCode = branchCode;
    }

    public List<String> selectReportType(ReportType reportType) {
        if (reportType == null) {
            throw new ValidationException("reportType", "Select a report type.");
        }
        report = ReportFactory.create(reportType);
        ran = false;
        List<String> filters = report.getFilters();
        return filters;
    }

    public Report runReport(String batchCode, LocalDate fromDate, LocalDate toDate, int testId) {
        if (report == null) {
            throw new BusinessRuleException("Select a report type first.");
        }
        if (report.getFilters().contains("dateRange")) {
            Validator.validateDateRange(fromDate, toDate);
        }
        if (report.getFilters().contains("test") && testId <= 0) {
            throw new ValidationException("test", "Select a finalized test.");
        }
        report.setBranchCode(branchCode);
        report.setFilters(batchCode, fromDate, toDate, testId);
        report.run(reportDAO);
        ran = !report.getDataRows().isEmpty();
        if (!ran) {
            throw new BusinessRuleException("No records match these filters. Change the filters and run again.");
        }
        return report;
    }

    public File exportReport(ExportFormat format) {
        if (report == null || !ran) {
            throw new BusinessRuleException("Run the report first.");
        }
        if (format == null) {
            throw new ValidationException("format", "Select PDF or CSV.");
        }
        exporter = format.createExporter();
        File file = new File("output", "report-" + System.currentTimeMillis() + "." + format.name().toLowerCase());
        List<Printable> documents = new ArrayList<>();
        documents.add(report);
        exporter.export(documents, file);
        reportDAO.logExport(report.getTitle(), format, UserSession.getInstance().getCurrentUser().getUsername());
        return file;
    }

    public List<Batch> getBatches() {
        List<Batch> batches = new ArrayList<>();
        for (String code : UserSession.getInstance().getBranchCodes()) {
            if (branchCode == null || branchCode.equals(code)) {
                batches.addAll(DAOFactory.getBatchDAO().findOpenBatches(code, null));
            }
        }
        return batches;
    }

    public List<Test> getFinalizedTests() {
        List<Test> tests = new ArrayList<>();
        List<Integer> ids = new ArrayList<>();
        for (String code : UserSession.getInstance().getBranchCodes()) {
            if (branchCode == null || branchCode.equals(code)) {
                for (Test test : DAOFactory.getTestDAO().findTestsOfBranch(code)) {
                    if (test.getStatus() == TestStatus.Finalized && !ids.contains(test.getTestId())) {
                        ids.add(test.getTestId());
                        tests.add(test);
                    }
                }
            }
        }
        return tests;
    }
}
