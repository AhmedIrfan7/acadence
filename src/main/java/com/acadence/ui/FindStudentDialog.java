package com.acadence.ui;

import com.acadence.bl.controller.FindStudentController;
import com.acadence.bl.model.Enrollment;
import com.acadence.bl.model.Student;
import java.io.IOException;
import java.util.List;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class FindStudentDialog extends BaseScreen {
    @FXML
    private TextField searchField;
    @FXML
    private Label messageLabel;
    @FXML
    private TableView<Student> resultTable;

    private FindStudentController controller = new FindStudentController();
    private Stage stage;
    private Student selected;

    public static FindStudentDialog create() {
        try {
            FXMLLoader loader = new FXMLLoader(FindStudentDialog.class.getResource("FindStudentDialog.fxml"));
            Parent root = loader.load();
            FindStudentDialog dialog = loader.getController();
            dialog.stage = new Stage();
            dialog.stage.initModality(Modality.APPLICATION_MODAL);
            dialog.stage.initOwner(AcadenceApp.getCurrent().getStage());
            Scene scene = new Scene(root);
            scene.getStylesheets().add(FindStudentDialog.class.getResource("acadence.css").toExternalForm());
            dialog.stage.setScene(scene);
            dialog.stage.setTitle(dialog.getTitle());
            return dialog;
        } catch (IOException e) {
            throw new IllegalStateException("Could not open the Find Student dialog: " + e.getMessage(), e);
        }
    }

    @FXML
    private void initialize() {
        addColumn(resultTable, "Roll number", 120, Student::getRollNo);
        addColumn(resultTable, "Name", 160, Student::getName);
        addColumn(resultTable, "Father's name", 150, Student::getFatherName);
        addColumn(resultTable, "Batch", 120, student -> batchOf(student));
        addColumn(resultTable, "Status", 90, student -> statusOf(student));
        resultTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                onSelectStudent();
            }
        });
        registerField("searchText", searchField);
    }

    public Student showAndWait() {
        stage.showAndWait();
        return selected;
    }

    public void onSearchStudent() {
        run(() -> {
            List<Student> students = controller.searchStudent(text(searchField));
            resultTable.getItems().setAll(students);
            if (students.isEmpty()) {
                messageLabel.setText("No student matches. Change the search, or press Cancel.");
            } else if (students.size() == 1 && text(searchField).matches("(?i)[A-Z0-9]{2,5}-[0-9]{2}-[0-9]{5}")) {
                resultTable.getSelectionModel().selectFirst();
                onSelectStudent();
            } else {
                messageLabel.setText(students.size() + " student(s) found. Select one.");
            }
        });
    }

    public void onSelectStudent() {
        Student row = resultTable.getSelectionModel().getSelectedItem();
        run(() -> {
            String rollNo = row == null ? null : row.getRollNo();
            selected = controller.selectStudent(rollNo);
            stage.close();
        });
    }

    public void onCancel() {
        selected = null;
        stage.close();
    }

    private String batchOf(Student student) {
        Enrollment enrollment = student.getActiveEnrollment();
        if (enrollment == null) {
            return "";
        }
        return enrollment.getBatch().getBatchCode();
    }

    private String statusOf(Student student) {
        Enrollment enrollment = student.getActiveEnrollment();
        if (enrollment == null) {
            return "";
        }
        return enrollment.getStatus().name();
    }

    @Override
    public String getTitle() {
        return "UC-14 Find Student";
    }
}
