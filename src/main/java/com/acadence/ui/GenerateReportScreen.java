package com.acadence.ui;

import com.acadence.bl.controller.GenerateReportController;
import com.acadence.bl.document.ExportFormat;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.Branch;
import com.acadence.bl.model.Test;
import com.acadence.bl.report.Report;
import com.acadence.bl.report.ReportType;
import com.acadence.bl.security.UserSession;
import java.io.File;
import java.time.LocalDate;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

public class GenerateReportScreen extends BaseScreen {
    private static final String ALL = "All";

    @FXML
    private ComboBox<ReportType> typeBox;
    @FXML
    private ComboBox<String> branchBox;
    @FXML
    private HBox filterBox;
    @FXML
    private ComboBox<String> batchBox;
    @FXML
    private DatePicker fromPicker;
    @FXML
    private DatePicker toPicker;
    @FXML
    private ComboBox<Test> testBox;
    @FXML
    private Label reportTitle;
    @FXML
    private TableView<String[]> reportTable;
    @FXML
    private Label totalsLabel;
    @FXML
    private ListView<String> highlightList;
    @FXML
    private ComboBox<ExportFormat> formatBox;
    @FXML
    private Label exportLabel;

    private GenerateReportController controller = new GenerateReportController();

    @FXML
    private void initialize() {
        formatBox.getItems().addAll(ExportFormat.values());
        formatBox.setValue(ExportFormat.PDF);
        if (controller.isAdministrator()) {
            branchBox.getItems().add("All branches");
            for (Branch branch : UserSession.getInstance().getCurrentUser().getBranches()) {
                branchBox.getItems().add(branch.getBranchCode());
            }
        } else {
            branchBox.getItems().addAll(UserSession.getInstance().getBranchCodes());
            branchBox.setDisable(true);
        }
        branchBox.getSelectionModel().selectFirst();
        branchBox.valueProperty().addListener((obs, old, value) -> run(() -> {
            controller.setBranch(value == null || value.startsWith("All") ? null : value);
            fillFilters();
        }));
        registerField("reportType", typeBox);
        registerField("fromDate", fromPicker);
        registerField("toDate", toPicker);
        registerField("test", testBox);
        registerField("format", formatBox);
        onGenerateReport();
        onThisMonth();
    }

    public void onGenerateReport() {
        run(() -> {
            typeBox.getItems().setAll(controller.generateReport());
            fillFilters();
        });
    }

    public void onSelectReportType() {
        run(() -> {
            List<String> filters = controller.selectReportType(typeBox.getValue());
            filterBox.setDisable(false);
            batchBox.setDisable(!filters.contains("batch"));
            fromPicker.setDisable(!filters.contains("dateRange"));
            toPicker.setDisable(!filters.contains("dateRange"));
            testBox.setDisable(!filters.contains("test"));
            reportTable.getItems().clear();
            reportTable.getColumns().clear();
            totalsLabel.setText("");
            highlightList.getItems().clear();
            exportLabel.setText("");
            reportTitle.setText(typeBox.getValue() + ": set the filters " + filters + " and run the report.");
        });
    }

    public void onRunReport() {
        run(() -> {
            String batch = batchBox.getValue() == null || batchBox.getValue().equals(ALL) ? null : batchBox.getValue();
            int testId = testBox.getValue() == null ? 0 : testBox.getValue().getTestId();
            reportTable.getItems().clear();
            totalsLabel.setText("");
            highlightList.getItems().clear();
            Report report = controller.runReport(batch, fromPicker.getValue(), toPicker.getValue(), testId);
            reportTable.getColumns().clear();
            String[] headers = report.getHeaders();
            for (int i = 0; i < headers.length; i++) {
                int column = i;
                double width = 100;
                if (i == 1) {
                    width = 140;
                }
                if (headers[i].equals("Subjects")) {
                    width = 430;
                }
                addColumn(reportTable, headers[i], width, row -> row[column]);
            }
            reportTable.getItems().setAll(report.getDataRows());
            reportTitle.setText(report.getTitle());
            totalsLabel.setText("Totals: " + report.getTotals());
            highlightList.getItems().setAll(report.getHighlights());
            exportLabel.setText("");
        });
    }

    public void onExportReport() {
        run(() -> {
            File file = controller.exportReport(formatBox.getValue());
            exportLabel.setText("Saved and logged: " + file.getPath());
        });
    }

    public void onThisMonth() {
        fromPicker.setValue(LocalDate.now().withDayOfMonth(1));
        toPicker.setValue(LocalDate.now());
    }

    public void onLastMonth() {
        LocalDate first = LocalDate.now().minusMonths(1).withDayOfMonth(1);
        fromPicker.setValue(first);
        toPicker.setValue(first.plusMonths(1).minusDays(1));
    }

    private void fillFilters() {
        batchBox.getItems().setAll(ALL);
        for (Batch batch : controller.getBatches()) {
            batchBox.getItems().add(batch.getBatchCode());
        }
        batchBox.setValue(ALL);
        testBox.getItems().setAll(controller.getFinalizedTests());
    }

    @Override
    public String getTitle() {
        return "UC-13 Generate Report";
    }
}
