package controller;

import handlers.DataHandler;
import handlers.UserSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import model.StudentModel;
import java.util.List;

public class ViewReportsController {

    @FXML
    private Label totalStudentsLabel;
    @FXML
    private Label highestGradeLabel;
    @FXML
    private Label lowestGradeLabel;
    @FXML
    private Label averageGradeLabel;
    @FXML
    private Label passRateLabel;
    @FXML
    private Label failRateLabel;
    @FXML
    private Label statesLabel;

    /*
    It calculates statistics like average, pass rate, highest, and lowest grades
    using the decrypted list of students assigned to the current teacher.
     */
    @FXML
    public void initialize() {
        try {
            List<StudentModel> myStudents = DataHandler.getStudentsByTeacher(
                    UserSession.getUsername(),
                    UserSession.getPassword()
            );

            int count = myStudents.size();
            int sum = 0;
            int passes = 0;

            StudentModel highestStudent = null;
            StudentModel lowestStudent = null;

            for (StudentModel s : myStudents) {
                sum += s.getGrade();

                if (s.getGrade() >= 60) {
                    passes++;
                }
                if (highestStudent == null || s.getGrade() > highestStudent.getGrade()) {
                    highestStudent = s;
                }
                if (lowestStudent == null || s.getGrade() < lowestStudent.getGrade()) {
                    lowestStudent = s;
                }
            }

            if (count > 0) {
                double avg = (double) sum / count;
                double passPercent = ((double) passes / count) * 100;
                double failPercent = 100 - passPercent;

                totalStudentsLabel.setText("Total Students: " + count);
                averageGradeLabel.setText("Average Grade: " + String.format("%.2f", avg));
                passRateLabel.setText("Pass Rate: " + String.format("%.1f", passPercent) + "%");
                failRateLabel.setText("Fail Rate: " + String.format("%.1f", failPercent) + "%");

                if (highestStudent != null) {
                    highestGradeLabel.setText("Highest: " + highestStudent.getGrade() + " (" + highestStudent.getName() + ")");
                }
                if (lowestStudent != null) {
                    lowestGradeLabel.setText("Lowest: " + lowestStudent.getGrade() + " (" + lowestStudent.getName() + ")");
                }
                SceneController.showMessage(statesLabel, "Analytics generated successfully.", false);
            } else {
                totalStudentsLabel.setText("No students recorded.");
                SceneController.showMessage(statesLabel, "There are no students.", true);
            }

        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: Cannot decrypt database reports.", true);
        }
    }

    //It returns the user to the Teacher Dashboard.
    @FXML
    private void goBack(ActionEvent event) {
        SceneController.changeScene(event, "TeacherDashboard.fxml", "Teacher Dashboard");
    }
}