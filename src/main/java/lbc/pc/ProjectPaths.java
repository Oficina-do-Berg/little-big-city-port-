package lbc.pc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class ProjectPaths {
    public static final Path ROOT_DIR = resolveRoot();
    public static final Path RESOURCES_DIR = ROOT_DIR.resolve("game-resources");
    public static final Path ASSETS_DIR = RESOURCES_DIR.resolve("assets");
    public static final Path RAW_DIR = RESOURCES_DIR.resolve("res").resolve("raw");
    public static final Path SAVES_DIR = ROOT_DIR.resolve("saves");

    static {
        try {
            Files.createDirectories(SAVES_DIR);
        } catch (Exception e) {
            System.err.println("[ProjectPaths] Failed to create saves dir: " + e.getMessage());
        }
    }

    private ProjectPaths() {
    }

    private static Path resolveRoot() {
        String override = System.getProperty("lbc.root");
        if (override != null && !override.isBlank()) {
            return Paths.get(override).toAbsolutePath().normalize();
        }
        return Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
    }
}
