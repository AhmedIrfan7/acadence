package com.acadence.ui;

import com.acadence.bl.controller.LogInController;
import com.acadence.bl.model.StaffAccount;
import com.acadence.bl.security.UserSession;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

public class MainScreen extends BaseScreen {
    private static final String[][] MENU = {
        {"Administration", "", ""},
        {"UC-01", "Manage Branches", "ManageBranchesScreen.fxml"},
        {"UC-02", "Manage Staff Accounts", "ManageStaffAccountsScreen.fxml"},
        {"Academics", "", ""},
        {"UC-03", "Set Up Batch", "SetUpBatchScreen.fxml"},
        {"UC-05", "Mark Attendance", "MarkAttendanceScreen.fxml"},
        {"UC-06", "Schedule Test", "ScheduleTestScreen.fxml"},
        {"UC-07", "Record Test Marks", "RecordTestMarksScreen.fxml"},
        {"UC-08", "Finalize Test Results", "FinalizeTestResultsScreen.fxml"},
        {"Front desk", "", ""},
        {"UC-04", "Register Student", "RegisterStudentScreen.fxml"},
        {"UC-09", "Print Result Card", "PrintResultCardScreen.fxml"},
        {"UC-10", "Generate Fee Vouchers", "GenerateFeeVouchersScreen.fxml"},
        {"UC-11", "Record Fee Payment", "RecordFeePaymentScreen.fxml"},
        {"UC-12", "Contact Guardian", "ContactGuardianScreen.fxml"},
        {"Reports", "", ""},
        {"UC-13", "Generate Report", "GenerateReportScreen.fxml"}
    };

    private static MainScreen current;
    private static int openNotifications;

    @FXML
    private BorderPane root;
    @FXML
    private VBox menuBox;
    @FXML
    private VBox homePane;
    @FXML
    private Label userLabel;
    @FXML
    private Label titleLabel;
    @FXML
    private Label notificationLabel;
    @FXML
    private Label welcomeLabel;
    @FXML
    private Label scopeLabel;

    private LogInController controller = new LogInController();
    private Button activeButton;

    @FXML
    private void initialize() {
        current = this;
        UserSession session = UserSession.getInstance();
        StaffAccount user = session.getCurrentUser();
        userLabel.setText(user.getFullName() + "\n" + user.getRole() + "  |  " + String.join(", ", session.getBranchCodes()));
        welcomeLabel.setText("Welcome, " + user.getFullName());
        scopeLabel.setText("Role: " + user.getRole() + ".  Branches: " + String.join(", ", session.getBranchCodes())
                + ".  You have " + openNotifications + " open notification(s).");
        notificationLabel.setText(String.valueOf(openNotifications));
        Label section = null;
        for (String[] item : MENU) {
            if (item[1].isEmpty()) {
                section = new Label(item[0].toUpperCase());
                section.getStyleClass().add("menu-section");
            } else if (session.hasPermission(item[0])) {
                if (section != null) {
                    menuBox.getChildren().add(section);
                    section = null;
                }
                Button button = new Button(item[1]);
                button.getStyleClass().add("menu-button");
                button.setOnAction(event -> {
                    selectButton(button);
                    openScreen(item[2]);
                });
                menuBox.getChildren().add(button);
            }
        }
    }

    public void openScreen(String fxml) {
        run(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(MainScreen.class.getResource(fxml));
                Parent screenRoot = loader.load();
                BaseScreen screen = loader.getController();
                show(screenRoot, screen);
            } catch (IOException e) {
                throw new IllegalStateException("Could not open " + fxml + ": " + e.getMessage(), e);
            }
        });
    }

    public void show(Node screenRoot, BaseScreen screen) {
        root.setCenter(screenRoot);
        titleLabel.setText(screen.getTitle());
        AcadenceApp.getCurrent().getStage().setTitle("Acadence - " + screen.getTitle());
    }

    public void onHome() {
        selectButton(null);
        root.setCenter(homePane);
        titleLabel.setText(getTitle());
    }

    public void onLogOut() {
        controller.logOut();
        AcadenceApp.getCurrent().openWindow("LoginScreen.fxml");
    }

    public static MainScreen getCurrent() {
        return current;
    }

    public static void setOpenNotifications(int count) {
        openNotifications = count;
    }

    private void selectButton(Button button) {
        if (activeButton != null) {
            activeButton.getStyleClass().remove("menu-button-active");
        }
        activeButton = button;
        if (button != null) {
            button.getStyleClass().add("menu-button-active");
        }
    }

    @Override
    public String getTitle() {
        return "Home";
    }
}
