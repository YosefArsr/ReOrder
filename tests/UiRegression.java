import controller.SceneController;
import handlers.DataHandler;
import handlers.UserSession;
import model.StudentModel;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

//Run only in an empty temporary working directory; it creates disposable demo accounts.
public class UiRegression {
    private record View(String file, String title, String role) {}
    private static final List<View> VIEWS = List.of(
        new View("Login", "Student Grades System", "NONE"),
        new View("AdminDashboard", "Admin Dashboard", "ADMIN"),
        new View("AddTeacher", "Register New Teacher", "ADMIN"),
        new View("ChangePassword", "Change Password", "ADMIN"),
        new View("TeacherDashboard", "Teacher Dashboard", "TEACHER"),
        new View("AddStudent", "Add Student", "TEACHER"),
        new View("AddGrade", "Add / Edit Grades", "TEACHER"),
        new View("ViewStudents", "View Students", "TEACHER"),
        new View("ViewReports", "View Reports", "TEACHER"),
        new View("ChangePassword", "Change Password", "TEACHER")
    );
    private static final int[][] SIZES = {{640,480},{780,650},{1280,500},{1280,800},{1920,1080},{2560,1440},{3840,2160}};
    private static final CountDownLatch DONE = new CountDownLatch(1);
    private static final AtomicReference<Throwable> FAILURE = new AtomicReference<>();
    private static int viewIndex, sizeIndex, themeIndex, checks;
    private static Stage stage;
    private static Parent page;

    public static void main(String[] args) throws Exception {
        if (Files.exists(Path.of("Data"))) throw new IllegalStateException("Run from an empty temporary directory.");
        Platform.startup(() -> {
            try {
                Platform.setImplicitExit(false);
                DataHandler.initializeFiles();
                UserSession.startSession("Mohamed", "teacher123", "TEACHER");
                DataHandler.saveStudent(new StudentModel("1001", "Student With A Longer Name For Layout Verification", 95, "Mohamed"), "teacher123");
                DataHandler.saveStudent(new StudentModel("1002", "Another Student", 52, "Mohamed"), "teacher123");
                UserSession.cleanSession();
                stage = new Stage();
                loadView();
            } catch (Throwable ex) { fail(ex); }
        });
        DONE.await();
        Platform.exit();
        if (FAILURE.get() != null) throw new AssertionError("UI regression failed", FAILURE.get());
        System.out.println("Passed " + checks + " UI configurations (actual viewport sizes are printed above).");
    }

    private static void loadView() throws Exception {
        View v = VIEWS.get(viewIndex);
        UserSession.cleanSession();
        if (v.role.equals("ADMIN")) UserSession.startSession("Ahmed", "admin123", "ADMIN");
        if (v.role.equals("TEACHER")) UserSession.startSession("Mohamed", "teacher123", "TEACHER");
        page = FXMLLoader.load(UiRegression.class.getResource("/FXML/" + v.file + ".fxml"));
        SceneController.setScene(stage, page, v.title);
        sizeIndex = 0;
        themeIndex = 0;
        setSize();
    }

    private static void setSize() {
        stage.setWidth(SIZES[sizeIndex][0]);
        stage.setHeight(SIZES[sizeIndex][1]);
        afterLayout(UiRegression::check);
    }

    @FunctionalInterface
    private interface LayoutAction { void run() throws Exception; }

    private static void afterLayout(LayoutAction action) {
        PauseTransition pause = new PauseTransition(Duration.millis(180));
        pause.setOnFinished(e -> { try { action.run(); } catch (Throwable ex) { fail(ex); } });
        pause.play();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(VIEWS.get(viewIndex).file + ": " + message);
    }

