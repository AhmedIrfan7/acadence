package com.acadence.ui;

import com.acadence.bl.controller.RegisterStudentController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.Batch;
import com.acadence.bl.model.Branch;
import com.acadence.bl.model.Gender;
import com.acadence.bl.model.Guardian;
import com.acadence.bl.model.Student;
import com.acadence.bl.security.UserSession;
import java.io.IOException;
import java.util.List;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class RegisterStudentScreen extends BaseScreen {
    @FXML
    private ComboBox<Branch> branchBox;
    @FXML
    private TextField nameField;
    @FXML
    private TextField fatherNameField;
    @FXML
    private DatePicker dobPicker;
    @FXML
    private ComboBox<Gender> genderBox;
    @FXML
    private TextField addressField;
    @FXML
    private TextField qualificationField;
    @FXML
    private ComboBox<String> targetTestBox;
    @FXML
    private TextField bFormField;
    @FXML
    private TextField guardianNameField;
    @FXML
    private ComboBox<String> relationshipBox;
    @FXML
    private TextField guardianPhoneField;
    @FXML
    private Button linkButton;
    @FXML
    private Label guardianLabel;
    @FXML
    private TableView<Student> duplicateTable;
    @FXML
    private Button useExistingButton;
    @FXML
    private Button notDuplicateButton;
    @FXML
    private TableView<Batch> batchTable;
    @FXML
    private Label feeLabel;
    @FXML
    private TextField discountField;
    @FXML
    private Button confirmButton;
    @FXML
    private Button payNowButton;
    @FXML
    private Label resultLabel;

    private RegisterStudentController controller = new RegisterStudentController();
    private String rollNo;

    @FXML
    private void initialize() {
        branchBox.getItems().addAll(UserSession.getInstance().getCurrentUser().getBranches());
        branchBox.getSelectionModel().selectFirst();
        branchBox.setDisable(branchBox.getItems().size() < 2);
        genderBox.getItems().addAll(Gender.values());
        targetTestBox.getItems().addAll("MDCAT", "ECAT");
        relationshipBox.getItems().addAll("Father", "Mother", "Brother", "Sister", "Uncle", "Guardian");
        addColumn(duplicateTable, "Roll number", 110, Student::getRollNo);
        addColumn(duplicateTable, "Name", 130, Student::getName);
        addColumn(duplicateTable, "Father's name", 130, Student::getFatherName);
        addColumn(duplicateTable, "Batch", 110, student -> student.getActiveEnrollment() == null ? ""
                : student.getActiveEnrollment().getBatch().getBatchCode());
        addColumn(batchTable, "Batch", 120, Batch::getBatchCode);
        addColumn(batchTable, "Name", 170, Batch::getName);
        addColumn(batchTable, "Seats left", 80, Batch::getSeatsLeft);
        addColumn(batchTable, "Admission fee", 100, Batch::getAdmissionFee);
        addColumn(batchTable, "Monthly fee", 100, Batch::getMonthlyFee);
        addColumn(batchTable, "Starts", 95, Batch::getStartDate);
        registerField("name", nameField);
        registerField("fatherName", fatherNameField);
        registerField("dateOfBirth", dobPicker);
        registerField("gender", genderBox);
        registerField("address", addressField);
        registerField("previousQualification", qualificationField);
        registerField("targetTest", targetTestBox);
        registerField("bFormOrCnic", bFormField);
        registerField("guardianName", guardianNameField);
        registerField("relationship", relationshipBox);
        registerField("guardianPhone", guardianPhoneField);
        registerField("batch", batchTable);
        registerField("discount", discountField);
    }

    public void onNewRegistration() {
        MainScreen.getCurrent().openScreen("RegisterStudentScreen.fxml");
    }

    public void onEnterStudentDetails() {
        run(() -> {
            if (branchBox.getValue() != null) {
                controller.setBranchCode(branchBox.getValue().getBranchCode());
            }
            controller.enterStudentDetails(text(nameField), text(fatherNameField), dobPicker.getValue(), genderBox.getValue(),
                    text(addressField), text(qualificationField), targetTestBox.getValue(), text(bFormField));
            batchTable.getItems().clear();
            duplicateTable.getItems().clear();
            confirmButton.setDisable(true);
            guardianLabel.setText("Student details are valid. Now enter the primary guardian.");
        });
    }

    public void onEnterGuardian() {
        run(() -> {
            List<Batch> batches = controller.enterGuardian(text(guardianNameField), relationshipBox.getValue(), text(guardianPhoneField));
            Guardian existing = controller.getExistingGuardian();
            linkButton.setDisable(existing == null);
            String text = "No duplicate found.";
            if (existing != null) {
                text = "This phone belongs to an existing guardian: " + existing.getName() + " (" + existing.getRelationship()
                        + "), e.g. a sibling's. The student is linked to that guardian record.";
            }
            duplicateTable.getItems().setAll(controller.getDuplicates());
            boolean hasDuplicates = !controller.getDuplicates().isEmpty();
            useExistingButton.setDisable(!hasDuplicates);
            notDuplicateButton.setDisable(!hasDuplicates);
            if (hasDuplicates) {
                text = "Possible duplicate found. Use the existing record (re-joining) or confirm it is not a duplicate.";
            }
            guardianLabel.setText(text);
            batchTable.getItems().setAll(batches);
        });
    }

    public void onLinkGuardian() {
        run(() -> {
            controller.linkGuardian(controller.getExistingGuardian().getGuardianId());
            guardianLabel.setText("Linked to guardian " + controller.getExistingGuardian().getName() + ".");
        });
    }

    public void onUseExistingStudent() {
        Student selected = duplicateTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select the existing record in the duplicates list.");
            }
            controller.useExistingStudent(selected.getRollNo());
            duplicateTable.getItems().clear();
            useExistingButton.setDisable(true);
            notDuplicateButton.setDisable(true);
            guardianLabel.setText("Using the existing record " + selected.getRollNo() + " (re-joining, no new roll number).");
            batchTable.getItems().setAll(controller.getOpenBatches());
        });
    }

    public void onConfirmNotDuplicate() {
        run(() -> {
            batchTable.getItems().setAll(controller.confirmNotDuplicate());
            duplicateTable.getItems().clear();
            useExistingButton.setDisable(true);
            notDuplicateButton.setDisable(true);
            guardianLabel.setText("Confirmed as a new student.");
        });
    }

    public void onSelectBatch() {
        Batch selected = batchTable.getSelectionModel().getSelectedItem();
        run(() -> {
            String code = selected == null ? null : selected.getBatchCode();
            Batch batch = controller.selectBatch(code);
            feeLabel.setText("Seat available (" + batch.getSeatsLeft() + " left). Fee plan: " + batch.getFeePlan()
                    + ", admission Rs " + batch.getAdmissionFee() + " + monthly Rs " + batch.getMonthlyFee() + ".");
            confirmButton.setDisable(false);
        });
    }

    public void onApplyDiscount() {
        run(() -> {
            double percent = readDouble(discountField, "discount", "Discount");
            controller.applyDiscount(percent);
            feeLabel.setText(feeLabel.getText() + " Discount " + percent + "% applied to the monthly fee.");
        });
    }

    public void onConfirmRegistration() {
        run(() -> {
            rollNo = controller.confirmRegistration();
            confirmButton.setDisable(true);
            payNowButton.setDisable(false);
            resultLabel.setText("Registered. Roll number " + rollNo + ". Admission voucher " + controller.getVoucher().getVoucherNo()
                    + " (Rs " + controller.getVoucher().getTotalAmount() + "). Slip and voucher saved: "
                    + controller.getSlipFile().getPath());
        });
    }

    public void onRecordPaymentNow() {
        run(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(RegisterStudentScreen.class.getResource("RecordFeePaymentScreen.fxml"));
                Parent root = loader.load();
                RecordFeePaymentScreen paymentScreen = loader.getController();
                paymentScreen.startFromRegistration(rollNo, controller.getVoucher().getVoucherNo());
                MainScreen.getCurrent().show(root, paymentScreen);
            } catch (IOException e) {
                throw new IllegalStateException("Could not open Record Fee Payment: " + e.getMessage(), e);
            }
        });
    }

    @Override
    public String getTitle() {
        return "UC-04 Register Student";
    }
}
