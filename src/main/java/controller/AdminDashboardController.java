package controller;

import exceptions.InvalidInputException;
import handlers.DataHandler;
import handlers.ActivityLogHandler;
import handlers.AccountNameHandler;
import handlers.PasswordChangeHandler;
import handlers.SecurityHandler;
import handlers.UserSession;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Alert;
import javafx.application.Platform;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import model.StudentModel;
import model.TeacherModel;
import java.util.List;

public class AdminDashboardController {

    @FXML
    private TableView<TeacherModel> teacherTableView;
    @FXML
    private TableColumn<TeacherModel, String> userCol;
    @FXML
    private TableColumn<TeacherModel, String> passCol;
    @FXML
    private TableColumn<TeacherModel, Integer> countCol;
    @FXML
    private TableColumn<TeacherModel, String> perfCol;

    @FXML
    private Label highestPassTeacherLabel;
    @FXML
    private Label statesLabel;

    @FXML
    private ComboBox<String> activityAccount;
    @FXML
    private TextArea activityArea;

    //It sets up the table columns and loads the decrypted teacher data.
    @FXML
    public void initialize() {
        userCol.setCellValueFactory(new PropertyValueFactory<>("username"));
        passCol.setCellValueFactory(new PropertyValueFactory<>("password"));
        countCol.setCellValueFactory(new PropertyValueFactory<>("studentCount"));
        perfCol.setCellValueFactory(new PropertyValueFactory<>("performance"));

        refreshTable();
        refreshActivityAccounts();
    }

    //It navigates to the Register New Teacher screen.
    @FXML
    private void openAddTeacher(ActionEvent event) {
        SceneController.changeScene(event, "AddTeacher.fxml", "Register New Teacher");
    }

    //It deletes the selected teacher and their assigned students from the system.
    @FXML
    private void handleDeleteTeacher(ActionEvent event) {
        TeacherModel selectedTeacher = teacherTableView.getSelectionModel().getSelectedItem();

        try {
            if (selectedTeacher == null) {
                throw new InvalidInputException("There is no selection made.");
            }

            DataHandler.deleteTeacherAndStudents(selectedTeacher.getUsername());
            SceneController.showMessage(statesLabel, "Teacher deleted successfully!", false);
            refreshTable();
            refreshActivityAccounts();

        } catch (InvalidInputException ex) {
            SceneController.showMessage(statesLabel, ex.getMessage(), true);
        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: The deletion failed.", true);
        }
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

    //It fills the activity selector with the administrator and all teachers.
    private void refreshActivityAccounts() {
        try {
            activityAccount.getItems().setAll(DataHandler.loadUsers().stream().map(row -> row[0]).toList());
            activityAccount.setValue(UserSession.getUsername());
            showActivity();
        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: Cannot load activity accounts.", true);
        }
    }

    //It shows only the selected account's decrypted activity.
    @FXML
    private void showActivity() {
        activityArea.clear();
        if (activityAccount.getValue() == null) return;
        try {
            List<String> entries = ActivityLogHandler.getActivity(activityAccount.getValue());
            activityArea.setText(entries.isEmpty() ? "No activity recorded." : String.join("\n", entries));
        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Security Error: Cannot read activity.", true);
        }
    }

    //It changes the selected account name using the administrator's session.
    @FXML
    private void handleRenameAccount(ActionEvent event) {
        String selected = activityAccount.getValue();
        if (selected == null) {
            SceneController.showMessage(statesLabel, "Select an account first.", true);
            return;
        }
        TextInputDialog dialog = new TextInputDialog(selected);
        dialog.setTitle("Change Name");
        dialog.setHeaderText("Change username: " + selected);
        dialog.setContentText("New name:");
        SceneController.themeDialog(dialog);
        dialog.showAndWait().ifPresent(name -> {
            try {
                AccountNameHandler.renameAccount(selected, name);
                refreshTable();
                refreshActivityAccounts();
                activityAccount.setValue(name.trim());
                SceneController.showMessage(statesLabel, "Account name updated successfully!", false);
            } catch (InvalidInputException ex) {
                SceneController.showMessage(statesLabel, ex.getMessage(), true);
            } catch (Exception ex) {
                if (PasswordChangeHandler.recoveryPending()) {
                    UserSession.cleanSession();
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setContentText("Restart the application to finish recovery. Do not delete Data files.");
                    SceneController.themeDialog(alert);
                    alert.showAndWait();
                    Platform.exit();
                } else {
                    SceneController.showMessage(statesLabel, "Database Error: Name change failed.", true);
                }
            }
        });
    }

    /*
    It decrypts each teacher's password and students in memory, calculates performance,
    updates the table view, and finds the top performing teacher.
     */
    private void refreshTable() {
        try {
            List<String[]> usersData = DataHandler.loadUsers();
            String adminPassword = UserSession.getPassword();
            String adminUsername = UserSession.getUsername();

            ObservableList<TeacherModel> list = FXCollections.observableArrayList();
            String bestTeacher = "None";
            double bestRate = -1;

            for (String[] userRow : usersData) {
                if (userRow[2].equals("TEACHER")) {
                    String tName = userRow[0];
                    String tPass = SecurityHandler.decrypt(userRow[3], adminPassword, adminUsername);
                    List<StudentModel> teacherStudents = DataHandler.getStudentsByTeacher(tName, tPass);

                    int sCount = teacherStudents.size();
                    int passes = 0;

                    for (StudentModel s : teacherStudents) {
                        if (s.getGrade() >= 60) {
                            passes++;
                        }
                    }

                    double rate = (sCount > 0) ? ((double) passes / sCount) * 100 : 0;
                    if (rate > bestRate && sCount > 0) {
                        bestRate = rate;
                        bestTeacher = tName + " (" + String.format("%.1f", rate) + "% Pass)";
                    }

                    list.add(new TeacherModel(tName, tPass, sCount, String.format("%.1f", rate) + "% Success"));
                }
            }

            teacherTableView.setItems(list);
            highestPassTeacherLabel.setText("Top Teacher: " + bestTeacher);
        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Security Error: Cannot decrypt teacher or student records.", true);
        }
    }
}