    private static void check() throws Exception {
        Parent root = stage.getScene().getRoot();
        root.applyCss(); root.layout();
        ScrollPane scroll = (ScrollPane) root.lookup(".page-scroll");
        require(scroll != null, "missing scroll container");
        require(page.getScene() == stage.getScene(), "page detached");
        Region region = (Region) page;
        require(region.getWidth() <= region.getMaxWidth() + 2, "page exceeded its width cap");
        require(region.getHeight() + 2 >= region.prefHeight(region.getWidth()), "page clipped vertically");
        require(((StackPane) scroll.getContent()).getHeight() + 2 >= region.getHeight(), "holder too short");
        require(page.getScaleX() == 1 && page.getScaleY() == 1, "unexpected scaling");
        Node dashboard = page.lookup(".dashboard-grid");
        double width = scroll.getViewportBounds().getWidth();
        if (dashboard instanceof GridPane grid) {
            int expected = width >= (VIEWS.get(viewIndex).role.equals("ADMIN") ? 1150 : 950) ? 2 : 1;
            require(grid.getColumnConstraints().size() == expected, "incorrect dashboard breakpoint");
        }
        Node reports = page.lookup(".report-grid");
        if (reports instanceof GridPane grid) require(grid.getColumnConstraints().size() == (width >= 900 ? 3 : 2), "incorrect report breakpoint");
        boolean dark = stage.getScene().getStylesheets().stream().anyMatch(s -> s.endsWith("dark.css"));
        System.out.printf("PASS %s %s requested=%dx%d viewport=%.0fx%.0f%n", VIEWS.get(viewIndex).file, dark ? "dark" : "light", SIZES[sizeIndex][0], SIZES[sizeIndex][1], width, scroll.getViewportBounds().getHeight());
        checks++;
        if (themeIndex == 0) {
            Button button = (Button) root.lookup(".app-header .button");
            require(button != null, "missing theme control");
            button.fire();
            require(dark != stage.getScene().getStylesheets().stream().anyMatch(s -> s.endsWith("dark.css")), "theme did not switch");
            themeIndex = 1;
            afterLayout(UiRegression::check);
        } else {
            themeIndex = 0;
            if (VIEWS.get(viewIndex).file.equals("ViewStudents") && sizeIndex == SIZES.length - 1) {
                checkStudentSelection();
            }
            if (++sizeIndex < SIZES.length) setSize();
            else if (++viewIndex < VIEWS.size()) {
                try { loadView(); } catch (Exception ex) { fail(ex); }
            } else {
                UserSession.cleanSession(); stage.close(); DONE.countDown();
            }
        }
    }

    //It exercises the real table cell, sorting, failed persistence and selected deletion.
    @SuppressWarnings("unchecked")
    private static void checkStudentSelection() throws Exception {
        TableView<StudentModel> table = (TableView<StudentModel>) page.lookup("#tableView");
        TableColumn<StudentModel, Boolean> select = (TableColumn<StudentModel, Boolean>) table.getColumns().get(0);
        TableColumn<StudentModel, String> id = (TableColumn<StudentModel, String>) table.getColumns().get(1);
        Button delete = (Button) page.lookup("#deleteButton");
        Label status = (Label) page.lookup("#statesLabel");
        require(table.getItems().size() == 2, "expected two demo students");
        StudentModel first = table.getItems().stream().filter(s -> s.getId().equals("1001")).findFirst().orElseThrow();
        StudentModel second = table.getItems().stream().filter(s -> s.getId().equals("1002")).findFirst().orElseThrow();
        require(!select.getCellData(first) && !select.getCellData(second), "initial selections must be clear");
        delete.fire();
        require(table.getItems().size() == 2 && status.getText().equals("There is no selection made."), "empty selection changed records");

        CheckBox firstBox = selectionBox(table, first);
        firstBox.fire();
        require(select.getCellData(first) && !select.getCellData(second), "checkbox must select only its student");
        selectionBox(table, second).fire();
        require(select.getCellData(first) && select.getCellData(second), "multiple selection failed");
        selectionBox(table, second).fire();
        require(!select.getCellData(second), "unchecking failed");
        id.setSortType(TableColumn.SortType.DESCENDING);
        table.getSortOrder().setAll(List.of(id));
        table.sort();
        require(table.getItems().get(0) == second && select.getCellData(first) && !select.getCellData(second), "sorting moved selection to another student");

        Path pending = Files.createDirectory(Path.of("Data", ".password-change-pending"));
        try {
            delete.fire();
            require(table.getItems().size() == 2 && select.getCellData(first)
                    && status.getText().startsWith("Database Error"), "failed save changed the selection or list");
        } finally { Files.delete(pending); }
        delete.fire();
        require(table.getItems().size() == 1 && table.getItems().get(0).getId().equals("1002"), "wrong student deleted");
        require(!select.getCellData(table.getItems().get(0)), "selection not reset");
        List<StudentModel> stored = DataHandler.getStudentsByTeacher("Mohamed", "teacher123");
        require(stored.size() == 1 && stored.get(0).getId().equals("1002"), "persisted deletion differs from table");
        System.out.println("PASS student selection, sorting, failed save and persisted deletion");
    }

    private static CheckBox selectionBox(TableView<StudentModel> table, StudentModel student) {
        for (Node node : table.lookupAll(".table-cell")) {
            if (node instanceof TableCell<?, ?> cell && cell.getTableRow() != null
                    && cell.getTableRow().getItem() == student && cell.getGraphic() instanceof CheckBox box) {
                return box;
            }
        }
        throw new AssertionError("No visible checkbox for " + student.getId());
    }

    private static void fail(Throwable ex) {
        FAILURE.compareAndSet(null, ex);
        if (stage != null) stage.close();
        UserSession.cleanSession();
        DONE.countDown();
    }
}
