package lk.ijse.AutoCareCenter.updater;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Loads update configuration (GitHub repository owner/name). Never stores tokens.
 */
public final class UpdaterConfig {
    private final String githubOwner;
    private final String githubRepo;
    private final boolean checkOnStartup;

    public UpdaterConfig(String githubOwner, String githubRepo, boolean checkOnStartup) {
        this.githubOwner = githubOwner;
        this.githubRepo = githubRepo;
        this.checkOnStartup = checkOnStartup;
    }

    public String getGithubOwner() {
        return githubOwner;
    }

    public String getGithubRepo() {
        return githubRepo;
    }

    public boolean isCheckOnStartup() {
        return checkOnStartup;
    }

    public String getLatestReleaseApiUrl() {
        return "https://api.github.com/repos/" + githubOwner + "/" + githubRepo + "/releases/latest";
    }

    public boolean isConfigured() {
        return githubOwner != null && !githubOwner.isBlank()
                && !githubOwner.equalsIgnoreCase("YOUR_GITHUB_USERNAME")
                && githubRepo != null && !githubRepo.isBlank();
    }

    public static UpdaterConfig load() {
        Properties props = new Properties();
        String appData = System.getenv("APPDATA");
        if (appData != null && !appData.isBlank()) {
            Path ext = Paths.get(appData, "GamageOilMart", "config", "update.properties");
            if (Files.isRegularFile(ext)) {
                try (InputStream in = Files.newInputStream(ext)) {
                    props.load(in);
                } catch (Exception ignored) {
                }
            }
        }
        if (props.isEmpty()) {
            try (InputStream in = UpdaterConfig.class.getResourceAsStream("/update.properties")) {
                if (in != null) {
                    props.load(in);
                }
            } catch (Exception ignored) {
            }
        }
        String owner = props.getProperty("github.owner", "YOUR_GITHUB_USERNAME").trim();
        String repo = props.getProperty("github.repo", "GamageOilMartPOS").trim();
        boolean check = Boolean.parseBoolean(props.getProperty("update.checkOnStartup", "true"));
        return new UpdaterConfig(owner, repo, check);
    }

    public static Path getUpdatesTempDir() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            return Paths.get(localAppData, "GamageOilMart", "updates");
        }
        return Paths.get(System.getProperty("java.io.tmpdir"), "GamageOilMart", "updates");
    }

    public static Path getLogsDir() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            return Paths.get(localAppData, "GamageOilMart", "logs");
        }
        return Paths.get(System.getProperty("java.io.tmpdir"), "GamageOilMart", "logs");
    }
}
