package com.gameloft.android.wrapper;

import android.content.Context;
import lbc.pc.ProjectPaths;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.DESKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Vector;

public final class z {
    public static boolean aej = false;
    public static String aek = "800x480/";

    private static final String CONTENT_KEY = "19GmLfT99";
    private static final Map<String, String> JAD_PROPS = new HashMap<>();
    private static final Properties PREFS = new Properties();
    private static final Path PREFS_FILE = ProjectPaths.SAVES_DIR.resolve("preferences.properties");

    private static String userAge = "-1";
    private static String userGender = "";

    static {
        loadPrefs();
        loadJadContentBin();
    }

    private z() {
    }

    private static void loadPrefs() {
        if (Files.exists(PREFS_FILE)) {
            try (InputStream in = Files.newInputStream(PREFS_FILE)) {
                PREFS.load(in);
            } catch (Exception ignored) {
            }
        }
    }

    private static synchronized void savePrefs() {
        try (OutputStream out = Files.newOutputStream(PREFS_FILE)) {
            PREFS.store(out, "Little Big City PC Preferences");
        } catch (Exception ignored) {
        }
    }

    private static void loadJadContentBin() {
        // Fallback defaults in case content.bin is missing
        JAD_PROPS.put("MIDlet-Name", "Little Big City");
        JAD_PROPS.put("MIDlet-Version", "4.0.8");
        JAD_PROPS.put("GAME-IGP-CODE", "LCEF");
        JAD_PROPS.put("GAME-SHOP", "googleplay");
        JAD_PROPS.put("GAME-PLATFORM", "android");
        JAD_PROPS.put("URL-SUPPORT", "0");

        Path contentBin = ProjectPaths.resolveResource(ProjectPaths.RAW_DIR, "content.bin");
        if (!Files.exists(contentBin)) {
            return;
        }
        try {
            String b64 = Files.readString(contentBin, StandardCharsets.UTF_8).replaceAll("\\s+", "");
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] digest = sha.digest(CONTENT_KEY.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(Integer.toString((b & 0xFF) + 0x100, 16).substring(1));
            }
            byte[] aesKey = hex.substring(0, 16).getBytes(StandardCharsets.UTF_8);
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, "AES"));
            byte[] plain = cipher.doFinal(Base64.getDecoder().decode(b64));
            String text = new String(plain, StandardCharsets.UTF_8);
            for (String line : text.split("\\r?\\n|\\r")) {
                String trimmed = line.trim();
                int colon = trimmed.indexOf(':');
                if (colon > 0) {
                    String k = trimmed.substring(0, colon).trim();
                    String v = trimmed.substring(colon + 1).trim();
                    JAD_PROPS.put(k, v);
                    JAD_PROPS.put(k.replace('-', '_'), v);
                }
            }
        } catch (Exception err) {
            System.err.println("[Wrapper.z] Warning decrypting content.bin: " + err.getMessage());
        }
    }

    public static String getJadProperty(String key) {
        if (key == null) return null;
        String val = JAD_PROPS.get(key);
        if (val == null) {
            val = JAD_PROPS.get(key.replace('_', '-'));
        }
        if ("URL-SUPPORT".equals(key) || "URL_SUPPORT".equals(key)) {
            return "0";
        }
        return val;
    }

    public static String readRawText(String fileName, String fallback) {
        Path p = ProjectPaths.resolveResource(ProjectPaths.RAW_DIR, fileName);
        if (Files.exists(p)) {
            try {
                return Files.readString(p, StandardCharsets.UTF_8).trim();
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    public static InputStream getResourceAsStream(String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        String clean = path.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        Path[] candidates = new Path[]{
                ProjectPaths.resolveResource(ProjectPaths.ASSETS_DIR.resolve("800x480"), clean),
                ProjectPaths.resolveResource(ProjectPaths.ASSETS_DIR, clean),
                ProjectPaths.resolveResource(ProjectPaths.RESOURCES_DIR, clean)
        };
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                try {
                    return new BufferedInputStream(Files.newInputStream(candidate));
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    public static byte[] D(String data, String key) {
        try {
            DESKeySpec spec = new DESKeySpec(key.getBytes(StandardCharsets.UTF_8));
            SecretKey secretKey = SecretKeyFactory.getInstance("DES").generateSecret(spec);
            Cipher cipher = Cipher.getInstance("DES/ECB/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] src = data.getBytes(StandardCharsets.UTF_8);
            int blocks = (src.length % 8 == 0) ? (src.length / 8) : (src.length / 8 + 1);
            byte[] padded = new byte[blocks * 8];
            System.arraycopy(src, 0, padded, 0, src.length);
            return cipher.doFinal(padded);
        } catch (Exception e) {
            return new byte[8];
        }
    }

    public static void ch(String age) {
        userAge = age != null ? age : "-1";
    }

    public static void ci(String gender) {
        userGender = gender != null ? gender : "";
    }

    public static void co(String lang) {
        if (lang != null) {
            PREFS.setProperty("save_game_language", lang.toUpperCase());
            savePrefs();
        }
    }

    public static String cp(String lang) {
        return "0";
    }

    public static String cq(String lang) {
        return "0";
    }

    public static String cr(String lang) {
        return "0";
    }

    public static String cs(String lang) {
        return "0";
    }

    public static String nr() {
        return "0";
    }

    public static Context getContext() {
        return Context.INSTANCE;
    }

    public static String getDeviceName() {
        return ProjectPaths.platformTag();
    }

    public static String getPackageName() {
        return "com.gameloft.android.GAND.GloftLCEF";
    }

    public static String getSerial() {
        return "LBC000000001";
    }

    public static String mH() {
        return System.getProperty("microedition.locale.country", "BR");
    }

    public static String mI() {
        return "0";
    }

    public static Vector<Object> mL() {
        return null;
    }

    public static boolean mQ() {
        return false;
    }

    public static String mR() {
        return "00:00:00:00:00:00";
    }

    public static long mS() {
        return System.currentTimeMillis() / 1000L;
    }

    public static String ma() {
        return "PC_HDIDFV_0001";
    }

    public static String mp() {
        return "pc00000000000001";
    }

    public static String mq() {
        return "LBC000000001";
    }

    public static int ms() {
        return 1;
    }
}
