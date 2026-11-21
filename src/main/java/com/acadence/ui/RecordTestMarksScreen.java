package com.acadence.ui;

import com.acadence.bl.controller.RecordTestMarksController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.MarksSheet;
import com.acadence.bl.model.SubjectScore;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestResult;
import com.acadence.bl.model.TestSubject;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.stage.FileChooser;

public class RecordTestMarksScreen extends BaseScreen {
    @FXML
    private ComboBox<Test> testBox;
    @FXML
    private ComboBox<Batch> batchBox;
    @FXML
    private Label sheetLabel;
    @FXML
    private TableView<TestResult> resultTable;
    @FXML
    private Label rowLabel;
    @FXML
    private FlowPane countPane;
    @FXML
    private Label statusLabel;
    @FXML
    private TextField fileField;
    @FXML
    private ListView<String> importList;

    private RecordTestMarksController controller = new RecordTestMarksController();
    private List<TextField> correctFields = new ArrayList<>();
    private List<TextField> wrongFields = new ArrayList<>();

    @FXML
    private void initialize() {
        testBox.valueProperty().addListener((obs, old, test) -> {
            batchBox.getItems().clear();
            if (test != null) {
                batchBox.getItems().addAll(test.getBatches());
                batchBox.getSelectionModel().selectFirst();
            }
        });
        resultTable.getSelectionModel().selectedItemProperty().addListener((obs, old, result) -> showRow(result));
        registerField("file", fileField);
        onRecordMarks();
    }

    public void onRecordMarks() {
        run(() -> {
            List<Test> tests = controller.recordMarks();
            testBox.getItems().setAll(tests);
            if (tests.isEmpty()) {
                statusLabel.setText("No test is ready for marks entry.");
            }
        });
    }

    public void onSelectTestBatch() {
        run(() -> {
            if (testBox.getValue() == null) {
                throw new BusinessRuleException("Select a test.");
            }
            String batchCode = batchBox.getValue() == null ? null : batchBox.getValue().getBatchCode();
            MarksSheet sheet = controller.selectTestBatch(testBox.getValue().getTestId(), batchCode);
            buildTable(sheet);
            importList.getItems().clear();
            showStatus();
            resultTable.getSelectionModel().selectFirst();
        });
    }

