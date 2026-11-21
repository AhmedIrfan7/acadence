package com.acadence.ui;

import com.acadence.bl.controller.ManageStaffAccountsController;
import com.acadence.bl.model.Branch;
import com.acadence.bl.model.Role;
import com.acadence.bl.model.StaffAccount;
import java.util.ArrayList;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class ManageStaffAccountsScreen extends BaseScreen {
    @FXML
    private TableView<StaffAccount> accountTable;
    @FXML
    private GridPane createForm;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField cnicField;
    @FXML
    private TextField mobileField;
    @FXML
    private ComboBox<Role> roleBox;
    @FXML
    private VBox branchChoices;
    @FXML
    private Label usernameLabel;
    @FXML
    private Button confirmButton;
    @FXML
    private Label createResult;
    @FXML
    private Label selectedLabel;
    @FXML
    private GridPane changeForm;
    @FXML
    private ComboBox<Role> changeRoleBox;
    @FXML
    private VBox changeBranches;
    @FXML
    private Label changeResult;

    private ManageStaffAccountsController controller = new ManageStaffAccountsController();
    private List<CheckBox> createChecks = new ArrayList<>();
    private List<CheckBox> changeChecks = new ArrayList<>();

    @FXML
    private void initialize() {
        roleBox.getItems().addAll(Role.values());
        changeRoleBox.getItems().addAll(Role.values());
        addColumn(accountTable, "Username", 120, StaffAccount::getUsername);
        addColumn(accountTable, "Full name", 170, StaffAccount::getFullName);
        addColumn(accountTable, "Role", 130, StaffAccount::getRole);
        addColumn(accountTable, "Branches", 120, account -> codes(account.getBranches()));
        addColumn(accountTable, "Status", 80, StaffAccount::getStatus);
        addColumn(accountTable, "Mobile", 130, StaffAccount::getMobile);
        addColumn(accountTable, "CNIC", 130, StaffAccount::getCnic);
        accountTable.getSelectionModel().selectedItemProperty().addListener((obs, old, account) -> showSelected(account));
        registerField("fullName", fullNameField);
        registerField("cnic", cnicField);
        registerField("mobile", mobileField);
        registerField("role", roleBox);
        registerField("changeRole", changeRoleBox);
        onManageStaffAccounts();
    }

    public void onManageStaffAccounts() {
        run(() -> accountTable.getItems().setAll(controller.manageStaffAccounts()));
    }

    public void onCreateAccount() {
        run(() -> {
            controller.createAccount();
            fullNameField.clear();
            cnicField.clear();
            mobileField.clear();
            roleBox.setValue(null);
            branchChoices.getChildren().clear();
            createChecks.clear();
            usernameLabel.setText("");
            createResult.setText("");
            confirmButton.setDisable(true);
            createForm.setDisable(false);
            fullNameField.requestFocus();
        });
    }

    public void onEnterStaffDetails() {
        run(() -> {
            confirmButton.setDisable(true);
            usernameLabel.setText("");
            List<Branch> choices = controller.enterStaffDetails(text(fullNameField), text(cnicField), text(mobileField),
                    roleBox.getValue());
            fillBranches(branchChoices, createChecks, choices, new ArrayList<>(), roleBox.getValue());
        });
    }

    public void onSelectBranchScope() {
        run(() -> {
            String username = controller.selectBranchScope(checkedCodes(createChecks));
            usernameLabel.setText(username);
            confirmButton.setDisable(false);
        });
    }

    public void onConfirmAccount() {
        run(() -> {
            String username = usernameLabel.getText();
            String password = controller.confirmAccount();
            createResult.setText("Account saved. Username: " + username + "   Temporary password: " + password
                    + "\nGive these to the staff member now; the password is not shown again and must be changed at first login.");
            createForm.setDisable(true);
            confirmButton.setDisable(true);
            onManageStaffAccounts();
        });
    }

    public void onChangeRoleOrScope() {
        StaffAccount selected = accountTable.getSelectionModel().getSelectedItem();
        run(() -> {
            String username = selected == null ? null : selected.getUsername();
            controller.changeRoleOrScope(username, changeRoleBox.getValue(), checkedCodes(changeChecks));
            onManageStaffAccounts();
            changeResult.setText("Role and branch scope of " + username + " were saved. The username and password stay the same.");
        });
    }

    public void onResetPassword() {
        StaffAccount selected = accountTable.getSelectionModel().getSelectedItem();
        run(() -> {
            String username = selected == null ? null : selected.getUsername();
            String password = controller.resetPassword(username);
            onManageStaffAccounts();
            changeResult.setText("New temporary password for " + username + ": " + password
                    + "\nThe account is unlocked and the password must be changed at the next login.");
        });
    }

    public void onDeactivateAccount() {
        StaffAccount selected = accountTable.getSelectionModel().getSelectedItem();
        run(() -> {
            String username = selected == null ? null : selected.getUsername();
            if (username != null && !confirm("Deactivate " + username + "? They will not be able to log in.")) {
                return;
            }
            controller.deactivateAccount(username);
            onManageStaffAccounts();
            changeResult.setText(username + " is now Inactive. Records made by this account keep its name.");
        });
    }

    private void showSelected(StaffAccount account) {
        if (account == null) {
            selectedLabel.setText("Select an account in the list.");
            changeForm.setDisable(true);
            return;
        }
        run(() -> {
            selectedLabel.setText(account.getFullName() + " (" + account.getUsername() + "), " + account.getStatus());
            changeRoleBox.setValue(account.getRole());
            List<String> current = new ArrayList<>();
            for (Branch branch : account.getBranches()) {
                current.add(branch.getBranchCode());
            }
            fillBranches(changeBranches, changeChecks, controller.getActiveBranches(), current, null);
            changeForm.setDisable(false);
        });
    }

    private void fillBranches(VBox box, List<CheckBox> checks, List<Branch> branches, List<String> checked, Role role) {
        box.getChildren().clear();
        checks.clear();
        for (Branch branch : branches) {
            CheckBox check = new CheckBox(branch.getBranchCode() + " - " + branch.getName());
            check.setUserData(branch.getBranchCode());
            check.setSelected(checked.contains(branch.getBranchCode()) || role == Role.Administrator);
            check.setDisable(role == Role.Administrator);
            box.getChildren().add(check);
            checks.add(check);
        }
        if (role != null) {
            String rule = "Choose one or more branches.";
            if (role == Role.Administrator) {
                rule = "An Administrator works in all branches.";
            } else if (role != Role.Teacher) {
                rule = "Choose exactly one branch.";
            }
            box.getChildren().add(new Label(rule));
        }
    }

    private List<String> checkedCodes(List<CheckBox> checks) {
        List<String> codes = new ArrayList<>();
        for (CheckBox check : checks) {
            if (check.isSelected()) {
                codes.add((String) check.getUserData());
            }
        }
        return codes;
    }

    private String codes(List<Branch> branches) {
        List<String> codes = new ArrayList<>();
        for (Branch branch : branches) {
            codes.add(branch.getBranchCode());
        }
        return String.join(", ", codes);
    }

    @Override
    public String getTitle() {
        return "UC-02 Manage Staff Accounts";
    }
}
