package com.acadence.ui;

import com.acadence.bl.controller.RecordFeePaymentController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.FeeVoucher;
import com.acadence.bl.model.PaymentMethod;
import com.acadence.bl.model.Student;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class RecordFeePaymentScreen extends BaseScreen {
    @FXML
    private Label studentLabel;
    @FXML
    private TableView<FeeVoucher> voucherTable;
    @FXML
    private Label dueLabel;
    @FXML
    private TextField amountField;
    @FXML
    private ComboBox<PaymentMethod> methodBox;
    @FXML
    private TextField referenceField;
    @FXML
    private Label checkLabel;
    @FXML
    private Button confirmButton;
    @FXML
    private Label receiptLabel;

    private RecordFeePaymentController controller = new RecordFeePaymentController();

    @FXML
    private void initialize() {
        methodBox.getItems().addAll(PaymentMethod.values());
        methodBox.setValue(PaymentMethod.Cash);
        voucherTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        addColumn(voucherTable, "Voucher", 140, FeeVoucher::getVoucherNo);
        addColumn(voucherTable, "Month", 90, voucher -> voucher.getBillingMonth().toString().substring(0, 7));
        addColumn(voucherTable, "Due date", 95, FeeVoucher::getDueDate);
        addColumn(voucherTable, "Total", 80, FeeVoucher::getTotalAmount);
        addColumn(voucherTable, "Paid", 80, FeeVoucher::getAmountPaid);
        addColumn(voucherTable, "Status", 90, FeeVoucher::getStatus);
        addColumn(voucherTable, "Amount due (with late fine)", 190, voucher -> controller.getAmountDue(voucher));
        registerField("vouchers", voucherTable);
        registerField("amount", amountField);
        registerField("method", methodBox);
        registerField("reference", referenceField);
        onRecordPayment();
    }

    public void onRecordPayment() {
        run(() -> controller.recordPayment());
    }

    public void onFindStudent() {
        run(() -> {
            Student student = FindStudentDialog.create().showAndWait();
            if (student == null) {
                return;
            }
            clear();
            studentLabel.setText(student.getRollNo() + " - " + student.getName());
            voucherTable.getItems().setAll(controller.listOutstandingVouchers(student));
        });
    }

    public void startFromRegistration(String rollNo, String voucherNo) {
        run(() -> {
            controller.startFromRegistration(rollNo, voucherNo);
            Student student = controller.getStudent();
            studentLabel.setText(student.getRollNo() + " - " + student.getName() + " (from registration)");
            voucherTable.getItems().setAll(controller.listOutstandingVouchers(student));
            for (FeeVoucher voucher : voucherTable.getItems()) {
                if (voucher.getVoucherNo().equals(voucherNo)) {
                    voucherTable.getSelectionModel().select(voucher);
                }
            }
            onSelectVouchers();
        });
    }

    public void onSelectVouchers() {
        List<FeeVoucher> chosen = new ArrayList<>(voucherTable.getSelectionModel().getSelectedItems());
        run(() -> {
            List<String> numbers = new ArrayList<>();
            for (FeeVoucher voucher : chosen) {
                numbers.add(voucher.getVoucherNo());
            }
            controller.selectVouchers(numbers);
            dueLabel.setText("Amount due: Rs " + controller.getTotalDue());
            amountField.setText(String.valueOf(controller.getTotalDue()));
            confirmButton.setDisable(true);
        });
    }

    public void onEnterPayment() {
        run(() -> {
            confirmButton.setDisable(true);
            controller.enterPayment(readInt(amountField, "amount", "Amount"), methodBox.getValue(), text(referenceField));
            checkLabel.getStyleClass().setAll("label", "ok-text");
            checkLabel.setText("Payment is valid. Press Confirm payment to save it and print the receipt.");
            confirmButton.setDisable(false);
        });
    }

    public void onConfirmPayment() {
        run(() -> {
            File file = controller.confirmPayment();
            confirmButton.setDisable(true);
            receiptLabel.setText("Payment saved. Balance Rs " + controller.getBalance() + ". Receipt printed: " + file.getPath());
            List<FeeVoucher> left = new ArrayList<>();
            try {
                left = controller.listOutstandingVouchers(controller.getStudent());
            } catch (BusinessRuleException e) {
                left = new ArrayList<>();
            }
            voucherTable.getItems().setAll(left);
            dueLabel.setText("");
            checkLabel.setText("");
        });
    }

    private void clear() {
        voucherTable.getItems().clear();
        dueLabel.setText("");
        amountField.clear();
        referenceField.clear();
        checkLabel.setText("");
        receiptLabel.setText("");
        confirmButton.setDisable(true);
    }

    @Override
    public String getTitle() {
        return "UC-11 Record Fee Payment";
    }
}
