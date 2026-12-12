package controller;

import exceptions.InvalidInputException;
import handlers.DataHandler;
import handlers.UserSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import model.StudentModel;
import java.util.List;

public class AddGradeController {

    @FXML
    private Label statesLabel;
    @FXML
    private ComboBox<String> studentComboBox;
    @FXML
    private TextField gradeField;

    private List<StudentModel> myStudents;

    //It populates the combo box with the decrypted students assigned to the current teacher.
    @FXML
    public void initialize() {
        try {
            String currentTeacher = UserSession.getUsername();
            myStudents = DataHandler.getStudentsByTeacher(currentTeacher, UserSession.getPassword());

            for (StudentModel s : myStudents) {
                studentComboBox.getItems().add(s.getId() + " - " + s.getName());
            }

        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: Cannot decrypt students from file.", true);
        }
    }

    //It validates the entered grade and updates the student's encrypted record in the file.
    @FXML
    private void handleSaveGrade(ActionEvent event) {
        String selected = studentComboBox.getValue();
        String gradeText = gradeField.getText().trim();

        try {
            if (selected == null || gradeText.isEmpty()) {
                throw new InvalidInputException("Please pick a student and specify a grade!");
            }
            if (!gradeText.matches("^\\d+$")) {
                throw new InvalidInputException("Grade value must be numerical digits!");
            }

            int gradeValue = Integer.parseInt(gradeText);
            if (gradeValue < 0 || gradeValue > 100) {
                throw new InvalidInputException("Grade range must remain between 0 and 100!");
            }

            String selectedId = selected.split(" - ")[0];
            for (StudentModel s : myStudents) {
                if (s.getId().equals(selectedId)) {
                    s.setGrade(gradeValue);
                    break;
                }
            }

            DataHandler.updateTeacherStudents(UserSession.getUsername(), UserSession.getPassword(), myStudents);
            SceneController.showMessage(statesLabel, "Student score encrypted and updated!", false);
            gradeField.clear();

        } catch (InvalidInputException ex) {
            SceneController.showMessage(statesLabel, ex.getMessage(), true);
        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: Failed to update student grade.", true);
        }
    }

    //It returns the user to the Teacher Dashboard.
    @FXML
    private void goBack(ActionEvent event) {
        SceneController.changeScene(event, "TeacherDashboard.fxml", "Teacher Dashboard");
    }
}