package lk.ijse.AutoCareCenter.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import lk.ijse.AutoCareCenter.updater.AppVersion;
import lk.ijse.AutoCareCenter.updater.GitHubUpdateService;
import lk.ijse.AutoCareCenter.updater.UpdateManifest;
import lk.ijse.AutoCareCenter.updater.UpdaterConfig;
import lk.ijse.AutoCareCenter.updater.UpdaterLauncher;

import java.nio.file.Path;
import java.util.Optional;

public class SoftwareUpdatesController {

    @FXML private Label lblCurrentVersion;
    @FXML private Label lblLatestVersion;
    @FXML private Label lblUpdateStatus;
    @FXML private Label lblInstallStatus;
    @FXML private Button btnCheckUpdates;
    @FXML private Button btnUpdateNow;
    @FXML private ProgressBar progressBar;
    @FXML private TextArea txtReleaseNotes;

    private final AppVersion currentVersion = AppVersion.getCurrent();
    private final GitHubUpdateService updateService = new GitHubUpdateService(UpdaterConfig.load());
    private UpdateManifest latestManifest;

    @FXML
    public void initialize() {
        lblCurrentVersion.setText(currentVersion.toString());
        lblLatestVersion.setText("-");
        lblUpdateStatus.setText("Ready to check for updates.");
        lblInstallStatus.setText("Idle");
        btnUpdateNow.setDisable(true);
        progressBar.setProgress(0.0);
    }

    @FXML
    void handleCheckForUpdates(ActionEvent event) {
        btnCheckUpdates.setDisable(true);
        btnUpdateNow.setDisable(true);
        lblUpdateStatus.setText("Checking GitHub Releases...");
        lblInstallStatus.setText("Idle");
        progressBar.setProgress(0.0);

        Thread worker = new Thread(() -> {
            try {
                GitHubUpdateService.UpdateCheckResult result = updateService.checkForUpdates(currentVersion);
                Platform.runLater(() -> {
                    btnCheckUpdates.setDisable(false);
                    if (result.manifest() != null) {
                        latestManifest = result.manifest();
                        lblLatestVersion.setText(result.manifest().getVersion());
                        txtReleaseNotes.setText(result.manifest().getReleaseNotes());
                    } else {
                        latestManifest = null;
                        lblLatestVersion.setText("-");
                        txtReleaseNotes.setText("");
                    }
                    lblUpdateStatus.setText(result.message());
                    btnUpdateNow.setDisable(!result.updateAvailable());
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    btnCheckUpdates.setDisable(false);
                    btnUpdateNow.setDisable(true);
                    lblUpdateStatus.setText("Failed to check for updates: " + e.getMessage());
                });
            }
        }, "pos-update-check");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    void handleUpdateNow(ActionEvent event) {
        if (latestManifest == null) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Software Update");
        confirm.setHeaderText("Install Gamage Oil Mart POS v" + latestManifest.getVersion() + "?");
        confirm.setContentText(
                "The update will be downloaded, verified with SHA-256, and installed.\n" +
                "The POS will close safely during installation and restart automatically.\n\n" +
                "Your database records and local configuration will NOT be modified."
        );
        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isEmpty() || choice.get() != ButtonType.OK) {
            return;
        }

        btnCheckUpdates.setDisable(true);
        btnUpdateNow.setDisable(true);
        lblUpdateStatus.setText("Downloading update package...");
        lblInstallStatus.setText("Downloading...");
        progressBar.setProgress(0.0);

        UpdateManifest targetManifest = latestManifest;
        Thread worker = new Thread(() -> {
            try {
                Path zipPath = updateService.downloadAndVerify(targetManifest,
                        progress -> Platform.runLater(() -> progressBar.setProgress(progress)));

                Platform.runLater(() -> {
                    lblUpdateStatus.setText("Package downloaded and SHA-256 verified.");
                    lblInstallStatus.setText("Launching updater and closing POS...");
                });

                UpdaterLauncher.launchUpdater(zipPath, targetManifest.getSha256());

                Platform.runLater(() -> {
                    Platform.exit();
                    System.exit(0);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    btnCheckUpdates.setDisable(false);
                    btnUpdateNow.setDisable(false);
                    lblUpdateStatus.setText("Update failed: " + e.getMessage());
                    lblInstallStatus.setText("Failed (Retry available)");
                    progressBar.setProgress(0.0);

                    Alert error = new Alert(Alert.AlertType.ERROR);
                    error.setTitle("Update Failed");
                    error.setHeaderText("Could not install update");
                    error.setContentText(e.getMessage());
                    error.showAndWait();
                });
            }
        }, "pos-update-download");
        worker.setDaemon(true);
        worker.start();
    }
}
