package lk.ijse.AutoCareCenter.updater;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.*;

public class UpdaterSystemTest {

    @Test
    public void testVersionParsingAndComparison() {
        AppVersion v100 = AppVersion.parse("1.0.0");
        AppVersion v101 = AppVersion.parse("1.0.1");
        AppVersion v110 = AppVersion.parse("v1.1.0");
        AppVersion v200 = AppVersion.parse("2.0.0");

        assertTrue(v101.isNewerThan(v100));
        assertTrue(v110.isNewerThan(v101));
        assertTrue(v200.isNewerThan(v110));
        assertFalse(v100.isNewerThan(v100));
        assertFalse(v100.isNewerThan(v101));
        assertEquals(v100, AppVersion.parse("v1.0.0"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidVersionRejected() {
        AppVersion.parse("not-a-version");
    }

    @Test
    public void testValidManifestParsing() {
        String sha = "a".repeat(64);
        String json = "{"
                + "\"version\":\"1.0.2\","
                + "\"releaseNotes\":\"Added auto-update\\nFixed bug\","
                + "\"downloadUrl\":\"https://github.com/owner/repo/releases/download/v1.0.2/app.zip\","
                + "\"sha256\":\"" + sha + "\","
                + "\"releaseDate\":\"2027-01-02T05:00:00Z\""
                + "}";
        UpdateManifest m = UpdateManifest.fromJson(json);
        assertEquals("1.0.2", m.getVersion());
        assertEquals("Added auto-update\nFixed bug", m.getReleaseNotes());
        assertEquals(sha, m.getSha256());
        assertTrue(m.getDownloadUrl().startsWith("https://"));
    }

    @Test(expected = SecurityException.class)
    public void testInsecureHttpDownloadUrlRejected() {
        String sha = "b".repeat(64);
        String json = "{"
                + "\"version\":\"1.0.2\","
                + "\"downloadUrl\":\"http://example.com/app.zip\","
                + "\"sha256\":\"" + sha + "\""
                + "}";
        UpdateManifest.fromJson(json);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidSha256InManifestRejected() {
        String json = "{"
                + "\"version\":\"1.0.2\","
                + "\"downloadUrl\":\"https://github.com/owner/repo/releases/download/v1.0.2/app.zip\","
                + "\"sha256\":\"1234\""
                + "}";
        UpdateManifest.fromJson(json);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEmptyManifestRejected() {
        UpdateManifest.fromJson("");
    }

    @Test
    public void testChecksumComputationAndVerification() throws IOException {
        Path temp = Files.createTempFile("pos-checksum-test-", ".bin");
        try {
            Files.writeString(temp, "Gamage Oil Mart POS", StandardCharsets.UTF_8);
            String hash = ChecksumUtil.sha256(temp);
            assertEquals(64, hash.length());
            assertTrue(ChecksumUtil.verifySha256(temp, hash));
            assertTrue(ChecksumUtil.verifySha256(temp, hash.toUpperCase()));
            assertFalse(ChecksumUtil.verifySha256(temp, "0".repeat(64)));
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    public void testValidZipPassesValidation() throws IOException {
        Path zip = Files.createTempFile("pos-valid-", ".zip");
        try {
            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zip))) {
                zos.putNextEntry(new ZipEntry("GamageOilMart.exe"));
                zos.write("exe".getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
            ZipValidator.validate(zip);
        } finally {
            Files.deleteIfExists(zip);
        }
    }

    @Test(expected = SecurityException.class)
    public void testZipSlipEntryRejected() throws IOException {
        Path zip = Files.createTempFile("pos-zipslip-", ".zip");
        try {
            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zip))) {
                zos.putNextEntry(new ZipEntry("../evil.exe"));
                zos.write("bad".getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
            ZipValidator.validate(zip);
        } finally {
            Files.deleteIfExists(zip);
        }
    }

    @Test
    public void testGitHubAssetUrlExtraction() {
        String releaseJson = "{\"assets\":[{\"name\":\"update-manifest.json\","
                + "\"browser_download_url\":\"https://github.com/owner/repo/releases/download/v1.0.1/update-manifest.json\"}]}";
        String url = GitHubUpdateService.findAssetDownloadUrl(releaseJson, "update-manifest.json");
        assertEquals("https://github.com/owner/repo/releases/download/v1.0.1/update-manifest.json", url);
        assertNull(GitHubUpdateService.findAssetDownloadUrl(releaseJson, "missing.zip"));
    }

    @Test
    public void testUpdaterConfigUnconfiguredByDefault() {
        UpdaterConfig cfg = new UpdaterConfig("YOUR_GITHUB_USERNAME", "GamageOilMartPOS", true);
        assertFalse(cfg.isConfigured());
        UpdaterConfig real = new UpdaterConfig("myuser", "GamageOilMartPOS", true);
        assertTrue(real.isConfigured());
        assertEquals("https://api.github.com/repos/myuser/GamageOilMartPOS/releases/latest",
                real.getLatestReleaseApiUrl());
    }
}
