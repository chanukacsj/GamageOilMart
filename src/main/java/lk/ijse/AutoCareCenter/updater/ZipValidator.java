package lk.ijse.AutoCareCenter.updater;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Validates downloaded update ZIP packages to prevent Zip Slip / path traversal
 * and ensure the package is a valid archive.
 */
public final class ZipValidator {
    private ZipValidator() {}

    public static void validate(Path zipPath) throws IOException {
        Path fakeTarget = Paths.get("C:\\app_root").toAbsolutePath().normalize();
        int entryCount = 0;

        try (ZipFile zip = new ZipFile(zipPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name == null || name.isBlank()) {
                    throw new SecurityException("ZIP contains an empty entry name.");
                }
                if (name.contains("..") || name.startsWith("/") || name.startsWith("\\") || name.matches("^[a-zA-Z]:.*")) {
                    throw new SecurityException("Unsafe ZIP entry path detected: " + name);
                }
                Path resolved = fakeTarget.resolve(name).normalize();
                if (!resolved.startsWith(fakeTarget)) {
                    throw new SecurityException("ZIP entry escapes target directory: " + name);
                }
                entryCount++;
            }
        }

        if (entryCount == 0) {
            throw new IOException("Update ZIP archive is empty.");
        }
    }
}
