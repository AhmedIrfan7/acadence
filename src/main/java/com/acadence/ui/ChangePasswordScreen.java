package com.acadence.ui;

import com.acadence.bl.controller.LogInController;
import com.acadence.bl.exception.ValidationException;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;

public class ChangePasswordScreen extends BaseScreen {
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private PasswordField confirmPasswordField;

    private LogInController controller = new LogInController();

    @FXML
    private void initialize() {
        registerField("password", newPasswordField);
        registerField("confirmPassword", confirmPasswordField);
    }

    public void onChangePassword() {
        run(() -> {
            if (!newPasswordField.getText().equals(confirmPasswordField.getText())) {
                throw new ValidationException("confirmPassword", "The two passwords do not match.");
            }
            controller.changePassword(newPasswordField.getText());
            showInfo("Your password has been changed.");
            AcadenceApp.getCurrent().openWindow("MainScreen.fxml");
        });
    }

    public void onLogOut() {
        controller.logOut();
        AcadenceApp.getCurrent().openWindow("LoginScreen.fxml");
    }

    @Override
    public String getTitle() {
        return "Change Password";
    }
}
