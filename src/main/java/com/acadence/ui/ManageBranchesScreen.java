package com.acadence.ui;

import com.acadence.bl.controller.ManageBranchesController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Academy;
import com.acadence.bl.model.Branch;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.GridPane;

public class ManageBranchesScreen extends BaseScreen {
    private static final String[] CITIES = {"Abbottabad", "Faisalabad", "Gujranwala", "Hyderabad", "Islamabad", "Karachi",
        "Lahore", "Multan", "Peshawar", "Quetta", "Rawalpindi", "Sialkot"};

    @FXML
    private TableView<Branch> branchTable;
    @FXML
    private GridPane branchForm;
    @FXML
    private Label formTitle;
    @FXML
    private TextField nameField;
    @FXML
    private TextField codeField;
    @FXML
    private ComboBox<String> cityBox;
    @FXML
    private TextField addressField;
    @FXML
    private TextField phoneField;
    @FXML
    private DatePicker openingDatePicker;
    @FXML
    private Button confirmButton;
    @FXML
    private Label resultLabel;
    @FXML
    private TextField feeDueDayField;
    @FXML
    private TextField lateFineField;
    @FXML
    private CheckBox partialPaymentBox;
    @FXML
    private TextField editHoursField;
    @FXML
    private TextField absenceLimitField;

    private ManageBranchesController controller = new ManageBranchesController();
    private Map<String, int[]> openItems = new HashMap<>();

    @FXML
    private void initialize() {
        cityBox.getItems().addAll(CITIES);
        addColumn(branchTable, "Code", 70, Branch::getBranchCode);
        addColumn(branchTable, "Name", 190, Branch::getName);
        addColumn(branchTable, "City", 110, Branch::getCity);
        addColumn(branchTable, "Phone", 130, Branch::getPhone);
        addColumn(branchTable, "Opened", 100, Branch::getOpeningDate);
        addColumn(branchTable, "Status", 80, Branch::getStatus);
        addColumn(branchTable, "Active batches", 110, branch -> openItems.get(branch.getBranchCode())[0]);
        addColumn(branchTable, "Active students", 115, branch -> openItems.get(branch.getBranchCode())[1]);
        registerField("name", nameField);
        registerField("branchCode", codeField);
        registerField("city", cityBox);
        registerField("address", addressField);
        registerField("phone", phoneField);
        registerField("openingDate", openingDatePicker);
        registerField("feeDueDay", feeDueDayField);
        registerField("lateFine", lateFineField);
        registerField("attendanceEditHours", editHoursField);
        registerField("absenceAlertLimit", absenceLimitField);
        onManageBranches();
        run(this::showSettings);
    }

    public void onManageBranches() {
        run(() -> {
            openItems.clear();
            List<Branch> branches = controller.manageBranches();
            for (Branch branch : branches) {
                openItems.put(branch.getBranchCode(), controller.getOpenItems(branch.getBranchCode()));
            }
            branchTable.getItems().setAll(branches);
        });
    }

    public void onAddBranch() {
        run(() -> {
            controller.addBranch();
            nameField.clear();
            codeField.clear();
            codeField.setDisable(false);
            cityBox.setValue(null);
            addressField.clear();
            phoneField.clear();
            openingDatePicker.setValue(LocalDate.now());
            formTitle.setText("Add a new branch");
            branchForm.setDisable(false);
            confirmButton.setDisable(true);
            resultLabel.setText("");
            nameField.requestFocus();
        });
    }

    public void onEditBranch() {
        Branch selected = branchTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a branch in the list first.");
            }
            controller.editBranch(selected.getBranchCode());
            nameField.setText(selected.getName());
            codeField.setText(selected.getBranchCode());
            codeField.setDisable(true);
            cityBox.setValue(selected.getCity());
            addressField.setText(selected.getAddress());
            phoneField.setText(selected.getPhone());
            openingDatePicker.setValue(selected.getOpeningDate());
            formTitle.setText("Edit branch " + selected.getBranchCode() + " (the code is part of roll numbers, so it cannot change)");
            branchForm.setDisable(false);
            confirmButton.setDisable(true);
            resultLabel.setText("");
        });
    }

    public void onEnterBranchDetails() {
        run(() -> {
            confirmButton.setDisable(true);
            controller.enterBranchDetails(text(nameField), text(codeField).toUpperCase(), cityBox.getValue(), text(addressField),
                    text(phoneField), openingDatePicker.getValue());
            resultLabel.getStyleClass().setAll("label", "ok-text");
            resultLabel.setText("The details are valid. Press Confirm to save the branch.");
            confirmButton.setDisable(false);
        });
    }

    public void onConfirmBranch() {
        run(() -> {
            Branch saved = controller.confirmBranch();
            resultLabel.getStyleClass().setAll("label", "ok-text");
            resultLabel.setText("Branch saved: " + saved.getBranchCode() + " (status " + saved.getStatus() + ").");
            branchForm.setDisable(true);
            confirmButton.setDisable(true);
            onManageBranches();
        });
    }

    public void onCloseBranch() {
        Branch selected = branchTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a branch in the list first.");
            }
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Close branch");
            dialog.setHeaderText("Close branch " + selected.getBranchCode() + "? No record is deleted; the branch becomes Inactive.");
            dialog.setContentText("Reason:");
            Optional<String> reason = dialog.showAndWait();
            if (reason.isPresent()) {
                controller.closeBranch(selected.getBranchCode(), reason.get());
                showInfo("Branch " + selected.getBranchCode() + " is now Inactive.");
                onManageBranches();
            }
        });
    }

    public void onUpdateAcademySettings() {
        run(() -> {
            controller.updateAcademySettings(readInt(feeDueDayField, "feeDueDay", "Fee due day"),
                    readInt(lateFineField, "lateFine", "Late fine"), partialPaymentBox.isSelected(),
                    readInt(editHoursField, "attendanceEditHours", "Attendance edit window"),
                    readInt(absenceLimitField, "absenceAlertLimit", "Absence rule"));
            showInfo("The academy settings were saved for all branches.");
            showSettings();
        });
    }

    private void showSettings() {
        Academy academy = controller.getAcademy();
        feeDueDayField.setText(String.valueOf(academy.getFeeDueDay()));
        lateFineField.setText(String.valueOf(academy.getLateFine()));
        partialPaymentBox.setSelected(academy.isPartialPaymentAllowed());
        editHoursField.setText(String.valueOf(academy.getAttendanceEditHours()));
        absenceLimitField.setText(String.valueOf(academy.getAbsenceAlertLimit()));
    }

    @Override
    public String getTitle() {
        return "UC-01 Manage Branches";
    }
}
