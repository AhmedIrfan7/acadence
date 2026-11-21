package com.acadence.ui;

import com.acadence.bl.controller.FinalizeTestResultsController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.RankScope;
import com.acadence.bl.model.Ranking;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestResult;
import com.acadence.bl.model.TestStatus;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

public class FinalizeTestResultsScreen extends BaseScreen {
    @FXML
    private TableView<Test> testTable;
    @FXML
    private ComboBox<Batch> batchBox;
    @FXML
    private TextField commentField;
    @FXML
    private TextArea summaryArea;
    @FXML
    private Button confirmButton;
    @FXML
    private Label meritTitle;
    @FXML
    private TableView<TestResult> meritTable;

    private FinalizeTestResultsController controller = new FinalizeTestResultsController();
    private Map<Integer, String> statuses = new HashMap<>();

    @FXML
    private void initialize() {
        addColumn(testTable, "Test", 180, Test::getTitle);
        addColumn(testTable, "Date", 95, Test::getTestDate);
        addColumn(testTable, "Status", 85, Test::getStatus);
        addColumn(testTable, "Marks status by batch", 380, test -> statuses.get(test.getTestId()));
        addColumn(meritTable, "Rank", 50, result -> rank(result, RankScope.Academy));
        addColumn(meritTable, "Roll number", 110, result -> result.getStudent().getRollNo());
        addColumn(meritTable, "Name", 120, result -> result.getStudent().getName());
        addColumn(meritTable, "Batch", 110, result -> result.getSheet().getBatch().getBatchCode());
        addColumn(meritTable, "Total", 60, TestResult::getTotalScore);
        addColumn(meritTable, "Batch rank", 75, result -> rank(result, RankScope.Batch));
        addColumn(meritTable, "Branch rank", 80, result -> rank(result, RankScope.Branch));
        addColumn(meritTable, "Percentile", 75, result -> percentile(result));
        registerField("batch", batchBox);
        registerField("comment", commentField);
        onFinalizeResults();
    }

    public void onFinalizeResults() {
        run(() -> {
            List<Test> tests = controller.finalizeResults();
            statuses.clear();
            for (Test test : tests) {
                statuses.put(test.getTestId(), controller.getBatchStatuses(test.getTestId()));
            }
            testTable.getItems().setAll(tests);
        });
    }

    public void onSelectTest() {
        Test selected = testTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a test in the list.");
            }
            summaryArea.setText(controller.selectTest(selected.getTestId()));
            batchBox.getItems().setAll(controller.getTest().getBatches());
            boolean finalized = controller.getTest().getStatus() == TestStatus.Finalized;
            confirmButton.setDisable(!controller.isReady() || finalized);
            meritTable.getItems().clear();
            meritTitle.setText("3. Merit list");
            if (finalized) {
                showMerit(controller.getMeritList());
            }
        });
    }

    public void onConfirmFinalization() {
        run(() -> {
            List<TestResult> merit = controller.confirmFinalization();
            showMerit(merit);
            confirmButton.setDisable(true);
            onFinalizeResults();
            showInfo("The test is Finalized. Ranks and percentiles were stored at batch, branch and academy scope, "
                    + "and the batches' staff were notified.");
        });
    }

    public void onReturnMarks() {
        run(() -> {
            String code = batchBox.getValue() == null ? null : batchBox.getValue().getBatchCode();
            controller.returnMarks(code, text(commentField));
            showInfo("The marks of " + code + " were returned to the teacher with your comment.");
            commentField.clear();
            confirmButton.setDisable(true);
            onFinalizeResults();
        });
    }

    public void onRemoveBatch() {
        run(() -> {
            String code = batchBox.getValue() == null ? null : batchBox.getValue().getBatchCode();
            controller.removeBatch(code, text(commentField));
            showInfo("Batch " + code + " was removed from the test.");
            commentField.clear();
            onFinalizeResults();
            summaryArea.setText(controller.selectTest(controller.getTest().getTestId()));
            batchBox.getItems().setAll(controller.getTest().getBatches());
            confirmButton.setDisable(!controller.isReady());
        });
    }

    public void onReopenTest() {
        Test selected = testTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a test in the list.");
            }
            controller.reopenTest(selected.getTestId(), text(commentField));
            showInfo("The test was reopened. Its result cards cannot be printed until it is finalized again. "
                    + "Return the affected batch's marks to the teacher if they need correcting.");
            commentField.clear();
            meritTable.getItems().clear();
            onFinalizeResults();
            summaryArea.setText(controller.selectTest(selected.getTestId()));
            confirmButton.setDisable(!controller.isReady());
        });
    }

    private void showMerit(List<TestResult> merit) {
        meritTable.getItems().setAll(merit);
        meritTitle.setText("3. Merit list (" + merit.size() + " students appeared; equal totals share a rank)");
    }

    private String rank(TestResult result, RankScope scope) {
        Ranking ranking = result.getRanking(scope);
        if (ranking == null) {
            return "-";
        }
        return String.valueOf(ranking.getRank());
    }

    private String percentile(TestResult result) {
        Ranking ranking = result.getRanking(RankScope.Academy);
        if (ranking == null) {
            return "-";
        }
        return String.valueOf(ranking.getPercentile());
    }

    @Override
    public String getTitle() {
        return "UC-08 Finalize Test Results";
    }
}
