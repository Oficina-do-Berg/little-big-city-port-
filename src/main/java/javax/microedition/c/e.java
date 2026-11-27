package javax.microedition.c;

import com.gameloft.android.wrapper.z;
import javax.microedition.lcdui.q;

public abstract class e {
    public static String VERSION = "40800";
    public static String arz = "4.0.8";
    public static e arm;
    public q asd = null;
    private static volatile Runnable exitCallback;

    public e() {
        arm = this;
    }

    public static void setExitCallback(Runnable callback) {
        exitCallback = callback;
    }

    public String ey(String key) {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }
        String k = key.trim();
        String lower = k.toLowerCase();
        return switch (lower) {
            case "microedition.locale" -> System.getProperty("microedition.locale", "pt-BR");
            case "microedition.locale.country",
                 "microedition.locale.simcountry",
                 "microedition.locale.usercountry" -> System.getProperty("microedition.locale.country", "BR");
            case "microedition.device" -> "PC-Windows";
            case "microedition.device.manufacturer" -> "Microsoft";
            case "microedition.device.firmware" -> "11";
            case "microedition.inch" -> "24.0";
            case "microedition.widthreal", "microedition.width" -> "800";
            case "microedition.heightreal", "microedition.height" -> "480";
            case "microedition.screen.virtual" -> "true";
            case "conectivity", "connectivity" -> "off";
            case "type.connectivity" -> "0";
            case "injectedserialkey" -> z.readRawText("serialkey.txt", "9huepngnfq1");
            case "injectedigp" -> "";
            case "deviceuptimemillis", "timemillis" -> String.valueOf(android.os.SystemClock.elapsedRealtime());
            case "timenano" -> String.valueOf(System.nanoTime());
            case "clock" -> String.valueOf(android.os.SystemClock.elapsedRealtime() / 1000.0f);
            case "getavailablespace" -> "4096";
            case "gameversionletter" -> arz;
            case "deviceid", "mac" -> z.ma();
            case "hasvibrator", "hassim" -> "false";
            default -> {
                if ("getAvailableSpace".equals(k)) yield "4096";
                if ("DeviceID".equals(k) || "MAC".equals(k)) yield z.ma();
                if ("hasVibrator".equals(k) || "hasSim".equals(k)) yield "false";
                yield z.getJadProperty(k);
            }
        };
    }

    public boolean ez(String cmd) {
        if (cmd == null) {
            return false;
        }
        if ("deleteSaveFiles".equals(cmd)) {
            javax.microedition.d.a.deleteAllSaves();
            return true;
        }
        if ("isDeviceRooted".equals(cmd)
                || "isConnectedWifi".equals(cmd)
                || "isConnectedMobile".equals(cmd)
                || "isEnableVibration".equals(cmd)
                || "isEnableRotation".equals(cmd)
                || cmd.contains("isUserMusicActive")) {
            return false;
        }
        return false;
    }

    public abstract void hh();

    public final void sn() {
        Runnable cb = exitCallback;
        if (cb != null) {
            cb.run();
        } else {
            System.exit(0);
        }
    }
}
