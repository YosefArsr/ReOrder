package controller;

import exceptions.InvalidInputException;
import handlers.PasswordChangeHandler;
import handlers.UserSession;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;

public class ChangePasswordController {

    @FXML
    private Label accountLabel;
    @FXML
    private Label statesLabel;
    @FXML
    private PasswordField currentPasswordField;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private PasswordField adminApprovalField;
    @FXML
    private VBox adminApprovalBox;

    //It displays the account name and requires administrator approval only for teachers.
    @FXML
    public void initialize() {
        accountLabel.setText("Account: " + UserSession.getUsername());
        boolean teacher = "TEACHER".equals(UserSession.getRole());
        adminApprovalBox.setVisible(teacher);
        adminApprovalBox.setManaged(teacher);
    }

    //It validates the confirmation and changes the password before returning to the Login screen.
    @FXML
    private void handleChangePassword(ActionEvent event) {
        String replacement = newPasswordField.getText();

        try {
            if (!replacement.equals(confirmPasswordField.getText())) {
                throw new InvalidInputException("New passwords do not match.");
            }
            PasswordChangeHandler.changeOwnPassword(currentPasswordField.getText().trim(), replacement,
                    adminApprovalField.getText().trim());
            clearFields();
            Alert success = new Alert(Alert.AlertType.INFORMATION);
            success.setTitle("Password Changed");
            success.setHeaderText("Password changed successfully.");
            success.setContentText("Please sign in with your new password.");
            SceneController.themeDialog(success);
            success.showAndWait();
            SceneController.changeScene(event, "Login.fxml", "Student Grades System");
        } catch (InvalidInputException ex) {
            SceneController.showMessage(statesLabel, ex.getMessage(), true);
        } catch (Exception ex) {
            if (PasswordChangeHandler.recoveryPending()) {
                UserSession.cleanSession();
                clearFields();
                Alert recovery = new Alert(Alert.AlertType.ERROR);
                recovery.setHeaderText("Password change recovery required.");
                recovery.setContentText("Close and restart the application to finish recovery. Do not delete Data files.");
                SceneController.themeDialog(recovery);
                recovery.showAndWait();
                Platform.exit();
            } else {
                SceneController.showMessage(statesLabel, "Password change failed. Check your data files and permissions.", true);
            }
        } finally {
            clearFields();
        }
    }

    //It clears all password fields.
    private void clearFields() {
        currentPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
        adminApprovalField.clear();
    }

    //It returns the user to the appropriate dashboard.
    @FXML
    private void goBack(ActionEvent event) {
        clearFields();
        if ("ADMIN".equals(UserSession.getRole())) {
            SceneController.changeScene(event, "AdminDashboard.fxml", "Admin Dashboard");
        } else if ("TEACHER".equals(UserSession.getRole())) {
            SceneController.changeScene(event, "TeacherDashboard.fxml", "Teacher Dashboard");
        } else {
            SceneController.changeScene(event, "Login.fxml", "Student Grades System");
        }
    }
}
