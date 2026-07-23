package lk.ijse.AutoCareCenter.controller;

import java.io.File;
import java.io.IOException;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public class DatabaseBackup {

    public static void takeBackup(Window stageWindow) {
        // Database details
        String dbUser = "root";
        String dbPass = "Ijse@123";
        String dbName = "gamageoilmart";

        // External Hard Disk ekak or Pen Drive ekak select karanna FileChooser eka use kirima
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Database Backup");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL Files (*.sql)", "*.sql"));

        File defaultDirectory = new File(System.getProperty("user.home") + "\\Documents");
        if (defaultDirectory.exists()) {
            fileChooser.setInitialDirectory(defaultDirectory);
        }
        // Default file name ekak ekka date eka add kirima
        fileChooser.setInitialFileName(dbName + "_backup.sql");

        File file = fileChooser.showSaveDialog(stageWindow);

        if (file != null) {
            String savePath = file.getAbsolutePath();

            // Mysqldump path eka (Wamp/Xampp waladi ehi path eka wenas wenna puluwan)
            // Example for XAMPP: C:\\xampp\\mysql\\bin\\mysqldump.exe
            String mysqldumpPath = "C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysqldump.exe";

            // Command eka build karaganeema
            String executeCmd = String.format("\"%s\" -u%s -p%s --databases %s -r \"%s\"",
                    mysqldumpPath, dbUser, dbPass, dbName, savePath);

            try {
                Process runtimeProcess = Runtime.getRuntime().exec(executeCmd);
                int processComplete = runtimeProcess.waitFor();

                if (processComplete == 0) {
                    System.out.println("Backup Created Successfully to: " + savePath);
                    javafx.application.Platform.runLater(() -> {
                        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
                        alert.setTitle("Success");
                        alert.setHeaderText(null);
                        alert.setContentText("Database Backup Created Successfully!");
                        alert.showAndWait();
                    });
                } else {
                    System.out.println("Could not create the backup!");
                    javafx.application.Platform.runLater(() -> {
                        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                        alert.setTitle("Error");
                        alert.setHeaderText(null);
                        alert.setContentText("Could not create the backup!");
                        alert.showAndWait();
                    });
                }
            } catch (IOException | InterruptedException ex) {
                ex.printStackTrace();
            }
        }
    }
}