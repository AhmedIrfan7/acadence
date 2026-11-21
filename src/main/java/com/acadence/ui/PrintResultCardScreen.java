package com.acadence.ui;

import com.acadence.bl.controller.PrintResultCardController;
import com.acadence.bl.document.ResultCard;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.Student;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestResult;
import com.acadence.bl.model.TestStatus;
import java.io.File;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

public class PrintResultCardScreen extends BaseScreen {
    @FXML
    private Label studentLabel;
    @FXML
    private TableView<TestResult> testTable;
    @FXML
    private ComboBox<Test> finalTestBox;
    @FXML
    private ComboBox<Batch> batchBox;
    @FXML
    private Label batchLabel;
    @FXML
    private TextArea previewArea;
    @FXML
    private Button printButton;
    @FXML
    private Label printLabel;

    private PrintResultCardController controller = new PrintResultCardController();

    @FXML
    private void initialize() {
        addColumn(testTable, "Test", 180, result -> result.getSheet().getTest().getTitle());
        addColumn(testTable, "Date", 90, result -> result.getSheet().getTest().getTestDate());
        addColumn(testTable, "Total", 70, result -> result.isAbsent() ? "Absent" : String.valueOf(result.getTotalScore()));
        addColumn(testTable, "Status", 80, result -> result.getSheet().getTest().getStatus() == TestStatus.Finalized
                ? "Finalized" : "Pending");
        finalTestBox.valueProperty().addListener((obs, old, test) -> {
            batchBox.getItems().clear();
            if (test != null) {
                batchBox.getItems().addAll(test.getBatches());
                batchBox.getSelectionModel().selectFirst();
            }
        });
        onPrintResultCard();
    }

    public void onPrintResultCard() {
        run(() -> {
            controller.printResultCard();
            finalTestBox.getItems().setAll(controller.getFinalizedTests());
        });
    }

    public void onFindStudent() {
        run(() -> {
            Student student = FindStudentDialog.create().showAndWait();
            if (student == null) {
                return;
            }
            studentLabel.setText(student.getRollNo() + " - " + student.getName());
            testTable.getItems().clear();
            previewArea.clear();
            printButton.setDisable(true);
            testTable.getItems().setAll(controller.listStudentTests(student));
        });
    }

    public void onSelectTest() {
        TestResult selected = testTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a test in the list.");
            }
            ResultCard card = controller.selectTest(selected.getSheet().getTest().getTestId());
            previewArea.setText(render(card));
            printButton.setDisable(false);
            printLabel.setText("");
        });
    }

    public void onPrintCard() {
        run(() -> {
            File file = controller.printCard();
            printLabel.setText("Printed to PDF and issue recorded: " + file.getPath());
            printButton.setDisable(true);
        });
    }

    public void onSelectBatchForPrint() {
        run(() -> {
            if (finalTestBox.getValue() == null) {
                throw new BusinessRuleException("Select a finalized test.");
            }
            String code = batchBox.getValue() == null ? null : batchBox.getValue().getBatchCode();
            File file = controller.selectBatchForPrint(finalTestBox.getValue().getTestId(), code);
            batchLabel.setText("All cards of " + code + " printed in roll-number order: " + file.getPath());
        });
    }

    private String render(ResultCard card) {
        StringBuilder text = new StringBuilder(card.getTitle()).append("\n\n");
        String[] headers = card.getHeaders();
        text.append(String.format("%-32s %-28s %-12s %s%n", headers[0], headers[1], headers[2], headers[3]));
        for (String[] row : card.getRows()) {
            text.append(String.format("%-32s %-28s %-12s %s%n", row[0], row[1], row[2], row[3]));
        }
        return text.toString();
    }

    @Override
    public String getTitle() {
        return "UC-09 Print Result Card";
    }
}
