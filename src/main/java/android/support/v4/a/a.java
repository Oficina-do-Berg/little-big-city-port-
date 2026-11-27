package android.support.v4.a;

import com.gameloft.android.GAND.GloftLCEF.S800x480.z;
import lbc.pc.ProjectPaths;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class a {
    private static int socialType = 1;

    public static void a(int arg) {
    }

    public static void a(int arg, boolean flag) {
    }

    public static void a(String s1, String s2) {
    }

    public static void a(String s1, String s2, String s3, String s4, String s5, String s6, String s7, String s8, String s9) {
    }

    public static String b() {
        Path eventsJson = ProjectPaths.resolveResource(ProjectPaths.ASSETS_DIR, "800x480/events.json");
        if (Files.exists(eventsJson)) {
            try {
                return Files.readString(eventsJson, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
        return "{\"events\":{}}";
    }

    public static javax.microedition.a.a b(String url) {
        if (url != null && url.toLowerCase().startsWith("sms:")) {
            return new javax.a.a.b(url);
        }
        // Fast-fail offline connection so telemetry/ad requests never block game threads
        return new javax.microedition.a.c() {
            @Override
            public long getDate() {
                return System.currentTimeMillis();
            }

            @Override
            public int getHeaderFieldInt(String name, int def) {
                return def;
            }

            @Override
            public int getResponseCode() throws IOException {
                throw new javax.microedition.a.b("Offline PC mode");
            }

            @Override
            public void setRequestMethod(String method) {
            }

            @Override
            public void setRequestProperty(String key, String value) {
            }

            @Override
            public InputStream rE() throws IOException {
                throw new javax.microedition.a.b("Offline PC mode");
            }

            @Override
            public OutputStream rF() throws IOException {
                throw new javax.microedition.a.b("Offline PC mode");
            }

            @Override
            public void close() {
            }
        };
    }

    public static void c() {
    }

    public static void d() {
    }

    public static boolean e() {
        return false;
    }

    public static boolean f() {
        return false;
    }

    public static z g() {
        return new z();
    }

    public static String getPassword() {
        return "";
    }

    public static int getType() {
        return socialType;
    }

    public static boolean isRunning() {
        return false;
    }

    public static void setType(int type) {
        socialType = type;
    }
}
