package controller;

import exceptions.InvalidInputException;
import handlers.DataHandler;
import handlers.ActivityLogHandler;
import handlers.SecurityHandler;
import handlers.UserSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import java.util.List;

public class LoginController {

    @FXML
    private Label statesLabel;
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;

    //It initializes the encrypted data files when the login screen starts.
    @FXML
    public void initialize() {
        try {
            DataHandler.initializeFiles();
        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: Cannot initialize encrypted files.", true);
        }
    }

    /*
    It verifies the entered credentials against the stored password hashes.
    Then it starts the session and opens the appropriate dashboard based on the user's role.
     */
    @FXML
    private void handleLogin(ActionEvent event) {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText().trim();

        try {
            if (user.isEmpty() || pass.isEmpty()) {
                throw new InvalidInputException("Username and password fields cannot be empty!");
            }

            List<String[]> systemUsers = DataHandler.loadUsers();
            boolean authenticated = false;

            for (String[] creds : systemUsers) {
                if (creds[0].equals(user) && SecurityHandler.verifyPassword(pass, user, creds[1])) {
                    UserSession.startSession(user, pass, creds[2]);
                    authenticated = true;
                    break;
                }
            }

            if (authenticated) {
                ActivityLogHandler.record("Signed in");
                if (UserSession.getRole().equals("ADMIN")) {
                    SceneController.changeScene(event, "AdminDashboard.fxml", "Admin Dashboard");
                } else if (UserSession.getRole().equals("TEACHER")) {
                    SceneController.changeScene(event, "TeacherDashboard.fxml", "Teacher Dashboard");
                } else {
                    throw new InvalidInputException("User's role not found.");
                }
            } else {
                throw new InvalidInputException("Invalid username or password.");
            }
        } catch (InvalidInputException ex) {
            SceneController.showMessage(statesLabel, ex.getMessage(), true);
        } catch (Exception ex) {
            UserSession.cleanSession();
            SceneController.showMessage(statesLabel, "Security Error: Authentication failed.", true);
        }
    }

    //It closes the application.
    @FXML
    private void handleExit(ActionEvent event) {
        System.exit(0);
    }
}