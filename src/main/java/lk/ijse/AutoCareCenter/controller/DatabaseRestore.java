package lk.ijse.AutoCareCenter.controller;

import java.io.File;
import java.io.IOException;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public class DatabaseRestore {

    public static void restoreBackup(Window stageWindow) {
        String dbUser = "root";
        String dbPass = "Ijse@123";
        String dbName = "gamageoilmart";

        // Backup karapu .sql file eka thoraganeema
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Database Backup File");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL Files (*.sql)", "*.sql"));

        // Pen drive eka hari default directory eka open wenna denna puluwan
        File defaultDirectory = new File("E:\\");
        if (defaultDirectory.exists()) {
            fileChooser.setInitialDirectory(defaultDirectory);
        }

        File file = fileChooser.showOpenDialog(stageWindow);

        if (file != null) {
            String backupPath = file.getAbsolutePath();

            // Path wala spaces handle karanna quotes athulata ganna
            String mysqlPath = "\"C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe\"";
            String backupPathQuoted = "\"" + backupPath + "\"";

            // Restore command eka build karaganeema (Quotes hariyatama match wena widihata)
            String executeCmd = String.format("%s -u%s -p%s %s < %s",
                    mysqlPath, dbUser, dbPass, dbName, backupPathQuoted);

            try {
                // Quotes prashna nathi wenna arguments list ekak widiyata pass kirima
                ProcessBuilder processBuilder = new ProcessBuilder(
                        "C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe",
                        "-u" + dbUser,
                        "-p" + dbPass,
                        dbName
                );

                // Backup file eka input stream ekak widiyata redirect kirima (< operator eke wadeta)
                processBuilder.redirectInput(new File(backupPath));
                processBuilder.redirectErrorStream(true);

                Process process = processBuilder.start();

                // MySQL error message eka console eke print karaganeema
                try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        System.out.println("MySQL Output: " + line);
                    }
                }

                int processComplete = process.waitFor();

                if (processComplete == 0) {
                    javafx.application.Platform.runLater(() -> {
                        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
                        alert.setTitle("Success");
                        alert.setHeaderText(null);
                        alert.setContentText("Database Restored Successfully!");
                        alert.showAndWait();
                    });
                } else {
                    System.out.println("Could not restore the database! Exit code: " + processComplete);
                    javafx.application.Platform.runLater(() -> {
                        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                        alert.setTitle("Error");
                        alert.setHeaderText(null);
                        alert.setContentText("Could not restore the database! Exit code: " + processComplete);
                        alert.showAndWait();
                    });
                }
            } catch (IOException | InterruptedException ex) {
                ex.printStackTrace();
            }
        }
    }
}