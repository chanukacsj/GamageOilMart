package lk.ijse.AutoCareCenter.updater;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.DoubleConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks GitHub Releases for newer versions, downloads the Windows x64 ZIP package,
 * verifies SHA-256 checksum, and validates ZIP structure.
 * Never uses or embeds GitHub Personal Access Tokens.
 */
public class GitHubUpdateService {
    private static final String MANIFEST_ASSET_NAME = "update-manifest.json";
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    private final UpdaterConfig config;
    private final HttpClient httpClient;

    public record UpdateCheckResult(boolean updateAvailable, AppVersion currentVersion,
                                    UpdateManifest manifest, String message) {}

    public GitHubUpdateService(UpdaterConfig config) {
        this(config, HttpClient.newBuilder()
                .connectTimeout(TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build());
    }

    GitHubUpdateService(UpdaterConfig config, HttpClient httpClient) {
        this.config = config;
        this.httpClient = httpClient;
    }

    public UpdateCheckResult checkForUpdates(AppVersion currentVersion) throws IOException, InterruptedException {
        if (!config.isConfigured()) {
            return new UpdateCheckResult(false, currentVersion, null,
                    "Update repository is not configured in update.properties.");
        }

        String apiUrl = config.getLatestReleaseApiUrl();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .timeout(TIMEOUT)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "GamageOilMart-POS-Updater")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404) {
            return new UpdateCheckResult(false, currentVersion, null, "No published releases found yet.");
        }
        if (response.statusCode() != 200) {
            throw new IOException("GitHub API returned HTTP " + response.statusCode());
        }

        String releaseJson = response.body();
        String manifestUrl = findAssetDownloadUrl(releaseJson, MANIFEST_ASSET_NAME);
        if (manifestUrl == null || manifestUrl.isBlank()) {
            throw new IOException("Latest release does not contain " + MANIFEST_ASSET_NAME);
        }

        String manifestJson = fetchString(manifestUrl);
        UpdateManifest manifest = UpdateManifest.fromJson(manifestJson);
        AppVersion latestVersion = AppVersion.parse(manifest.getVersion());

        if (latestVersion.isNewerThan(currentVersion)) {
            return new UpdateCheckResult(true, currentVersion, manifest,
                    "Update available: " + latestVersion);
        }
        return new UpdateCheckResult(false, currentVersion, manifest,
                "You are running the latest version (" + currentVersion + ").");
    }

    public Path downloadAndVerify(UpdateManifest manifest, DoubleConsumer progressCallback)
            throws IOException, InterruptedException {
        manifest.validate();
        Path updatesDir = UpdaterConfig.getUpdatesTempDir();
        Files.createDirectories(updatesDir);

        Path targetZip = updatesDir.resolve("GamageOilMart-v" + manifest.getVersion() + ".zip");
        Path partZip = updatesDir.resolve("GamageOilMart-v" + manifest.getVersion() + ".zip.part");

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(manifest.getDownloadUrl()))
                .timeout(Duration.ofMinutes(5))
                .header("User-Agent", "GamageOilMart-POS-Updater")
                .GET()
                .build();

        HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() != 200) {
            throw new IOException("Download failed with HTTP " + response.statusCode());
        }

        long contentLength = response.headers().firstValueAsLong("Content-Length").orElse(-1L);
        long downloaded = 0L;

        try (InputStream in = response.body();
             OutputStream out = Files.newOutputStream(partZip)) {
            byte[] buffer = new byte[16384];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                downloaded += read;
                if (progressCallback != null && contentLength > 0) {
                    progressCallback.accept(Math.min(1.0, (double) downloaded / contentLength));
                }
            }
        } catch (IOException e) {
            Files.deleteIfExists(partZip);
            throw new IOException("Download interrupted: " + e.getMessage(), e);
        }

        if (!ChecksumUtil.verifySha256(partZip, manifest.getSha256())) {
            Files.deleteIfExists(partZip);
            throw new SecurityException("SHA-256 checksum verification failed. Package rejected.");
        }

        ZipValidator.validate(partZip);
        Files.move(partZip, targetZip, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        if (progressCallback != null) {
            progressCallback.accept(1.0);
        }
        return targetZip;
    }

    String fetchString(String httpsUrl) throws IOException, InterruptedException {
        if (httpsUrl == null || !httpsUrl.toLowerCase().startsWith("https://")) {
            throw new SecurityException("Manifest URL must use HTTPS.");
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(httpsUrl))
                .timeout(TIMEOUT)
                .header("User-Agent", "GamageOilMart-POS-Updater")
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Failed to fetch update manifest (HTTP " + response.statusCode() + ").");
        }
        return response.body();
    }

    static String findAssetDownloadUrl(String releaseJson, String assetName) {
        if (releaseJson == null || assetName == null) {
            return null;
        }
        Pattern pattern = Pattern.compile(
                "\"browser_download_url\"\\s*:\\s*\"(https://[^\"]*" + Pattern.quote(assetName) + ")\"");
        Matcher matcher = pattern.matcher(releaseJson);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}
