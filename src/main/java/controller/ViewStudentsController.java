package controller;

import handlers.DataHandler;
import handlers.UserSession;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import model.StudentModel;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class ViewStudentsController {

    @FXML
    private TableView<StudentModel> tableView;
    @FXML
    private TableColumn<StudentModel, Boolean> selectColumn;
    @FXML
    private TableColumn<StudentModel, String> idColumn;
    @FXML
    private TableColumn<StudentModel, String> nameColumn;
    @FXML
    private TableColumn<StudentModel, Integer> gradeColumn;
    @FXML
    private TableColumn<StudentModel, String> statusColumn;
    @FXML
    private Label statesLabel;

    private ObservableList<StudentModel> currentTeacherStudents = FXCollections.observableArrayList();

    private final Map<StudentModel, BooleanProperty> studentSelections = new IdentityHashMap<>();

    /*
    It maps the table columns to the StudentModel object properties, calculates the status,
    and sets custom colors for Pass and Fail values.
     */
    @FXML
    public void initialize() {
        tableView.setEditable(true);
        selectColumn.setEditable(true);
        selectColumn.setSortable(false);
        idColumn.setEditable(false);
        nameColumn.setEditable(false);
        gradeColumn.setEditable(false);
        statusColumn.setEditable(false);

        selectColumn.setCellValueFactory(cellData -> studentSelections.computeIfAbsent(
                cellData.getValue(), student -> new SimpleBooleanProperty(false)
        ));
        selectColumn.setCellFactory(CheckBoxTableCell.forTableColumn(selectColumn));
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        gradeColumn.setCellValueFactory(new PropertyValueFactory<>("grade"));

        statusColumn.setCellValueFactory(cellData -> {
            int grade = cellData.getValue().getGrade();
            String status = (grade >= 60) ? "Pass" : "Fail";
            return new SimpleStringProperty(status);
        });

        statusColumn.setCellFactory(column -> new TableCell<StudentModel, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("success-text", "error-text");
                if (item == null || empty) {
                    setText(null);

                } else {
                    setText(item);
                    if (item.equals("Pass")) {
                        getStyleClass().add("success-text");
                    } else if (item.equals("Fail")) {
                        getStyleClass().add("error-text");
                    }
                }
            }
        });

        loadStudentsData();
    }

    //It retrieves and decrypts only the students belonging to the current teacher.
    private void loadStudentsData() {
        try {
            List<StudentModel> myStudents = DataHandler.getStudentsByTeacher(
                    UserSession.getUsername(),
                    UserSession.getPassword()
            );

            studentSelections.clear();
            currentTeacherStudents.setAll(myStudents);
            tableView.setItems(currentTeacherStudents);

        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: Cannot decrypt student data.", true);
        }
    }

    //It checks the selection state of a student in the current table view.
    private boolean isSelected(StudentModel student) {
        BooleanProperty selected = studentSelections.get(student);
        return selected != null && selected.get();
    }

    //It removes selected students after updating the main encrypted file.
    @FXML
    private void handleDeleteAction(ActionEvent event) {
        boolean anySelected = currentTeacherStudents.stream().anyMatch(this::isSelected);

        if (!anySelected) {
            SceneController.showMessage(statesLabel, "There is no selection made.", true);
            return;
        }

        try {
            List<StudentModel> remainingStudents = new ArrayList<>(currentTeacherStudents);
            remainingStudents.removeIf(this::isSelected);
            DataHandler.updateTeacherStudents(
                    UserSession.getUsername(),
                    UserSession.getPassword(),
                    remainingStudents
            );

            studentSelections.clear();
            currentTeacherStudents.setAll(remainingStudents);
            tableView.refresh();
            SceneController.showMessage(statesLabel, "Selected student records deleted successfully!", false);

        } catch (Exception ex) {
            SceneController.showMessage(statesLabel, "Database Error: Failed to delete student records.", true);
        }
    }

    //It returns the user to the Teacher Dashboard screen using the central SceneController.
    @FXML
    private void goBack(ActionEvent event) {
        SceneController.changeScene(event, "TeacherDashboard.fxml", "Teacher Dashboard");
    }
}