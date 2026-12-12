import handlers.DataHandler;
import controller.SceneController;
import handlers.UserSession;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import java.net.URL;

public class Main extends Application {

    //It initializes the encrypted data files, verifies the Login layout, and starts the application window.
    @Override
    public void start(Stage primaryStage) {
        try {
            DataHandler.initializeFiles();

            URL loginFxml = getClass().getResource("/FXML/Login.fxml");
            if (loginFxml == null) {
                throw new IllegalStateException("Missing resource: /FXML/Login.fxml");
            }

            Parent root = FXMLLoader.load(loginFxml);

            SceneController.setScene(primaryStage, root, "Student Grades System");
            primaryStage.setOnCloseRequest(e -> {
                if (UserSession.getUsername() != null) SceneController.recordLogout();
                UserSession.cleanSession();
            });


        } catch (Exception ex) {
            showCriticalError("Failed to start the application.\nReason: " + ex.getMessage());
            Platform.exit();
        }
    }

    //It displays a graphical error dialog when a critical startup failure occurs.
    private void showCriticalError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Startup Error");
        alert.setHeaderText("Critical Initialization Failure");
        alert.setContentText(message);
        SceneController.themeDialog(alert);
        alert.showAndWait();
    }

    //It launches the JavaFX application.
    public static void main(String[] args) {
        launch(args);
    }
}