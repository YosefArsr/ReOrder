package controller;

import exceptions.InvalidInputException;
import handlers.DataHandler;
import handlers.UserSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import model.StudentModel;
import java.util.List;

public class AddStudentController {

    @FXML
    private Label statesLabel;
    @FXML
    private TextField nameField;
    @FXML
    private TextField idField;

    //It validates the input fields, checks for duplicate IDs, and saves the encrypted student record.
    @FXML
    private void handleAddStudent(ActionEvent event) {
        String studentName = nameField.getText().trim();
        String studentId = idField.getText().trim();

        try {
            if (studentName.isEmpty() || studentId.isEmpty()) {
                throw new InvalidInputException("Field(s) cannot be blank!");
            }
            if (!studentName.matches("^[a-zA-Z\\s]+$")) {
                throw new InvalidInputException("Student name must contain letters only!");
            }
            if (!studentId.matches("^\\d+$")) {
                throw new InvalidInputException("Student ID must contain numbers only!");
            }

            String currentTeacher = UserSession.getUsername();
            String teacherPass = UserSession.getPassword();

            List<StudentModel> myStudents = DataHandler.getStudentsByTeacher(currentTeacher, teacherPass);
            for (StudentModel s : myStudents) {
                if (s.getId().equals(studentId)) {
                    throw new InvalidInputException("Student ID already exists!");
                }
            }

            StudentModel newStudent = new StudentModel(studentId, studentName, 0, currentTeacher);
            DataHandler.saveStudent(newStudent, teacherPass);

            SceneController.showMessage(statesLabel, "Student registered and encrypted successfully!", false);
            nameField.clear();
            idField.clear();

        } catch (InvalidInputException ex) {
            SceneController.showMessage(statesLabel, ex.getMessage(), true);
        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: Failed to encrypt and add student.", true);
        }
    }

    //It returns the user to the Teacher Dashboard.
    @FXML
    private void goBack(ActionEvent event) {
        SceneController.changeScene(event, "TeacherDashboard.fxml", "Teacher Dashboard");
    }
}