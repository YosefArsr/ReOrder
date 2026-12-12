package controller;

import handlers.DataHandler;
import handlers.ActivityLogHandler;
import handlers.UserSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import model.StudentModel;
import java.util.List;

public class DashboardController {

    @FXML
    private Label titelLabel;
    @FXML
    private Label statesLabel;
    @FXML
    private Label teachrNameLabel;
    @FXML
    private Label studentsNumLabel;

    @FXML
    private TextArea activityArea;

    //It counts the number of students assigned to the current teacher and updates the labels.
    @FXML
    public void initialize() {
        String currentTeacher = UserSession.getUsername();
        teachrNameLabel.setText(currentTeacher);

        try {
            List<StudentModel> myStudents = DataHandler.getStudentsByTeacher(currentTeacher, UserSession.getPassword());
            studentsNumLabel.setText(String.valueOf(myStudents.size()));
            activityArea.setText(String.join("\n", ActivityLogHandler.getActivity(currentTeacher)));
        } catch (Exception ex) {
            studentsNumLabel.setText("0");
            SceneController.showMessage(statesLabel, "Database Error: Failed to sync student count.", true);
        }
    }

    //It navigates to the Add Student screen.
    @FXML
    private void openAddStudent(ActionEvent event) {
        SceneController.changeScene(event, "AddStudent.fxml", "Add Student");
    }

    //It navigates to the Add/Edit Grades screen.
    @FXML
    private void openAddGrades(ActionEvent event) {
        SceneController.changeScene(event, "AddGrade.fxml", "Add / Edit Grades");
    }

    //It navigates to the View Students screen.
    @FXML
    private void openViewStudents(ActionEvent event) {
        SceneController.changeScene(event, "ViewStudents.fxml", "View Students");
    }

    //It navigates to the View Reports screen.
    @FXML
    private void openViewReports(ActionEvent event) {
        SceneController.changeScene(event, "ViewReports.fxml", "View Reports");
    }

    //It navigates to the Change Password screen.
    @FXML
    private void openChangePassword(ActionEvent event) {
        SceneController.changeScene(event, "ChangePassword.fxml", "Change Password");
    }

    //It clears the current session and returns to the Login screen.
    @FXML
    private void handleLogout(ActionEvent event) {
        SceneController.recordLogout();
        UserSession.cleanSession();
        SceneController.changeScene(event, "Login.fxml", "Student Grades System");
    }
}