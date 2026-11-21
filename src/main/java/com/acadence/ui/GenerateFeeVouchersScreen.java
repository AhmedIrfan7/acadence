package com.acadence.ui;

import com.acadence.bl.controller.GenerateFeeVouchersController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.Enrollment;
import com.acadence.bl.model.EnrollmentStatus;
import com.acadence.bl.model.Student;
import java.io.File;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class GenerateFeeVouchersScreen extends BaseScreen {
    @FXML
    private ComboBox<String> monthBox;
    @FXML
    private VBox batchChoices;
    @FXML
    private DatePicker issueDatePicker;
    @FXML
    private DatePicker dueDatePicker;
    @FXML
    private Label dateLabel;
    @FXML
    private Label listLabel;
    @FXML
    private TableView<Student> studentTable;
    @FXML
    private TextField reasonField;
    @FXML
    private Button printButton;
    @FXML
    private Label resultLabel;

    private GenerateFeeVouchersController controller = new GenerateFeeVouchersController();
    private List<CheckBox> batchChecks = new ArrayList<>();

    @FXML
    private void initialize() {
        YearMonth now = YearMonth.now();
        monthBox.getItems().addAll(now.toString(), now.plusMonths(1).toString(), now.plusMonths(2).toString());
        monthBox.valueProperty().addListener((obs, old, value) -> defaultDates());
        addColumn(studentTable, "Roll number", 115, Student::getRollNo);
        addColumn(studentTable, "Name", 150, Student::getName);
        addColumn(studentTable, "Batch(es)", 140, student -> batches(student));
        addColumn(studentTable, "Monthly fee", 90, Student::calculateMonthlyFee);
        addColumn(studentTable, "Discount", 75, student -> discount(student));
        addColumn(studentTable, "Unpaid arrears", 105, student -> controller.getArrears(student.getRollNo()));
        addColumn(studentTable, "Status", 260, student -> status(student));
        registerField("month", monthBox);
        registerField("issueDate", issueDatePicker);
        registerField("dueDate", dueDatePicker);
        registerField("reason", reasonField);
        onGenerateVouchers();
    }

    public void onGenerateVouchers() {
        run(() -> {
            controller.generateVouchers();
            batchChoices.getChildren().clear();
            batchChecks.clear();
            for (Batch batch : controller.getBatches()) {
                CheckBox check = new CheckBox(batch.getBatchCode() + " - " + batch.getName());
                check.setUserData(batch.getBatchCode());
                batchChecks.add(check);
                batchChoices.getChildren().add(check);
            }
            monthBox.getSelectionModel().select(1);
        });
    }

    public void onWholeBranch() {
        for (CheckBox check : batchChecks) {
            check.setSelected(true);
        }
    }

    public void onSelectMonthAndScope() {
        run(() -> {
            List<String> codes = new ArrayList<>();
            for (CheckBox check : batchChecks) {
                if (check.isSelected()) {
                    codes.add((String) check.getUserData());
                }
            }
            LocalDate month = monthBox.getValue() == null ? null : YearMonth.parse(monthBox.getValue()).atDay(1);
            List<Student> students = controller.selectMonthAndScope(month, codes);
            studentTable.getItems().setAll(students);
            printButton.setDisable(true);
            listLabel.setText("3. Students due a voucher for " + monthBox.getValue() + ": " + students.size()
                    + ". Skipped (already have a voucher): " + controller.getSkipped() + ".");
            resultLabel.setText("");
        });
    }

    public void onSetDates() {
        run(() -> {
            controller.setDates(issueDatePicker.getValue(), dueDatePicker.getValue());
            dateLabel.setText("Dates set: issue " + issueDatePicker.getValue() + ", due " + dueDatePicker.getValue() + ".");
        });
    }

    public void onExcludeStudent() {
        Student selected = studentTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a student in the list.");
            }
            controller.excludeStudent(selected.getRollNo(), text(reasonField));
            reasonField.clear();
            studentTable.refresh();
        });
    }

    public void onConfirmVouchers() {
        run(() -> {
            int count = controller.confirmVouchers();
            resultLabel.setText(count + " voucher(s) generated, total Rs " + controller.getTotalAmount()
                    + ". Fee-due notifications were created. Unpaid arrears stay owed on the earlier vouchers.");
            printButton.setDisable(false);
        });
    }

    public void onPrintVouchers() {
        run(() -> {
            File file = controller.printVouchers();
            resultLabel.setText(resultLabel.getText() + "\nThree-part slips saved: " + file.getPath());
        });
    }

    private void defaultDates() {
        if (monthBox.getValue() == null || controller.getAcademy() == null) {
            return;
        }
        LocalDate first = YearMonth.parse(monthBox.getValue()).atDay(1);
        issueDatePicker.setValue(first);
        dueDatePicker.setValue(first.withDayOfMonth(controller.getAcademy().getFeeDueDay()));
        dateLabel.setText("Default due day " + controller.getAcademy().getFeeDueDay() + " comes from the academy settings.");
    }

    private String batches(Student student) {
        List<String> codes = new ArrayList<>();
        for (Enrollment enrollment : student.getEnrollments()) {
            if (enrollment.getStatus() == EnrollmentStatus.Active) {
                codes.add(enrollment.getBatch().getBatchCode());
            }
        }
        return String.join(", ", codes);
    }

    private String discount(Student student) {
        Enrollment enrollment = student.getActiveEnrollment();
        if (enrollment == null) {
            return "";
        }
        return enrollment.getDiscountPercent() + "%";
    }

    private String status(Student student) {
        String reason = controller.getExclusionReason(student.getRollNo());
        if (reason != null) {
            return "Left out: " + reason;
        }
        if (student.calculateMonthlyFee() == 0) {
            return "Waived (full scholarship)";
        }
        return "Due";
    }

    @Override
    public String getTitle() {
        return "UC-10 Generate Fee Vouchers";
    }
}