    public void onEnterCounts() {
        TestResult row = resultTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (row == null) {
                throw new BusinessRuleException("Select a student row.");
            }
            int size = correctFields.size();
            int[] correct = new int[size];
            int[] wrong = new int[size];
            for (int i = 0; i < size; i++) {
                correct[i] = readInt(correctFields.get(i), "correct" + i, "Correct count");
                wrong[i] = readInt(wrongFields.get(i), "wrong" + i, "Wrong count");
            }
            double total = controller.enterCounts(row.getStudent().getRollNo(), correct, wrong);
            statusLabel.setText(row.getStudent().getRollNo() + ": total " + total + " (not saved yet).");
            nextRow();
        });
    }

    public void onMarkAbsent() {
        TestResult row = resultTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (row == null) {
                throw new BusinessRuleException("Select a student row.");
            }
            controller.markAbsent(row.getStudent().getRollNo());
            statusLabel.setText(row.getStudent().getRollNo() + " marked Absent (not saved yet).");
            nextRow();
        });
    }

    public void onSaveSheet() {
        run(() -> {
            controller.saveSheet();
            showStatus();
            statusLabel.setText("Marks saved. Status: " + controller.getSheet().getStatus() + ".");
        });
    }

    public void onSubmitMarks() {
        run(() -> {
            controller.submitMarks();
            showStatus();
            resultTable.refresh();
            statusLabel.setText("Marks locked (Submitted). The Branch Manager was notified.");
        });
    }

    public void onBrowse() {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File file = chooser.showOpenDialog(AcadenceApp.getCurrent().getStage());
        if (file != null) {
            fileField.setText(file.getPath());
        }
    }

    public void onImportMarks() {
        run(() -> {
            File file = text(fileField).isEmpty() ? null : new File(text(fileField));
            List<String> messages = controller.importMarks(file);
            importList.getItems().setAll(messages);
        });
    }

    public void onAcceptImportedRows() {
        run(() -> {
            controller.acceptImportedRows();
            resultTable.refresh();
            showRow(resultTable.getSelectionModel().getSelectedItem());
            statusLabel.setText("Imported rows were calculated. Press Save sheet to store them.");
        });
    }

    private void buildTable(MarksSheet sheet) {
        resultTable.getColumns().clear();
        countPane.getChildren().clear();
        correctFields.clear();
        wrongFields.clear();
        addColumn(resultTable, "Roll number", 110, result -> result.getStudent().getRollNo());
        addColumn(resultTable, "Name", 130, result -> result.getStudent().getName());
        int index = 0;
        for (TestSubject ts : sheet.getTest().getSubjects()) {
            addColumn(resultTable, ts.getSubject().getName() + " (" + ts.getMcqCount() + ")", 110, result -> scoreText(result, ts));
            Label label = new Label(ts.getSubject().getName() + " (correct, wrong)");
            TextField correct = new TextField();
            correct.setPromptText("correct");
            correct.setPrefWidth(62);
            TextField wrong = new TextField();
            wrong.setPromptText("wrong");
            wrong.setPrefWidth(62);
            wrong.setOnAction(event -> onEnterCounts());
            correct.setOnAction(event -> onEnterCounts());
            registerField("correct" + index, correct);
            registerField("wrong" + index, wrong);
            correctFields.add(correct);
            wrongFields.add(wrong);
            countPane.getChildren().addAll(label, correct, wrong);
            index++;
        }
        addColumn(resultTable, "Total", 70, result -> totalText(result));
        resultTable.getItems().setAll(sheet.getResults());
    }

    private void showRow(TestResult result) {
        if (result == null) {
            return;
        }
        rowLabel.setText(result.getStudent().getRollNo() + " - " + result.getStudent().getName()
                + (result.isAbsent() ? " (Absent)" : ""));
        for (int i = 0; i < correctFields.size(); i++) {
            correctFields.get(i).clear();
            wrongFields.get(i).clear();
        }
        int i = 0;
        for (TestSubject ts : controller.getSheet().getTest().getSubjects()) {
            for (SubjectScore score : result.getScores()) {
                if (score.getTestSubject().getTestSubjectId() == ts.getTestSubjectId() || score.getTestSubject() == ts) {
                    correctFields.get(i).setText(String.valueOf(score.getCorrect()));
                    wrongFields.get(i).setText(String.valueOf(score.getWrong()));
                }
            }
            i++;
        }
        if (!correctFields.isEmpty()) {
            correctFields.get(0).requestFocus();
        }
    }

    private void nextRow() {
        resultTable.refresh();
        int index = resultTable.getSelectionModel().getSelectedIndex();
        if (index < resultTable.getItems().size() - 1) {
            resultTable.getSelectionModel().select(index + 1);
            resultTable.scrollTo(index + 1);
        }
    }

    private void showStatus() {
        MarksSheet sheet = controller.getSheet();
        String text = sheet.getTest().getTitle() + " - " + sheet.getBatch().getBatchCode() + " - status " + sheet.getStatus()
                + ", max marks " + sheet.getTest().calculateMaxMarks() + ", scheme +" + sheet.getTest().getMarksPerCorrect()
                + " / -" + sheet.getTest().getDeductionPerWrong();
        if (controller.isReadOnly()) {
            text = text + " (read-only)";
        }
        sheetLabel.setText(text);
        countPane.setDisable(controller.isReadOnly());
    }

    private String scoreText(TestResult result, TestSubject ts) {
        for (SubjectScore score : result.getScores()) {
            if (score.getTestSubject().getTestSubjectId() == ts.getTestSubjectId() || score.getTestSubject() == ts) {
                return score.getCorrect() + "/" + score.getWrong() + " = " + score.getScore();
            }
        }
        return "";
    }

    private String totalText(TestResult result) {
        if (result.isAbsent()) {
            return "Absent";
        }
        if (result.getScores().isEmpty()) {
            return "";
        }
        return String.valueOf(result.getTotalScore());
    }

    @Override
    public String getTitle() {
        return "UC-07 Record Test Marks";
    }
}
