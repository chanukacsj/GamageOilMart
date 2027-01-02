package lk.ijse.AutoCareCenter.updater;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Launches the separate Windows updater script (updater.ps1) outside the POS process
 * so Windows can safely replace application files after the POS exits.
 */
public final class UpdaterLauncher {
    private static volatile boolean updateInProgress = false;

    private UpdaterLauncher() {}

    public static boolean isUpdateInProgress() {
        return updateInProgress;
    }

    public static synchronized void launchUpdater(Path downloadedZip, String expectedSha256) throws IOException {
        if (updateInProgress) {
            throw new IllegalStateException("An update is already in progress.");
        }
        Path installDir = resolveInstallDir();
        Path updaterScript = installDir.resolve("updater.ps1");
        if (!Files.isRegularFile(updaterScript)) {
            throw new IOException("Updater script not found at: " + updaterScript);
        }

        // Copy updater.ps1 to temp dir so it is not locked while replacing installDir
        Path tempUpdater = UpdaterConfig.getUpdatesTempDir().resolve("updater.ps1");
        Files.createDirectories(tempUpdater.getParent());
        Files.copy(updaterScript, tempUpdater, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        long currentPid = ProcessHandle.current().pid();
        Path exePath = installDir.resolve("GamageOilMart.exe");

        ProcessBuilder pb = new ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-ExecutionPolicy", "Bypass",
                "-File", tempUpdater.toString(),
                "-PackageZip", downloadedZip.toString(),
                "-InstallDir", installDir.toString(),
                "-ExpectedSha256", expectedSha256,
                "-PosPid", String.valueOf(currentPid),
                "-ExePath", exePath.toString()
        );
        pb.directory(UpdaterConfig.getUpdatesTempDir().toFile());
        pb.start();
        updateInProgress = true;
    }

    public static Path resolveInstallDir() {
        try {
            Path codeSource = Paths.get(UpdaterLauncher.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI()).toAbsolutePath();
            // In jpackage app-image: <installDir>/app/AutoCareCenter-1.0-SNAPSHOT.jar
            if (codeSource.toString().endsWith(".jar")) {
                Path parent = codeSource.getParent();
                if (parent != null && parent.getFileName() != null
                        && parent.getFileName().toString().equalsIgnoreCase("app")) {
                    return parent.getParent();
                }
                return parent;
            }
            return Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        } catch (Exception e) {
            return Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        }
    }
}
