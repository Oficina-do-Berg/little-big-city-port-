package lbc.pc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.stream.Stream;

public final class ProjectPaths {
    public static final Path ROOT_DIR = resolveRoot();
    public static final Path DATA_DIR = resolveDataDir();
    public static final Path RESOURCES_DIR = resolveResourcesDir();
    public static final Path ASSETS_DIR = RESOURCES_DIR.resolve("assets");
    public static final Path RAW_DIR = RESOURCES_DIR.resolve("res").resolve("raw");
    public static final Path SAVES_DIR = DATA_DIR.resolve("saves");
    public static final Path LOGS_DIR = DATA_DIR.resolve("logs");

    private static final String OS_LOWER = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    private static final boolean IS_WINDOWS = OS_LOWER.contains("win");
    private static final boolean IS_MAC = OS_LOWER.contains("mac") || OS_LOWER.contains("darwin");
    private static final boolean IS_LINUX = !IS_WINDOWS && !IS_MAC;

    static {
        try {
            Files.createDirectories(SAVES_DIR);
        } catch (Exception e) {
            System.err.println("[ProjectPaths] Failed to create saves dir: " + e.getMessage());
        }
    }

    private ProjectPaths() {
    }

    public static boolean isWindows() {
        return IS_WINDOWS;
    }

    public static boolean isMacOs() {
        return IS_MAC;
    }

    public static boolean isLinux() {
        return IS_LINUX;
    }

    public static String platformTag() {
        if (IS_WINDOWS) return "PC-Windows";
        if (IS_MAC) return "PC-macOS";
        return "PC-Linux";
    }

    /**
     * Resolves a relative path safely across Windows, Linux (case-sensitive ext4/btrfs), and macOS:
     * normalizes slashes ('\\' -> '/') and falls back to case-insensitive segment matching if needed.
     */
    public static Path resolveResource(Path baseDir, String relativePath) {
        if (baseDir == null || relativePath == null || relativePath.isEmpty()) {
            return baseDir;
        }
        String clean = relativePath.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        if (clean.isEmpty()) {
            return baseDir;
        }

        String[] parts = clean.split("/");
        Path direct = baseDir;
        for (String part : parts) {
            if (!part.isEmpty() && !".".equals(part)) {
                direct = direct.resolve(part);
            }
        }
        if (Files.exists(direct)) {
            return direct;
        }

        // Case-insensitive fallback for Linux case-sensitive filesystems (ext4 / btrfs / xfs)
        Path cur = baseDir;
        for (String part : parts) {
            if (part.isEmpty() || ".".equals(part)) {
                continue;
            }
            Path exactChild = cur.resolve(part);
            if (Files.exists(exactChild)) {
                cur = exactChild;
                continue;
            }
            if (!Files.isDirectory(cur)) {
                return direct;
            }
            Path matched = null;
            try (Stream<Path> children = Files.list(cur)) {
                matched = children
                        .filter(p -> p.getFileName() != null && p.getFileName().toString().equalsIgnoreCase(part))
                        .findFirst()
                        .orElse(null);
            } catch (Exception ignored) {
            }
            if (matched == null) {
                return direct;
            }
            cur = matched;
        }
        return cur;
    }

    private static Path resolveRoot() {
        String override = System.getProperty("lbc.root");
        if (override != null && !override.isBlank()) {
            return Paths.get(override).toAbsolutePath().normalize();
        }
        return Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
    }

    /**
     * Resolves the writable data directory (saves, config, logs, and prepared game resources).
     * Priority: -Dlbc.data (from --data) > RECOMPLAUNCHER_DATA env var > ROOT_DIR (standalone default).
     */
    private static Path resolveDataDir() {
        String prop = System.getProperty("lbc.data");
        if (prop != null && !prop.isBlank()) {
            return Paths.get(prop).toAbsolutePath().normalize();
        }
        String env = System.getenv("RECOMPLAUNCHER_DATA");
        if (env != null && !env.isBlank()) {
            return Paths.get(env).toAbsolutePath().normalize();
        }
        return ROOT_DIR;
    }

    private static Path resolveResourcesDir() {
        Path dataRes = DATA_DIR.resolve("game-resources");
        if (!DATA_DIR.equals(ROOT_DIR) && Files.exists(dataRes)) {
            return dataRes;
        }
        Path rootRes = ROOT_DIR.resolve("game-resources");
        if (Files.exists(rootRes)) {
            return rootRes;
        }
        return dataRes;
    }
}
