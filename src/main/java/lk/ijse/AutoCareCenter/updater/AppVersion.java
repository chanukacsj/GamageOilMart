package lk.ijse.AutoCareCenter.updater;

import java.io.InputStream;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Semantic version representation and comparison for Gamage Oil Mart POS.
 */
public final class AppVersion implements Comparable<AppVersion> {
    private static final Pattern VERSION_PATTERN = Pattern.compile("^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:[-+].*)?$");
    private static final String DEFAULT_VERSION = "1.0.0";

    private final int major;
    private final int minor;
    private final int patch;
    private final String raw;

    private AppVersion(int major, int minor, int patch, String raw) {
        this.major = major;
        this.minor = minor;
        this.patch = patch;
        this.raw = raw;
    }

    public static AppVersion parse(String versionString) {
        if (versionString == null || versionString.isBlank()) {
            throw new IllegalArgumentException("Version string cannot be empty.");
        }
        String trimmed = versionString.trim();
        Matcher matcher = VERSION_PATTERN.matcher(trimmed);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid version format: '" + versionString + "'. Expected major.minor.patch");
        }
        int maj = Integer.parseInt(matcher.group(1));
        int min = Integer.parseInt(matcher.group(2));
        int pat = Integer.parseInt(matcher.group(3));
        return new AppVersion(maj, min, pat, maj + "." + min + "." + pat);
    }

    public static boolean isValid(String versionString) {
        if (versionString == null || versionString.isBlank()) {
            return false;
        }
        return VERSION_PATTERN.matcher(versionString.trim()).matches();
    }

    public static AppVersion getCurrent() {
        try (InputStream in = AppVersion.class.getResourceAsStream("/version.properties")) {
            if (in != null) {
                Properties props = new Properties();
                props.load(in);
                String v = props.getProperty("app.version", DEFAULT_VERSION).trim();
                if (isValid(v)) {
                    return parse(v);
                }
            }
        } catch (Exception ignored) {
        }
        return parse(DEFAULT_VERSION);
    }

    public int getMajor() {
        return major;
    }

    public int getMinor() {
        return minor;
    }

    public int getPatch() {
        return patch;
    }

    public boolean isNewerThan(AppVersion other) {
        return this.compareTo(other) > 0;
    }

    @Override
    public int compareTo(AppVersion other) {
        int c = Integer.compare(this.major, other.major);
        if (c != 0) return c;
        c = Integer.compare(this.minor, other.minor);
        if (c != 0) return c;
        return Integer.compare(this.patch, other.patch);
    }

    @Override
    public String toString() {
        return raw;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppVersion that)) return false;
        return major == that.major && minor == that.minor && patch == that.patch;
    }

    @Override
    public int hashCode() {
        return 31 * (31 * major + minor) + patch;
    }
}
