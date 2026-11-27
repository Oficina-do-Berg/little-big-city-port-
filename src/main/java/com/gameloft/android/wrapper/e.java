package com.gameloft.android.wrapper;

import android.content.Context;
import lbc.pc.ProjectPaths;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class e {
    private static final Properties SHARED_PROPS = new Properties();
    private static final Path PROPS_FILE = ProjectPaths.SAVES_DIR.resolve("shared_values.properties");
    private static Context context = Context.INSTANCE;

    static {
        if (Files.exists(PROPS_FILE)) {
            try (InputStream in = Files.newInputStream(PROPS_FILE)) {
                SHARED_PROPS.load(in);
            } catch (Exception ignored) {
            }
        }
    }

    private e() {
    }

    public static synchronized void A(String key, String value) {
        if (key == null) return;
        SHARED_PROPS.setProperty(key, value != null ? value : "");
        try (OutputStream out = Files.newOutputStream(PROPS_FILE)) {
            SHARED_PROPS.store(out, "Little Big City PC Shared Values");
        } catch (Exception ignored) {
        }
    }

    public static synchronized String cc(String key) {
        if (key == null) return "";
        return SHARED_PROPS.getProperty(key, "");
    }

    public static Context getContext() {
        return context;
    }

    public static void init(Context ctx) {
        if (ctx != null) {
            context = ctx;
        }
    }
}
