package com.gameloft.android.wrapper;

import lbc.pc.ProjectPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public final class b {
    private static final b INSTANCE = new b();

    private b() {
    }

    public static b mc() {
        return INSTANCE;
    }

    public long bZ(String entryPath) {
        if (entryPath == null || entryPath.isEmpty()) {
            return 0L;
        }
        String clean = entryPath.startsWith("/") ? entryPath.substring(1) : entryPath;
        Path target = ProjectPaths.RESOURCES_DIR.resolve(clean);
        try {
            if (Files.isRegularFile(target)) {
                return Files.size(target);
            }
            if (Files.isDirectory(target)) {
                try (Stream<Path> walk = Files.walk(target)) {
                    return walk.filter(Files::isRegularFile)
                            .mapToLong(p -> {
                                try {
                                    return Files.size(p);
                                } catch (Exception e) {
                                    return 0L;
                                }
                            })
                            .sum();
                }
            }
        } catch (Exception ignored) {
        }
        return 0L;
    }

    public int me() {
        return 0;
    }
}
