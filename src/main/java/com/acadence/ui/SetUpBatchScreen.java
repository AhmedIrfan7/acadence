package com.acadence.ui;

import com.acadence.bl.controller.SetUpBatchController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.BatchType;
import com.acadence.bl.model.Branch;
import com.acadence.bl.model.Course;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.model.Subject;
import com.acadence.bl.model.TimetableSlot;
import com.acadence.bl.security.UserSession;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class SetUpBatchScreen extends BaseScreen {
    private static final DateTimeFormatter TWELVE_HOUR = DateTimeFormatter.ofPattern("h:mm a", Locale.US);

    @FXML
    private ComboBox<Branch> branchBox;
    @FXML
    private ComboBox<Batch> existingBox;
    @FXML
    private ComboBox<Course> courseBox;
    @FXML
    private ComboBox<BatchType> typeBox;
    @FXML
    private Label codeLabel;
    @FXML
    private Label subjectsLabel;
    @FXML
    private TextField nameField;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private TextField capacityField;
    @FXML
    private TextField admissionFeeField;
    @FXML
    private TextField monthlyFeeField;
    @FXML
    private ComboBox<DayOfWeek> dayBox;
    @FXML
    private TextField startTimeField;
    @FXML
    private TextField endTimeField;
    @FXML
    private ComboBox<Subject> subjectBox;
    @FXML
    private ComboBox<StaffAccount> teacherBox;
    @FXML
    private TextField roomField;
    @FXML
    private TableView<TimetableSlot> slotTable;
    @FXML
    private Button confirmButton;
    @FXML
    private Label summaryLabel;

    private SetUpBatchController controller = new SetUpBatchController();

    @FXML
    private void initialize() {
        typeBox.getItems().addAll(BatchType.values());
        dayBox.getItems().addAll(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);
        branchBox.getItems().addAll(UserSession.getInstance().getCurrentUser().getBranches());
        branchBox.getSelectionModel().selectFirst();
        branchBox.setDisable(branchBox.getItems().size() < 2);
        addColumn(slotTable, "Day", 100, TimetableSlot::getDay);
        addColumn(slotTable, "Start", 80, slot -> slot.getStartTime().format(TWELVE_HOUR));
        addColumn(slotTable, "End", 80, slot -> slot.getEndTime().format(TWELVE_HOUR));
        addColumn(slotTable, "Subject", 130, slot -> slot.getSubject().getName());
        addColumn(slotTable, "Teacher", 120, slot -> slot.getTeacher().getFullName());
        addColumn(slotTable, "Room", 65, TimetableSlot::getRoom);
        registerField("course", courseBox);
        registerField("batchType", typeBox);
        registerField("name", nameField);
        registerField("startDate", startDatePicker);
        registerField("endDate", endDatePicker);
        registerField("capacity", capacityField);
        registerField("admissionFee", admissionFeeField);
        registerField("monthlyFee", monthlyFeeField);
        registerField("day", dayBox);
        registerField("startTime", startTimeField);
        registerField("endTime", endTimeField);
        registerField("subject", subjectBox);
        registerField("teacher", teacherBox);
        registerField("room", roomField);
        onSetUpBatch();
    }

    public void onSetUpBatch() {
        run(() -> {
            if (branchBox.getValue() != null) {
                controller.setBranchCode(branchBox.getValue().getBranchCode());
            }
            List<Course> courses = controller.setUpBatch();
            courseBox.getItems().setAll(courses);
            existingBox.getItems().setAll(controller.getBatches());
            teacherBox.getItems().setAll(controller.getTeachers());
            clearForm();
        });
    }

    public void onSelectCourse() {
        run(() -> {
            String courseCode = courseBox.getValue() == null ? null : courseBox.getValue().getCode();
            Batch batch = controller.selectCourse(courseCode, typeBox.getValue());
            showCourse(batch);
            summaryLabel.setText("Now enter the batch details and fee plan.");
        });
    }

    public void onEnterBatchDetails() {
        run(() -> {
            controller.enterBatchDetails(text(nameField), startDatePicker.getValue(), endDatePicker.getValue(),
                    readInt(capacityField, "capacity", "Capacity"), readInt(admissionFeeField, "admissionFee", "Admission fee"),
                    readInt(monthlyFeeField, "monthlyFee", "Monthly fee"));
            summaryLabel.setText("Details accepted. Now add the weekly timetable slots.");
        });
    }

    public void onAddTimetableSlot() {
        run(() -> {
            confirmButton.setDisable(true);
            controller.addTimetableSlot(dayBox.getValue(), readTime(startTimeField, "startTime", "Start time"),
                    readTime(endTimeField, "endTime", "End time"), subjectBox.getValue(), teacherBox.getValue(), text(roomField));
            showSlots();
            summaryLabel.getStyleClass().setAll("label", "ok-text");
            summaryLabel.setText("Slot added. No clash found.");
        });
    }

    public void onRemoveSlot() {
        TimetableSlot selected = slotTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a slot in the timetable first.");
            }
            controller.removeTimetableSlot(selected);
            confirmButton.setDisable(true);
            showSlots();
        });
    }

    public void onEndTimetable() {
        run(() -> {
            int count = controller.endTimetable();
            Batch batch = controller.getBatch();
            String text = "Summary: " + batch.getBatchCode() + " - " + batch.getName() + ", " + batch.getType() + " "
                    + batch.getCourse().getName() + ", " + batch.getStartDate() + " to " + batch.getEndDate()
                    + ", capacity " + batch.getCapacity() + ", fees Rs " + batch.getAdmissionFee() + " admission + Rs "
                    + batch.getMonthlyFee() + " monthly.\n" + batch.getSlots().size() + " weekly slots; "
                    + count + " class sessions will be created.";
            List<Subject> missing = controller.getUnassignedSubjects();
            if (!missing.isEmpty()) {
                text = text + "\nNo teacher yet for: " + missing + ". Add slots for them, or save as Draft.";
            }
            summaryLabel.getStyleClass().setAll("label");
            summaryLabel.setText(text);
            confirmButton.setDisable(!missing.isEmpty());
        });
    }

    public void onConfirmBatch() {
        run(() -> {
            Batch saved = controller.confirmBatch();
            confirmButton.setDisable(true);
            showInfo("Batch " + saved.getBatchCode() + " saved with status " + saved.getStatus() + ". "
                    + "Its class sessions were generated and the teachers were notified.");
            onSetUpBatch();
        });
    }

    public void onSaveAsDraft() {
        run(() -> {
            controller.saveAsDraft();
            showInfo("The batch was saved as Draft. It is not open for enrollment yet.");
            onSetUpBatch();
        });
    }

    public void onEditBatch() {
        run(() -> {
            String code = existingBox.getValue() == null ? null : existingBox.getValue().getBatchCode();
            controller.editBatch(code);
            Batch batch = controller.getBatch();
            teacherBox.getItems().setAll(controller.getTeachers());
            showCourse(batch);
            courseBox.getSelectionModel().select(null);
            typeBox.setValue(batch.getType());
            nameField.setText(batch.getName());
            startDatePicker.setValue(batch.getStartDate());
            endDatePicker.setValue(batch.getEndDate());
            capacityField.setText(String.valueOf(batch.getCapacity()));
            admissionFeeField.setText(String.valueOf(batch.getAdmissionFee()));
            monthlyFeeField.setText(String.valueOf(batch.getMonthlyFee()));
            showSlots();
            summaryLabel.getStyleClass().setAll("label");
            summaryLabel.setText("Editing " + batch.getBatchCode() + ". Change the details or timetable, then End timetable and "
                    + "Confirm. Only future sessions without attendance are regenerated.");
        });
    }

    private void showCourse(Batch batch) {
        codeLabel.setText("Batch code: " + batch.getBatchCode());
        subjectsLabel.setText("Subjects: " + batch.getCourse().getSubjects());
        subjectBox.getItems().setAll(batch.getCourse().getSubjects());
    }

    private void showSlots() {
        slotTable.getItems().setAll(controller.getBatch().getSlots());
    }

    private void clearForm() {
        courseBox.setValue(null);
        typeBox.setValue(null);
        codeLabel.setText("");
        subjectsLabel.setText("");
        nameField.clear();
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
        capacityField.clear();
        admissionFeeField.clear();
        monthlyFeeField.clear();
        slotTable.getItems().clear();
        subjectBox.getItems().clear();
        confirmButton.setDisable(true);
        summaryLabel.getStyleClass().setAll("label");
        summaryLabel.setText("Select the course and batch type.");
    }

    @Override
    public String getTitle() {
        return "UC-03 Set Up Batch";
    }
}
