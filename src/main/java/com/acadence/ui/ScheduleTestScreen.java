package com.acadence.ui;

import com.acadence.bl.controller.ScheduleTestController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.Subject;
import com.acadence.bl.model.Test;
import com.acadence.bl.model.TestSubject;
import com.acadence.bl.model.TestType;
import java.util.ArrayList;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class ScheduleTestScreen extends BaseScreen {
    @FXML
    private ComboBox<Test> testBox;
    @FXML
    private VBox batchChoices;
    @FXML
    private ComboBox<TestType> typeBox;
    @FXML
    private TextField titleField;
    @FXML
    private DatePicker datePicker;
    @FXML
    private TextField timeField;
    @FXML
    private TextField durationField;
    @FXML
    private TextArea syllabusArea;
    @FXML
    private ComboBox<Subject> subjectBox;
    @FXML
    private TextField mcqField;
    @FXML
    private TableView<TestSubject> subjectTable;
    @FXML
    private TextField marksPerCorrectField;
    @FXML
    private TextField deductionField;
    @FXML
    private Label summaryLabel;
    @FXML
    private Button confirmButton;

    private ScheduleTestController controller = new ScheduleTestController();
    private List<CheckBox> batchChecks = new ArrayList<>();

    @FXML
    private void initialize() {
        typeBox.getItems().addAll(TestType.values());
        addColumn(subjectTable, "Subject", 160, testSubject -> testSubject.getSubject().getName());
        addColumn(subjectTable, "MCQs", 80, TestSubject::getMcqCount);
        registerField("testType", typeBox);
        registerField("title", titleField);
        registerField("date", datePicker);
        registerField("time", timeField);
        registerField("duration", durationField);
        registerField("syllabus", syllabusArea);
        registerField("subject", subjectBox);
        registerField("mcqCount", mcqField);
        registerField("marksPerCorrect", marksPerCorrectField);
        registerField("deductionPerWrong", deductionField);
        onScheduleTest();
    }

    public void onScheduleTest() {
        run(() -> {
            List<Batch> batches = controller.scheduleTest();
            batchChoices.getChildren().clear();
            batchChecks.clear();
            for (Batch batch : batches) {
                CheckBox check = new CheckBox(batch.getBatchCode() + " - " + batch.getName() + " (" + batch.getCourse().getCode() + ")");
                check.setUserData(batch.getBatchCode());
                batchChecks.add(check);
                batchChoices.getChildren().add(check);
            }
            testBox.getItems().setAll(controller.getTests());
            typeBox.setValue(null);
            titleField.clear();
            datePicker.setValue(null);
            timeField.clear();
            durationField.clear();
            syllabusArea.clear();
            subjectBox.getItems().clear();
            subjectTable.getItems().clear();
            marksPerCorrectField.setText("1");
            deductionField.setText("0");
            confirmButton.setDisable(true);
            summaryLabel.setText("Select the participating batches and the test type.");
        });
    }

    public void onSelectBatches() {
        run(() -> {
            List<String> codes = new ArrayList<>();
            for (CheckBox check : batchChecks) {
                if (check.isSelected()) {
                    codes.add((String) check.getUserData());
                }
            }
            controller.selectBatches(codes, typeBox.getValue());
            confirmButton.setDisable(true);
            summaryLabel.setText("Batches accepted. Now enter the test details.");
        });
    }

    public void onEnterTestDetails() {
        run(() -> {
            List<Subject> subjects = controller.enterTestDetails(text(titleField), datePicker.getValue(),
                    readTime(timeField, "time", "Start time"), readInt(durationField, "duration", "Duration"), syllabusArea.getText());
            subjectBox.getItems().setAll(subjects);
            confirmButton.setDisable(true);
            summaryLabel.setText("Course subjects: " + subjects + ". Add each subject with its number of MCQs.");
        });
    }

    public void onAddSubject() {
        run(() -> {
            if (subjectBox.getValue() == null) {
                throw new BusinessRuleException("Select a subject.");
            }
            controller.addSubject(subjectBox.getValue().getSubjectId(), readInt(mcqField, "mcqCount", "Number of MCQs"));
            subjectTable.getItems().setAll(controller.getTest().getSubjects());
            confirmButton.setDisable(true);
            mcqField.clear();
        });
    }

    public void onRemoveSubject() {
        TestSubject selected = subjectTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a subject in the table.");
            }
            controller.removeSubject(selected);
            subjectTable.getItems().setAll(controller.getTest().getSubjects());
        });
    }

    public void onSetMarkingScheme() {
        run(() -> {
            double max = controller.setMarkingScheme(readDouble(marksPerCorrectField, "marksPerCorrect", "Marks per correct"),
                    readDouble(deductionField, "deductionPerWrong", "Deduction per wrong"));
            Test test = controller.getTest();
            int mcqs = 0;
            for (TestSubject testSubject : test.getSubjects()) {
                mcqs = mcqs + testSubject.getMcqCount();
            }
            summaryLabel.setText("Summary: " + test.getTitle() + " (" + test.getType() + ") on " + test.getTestDate() + " at "
                    + test.getStartTime() + ", " + test.getDurationMinutes() + " minutes, for " + test.getBatches().size()
                    + " batch(es). " + mcqs + " MCQs, +" + test.getMarksPerCorrect() + " / -" + test.getDeductionPerWrong()
                    + ". Maximum marks: " + max + ". No date clash.");
            confirmButton.setDisable(false);
        });
    }

    public void onConfirmTest() {
        run(() -> {
            Test saved = controller.confirmTest();
            showInfo("Test \"" + saved.getTitle() + "\" saved with status " + saved.getStatus()
                    + ". An upcoming-test notice was sent to the batches' staff.");
            onScheduleTest();
        });
    }

    public void onEditTest() {
        run(() -> {
            if (testBox.getValue() == null) {
                throw new BusinessRuleException("Select a test to edit.");
            }
            controller.editTest(testBox.getValue().getTestId());
            Test test = controller.getTest();
            List<String> codes = new ArrayList<>();
            for (Batch batch : test.getBatches()) {
                codes.add(batch.getBatchCode());
            }
            for (CheckBox check : batchChecks) {
                check.setSelected(codes.contains(check.getUserData()));
            }
            typeBox.setValue(test.getType());
            titleField.setText(test.getTitle());
            datePicker.setValue(test.getTestDate());
            timeField.setText(test.getStartTime().toString());
            durationField.setText(String.valueOf(test.getDurationMinutes()));
            syllabusArea.setText(test.getSyllabus());
            subjectBox.getItems().setAll(test.getCourse().getSubjects());
            subjectTable.getItems().setAll(test.getSubjects());
            marksPerCorrectField.setText(String.valueOf(test.getMarksPerCorrect()));
            deductionField.setText(String.valueOf(test.getDeductionPerWrong()));
            confirmButton.setDisable(true);
            if (controller.isMarksStarted()) {
                summaryLabel.setText("Marks entry has started: only the title and syllabus can change. Enter details, then Confirm.");
                confirmButton.setDisable(false);
            } else {
                summaryLabel.setText("Editing the test. Change any detail, set the marking scheme again, then Confirm.");
            }
        });
    }

    public void onCancelTest() {
        run(() -> {
            if (testBox.getValue() == null) {
                throw new BusinessRuleException("Select a test to cancel.");
            }
            if (!confirm("Cancel the test \"" + testBox.getValue().getTitle() + "\"?")) {
                return;
            }
            controller.cancelTest(testBox.getValue().getTestId());
            showInfo("The test was cancelled and the staff were notified.");
            onScheduleTest();
        });
    }

    @Override
    public String getTitle() {
        return "UC-06 Schedule Test";
    }
}
