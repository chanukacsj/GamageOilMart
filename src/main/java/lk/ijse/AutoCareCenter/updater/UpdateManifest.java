package lk.ijse.AutoCareCenter.updater;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Represents and validates the remote update manifest JSON published with each GitHub Release.
 */
public final class UpdateManifest {
    private static final Pattern SHA256_PATTERN = Pattern.compile("^[a-fA-F0-9]{64}$");

    private final String version;
    private final String releaseNotes;
    private final String downloadUrl;
    private final String sha256;
    private final String releaseDate;

    public UpdateManifest(String version, String releaseNotes, String downloadUrl, String sha256, String releaseDate) {
        this.version = version;
        this.releaseNotes = releaseNotes == null ? "" : releaseNotes;
        this.downloadUrl = downloadUrl;
        this.sha256 = sha256 == null ? "" : sha256.trim().toLowerCase();
        this.releaseDate = releaseDate == null ? "" : releaseDate;
    }

    public String getVersion() {
        return version;
    }

    public String getReleaseNotes() {
        return releaseNotes;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public String getSha256() {
        return sha256;
    }

    public String getReleaseDate() {
        return releaseDate;
    }

    public void validate() {
        if (!AppVersion.isValid(version)) {
            throw new IllegalArgumentException("Invalid or missing version in update manifest: " + version);
        }
        if (downloadUrl == null || downloadUrl.isBlank()) {
            throw new IllegalArgumentException("Missing downloadUrl in update manifest.");
        }
        if (!downloadUrl.toLowerCase().startsWith("https://")) {
            throw new SecurityException("Update download URL must use HTTPS: " + downloadUrl);
        }
        if (!SHA256_PATTERN.matcher(sha256).matches()) {
            throw new IllegalArgumentException("Invalid or missing SHA-256 checksum in update manifest.");
        }
    }

    /**
     * Parses a flat JSON manifest object into an UpdateManifest and validates required fields.
     */
    public static UpdateManifest fromJson(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Update manifest JSON is empty.");
        }
        String version = extractJsonString(json, "version");
        String releaseNotes = extractJsonString(json, "releaseNotes");
        String downloadUrl = extractJsonString(json, "downloadUrl");
        String sha256 = extractJsonString(json, "sha256");
        String releaseDate = extractJsonString(json, "releaseDate");

        UpdateManifest manifest = new UpdateManifest(version, releaseNotes, downloadUrl, sha256, releaseDate);
        manifest.validate();
        return manifest;
    }

    public static String extractJsonString(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            return null;
        }
        return unescapeJson(matcher.group(1));
    }

    private static String unescapeJson(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                switch (next) {
                    case '"' -> out.append('"');
                    case '\\' -> out.append('\\');
                    case '/' -> out.append('/');
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'u' -> {
                        if (i + 4 < s.length()) {
                            String hex = s.substring(i + 1, i + 5);
                            out.append((char) Integer.parseInt(hex, 16));
                            i += 4;
                        }
                    }
                    default -> out.append(next);
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
