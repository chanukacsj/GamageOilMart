package lk.ijse.AutoCareCenter.Util;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.FileContent;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.FileList;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

public class GoogleDriveBackupManager {

    // private static final String FOLDER_ID = "1_9XtjeSS63-D9kOlvlzE6r6DHgEpYBWu";
    private static final String FOLDER_ID = "1Vz35obV0U1d45Oq7Xk12ZetD22TN9EGt";
    private static final String CREDENTIAL_PATH = "src/main/resources/credentials.json";
    private static final int MAX_BACKUP_LIMIT = 10;

    // ==================== 1. BACKUP TO GOOGLE DRIVE ====================
    public static void uploadDatabaseBackupToDrive() {
        String dbUser = "root";
        String dbPass = "Ijse@123";
        String dbName = "gamageoilmart";

        String tempDirPath = System.getProperty("java.io.tmpdir") + "GamageOilMart_Backups/";
        File dir = new File(tempDirPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        String backupFilePath = tempDirPath + dbName + "_" + timestamp + ".sql";

        try {
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysqldump.exe",
                    "-u" + dbUser,
                    "-p" + dbPass,
                    "--databases",
                    dbName
            );

            processBuilder.redirectOutput(new File(backupFilePath));
            processBuilder.redirectErrorStream(true);

            Process process = processBuilder.start();
            int processComplete = process.waitFor();

            if (processComplete == 0) {
                File backupFile = new File(backupFilePath);
                uploadFileToDrive(backupFile);
            } else {
                showAlert("Error", "Could not generate local database backup!", javafx.scene.control.Alert.AlertType.ERROR);
            }

        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }

    private static void uploadFileToDrive(File backupFile) {
        try {
            Drive driveService = getDriveService();

            com.google.api.services.drive.model.File fileMetadata = new com.google.api.services.drive.model.File();
            fileMetadata.setName(backupFile.getName());
            fileMetadata.setParents(Collections.singletonList(FOLDER_ID));

            FileContent mediaContent = new FileContent("application/sql", backupFile);

            // File eka upload kirima
            driveService.files().create(fileMetadata, mediaContent)
                    .setFields("id")
                    .execute();

            // Upload unata passe file count eka check karala 10 wadi nam parana file delete kirima
            manageBackupLimit(driveService);

            showAlert("Success", "Database backup successfully uploaded to Google Drive!", javafx.scene.control.Alert.AlertType.INFORMATION);

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Google Drive Upload Failed: " + e.getMessage(), javafx.scene.control.Alert.AlertType.ERROR);
        }
    }

    // ==================== BACKUP LIMIT MANAGER (Delete Oldest if > 10) ====================
    private static void manageBackupLimit(Drive driveService) {
        try {
            String query = "'" + FOLDER_ID + "' in parents and trashed = false";
            FileList result = driveService.files().list()
                    .setQ(query)
                    .setOrderBy("createdTime asc") // Parana ma file eka mulinma enna sort kirima (Ascending)
                    .execute();

            List<com.google.api.services.drive.model.File> files = result.getFiles();

            // Files ganan 10 wadi nam, parana file delete karagena yann
            if (files != null && files.size() > MAX_BACKUP_LIMIT) {
                int filesToDeleteCount = files.size() - MAX_BACKUP_LIMIT;

                for (int i = 0; i < filesToDeleteCount; i++) {
                    com.google.api.services.drive.model.File oldFile = files.get(i);
                    driveService.files().delete(oldFile.getId()).execute();
                    System.out.println("Deleted old backup from Google Drive: " + oldFile.getName());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ==================== 2. RESTORE FROM GOOGLE DRIVE ====================
    public static void restoreLatestBackupFromDrive() {
        String dbUser = "root";
        String dbPass = "Ijse@123";
        String dbName = "gamageoilmart";

        try {
            Drive driveService = getDriveService();

            String query = "'" + FOLDER_ID + "' in parents and trashed = false";
            FileList result = driveService.files().list()
                    .setQ(query)
                    .setOrderBy("createdTime desc")
                    .setPageSize(1)
                    .execute();

            List<com.google.api.services.drive.model.File> files = result.getFiles();
            if (files == null || files.isEmpty()) {
                showAlert("Warning", "No backup files found in Google Drive!", javafx.scene.control.Alert.AlertType.WARNING);
                return;
            }

            com.google.api.services.drive.model.File latestFile = files.get(0);
            String fileId = latestFile.getId();
            String fileName = latestFile.getName();

            File tempDir = new File(System.getProperty("java.io.tmpdir") + "GamageOilMart_Backups/");
            if (!tempDir.exists()) {
                tempDir.mkdirs();
            }
            File downloadedFile = new File(tempDir, fileName);

            try (OutputStream outputStream = new FileOutputStream(downloadedFile)) {
                driveService.files().get(fileId).executeMediaAndDownloadTo(outputStream);
            }

            String mysqlPath = "C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe";
            File restoreSqlFile = sanitizeSqlForRestore(downloadedFile, dbName);

            ProcessBuilder processBuilder = new ProcessBuilder(
                    mysqlPath,
                    "--user=" + dbUser,
                    "--password=" + dbPass,
                    "--force",
                    dbName
            );

            processBuilder.redirectInput(restoreSqlFile);
            processBuilder.redirectErrorStream(true);

            Process process = processBuilder.start();

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.contains("Using a password") && !line.contains("Warning")) {
                        output.append(line).append("\n");
                    }
                }
            }

            int processComplete = process.waitFor();

            if (processComplete == 0 && output.toString().trim().isEmpty()) {
                showAlert("Success", "Database successfully restored from Google Drive (" + fileName + ")!", javafx.scene.control.Alert.AlertType.INFORMATION);
            } else if (processComplete == 0) {
                showAlert("Success", "Database successfully restored from Google Drive (" + fileName + ")!\nDetails: " + output, javafx.scene.control.Alert.AlertType.INFORMATION);
            } else {
                showAlert("Error", "Could not restore the database! Exit code: " + processComplete + "\nDetails: " + output, javafx.scene.control.Alert.AlertType.ERROR);
            }

            if (downloadedFile.exists()) {
                downloadedFile.delete();
            }

            if (restoreSqlFile.exists()) {
                restoreSqlFile.delete();
            }

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Google Drive Restore Failed: " + e.getMessage(), javafx.scene.control.Alert.AlertType.ERROR);
        }
    }
    private static File sanitizeSqlForRestore(File backupFile, String dbName) throws IOException {
        String content = Files.readString(backupFile.toPath(), StandardCharsets.UTF_8);
        String escapedDbName = Pattern.quote(dbName);

        String sanitizedContent = content
                .replaceAll("(?im)^CREATE DATABASE\\s+`?" + escapedDbName + "`?;\\s*$", "")
                .replaceAll("(?im)^USE\\s+`?" + escapedDbName + "`?;\\s*$", "");

        File sanitizedFile = new File(backupFile.getParentFile(), backupFile.getName().replace(".sql", "_sanitized.sql"));
        Files.writeString(sanitizedFile.toPath(), sanitizedContent, StandardCharsets.UTF_8);
        return sanitizedFile;
    }

    private static Drive getDriveService() throws Exception {
        java.io.InputStream credentialsStream = GoogleDriveBackupManager.class.getClassLoader().getResourceAsStream("credentials.json");

        if (credentialsStream == null) {
            throw new java.io.FileNotFoundException("credentials.json file not found in resources folder!");
        }

        // Google Client Secrets parse karaganeema
        com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets clientSecrets =
                com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets.load(
                        GsonFactory.getDefaultInstance(), new java.io.InputStreamReader(credentialsStream)
                );

        // Local Server Receiver ekak use karala browser eken permission ganeema
        com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver receiver =
                new com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver.Builder().setPort(8888).build();

        com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow flow =
                new com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow.Builder(
                        GoogleNetHttpTransport.newTrustedTransport(),
                        GsonFactory.getDefaultInstance(),
                        clientSecrets,
                        Collections.singleton(DriveScopes.DRIVE_FILE))
                        .setDataStoreFactory(new com.google.api.client.util.store.FileDataStoreFactory(new java.io.File(System.getProperty("user.home"), "tokens_drive")))
                        .setApprovalPrompt("force")
                        .build();

        com.google.api.client.auth.oauth2.Credential credential = new com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp(
                flow, receiver).authorize("user");

        return new Drive.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                credential)
                .setApplicationName("Gamage Oil Mart Backup")
                .build();
    }
    private static void showAlert(String title, String message, javafx.scene.control.Alert.AlertType alertType) {
        javafx.application.Platform.runLater(() -> {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(alertType);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}