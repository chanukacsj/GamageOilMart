package lk.ijse.AutoCareCenter;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import lk.ijse.AutoCareCenter.Util.GoogleDriveBackupManager;

public class Launcher extends Application {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) throws Exception {

        Parent root = FXMLLoader.load(
                getClass().getResource("/view/login_form.fxml")
        );

        stage.setScene(new Scene(root));
        stage.setTitle("Gamage Oil Mart");
        stage.setResizable(true);

        stage.show();

        Platform.runLater(() -> {
            stage.setMaximized(true);
        });

        stage.setOnCloseRequest(event -> {
            new Thread(() -> {
                try {
                    GoogleDriveBackupManager.uploadDatabaseBackupToDrive();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        });
    }
}

