package controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.Priority;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import java.util.prefs.Preferences;
import javafx.scene.control.Alert;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import handlers.ActivityLogHandler;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;

public class SceneController {

    /*
    It loads the new FXML file from the FXML folder and changes the current scene.
    It also sets the title of the window.
     */
    public static void changeScene(ActionEvent event, String fxmlFile, String title) {
        try {
            URL fxmlUrl = SceneController.class.getResource("/FXML/" + fxmlFile);
            if (fxmlUrl == null) {
                throw new IOException("Missing resource: /FXML/" + fxmlFile);
            }
            Parent root = FXMLLoader.load(fxmlUrl);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            setScene(stage, root, title);
        } catch (IOException e) {
            System.err.println("[ERROR] Failed to load FXML layout: " + fxmlFile);
        }
    }

    private static boolean darkMode = loadTheme();

    //It reads the theme without making the application depend on the preferences store.
    private static boolean loadTheme() {
        try {
            return Preferences.userNodeForPackage(SceneController.class).getBoolean("darkMode", false);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    //It shares the same stylesheet rules across every scene and dialog.
    private static String stylesheet(String name) {
        return SceneController.class.getResource("/CSS/" + name + ".css").toExternalForm();
    }

    private static void applyTheme(Scene scene) {
        scene.getStylesheets().setAll(stylesheet("common"), stylesheet(darkMode ? "dark" : "light"));
    }

    public static void themeDialog(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().setAll(stylesheet("common"), stylesheet(darkMode ? "dark" : "light"));
    }

    //It adapts the dashboard and report columns to the available width without duplicating controls.
    private static void arrangeColumns(GridPane grid, int columns, double... percentages) {
        if (grid.getColumnConstraints().size() == columns) return;
        grid.getColumnConstraints().clear();
        for (int i = 0; i < columns; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setMinWidth(0);
            column.setPercentWidth(percentages.length == columns ? percentages[i] : 100.0 / columns);
            column.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(column);
        }
        for (int i = 0; i < grid.getChildren().size(); i++) {
            Node child = grid.getChildren().get(i);
            GridPane.setColumnIndex(child, i % columns);
            GridPane.setRowIndex(child, i / columns);
        }
    }

    //It keeps forms bounded, reflows dashboards, and scrolls instead of scaling the scene.
    public static void setScene(Stage stage, Parent root, String title) {
        Region content = (Region) root;
        boolean form = content.getStyleClass().contains("form-card");
        content.setMinHeight(Region.USE_PREF_SIZE);
        content.setMaxHeight(Region.USE_PREF_SIZE);
        content.setMaxWidth(form ? content.getPrefWidth() : 1440);
        if (title.equals("View Reports")) content.setMaxWidth(1000);
        if (title.equals("View Students")) content.setMaxWidth(1200);

        StackPane holder = new StackPane(content);
        holder.getStyleClass().add("page-holder");
        holder.setAlignment(form ? Pos.CENTER : Pos.TOP_CENTER);
        holder.setPadding(new Insets(20));
        holder.setMinHeight(Region.USE_PREF_SIZE);

        ScrollPane wrapper = new ScrollPane(holder);
        wrapper.getStyleClass().add("page-scroll");
        wrapper.setMinSize(0, 0);
        wrapper.setFitToWidth(true);
        wrapper.setFitToHeight(true);
        wrapper.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        wrapper.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(wrapper, Priority.ALWAYS);

        Label brand = new Label("ReOrder");
        brand.getStyleClass().add("brand");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        Button theme = new Button(darkMode ? "Light Mode" : "Dark Mode");
        theme.getStyleClass().add("secondary-button");
        theme.setOnAction(event -> {
            darkMode = !darkMode;
            applyTheme(stage.getScene());
            theme.setText(darkMode ? "Light Mode" : "Dark Mode");
            try {
                Preferences preferences = Preferences.userNodeForPackage(SceneController.class);
                preferences.putBoolean("darkMode", darkMode);
                preferences.flush();
            } catch (Exception ex) {
                //The selected theme still works for this session.
            }
        });
        HBox header = new HBox(brand, space, theme);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("app-header");
        VBox shell = new VBox(header, wrapper);
        shell.getStyleClass().add("app-shell");

        Node dashboard = content.lookup(".dashboard-grid");
        Node report = content.lookup(".report-grid");
        if (dashboard instanceof GridPane grid) arrangeColumns(grid, 1);
        if (report instanceof GridPane grid) arrangeColumns(grid, 2);
        wrapper.viewportBoundsProperty().addListener((observable, oldBounds, bounds) -> {
            double width = bounds.getWidth();
            if (width >= 1100) {
                if (!shell.getStyleClass().contains("spacious")) shell.getStyleClass().add("spacious");
            } else {
                shell.getStyleClass().remove("spacious");
            }
            //The grids are defined by FXML; only their column count changes.
            if (dashboard instanceof GridPane grid) {
                boolean admin = content.getStyleClass().contains("admin-page");
                if (width >= (admin ? 1150 : 950)) {
                    arrangeColumns(grid, 2, admin ? 59 : 36, admin ? 41 : 64);
                } else {
                    arrangeColumns(grid, 1);
                }
            }
            if (report instanceof GridPane grid) arrangeColumns(grid, width >= 900 ? 3 : 2);
        });

        if (stage.getScene() == null) {
            Scene scene = new Scene(shell, 780, 650);
            scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.F11) {
                    stage.setFullScreen(!stage.isFullScreen());
                    event.consume();
                }
            });
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(shell);
        }
        applyTheme(stage.getScene());
        stage.setTitle(title);
        stage.setResizable(true);
        stage.setMinWidth(640);
        stage.setMinHeight(480);
        if (!stage.isShowing()) stage.show();
    }

    //It records a logout without preventing sign-out when the disk is unavailable.
    public static void recordLogout() {
        try {
            ActivityLogHandler.record("Signed out");
        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setContentText("Logout activity could not be saved.");
            themeDialog(alert);
            alert.showAndWait();
        }
    }

    //It updates the "statesLabel" text and color based on whether the action was successful or an error.
    public static void showMessage(Label label, String message, boolean isError) {
        label.setText(message);
        label.getStyleClass().removeAll("success-text", "error-text");
        label.getStyleClass().add(isError ? "error-text" : "success-text");
    }
}
