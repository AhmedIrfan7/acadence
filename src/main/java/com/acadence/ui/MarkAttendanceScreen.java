package com.acadence.ui;

import com.acadence.bl.controller.MarkAttendanceController;
import com.acadence.bl.exception.BusinessRuleException;
import com.acadence.bl.model.AttendanceRecord;
import com.acadence.bl.model.AttendanceStatus;
import com.acadence.bl.model.ClassSession;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;

public class MarkAttendanceScreen extends BaseScreen {
    @FXML
    private DatePicker datePicker;
    @FXML
    private TableView<ClassSession> sessionTable;
    @FXML
    private Label rosterTitle;
    @FXML
    private TableView<AttendanceRecord> rosterTable;
    @FXML
    private Label summaryLabel;

    private MarkAttendanceController controller = new MarkAttendanceController();
    private AttendanceStatus chosenStatus = AttendanceStatus.Absent;
    private Map<String, String> percents = new HashMap<>();

    @FXML
    private void initialize() {
        datePicker.setValue(LocalDate.now());
        addColumn(sessionTable, "Time", 60, ClassSession::getStartTime);
        addColumn(sessionTable, "Batch", 115, session -> session.getSlot().getBatch().getBatchCode());
        addColumn(sessionTable, "Subject", 120, session -> session.getSlot().getSubject().getName());
        addColumn(sessionTable, "Status", 85, ClassSession::getStatus);
        addColumn(rosterTable, "Roll number", 120, record -> record.getStudent().getRollNo());
        addColumn(rosterTable, "Name", 170, record -> record.getStudent().getName());
        addColumn(rosterTable, "Status", 90, AttendanceRecord::getStatus);
        addColumn(rosterTable, "Attendance %", 100, record -> percents.get(record.getStudent().getRollNo()));
        rosterTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        rosterTable.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.P) {
                onSetPresent();
            } else if (event.getCode() == KeyCode.A) {
                onSetAbsent();
            } else if (event.getCode() == KeyCode.L) {
                onSetLate();
            } else if (event.getCode() == KeyCode.V) {
                onSetLeave();
            }
        });
        registerField("date", datePicker);
        onMarkAttendance();
    }

    public void onMarkAttendance() {
        run(() -> {
            List<ClassSession> sessions;
            if (LocalDate.now().equals(datePicker.getValue())) {
                sessions = controller.markAttendance();
            } else {
                sessions = controller.listSessionsOn(datePicker.getValue());
            }
            sessionTable.getItems().setAll(sessions);
            rosterTable.getItems().clear();
            summaryLabel.setText(sessions.isEmpty() ? "You have no class sessions on this day." : "");
        });
    }

    public void onSelectSession() {
        ClassSession selected = sessionTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a session first.");
            }
            List<AttendanceRecord> records = controller.selectSession(selected.getSessionId());
            percents.clear();
            rosterTable.getItems().setAll(records);
            String mode = controller.isCorrection() ? " (already saved: corrections are written to the audit trail)" : "";
            rosterTitle.setText("2. Roster: " + selected.getSlot().getBatch().getBatchCode() + ", "
                    + selected.getSlot().getSubject().getName() + ", " + selected.getSessionDate() + mode);
            summaryLabel.setText("");
        });
    }

    public void onSetStatus() {
        List<AttendanceRecord> selected = new ArrayList<>(rosterTable.getSelectionModel().getSelectedItems());
        run(() -> {
            if (selected.isEmpty()) {
                throw new BusinessRuleException("Select one or more students in the roster.");
            }
            for (AttendanceRecord record : selected) {
                controller.setStatus(record.getStudent().getRollNo(), chosenStatus);
            }
            rosterTable.refresh();
        });
    }

    public void onSetPresent() {
        chosenStatus = AttendanceStatus.Present;
        onSetStatus();
    }

    public void onSetAbsent() {
        chosenStatus = AttendanceStatus.Absent;
        onSetStatus();
    }

    public void onSetLate() {
        chosenStatus = AttendanceStatus.Late;
        onSetStatus();
    }

    public void onSetLeave() {
        chosenStatus = AttendanceStatus.Leave;
        onSetStatus();
    }

    public void onSubmitAttendance() {
        run(() -> {
            String summary = controller.submitAttendance();
            for (AttendanceRecord record : rosterTable.getItems()) {
                double percent = controller.getAttendancePercent(record.getStudent());
                percents.put(record.getStudent().getRollNo(), percent < 0 ? "-" : percent + "%");
            }
            rosterTable.refresh();
            summaryLabel.setText("Saved. " + summary);
            onRefreshSessions();
        });
    }

    public void onCancelSession() {
        ClassSession selected = sessionTable.getSelectionModel().getSelectedItem();
        run(() -> {
            if (selected == null) {
                throw new BusinessRuleException("Select a session first.");
            }
            if (!confirm("Mark this session Cancelled? No absences will be recorded.")) {
                return;
            }
            controller.cancelSession(selected.getSessionId());
            rosterTable.getItems().clear();
            onRefreshSessions();
            summaryLabel.setText("The session was marked Cancelled.");
        });
    }

    private void onRefreshSessions() {
        int index = sessionTable.getSelectionModel().getSelectedIndex();
        sessionTable.getItems().setAll(controller.listSessionsOn(datePicker.getValue()));
        sessionTable.getSelectionModel().select(index);
    }

    @Override
    public String getTitle() {
        return "UC-05 Mark Attendance";
    }
}
