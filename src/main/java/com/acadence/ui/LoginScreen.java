package com.acadence.ui;

import com.acadence.bl.controller.LogInController;
import com.acadence.bl.exception.AcadenceException;
import com.acadence.bl.security.UserSession;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginScreen extends BaseScreen {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Button logInButton;
    @FXML
    private Button retryButton;
    @FXML
    private Label statusLabel;

    private LogInController controller = new LogInController();

    @FXML
    private void initialize() {
        onStartAcadence();
    }

    public void onStartAcadence() {
        try {
            controller.startAcadence();
            statusLabel.setText("");
            logInButton.setDisable(false);
            retryButton.setVisible(false);
            retryButton.setManaged(false);
        } catch (AcadenceException e) {
            statusLabel.setText(e.getMessage());
            logInButton.setDisable(true);
            retryButton.setVisible(true);
            retryButton.setManaged(true);
        }
    }

    public void onLogIn() {
        try {
            int count = controller.logIn(text(usernameField), passwordField.getText());
            MainScreen.setOpenNotifications(count);
            if (UserSession.getInstance().getCurrentUser().isMustChangePassword()) {
                AcadenceApp.getCurrent().openWindow("ChangePasswordScreen.fxml");
            } else {
                AcadenceApp.getCurrent().openWindow("MainScreen.fxml");
            }
        } catch (AcadenceException e) {
            statusLabel.setText(e.getMessage());
            passwordField.clear();
            passwordField.requestFocus();
        }
    }

    @Override
    public String getTitle() {
        return "Log In";
    }
}
