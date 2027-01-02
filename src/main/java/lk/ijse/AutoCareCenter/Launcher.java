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

        // Non-blocking automatic update check once per session
        startBackgroundUpdateCheck();
    }

    private static volatile boolean updateNotificationShown = false;

    private void startBackgroundUpdateCheck() {
        lk.ijse.AutoCareCenter.updater.UpdaterConfig config = lk.ijse.AutoCareCenter.updater.UpdaterConfig.load();
        if (!config.isCheckOnStartup() || !config.isConfigured()) {
            return;
        }
        Thread checker = new Thread(() -> {
            try {
                lk.ijse.AutoCareCenter.updater.AppVersion current = lk.ijse.AutoCareCenter.updater.AppVersion.getCurrent();
                lk.ijse.AutoCareCenter.updater.GitHubUpdateService service =
                        new lk.ijse.AutoCareCenter.updater.GitHubUpdateService(config);
                lk.ijse.AutoCareCenter.updater.GitHubUpdateService.UpdateCheckResult result =
                        service.checkForUpdates(current);
                if (result.updateAvailable() && result.manifest() != null && !updateNotificationShown) {
                    updateNotificationShown = true;
                    lk.ijse.AutoCareCenter.updater.UpdateManifest manifest = result.manifest();
                    Platform.runLater(() -> {
                        javafx.scene.control.ButtonType updateNow = new javafx.scene.control.ButtonType("Update Now");
                        javafx.scene.control.ButtonType later = new javafx.scene.control.ButtonType("Later",
                                javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
                        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                                javafx.scene.control.Alert.AlertType.INFORMATION, "", updateNow, later);
                        alert.setTitle("New Update Available");
                        alert.setHeaderText("New Update Available");
                        alert.setContentText(
                                "Current Version: " + current + "\n" +
                                "Latest Version: " + manifest.getVersion() + "\n\n" +
                                (manifest.getReleaseNotes().isBlank() ? "" : manifest.getReleaseNotes() + "\n\n") +
                                "Would you like to download and install this update now?"
                        );
                        alert.showAndWait().ifPresent(choice -> {
                            if (choice == updateNow) {
                                new Thread(() -> {
                                    try {
                                        java.nio.file.Path zip = service.downloadAndVerify(manifest, null);
                                        lk.ijse.AutoCareCenter.updater.UpdaterLauncher.launchUpdater(zip, manifest.getSha256());
                                        Platform.runLater(() -> {
                                            Platform.exit();
                                            System.exit(0);
                                        });
                                    } catch (Exception ex) {
                                        Platform.runLater(() -> {
                                            javafx.scene.control.Alert err = new javafx.scene.control.Alert(
                                                    javafx.scene.control.Alert.AlertType.ERROR);
                                            err.setTitle("Update Failed");
                                            err.setHeaderText("Could not install update");
                                            err.setContentText(ex.getMessage());
                                            err.showAndWait();
                                        });
                                    }
                                }, "pos-auto-update-download").start();
                            }
                        });
                    });
                }
            } catch (Exception ignored) {
                // Never block startup or interrupt cashier workflow on update check errors
            }
        }, "pos-startup-update-check");
        checker.setDaemon(true);
        checker.start();
    }
}

