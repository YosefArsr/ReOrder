package controller;

import exceptions.InvalidInputException;
import handlers.DataHandler;
import handlers.UserSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class AddTeacherController {

    @FXML
    private Label statesLabel;
    @FXML
    private TextField newTeacherUserField;
    @FXML
    private TextField newTeacherPasswordField;

    //It validates the credentials and registers a new encrypted teacher account in the file.
    @FXML
    private void handleRegisterTeacher(ActionEvent event) {
        String user = newTeacherUserField.getText().trim();
        String pass = newTeacherPasswordField.getText().trim();

        try {
            if (user.isEmpty()) {
                throw new InvalidInputException("Teacher's Name cannot remain blank!");
            }
            if (pass.isEmpty()) {
                throw new InvalidInputException("Teacher's Password cannot remain blank!");
            }
            if (!user.matches("^[a-zA-Z\\s]+$")) {
                throw new InvalidInputException("Teacher username must contain letters only!");
            }
            if (user.contains(",") || pass.contains(",")) {
                throw new InvalidInputException("Special punctuation symbols like comma are blocked!");
            }

            DataHandler.saveTeacher(user, pass, UserSession.getPassword(), UserSession.getUsername());
            SceneController.showMessage(statesLabel, "Teacher account created!", false);
            newTeacherUserField.clear();
            newTeacherPasswordField.clear();

        } catch (InvalidInputException ex) {
            SceneController.showMessage(statesLabel, ex.getMessage(), true);
        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: Failed to encrypt and add teacher.", true);
        }
    }

    //It returns the user to the Admin Dashboard.
    @FXML
    private void goBack(ActionEvent event) {
        SceneController.changeScene(event, "AdminDashboard.fxml", "Admin Control Panel");
    }
}