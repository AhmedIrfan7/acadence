package com.acadence.ui;

import com.acadence.bl.controller.ContactGuardianController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.CallOutcome;
import com.acadence.bl.model.Notification;
import com.acadence.bl.model.NotificationType;
import com.acadence.bl.model.Student;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

public class ContactGuardianScreen extends BaseScreen {
    @FXML
    private Label listTitle;
    @FXML
    private TableView<Notification> notificationTable;
    @FXML
    private TextArea summaryArea;
    @FXML
    private Label guardianLabel;
    @FXML
    private Label phoneLabel;
    @FXML
    private ComboBox<CallOutcome> outcomeBox;
    @FXML
    private ComboBox<NotificationType> reasonBox;
    @FXML
    private TextField notesField;
    @FXML
    private Label resultLabel;

    private ContactGuardianController controller = new ContactGuardianController();

    @FXML
    private void initialize() {
        outcomeBox.getItems().addAll(CallOutcome.values());
        reasonBox.getItems().addAll(NotificationType.Absence, NotificationType.NewResult, NotificationType.FeeDue);
        reasonBox.setDisable(true);
        addColumn(notificationTable, "Type", 85, Notification::getType);
        addColumn(notificationTable, "Roll number", 110, n -> n.getStudent().getRollNo());
        addColumn(notificationTable, "Student", 120, n -> n.getStudent().getName());
        addColumn(notificationTable, "Message", 300, Notification::getMessage);
        registerField("outcome", outcomeBox);
        registerField("notes", notesField);
        onOpenNotifications();
    }

    public void onOpenNotifications() {
        run(() -> {
            List<Notification> open = controller.openNotifications();
            Map<String, Integer> groupUrgency = new HashMap<>();
            for (Notification n : open) {
                String roll = n.getStudent().getRollNo();
                if (!groupUrgency.containsKey(roll) || urgency(n) < groupUrgency.get(roll)) {
                    groupUrgency.put(roll, urgency(n));
                }
            }
            open.sort((a, b) -> urgency(a) - urgency(b));
            open.sort((a, b) -> a.getStudent().getRollNo().compareTo(b.getStudent().getRollNo()));
            open.sort((a, b) -> groupUrgency.get(a.getStudent().getRollNo()) - groupUrgency.get(b.getStudent().getRollNo()));
            notificationTable.getItems().setAll(open);
            listTitle.setText("1. Open notifications (" + open.size() + "), most urgent first, grouped by student");
            if (open.isEmpty()) {
                resultLabel.setText("There are no open notifications.");
            }
        });
    }

    public void onSelectNotification() {
        Notification selected = notificationTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a notification in the list.");
            }
            summaryArea.setText(controller.selectNotification(selected.getNotificationId()));
            showGuardian();
            reasonBox.setValue(selected.getType());
            reasonBox.setDisable(true);
            resultLabel.setText("");
        });
    }

    public void onFindStudent() {
        run(() -> {
            Student student = FindStudentDialog.create().showAndWait();
            if (student == null) {
                return;
            }
            summaryArea.setText(controller.callWithoutNotification(student));
            showGuardian();
            reasonBox.setDisable(false);
            reasonBox.setValue(NotificationType.Absence);
            resultLabel.setText("");
        });
    }

    public void onCopyPhone() {
        run(() -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(controller.getGuardianPhone());
            Clipboard.getSystemClipboard().setContent(content);
            resultLabel.setText("Phone number copied to the clipboard.");
        });
    }

    public void onRecordOutcome() {
        run(() -> {
            controller.setReason(reasonBox.getValue());
            String student = controller.getStudent() == null ? "" : controller.getStudent().getName();
            Notification next = controller.recordOutcome(outcomeBox.getValue(), text(notesField));
            String text = "Contact log saved for " + student + ".";
            if (outcomeBox.getValue() != CallOutcome.Reached) {
                text = text + " The notifications stay open with a follow-up tomorrow.";
            }
            onOpenNotifications();
            summaryArea.clear();
            phoneLabel.setText("");
            guardianLabel.setText("");
            notesField.clear();
            outcomeBox.setValue(null);
            if (next != null) {
                text = text + " Next: " + next.getStudent().getName() + " - " + next.getMessage();
                for (Notification row : notificationTable.getItems()) {
                    if (row.getNotificationId() == next.getNotificationId()) {
                        notificationTable.getSelectionModel().select(row);
                    }
                }
            }
            resultLabel.setText(text);
        });
    }

    public void onMarkStudentLeft() {
        run(() -> {
            String rollNo = controller.getStudent() == null ? null : controller.getStudent().getRollNo();
            if (rollNo != null && !confirm("Set the enrollment of " + rollNo + " to Inactive? History and dues are kept.")) {
                return;
            }
            controller.markStudentLeft(rollNo, text(notesField));
            resultLabel.setText("The enrollment is Inactive: removed from future rosters and voucher runs. "
                    + "Now choose the outcome and record the call.");
        });
    }

    private void showGuardian() {
        guardianLabel.setText("Guardian: " + controller.getGuardianName());
        phoneLabel.setText(controller.getGuardianPhone());
    }

    private int urgency(Notification notification) {
        if (notification.getType() == NotificationType.Absence) {
            return 0;
        }
        if (notification.getType() == NotificationType.FeeDue) {
            return 1;
        }
        return 2;
    }

    @Override
    public String getTitle() {
        return "UC-12 Contact Guardian";
    }
}
