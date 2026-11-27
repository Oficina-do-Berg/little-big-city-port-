package lbc.pc;

import com.gameloft.android.GAND.GloftLCEF.S800x480.GLLib;
import com.gameloft.android.GAND.GloftLCEF.S800x480.aa;
import com.gameloft.android.GAND.GloftLCEF.S800x480.bd;
import com.gameloft.android.GAND.GloftLCEF.S800x480.be;
import com.gameloft.android.GAND.GloftLCEF.S800x480.n;
import com.gameloft.android.GAND.GloftLCEF.S800x480.q;
import com.gameloft.android.GAND.GloftLCEF.S800x480.s;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Map;

public final class GameStateBridge {
    public static final long SKIP_TIME_MS = 30L * 60L * 1000L; // +30 minutes per click

    // Frame rate modes (cycled with F8)
    public static final int FPS_MODE_NATIVE_VSYNC = 0; // Native monitor Hz (e.g. 81Hz / 144Hz / 240Hz), zero sleep judder!
    public static final int FPS_MODE_TURBO_240 = 1;    // Uncapped VSync-off 240 FPS ultra-low latency
    public static final int FPS_MODE_CLASSIC_25 = 2;   // Original 2012 25 FPS mobile cap

    private static boolean initialized = false;

    // s.java camera, zoom, state & energy internals
    private static Field fieldBH;
    private static Field fieldBI;
    private static Field fieldBJ;
    private static Field fieldCD;
    private static Field fieldCE;
    private static Field fieldCA;
    private static Field fieldCB;
    private static Field fieldCR;
    private static Field fieldCl;
    private static Field fieldCs;
    private static Method methodEo;
    private static Method methodAzFa;

    // aa.java scroll container internals
    private static Field fieldOM;
    private static Field fieldON;
    private static Field fieldOS;
    private static Field fieldOT;
    private static Field fieldOU;

    // be.java & bd.java building/crop collection & timer internals
    private static Field fieldBeYd;
    private static Field fieldBeYY;
    private static Field fieldBdWU;
    private static Field fieldBdWX;
    private static Field fieldBdWY;
    private static Field fieldBdXa;
    private static Field fieldBdXB;
    private static Field fieldBdXj;
    private static Field fieldBdXk;
    private static Field fieldBdXl;
    private static Field fieldBdXs;
    private static Field fieldBdXu;
    private static Field fieldBdXv;
    private static Field fieldBdXx;

    // an.java ground loot drops (coins, XP stars, goods, cash, collection items)
    private static Field fieldAnTP;
    private static Field fieldAnDD;
    private static Field fieldAnUf;
    private static Method methodAnIL;

    // GLLib FPS limiter + cloud & traffic speed compensation for 60 FPS
    private static Field fieldGLLibNU;
    private static Field fieldGLLibNW;
    private static Field fieldGLLibNP;
    private static Field fieldGLLibNQ;
    private static Field fieldORn;
    private static Field fieldORo;
    private static Field fieldPRn;
    private static Field fieldPRo;
    private static Field fieldSHX;
    private static Field fieldSHY;
    private static Field fieldSIc;
    private static Field fieldSId;
    private static Field fieldSEV;
    private static Field fieldSEW;
    private static Field fieldSEu;
    private static Field fieldSCu;
    private static Field fieldSGf;
    private static Field fieldSGh;
    private static Field fieldSHA;
    private static Field fieldSJS;
    private static Field fieldSAE;
    private static Field fieldSJL;
    private static Method methodSCc;
    private static Method methodSD;
    private static Method methodGLLibCz;
    private static Field fieldQZI;
    private static Field fieldQZJ;
    private static Field fieldAaMh;
    private static Field fieldAxVY;
    private static Field fieldAxWg;
    private static Field fieldAxWh;
    private static Field fieldAxWi;
    private static Field fieldAxWj;
    private static Field fieldAxWl;
    private static Field fieldAxWm;

    private static final int[] CENTERED_UI_SCREENS = {
            18, 17, 16, 60, 7, 55, 10, 59, 14, 15, 38, 46, 32, 47, 35, 34, 48, 45, 41,
            25, 24, 27, 26, 29, 28, 31, 30, 23, 22, 21, 39, 37, 36, 42, 44, 13, 12, 11,
            9, 8, 5, 4, 0, 50, 51, 40, 49, 52, 33, 19, 20, 54, 62, 63, 64, 67, 65
    };
    private static Object lastAnchoredMenuRef = null;
    private static int lastAnchoredUiH = 480;

    // Auto Loot, Infinite Energy, Auto Skip Time & High-FPS Smoothness state
    private static volatile boolean assistButtonsAllowed = true;
    private static volatile boolean autoLootEnabled = false;
    private static volatile boolean infiniteEnergyEnabled = false;
    private static volatile boolean autoSkipTimeEnabled = false;
    private static volatile int fpsMode = FPS_MODE_NATIVE_VSYNC;
    private static volatile int measuredFps = 60;
    private static volatile boolean showFpsOverlay = false;

    private static boolean fpsStateApplied = false;
    private static int lastAppliedFpsMode = -1;
    private static int lastCloudStep0 = -60;
    private static double traffic25HzAccum = 0.0;
    private static final Map<Object, Integer> originalTrafficWi = new IdentityHashMap<>();

    private static double autoLootTimerSec = 0.0;
    private static double autoSkipTimerSec = 0.0;
    private static double groundPickupTimerSec = 0.0;
    private static double readyRefreshTimerSec = 0.0;
    private static volatile int cachedReadyLootCount = 0;

    // Sub-pixel float camera pan + smooth zoom + smooth shop scroll
    private static double panSubpixelX = 0.0;
    private static double panSubpixelY = 0.0;
    private static double smoothZoomCurrent = -1.0;
    private static double smoothZoomTarget = -1.0;
    private static int zoomAnchorGx = 400;
    private static int zoomAnchorGy = 240;
    private static boolean menuSmoothGlideActive = false;
    private static double menuSmoothOffset = 0.0;
    private static double menuSmoothTarget = 0.0;

    private GameStateBridge() {
    }

    private static synchronized void ensureInit() {
        if (initialized) return;
        initialized = true;
        try {
            fieldBH = s.class.getDeclaredField("BH");
            fieldBH.setAccessible(true);
            fieldBI = s.class.getDeclaredField("BI");
            fieldBI.setAccessible(true);
            fieldBJ = s.class.getDeclaredField("BJ");
            fieldBJ.setAccessible(true);
            fieldCD = s.class.getDeclaredField("CD");
            fieldCD.setAccessible(true);
            fieldCE = s.class.getDeclaredField("CE");
            fieldCE.setAccessible(true);
            fieldCA = s.class.getDeclaredField("CA");
            fieldCA.setAccessible(true);
            fieldCB = s.class.getDeclaredField("CB");
            fieldCB.setAccessible(true);
            fieldCR = s.class.getDeclaredField("CR");
            fieldCR.setAccessible(true);
            fieldCl = s.class.getDeclaredField("Cl");
            fieldCl.setAccessible(true);
            fieldCs = s.class.getDeclaredField("Cs");
            fieldCs.setAccessible(true);
            methodEo = s.class.getDeclaredMethod("eo");
            methodEo.setAccessible(true);

            Class<?> azClass = Class.forName("com.gameloft.android.GAND.GloftLCEF.S800x480.az");
            methodAzFa = azClass.getDeclaredMethod("fa", int.class);
            methodAzFa.setAccessible(true);

            fieldOM = aa.class.getDeclaredField("OM");
            fieldOM.setAccessible(true);
            fieldON = aa.class.getDeclaredField("ON");
            fieldON.setAccessible(true);
            fieldOS = aa.class.getDeclaredField("OS");
            fieldOS.setAccessible(true);
            fieldOT = aa.class.getDeclaredField("OT");
            fieldOT.setAccessible(true);
            fieldOU = aa.class.getDeclaredField("OU");
            fieldOU.setAccessible(true);

            fieldBeYd = be.class.getDeclaredField("Yd");
            fieldBeYd.setAccessible(true);
            fieldBeYY = be.class.getDeclaredField("YY");
            fieldBeYY.setAccessible(true);

            fieldBdWU = bd.class.getDeclaredField("WU");
            fieldBdWU.setAccessible(true);
            fieldBdWX = bd.class.getDeclaredField("WX");
            fieldBdWX.setAccessible(true);
            fieldBdWY = bd.class.getDeclaredField("WY");
            fieldBdWY.setAccessible(true);
            fieldBdXa = bd.class.getDeclaredField("Xa");
            fieldBdXa.setAccessible(true);
            fieldBdXB = bd.class.getDeclaredField("XB");
            fieldBdXB.setAccessible(true);
            fieldBdXj = bd.class.getDeclaredField("Xj");
            fieldBdXj.setAccessible(true);
            fieldBdXk = bd.class.getDeclaredField("Xk");
            fieldBdXk.setAccessible(true);
            fieldBdXl = bd.class.getDeclaredField("Xl");
            fieldBdXl.setAccessible(true);
            fieldBdXs = bd.class.getDeclaredField("Xs");
            fieldBdXs.setAccessible(true);
            fieldBdXu = bd.class.getDeclaredField("Xu");
            fieldBdXu.setAccessible(true);
            fieldBdXv = bd.class.getDeclaredField("Xv");
            fieldBdXv.setAccessible(true);
            fieldBdXx = bd.class.getDeclaredField("Xx");
            fieldBdXx.setAccessible(true);

            Class<?> anClass = Class.forName("com.gameloft.android.GAND.GloftLCEF.S800x480.an");
            fieldAnTP = anClass.getDeclaredField("TP");
            fieldAnTP.setAccessible(true);
            fieldAnDD = anClass.getDeclaredField("dD");
            fieldAnDD.setAccessible(true);
            fieldAnUf = anClass.getDeclaredField("Uf");
            fieldAnUf.setAccessible(true);
            methodAnIL = anClass.getDeclaredMethod("iL");
            methodAnIL.setAccessible(true);

            fieldGLLibNU = GLLib.class.getDeclaredField("nU");
            fieldGLLibNU.setAccessible(true);
            fieldGLLibNW = GLLib.class.getDeclaredField("nW");
            fieldGLLibNW.setAccessible(true);
            fieldGLLibNP = GLLib.class.getDeclaredField("nP");
            fieldGLLibNP.setAccessible(true);
            fieldGLLibNQ = GLLib.class.getDeclaredField("nQ");
            fieldGLLibNQ.setAccessible(true);

            Class<?> oClass = Class.forName("com.gameloft.android.GAND.GloftLCEF.S800x480.o");
            fieldORn = oClass.getDeclaredField("rn");
            fieldORn.setAccessible(true);
            fieldORo = oClass.getDeclaredField("ro");
            fieldORo.setAccessible(true);

            Class<?> pClass = Class.forName("com.gameloft.android.GAND.GloftLCEF.S800x480.p");
            fieldPRn = pClass.getDeclaredField("rn");
            fieldPRn.setAccessible(true);
            fieldPRo = pClass.getDeclaredField("ro");
            fieldPRo.setAccessible(true);
            fieldSHX = s.class.getDeclaredField("HX");
            fieldSHX.setAccessible(true);
            fieldSHY = s.class.getDeclaredField("HY");
            fieldSHY.setAccessible(true);
            fieldSIc = s.class.getDeclaredField("Ic");
            fieldSIc.setAccessible(true);
            fieldSId = s.class.getDeclaredField("Id");
            fieldSId.setAccessible(true);
            fieldSEV = s.class.getDeclaredField("EV");
            fieldSEV.setAccessible(true);
            fieldSEW = s.class.getDeclaredField("EW");
            fieldSEW.setAccessible(true);
            fieldSEu = s.class.getDeclaredField("Eu");
            fieldSEu.setAccessible(true);
            fieldSCu = s.class.getDeclaredField("Cu");
            fieldSCu.setAccessible(true);
            fieldSGf = s.class.getDeclaredField("Gf");
            fieldSGf.setAccessible(true);
            fieldSGh = s.class.getDeclaredField("Gh");
            fieldSGh.setAccessible(true);
            fieldSHA = s.class.getDeclaredField("HA");
            fieldSHA.setAccessible(true);
            fieldSJS = s.class.getDeclaredField("JS");
            fieldSJS.setAccessible(true);
            fieldSAE = s.class.getDeclaredField("AE");
            fieldSAE.setAccessible(true);
            fieldSJL = s.class.getDeclaredField("JL");
            fieldSJL.setAccessible(true);
            methodSCc = s.class.getDeclaredMethod("cc", int.class);
            methodSCc.setAccessible(true);
            methodSD = s.class.getDeclaredMethod("d", long.class);
            methodSD.setAccessible(true);
            methodGLLibCz = GLLib.class.getDeclaredMethod("cz");
            methodGLLibCz.setAccessible(true);

            fieldQZI = q.class.getDeclaredField("zI");
            fieldQZI.setAccessible(true);
            fieldQZJ = q.class.getDeclaredField("zJ");
            fieldQZJ.setAccessible(true);

            fieldAaMh = aa.class.getDeclaredField("Mh");
            fieldAaMh.setAccessible(true);

            Class<?> axClass = Class.forName("com.gameloft.android.GAND.GloftLCEF.S800x480.ax");
            fieldAxVY = axClass.getDeclaredField("VY");
            fieldAxVY.setAccessible(true);
            fieldAxWg = axClass.getDeclaredField("Wg");
            fieldAxWg.setAccessible(true);
            fieldAxWh = axClass.getDeclaredField("Wh");
            fieldAxWh.setAccessible(true);
            fieldAxWi = axClass.getDeclaredField("Wi");
            fieldAxWi.setAccessible(true);
            fieldAxWj = axClass.getDeclaredField("Wj");
            fieldAxWj.setAccessible(true);
            fieldAxWl = axClass.getDeclaredField("Wl");
            fieldAxWl.setAccessible(true);
            fieldAxWm = axClass.getDeclaredField("Wm");
            fieldAxWm.setAccessible(true);
        } catch (Throwable t) {
            System.err.println("[GameStateBridge] Init warning: " + t.getMessage());
        }
    }

    public static boolean isOnCityMap() {
        try {
            return (s.AZ == 25 || s.AZ == 26) && !s.IQ && !aa.Os;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Returns true when the native Pause Menu (OPTIONS / HELP / TERMS / PRIVACY / EULA / ABOUT)
     * is currently open without a confirmation dialog on top.
     */
    public static boolean isPauseMenuVisible() {
        try {
            return s.AZ == 18 && !aa.Os;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Computes exact logical-coordinate bounds {x, y, w, h} for the PC SETTINGS button
     * sitting directly above OPTIONS in the Pause Menu (aa.Mh[32/46/47]), staying pixel-aligned
     * in both Classic 5:3 and True Widescreen!
     */
    public static int[] getPausePcButtonRect() {
        ensureInit();
        int logW = RenderViewport.getLogicalWidth();
        int logH = RenderViewport.getLogicalHeight();
        int fallbackX = 136 + (logW - 800) / 2;
        int fallbackY = 20 + (logH - 480) / 2;
        int[] fallback = new int[]{fallbackX, fallbackY, 260, 108};

        if (fieldAaMh == null) {
            return fallback;
        }
        try {
            short[][][] mh = (short[][][]) fieldAaMh.get(null);
            if (mh == null) return fallback;
            int ae = fieldSAE != null ? fieldSAE.getInt(null) : 0;
            int screenId = (ae == 1) ? 46 : (ae == 2 ? 47 : 32);
            if (screenId >= mh.length || mh[screenId] == null) {
                return fallback;
            }
            short[] opt = null;
            short[] help = null;
            int topRightY = Integer.MAX_VALUE;
            for (short[] item : mh[screenId]) {
                if (item == null || item.length <= 16) continue;
                int actionId = item[16];
                if (actionId == 4 && item[5] > 100 && item[6] > 40) {
                    opt = item;
                } else if (actionId == 1 && item[5] > 100 && item[6] > 40) {
                    help = item;
                } else if ((actionId == 2 || actionId == 3) && item[5] > 100 && item[2] >= 0) {
                    if (item[2] < topRightY) {
                        topRightY = item[2];
                    }
                }
            }
            if (opt == null) {
                return fallback;
            }
            int optX = opt[1];
            int optY = opt[2];
            int optW = opt[5];
            int optH = opt[6];
            int gap = (help != null && help[2] > optY + optH && (help[2] - (optY + optH)) <= 32)
                    ? (help[2] - (optY + optH))
                    : 10;
            int topBound = (topRightY < Integer.MAX_VALUE && topRightY < optY - 40)
                    ? topRightY
                    : Math.max(12, optY - gap - optH);
            int pcY = Math.max(topBound, optY - gap - optH);
            int pcH = Math.max(48, optY - gap - pcY);
            return new int[]{optX, pcY, optW, pcH};
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    public static int getCurrentGameLanguageJl() {
        ensureInit();
        try {
            if (fieldSJL != null) {
                return fieldSJL.getInt(null);
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    /**
     * Switches the official game language LIVE inside the running game without restarting!
     * Uses the engine's exact sequence from aa.java:1390-1392 (GLLib.cz -> s.cc -> s.d(63L)).
     */
    public static void applyLiveGameLanguage(int jlId, String locale) {
        ensureInit();
        if (locale != null && !locale.isEmpty()) {
            System.setProperty("microedition.locale", locale);
            if (locale.length() >= 5 && locale.charAt(2) == '-') {
                String country = locale.substring(3, 5);
                System.setProperty("microedition.locale.country", country);
                System.setProperty("microedition.locale.simcountry", country);
                System.setProperty("microedition.locale.usercountry", country);
            }
        }
        try {
            int curJl = (fieldSJL != null) ? fieldSJL.getInt(null) : -1;
            if (curJl != jlId && methodGLLibCz != null && methodSCc != null && methodSD != null) {
                methodGLLibCz.invoke(null);
                methodSCc.invoke(null, jlId);
                methodSD.invoke(null, 63L);
                if (fieldSJS != null) {
                    fieldSJS.setInt(null, -1); // Force immediate redraw of active localized menu text
                }
            }
        } catch (Throwable t) {
            System.err.println("[GameStateBridge] Live language switch warning: " + t.getMessage());
        }
    }

    /**
     * Returns true when the main city map HUD (Pause & Gameloft buttons) is visible
     * and the player is in their own city outside edit mode / popups / tutorial.
     */
    public static boolean isCityHudVisible() {
        ensureInit();
        try {
            boolean visitingFriend = fieldCR != null && fieldCR.getBoolean(null);
            if (s.AZ != 25 || s.IQ || aa.Os || visitingFriend || s.BB) {
                return false;
            }
            be city = s.ec();
            if (city != null && fieldBeYY != null && fieldBeYY.getInt(city) != 0) {
                return false; // Hide during building placement / move / sell toolbar
            }
            if (MultiMoveController.isActive()) {
                return false; // Hide bottom-right buttons while Multi-Move editor is active
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean areAssistButtonsAllowed() {
        return assistButtonsAllowed;
    }

    public static void setAssistButtonsAllowed(boolean allowed) {
        assistButtonsAllowed = allowed;
        if (!allowed) {
            autoLootEnabled = false;
            infiniteEnergyEnabled = false;
            autoSkipTimeEnabled = false;
        }
    }

    public static boolean isAutoLootEnabled() {
        return assistButtonsAllowed && autoLootEnabled;
    }

    public static boolean toggleAutoLoot() {
        if (!assistButtonsAllowed) return false;
        autoLootEnabled = !autoLootEnabled;
        autoLootTimerSec = 0.0;
        try {
            s.ao(1, 1);
        } catch (Throwable ignored) {
        }
        return autoLootEnabled;
    }

    public static boolean isInfiniteEnergyEnabled() {
        return assistButtonsAllowed && infiniteEnergyEnabled;
    }

    public static boolean isAutoSkipTimeEnabled() {
        return assistButtonsAllowed && autoSkipTimeEnabled;
    }

    public static boolean toggleAutoSkipTime() {
        if (!assistButtonsAllowed) return false;
        autoSkipTimeEnabled = !autoSkipTimeEnabled;
        autoSkipTimerSec = 0.0;
        if (autoSkipTimeEnabled) {
            advanceTimersSilent();
            autoSkipTimerSec = 0.65;
        }
        try {
            s.ao(autoSkipTimeEnabled ? 19 : 1, 1);
        } catch (Throwable ignored) {
        }
        return autoSkipTimeEnabled;
    }

    public static boolean toggleInfiniteEnergy() {
        if (!assistButtonsAllowed) return false;
        infiniteEnergyEnabled = !infiniteEnergyEnabled;
        if (infiniteEnergyEnabled) {
            applyInfiniteEnergy();
        }
        try {
            s.ao(infiniteEnergyEnabled ? 19 : 1, 1);
        } catch (Throwable ignored) {
        }
        return infiniteEnergyEnabled;
    }

    private static void applyInfiniteEnergy() {
        ensureInit();
        try {
            if (!s.Az || fieldCs == null) return;
            int[] maxEnergies = (int[]) fieldCs.get(null);
            if (maxEnergies == null || maxEnergies.length == 0) return;
            int levelIdx = Math.max(0, Math.min(maxEnergies.length - 1, s.dm(s.Cf) - 1));
            int maxEnergy = maxEnergies[levelIdx];
            if (maxEnergy > 0 && s.dm(s.Cb) < maxEnergy) {
                s.Cb = s.dl(maxEnergy);
                if (fieldCl != null && fieldCB != null) {
                    fieldCl.setLong(null, fieldCB.getLong(null));
                }
                s.BG = "--:--";
            }
        } catch (Throwable ignored) {
        }
    }

    public static boolean hasEnergyForCollect() {
        if (infiniteEnergyEnabled) {
            return true;
        }
        try {
            return !s.Az || s.dm(s.Cb) >= 1;
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static int getReadyLootCount() {
        return cachedReadyLootCount;
    }

    /**
     * Returns whether a building/crop can be collected or restocked right now:
     *  - WU == 13: rent/business/landmark income ready (1 energy)
     *  - WU ==  8: ripe crop ready to harvest (1 energy)
     *  - WU == 15: shop/house needs goods restock (0 energy, checks available goods)
     *  - WU == 16: business needs coins to open (0 energy, checks available coins)
     * Only skips buildings with an active citizen quest portrait (Xx && XB == 0), matching bd.ke().
     */
    private static int getActionableType(bd building) throws IllegalAccessException {
        if (building == null) return 0;
        if (!fieldBdXu.getBoolean(building) || !fieldBdXv.getBoolean(building)) {
            return 0;
        }
        // Only a citizen portrait (Xx && XB == 0) opens a dialog on tap; Xx && XB != 0 collects normally!
        if (fieldBdXx.getBoolean(building) && fieldBdXB.getInt(building) == 0) {
            return 0;
        }
        int state = fieldBdWU.getInt(building);
        if (state == 13 || state == 8) {
            return 1; // Energy-based loot (coins / harvest)
        }
        if (state == 15) {
            int goodsCost = be.be(fieldBdXa.getInt(building), 22);
            return (s.dm(s.Cd) >= goodsCost) ? 2 : 0; // Free-energy goods restock
        }
        if (state == 16) {
            int coinCost = be.be(fieldBdXa.getInt(building), 23);
            return (s.dm(s.Ca) >= coinCost) ? 2 : 0; // Free-energy coin open
        }
        return 0;
    }

    /**
     * Called once per frame on the main game thread.
     * Refreshes the ready-loot badge count and, when Auto Loot is enabled, collects ready
     * income/crops and restocks shops/houses in a smooth cascading rhythm without ever
     * triggering "out of energy / goods / coins" popups.
     */
    public static int getFpsMode() {
        return fpsMode;
    }

    public static void setFpsMode(int mode) {
        fpsMode = Math.max(0, Math.min(2, mode));
        fpsStateApplied = false;
    }

    public static int cycleFpsMode() {
        fpsMode = (fpsMode + 1) % 3;
        fpsStateApplied = false;
        try {
            s.ao(1, 1);
        } catch (Throwable ignored) {
        }
        return fpsMode;
    }

    public static int getMeasuredFps() {
        return measuredFps;
    }

    public static void setMeasuredFps(int fps) {
        measuredFps = Math.max(1, fps);
    }

    public static boolean isShowFpsOverlay() {
        return showFpsOverlay;
    }

    public static void setShowFpsOverlay(boolean show) {
        showFpsOverlay = show;
    }

    public static boolean toggleShowFpsOverlay() {
        showFpsOverlay = !showFpsOverlay;
        return showFpsOverlay;
    }

    /**
     * Disables GLLib's legacy 40ms (25 FPS) sleep when in Native VSync or 240 FPS Turbo mode,
     * prevents tilemap camera frame skipping (s.Eu), and dynamically scales subpixel velocities
     * of clouds & street traffic to the real live frame rate (whether 60Hz, 81Hz, 144Hz, or 240Hz!).
     */
    private static void syncFrameRateAndAmbiance(double dtSec, double liveFps) {
        int mode = fpsMode;
        boolean unlocked = (mode != FPS_MODE_CLASSIC_25);
        double effectiveFps = unlocked ? Math.max(35.0, Math.min(360.0, liveFps)) : 25.0;

        try {
            if (unlocked && fieldSEu != null) {
                fieldSEu.setBoolean(null, false); // Never skip tilemap camera updates!
            }

            if (!fpsStateApplied || lastAppliedFpsMode != mode) {
                if (fieldGLLibNW != null && fieldGLLibNU != null) {
                    if (unlocked) {
                        fieldGLLibNW.setInt(null, 0);  // Zero internal sleep
                        fieldGLLibNU.setInt(null, 0);
                    } else {
                        fieldGLLibNW.setInt(null, -1); // Original 25 FPS sleep
                        fieldGLLibNU.setInt(null, 40);
                    }
                }
                fpsStateApplied = true;
                lastAppliedFpsMode = mode;
            }

            // Dynamically compensate drifting cloud fixed-point speeds (1/128 px units)
            if (fieldSHX != null && fieldSHY != null) {
                int target0 = unlocked ? Math.min(-4, (int) Math.round(-60.0 * 25.0 / effectiveFps)) : -60;
                int target1 = unlocked ? Math.min(-6, (int) Math.round(-100.0 * 25.0 / effectiveFps)) : -100;
                if (Math.abs(target0 - lastCloudStep0) >= 2 || (!unlocked && lastCloudStep0 != -60)) {
                    lastCloudStep0 = target0;
                    int[] hx = (int[]) fieldSHX.get(null);
                    int[] hy = (int[]) fieldSHY.get(null);
                    if (hx != null && hx.length >= 2) {
                        hx[0] = target0;
                        hx[1] = target1;
                    }
                    if (hy != null && hy.length >= 2) {
                        hy[0] = target0;
                        hy[1] = target1;
                    }
                    int[] ic = fieldSIc != null ? (int[]) fieldSIc.get(null) : null;
                    int[] id = fieldSId != null ? (int[]) fieldSId.get(null) : null;
                    if (ic != null && id != null) {
                        for (int i = 0; i < Math.min(ic.length, id.length); i++) {
                            ic[i] = (i % 2 == 0) ? target0 : target1;
                            id[i] = (i % 2 == 0) ? target0 : target1;
                        }
                    }
                }
            }

            // Dynamically compensate street cars & pedestrians fixed-point subpixel speeds at any Hz!
            if (fieldAxVY != null && (s.AZ == 25 || s.AZ == 26)) {
                Object[] entities = (Object[]) fieldAxVY.get(null);
                if (entities != null) {
                    boolean allow25HzTurnTick = true;
                    if (unlocked) {
                        traffic25HzAccum += dtSec * 25.0;
                        if (traffic25HzAccum >= 1.0) {
                            traffic25HzAccum -= Math.floor(traffic25HzAccum);
                            allow25HzTurnTick = true;
                        } else {
                            allow25HzTurnTick = false;
                        }
                    }

                    for (Object ent : entities) {
                        if (ent == null) continue;
                        Integer baseWiObj = originalTrafficWi.get(ent);
                        if (baseWiObj == null) {
                            baseWiObj = fieldAxWi.getInt(ent);
                            originalTrafficWi.put(ent, baseWiObj);
                        }
                        int baseWi = baseWiObj;
                        int targetWi = unlocked ? Math.max(12, (int) Math.round(baseWi * 25.0 / effectiveFps)) : baseWi;
                        int curWi = fieldAxWi.getInt(ent);
                        if (Math.abs(targetWi - curWi) >= 2 || (!unlocked && curWi != baseWi)) {
                            int targetWj = Math.max(6, targetWi >> 1);
                            fieldAxWi.setInt(ent, targetWi);
                            fieldAxWj.setInt(ent, targetWj);
                            int wg = fieldAxWg.getInt(ent);
                            int wh = fieldAxWh.getInt(ent);
                            if (wg != 0) fieldAxWg.setInt(ent, wg > 0 ? targetWi : -targetWi);
                            if (wh != 0) fieldAxWh.setInt(ent, wh > 0 ? targetWj : -targetWj);
                        }

                        // Advance car intersection-turn counter at exact 25 Hz real time regardless of 81/144/240 FPS!
                        if (unlocked && !allow25HzTurnTick && fieldAxWl.getBoolean(ent)) {
                            int wm = fieldAxWm.getInt(ent);
                            if (wm > 1 && wm < 20) {
                                fieldAxWm.setInt(ent, wm - 1);
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Dynamically adapts the native engine's logical resolution (n.rn x n.ro), isometric tilemap
     * viewport (q.zI / q.zJ), and UI screen anchors (aa.Mh) so fullscreen and maximized windows
     * display MORE of the city (Hor+/Vert+) at 1:1 square pixels with ZERO stretching!
     */
    public static void syncLogicalResolution(int targetW, int targetH) {
        ensureInit();
        try {
            int prevNRo = n.ro;
            boolean dimsChanged = (n.rn != targetW || n.ro != targetH);
            if (dimsChanged) {
                n.rn = targetW;
                n.ro = targetH;
                if (fieldPRn != null) fieldPRn.setInt(null, targetW);
                if (fieldORn != null) fieldORn.setInt(null, targetW);
                if (fieldPRo != null) fieldPRo.setInt(null, targetH);
                if (fieldORo != null) fieldORo.setInt(null, targetH);
                if (fieldGLLibNP != null) fieldGLLibNP.setInt(null, targetW);
                if (fieldGLLibNQ != null) fieldGLLibNQ.setInt(null, targetH);

                if (fieldSEV != null) fieldSEV.setInt(null, targetW >> 1);
                if (fieldSEW != null) fieldSEW.setInt(null, targetH >> 1);
                if (fieldSCu != null) fieldSCu.setInt(null, targetW / 2 + 10);
                if (fieldSGh != null) fieldSGh.setInt(null, targetW >> 1);
                if (fieldSHA != null) fieldSHA.setInt(null, targetW / 2 + 10);
                if (fieldSGf != null) fieldSGf.setInt(null, (targetW - 800) / 2 + 440);

                if (fieldQZI != null) {
                    int[] zi = (int[]) fieldQZI.get(null);
                    if (zi != null && zi.length >= 2) {
                        zi[0] = targetW;
                        zi[1] = targetH;
                    }
                }
                if (fieldQZJ != null) {
                    int[][] zj = (int[][]) fieldQZJ.get(null);
                    if (zj != null && zj.length > 0 && zj[0] != null && zj[0].length > 19) {
                        zj[0][18] = targetW;
                        zj[0][19] = targetH;
                        q.bY(0);
                    }
                }
            }

            // Re-anchor aa.Mh UI layouts whenever aa.hi() has finished (aa.NQ == true)
            if (aa.NQ && fieldAaMh != null) {
                short[][][] mh = (short[][][]) fieldAaMh.get(null);
                if (mh != null && mh.length > 60 && mh[1] != null && mh[1].length > 29) {
                    if (lastAnchoredMenuRef != mh[1]) {
                        // Fresh UI table just initialized by aa.hi() using prevNRo
                        lastAnchoredMenuRef = mh[1];
                        lastAnchoredUiH = prevNRo;
                    }
                    int currentAnchoredW = mh[1][18][1] + 50; // Pause button X is always (anchoredW - 50)
                    int currentAnchoredH = lastAnchoredUiH;

                    if (currentAnchoredW != targetW || currentAnchoredH != targetH) {
                        int deltaW = targetW - currentAnchoredW;
                        int deltaH = targetH - currentAnchoredH;
                        int deltaHalfW = ((targetW - 800) / 2) - ((currentAnchoredW - 800) / 2);
                        int deltaHalfH = ((targetH - 480) / 2) - ((currentAnchoredH - 480) / 2);

                        // Top-right Pause & Gameloft G buttons
                        mh[1][18][1] = (short) (targetW - 50);
                        mh[1][26][1] = (short) (targetW - 50);
                        if (mh[53] != null && mh[53].length > 18) {
                            mh[53][18][1] = (short) (targetW - 72);
                        }
                        mh[1][27][2] += (short) deltaH;
                        mh[1][28][2] += (short) deltaH;
                        mh[1][29][2] += (short) deltaH;

                        // Bottom-left MISSÃO (dU: Y only)
                        shiftMenuScreen(mh, 6, 0, deltaH);
                        shiftMenuScreen(mh, 58, 0, deltaH);

                        // Bottom-right MENU (dT: X and Y)
                        shiftMenuScreen(mh, 2, deltaW, deltaH);
                        shiftMenuScreen(mh, 56, deltaW, deltaH);

                        // Centered dialogs, shop, pause, popups (dV: half X and half Y)
                        for (int screenId : CENTERED_UI_SCREENS) {
                            shiftMenuScreen(mh, screenId, deltaHalfW, deltaHalfH);
                        }

                        lastAnchoredUiH = targetH;
                        if (fieldSJS != null) {
                            fieldSJS.setInt(null, -1); // Force aa.b() to refresh active cached screen
                        }
                    }
                }
            }

            if (dimsChanged) {
                javax.microedition.lcdui.c canvas = javax.microedition.lcdui.c.aoP;
                if (canvas != null) {
                    canvas.ca();
                }
                if (isOnCityMap()) {
                    s.W(0, 0);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void shiftMenuScreen(short[][][] mh, int screenId, int dx, int dy) {
        if ((dx == 0 && dy == 0) || screenId < 0 || screenId >= mh.length || mh[screenId] == null) {
            return;
        }
        for (short[] item : mh[screenId]) {
            if (item != null && item.length > 2) {
                item[1] += (short) dx;
                item[2] += (short) dy;
            }
        }
    }

    public static void tickPerFrame(double dtSec, double liveFps) {
        ensureInit();
        double clampedDt = Math.max(0.001, Math.min(0.1, dtSec));
        syncLogicalResolution(RenderViewport.getLogicalWidth(), RenderViewport.getLogicalHeight());
        syncFrameRateAndAmbiance(clampedDt, liveFps);
        tickSmoothZoom(clampedDt);
        tickSmoothMenuScroll(clampedDt);

        if (infiniteEnergyEnabled && (s.AZ == 25 || s.AZ == 26)) {
            applyInfiniteEnergy();
        }
        if (!assistButtonsAllowed || !isCityHudVisible() || fieldBeYd == null || fieldBdWU == null) {
            return;
        }

        if (autoSkipTimeEnabled) {
            if (autoSkipTimerSec > 0.0) {
                autoSkipTimerSec -= clampedDt;
            } else {
                advanceTimersSilent();
                autoSkipTimerSec = 0.65; // Smooth continuous time-warp pulse every 0.65s!
            }
        }

        try {
            be city = s.ec();
            if (city == null) return;
            bd[] buildings = (bd[]) fieldBeYd.get(city);
            if (buildings == null) return;

            // 1. Sweep dropped items on the ground (coins, XP, goods, collection items in an.TP)
            int groundDropsWaiting = sweepOrCountGroundDrops(clampedDt, autoLootEnabled);

            // 2. Collect ready buildings/crops and restock shops/houses
            boolean shouldActNow = false;
            if (autoLootEnabled) {
                if (autoLootTimerSec > 0.0) {
                    autoLootTimerSec -= clampedDt;
                } else {
                    shouldActNow = true;
                }
            }

            if (!shouldActNow) {
                readyRefreshTimerSec -= clampedDt;
                if (readyRefreshTimerSec > 0.0) {
                    return;
                }
                readyRefreshTimerSec = 0.20;
            }

            int readyCount = groundDropsWaiting;
            boolean actedThisTick = false;
            boolean energyOk = hasEnergyForCollect();

            for (bd b : buildings) {
                int actionType = getActionableType(b);
                if (actionType == 0) {
                    continue;
                }
                boolean canExecuteNow = (actionType == 2) || energyOk;
                if (shouldActNow && !actedThisTick && canExecuteNow) {
                    b.ke();
                    actedThisTick = true;
                    autoLootTimerSec = 0.14; // Consistent 140ms cadence at any refresh rate!
                    if (actionType == 1) {
                        energyOk = hasEnergyForCollect();
                    }
                } else {
                    readyCount++;
                }
            }
            cachedReadyLootCount = readyCount;
        } catch (Throwable t) {
            System.err.println("[GameStateBridge] tickPerFrame warning: " + t.getMessage());
        }
    }

    /**
     * Magnetically picks up dropped items sitting on the ground (coins, XP stars, goods, cash,
     * and collection items like books/bricks in an.TP) by invoking their native fly-to-HUD method iL().
     * Waits 350ms after spawn so the pop-out bounce is visible before vacuuming them up!
     */
    private static int sweepOrCountGroundDrops(double dtSec, boolean collectEnabled) {
        if (fieldAnTP == null || fieldAnDD == null || methodAnIL == null) {
            return 0;
        }
        try {
            Object[] drops = (Object[]) fieldAnTP.get(null);
            if (drops == null) return 0;

            boolean canPickOneNow = false;
            if (collectEnabled) {
                if (groundPickupTimerSec > 0.0) {
                    groundPickupTimerSec -= dtSec;
                } else {
                    canPickOneNow = true;
                }
            }

            long nowCa = (fieldCA != null) ? fieldCA.getLong(null) : System.currentTimeMillis();
            int waiting = 0;
            int pickedThisFrame = 0;

            for (Object item : drops) {
                if (item == null) continue;
                int state = fieldAnDD.getInt(item);
                // dD == 0 (bouncing out), 1 (resting on ground), 2 (blinking); 3 = already flying to HUD
                if (state != 0 && state != 1 && state != 2) {
                    continue;
                }
                if (state == 0 && fieldAnUf != null) {
                    long spawnMs = fieldAnUf.getLong(item);
                    if (nowCa - spawnMs < 220L) {
                        waiting++;
                        continue; // Brief 220ms pop-out bounce before magnetic pickup
                    }
                }
                if (canPickOneNow && pickedThisFrame < 3) {
                    methodAnIL.invoke(item); // Native fly-to-HUD + sound + Bônus! combo bar!
                    pickedThisFrame++;
                    groundPickupTimerSec = 0.035; // Sweeps up to ~85 drops/sec so TP[30] never overflows!
                } else {
                    waiting++;
                }
            }
            return waiting;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static void tickAutoLoot() {
        tickPerFrame(1.0 / 60.0, 60.0);
    }

    /**
     * Advances active building production timers, growing crop timers, and energy regeneration
     * by SKIP_TIME_MS (+30 minutes per pulse) without ever touching SystemClock (anti-cheat & save safe)
     * and clamped so crops ripen cleanly without ever withering/rotting.
     */
    private static boolean advanceTimersSilent() {
        ensureInit();
        if (!isCityHudVisible() || fieldBeYd == null || fieldBdWU == null) {
            return false;
        }

        boolean changedAny = false;
        try {
            long now = (fieldCB != null) ? fieldCB.getLong(null) : System.currentTimeMillis();
            be city = s.ec();
            if (city != null) {
                bd[] buildings = (bd[]) fieldBeYd.get(city);
                if (buildings != null) {
                    for (bd b : buildings) {
                        if (b == null) continue;
                        int state = fieldBdWU.getInt(b);
                        int duration = fieldBdXk.getInt(b);
                        if (duration <= 0) continue;

                        if (state == 3 && !fieldBdXs.getBoolean(b)) {
                            // Building producing income (types 0, 1, 2, 4, 6)
                            int type = fieldBdWY.getInt(b);
                            if (type == 0 || type == 1 || type == 2 || type == 4 || type == 6) {
                                boolean roadOk = fieldBdXv.getBoolean(b);
                                boolean powerOk = (type != 1) || fieldBdXu.getBoolean(b);
                                if (roadOk && powerOk) {
                                    long startMs = fieldBdXj.getLong(b);
                                    long elapsed = Math.max(0L, now - startMs);
                                    long remaining = Math.max(0L, (long) duration - elapsed);
                                    long advance = Math.min(SKIP_TIME_MS, remaining + 250L);
                                    if (advance > 0L) {
                                        long newStart = startMs - advance;
                                        fieldBdXj.setLong(b, newStart);
                                        fieldBdXl.setInt(b, (int) Math.min(Integer.MAX_VALUE, now - newStart));
                                        changedAny = true;
                                    }
                                }
                            }
                        } else if (state == 7 && fieldBdWX.getInt(b) > 500) {
                            // Growing crop: clamp strictly so Xl reaches Xk + 100ms (ripe, NEVER withered!)
                            long startMs = fieldBdXj.getLong(b);
                            long elapsed = Math.max(0L, now - startMs);
                            long remaining = Math.max(0L, (long) duration - elapsed);
                            long advance = Math.min(SKIP_TIME_MS, remaining + 100L);
                            if (advance > 0L) {
                                long newStart = startMs - advance;
                                fieldBdXj.setLong(b, newStart);
                                fieldBdXl.setInt(b, (int) Math.min(Integer.MAX_VALUE, now - newStart));
                                changedAny = true;
                            }
                        }
                    }
                }
            }

            // Advance energy regeneration timer proportionally (+1 energy per 2 min, up to max)
            if (s.Az && fieldCl != null && fieldCs != null) {
                int[] maxEnergies = (int[]) fieldCs.get(null);
                if (maxEnergies != null && maxEnergies.length > 0) {
                    int levelIdx = Math.max(0, Math.min(maxEnergies.length - 1, s.dm(s.Cf) - 1));
                    int maxEnergy = maxEnergies[levelIdx];
                    if (s.dm(s.Cb) < maxEnergy) {
                        long cl = fieldCl.getLong(null);
                        if (cl == -1L) {
                            cl = now;
                        }
                        fieldCl.setLong(null, cl - SKIP_TIME_MS);
                        changedAny = true;
                    }
                }
            }

            if (changedAny) {
                readyRefreshTimerSec = 0.0;
            }
        } catch (Throwable ignored) {
        }
        return changedAny;
    }

    public static boolean skipTime() {
        return toggleAutoSkipTime();
    }

    public static void stopMenuGlideOnPress() {
        ensureInit();
        menuSmoothGlideActive = false;
        if (isOnCityMap() || fieldON == null || fieldOT == null) {
            return;
        }
        try {
            int state = fieldON.getInt(null);
            if (state == 3 || state == 4) {
                fieldON.setInt(null, 0);
                fieldOT.setInt(null, 0);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void scrollActiveMenu(double forwardSteps) {
        ensureInit();
        if (fieldOU == null || fieldON == null || fieldOT == null || fieldOS == null || fieldOM == null) {
            return;
        }
        try {
            int[] ou = (int[]) fieldOU.get(null);
            if (ou == null || ou.length < 2 || ou[1] <= 0) {
                return;
            }
            int maxScroll = ou[1];
            int itemSize = fieldOS.getInt(null);
            int snapMode = fieldOM.getInt(null);

            if (!menuSmoothGlideActive) {
                menuSmoothOffset = ou[0];
                menuSmoothTarget = ou[0];
            }
            int stepPx = (itemSize > 0) ? itemSize : 120;
            double rawTarget = menuSmoothTarget + forwardSteps * stepPx;

            if (snapMode != 0 && itemSize > 0) {
                int slot = (int) Math.round(rawTarget / itemSize);
                rawTarget = slot * (double) itemSize;
            }

            menuSmoothTarget = Math.max(0.0, Math.min(maxScroll, rawTarget));
            menuSmoothGlideActive = true;
            fieldON.setInt(null, 0);
            fieldOT.setInt(null, 0);
        } catch (Throwable ignored) {
        }
    }

    private static void tickSmoothMenuScroll(double dtSec) {
        if (!menuSmoothGlideActive || isOnCityMap() || fieldOU == null) {
            menuSmoothGlideActive = false;
            return;
        }
        try {
            int[] ou = (int[]) fieldOU.get(null);
            if (ou == null || ou.length < 2 || ou[1] <= 0) {
                menuSmoothGlideActive = false;
                return;
            }
            double maxScroll = ou[1];
            menuSmoothTarget = Math.max(0.0, Math.min(maxScroll, menuSmoothTarget));
            double diff = menuSmoothTarget - menuSmoothOffset;
            if (Math.abs(diff) <= 0.6) {
                ou[0] = (int) Math.round(menuSmoothTarget);
                menuSmoothOffset = menuSmoothTarget;
                menuSmoothGlideActive = false;
            } else {
                double alpha = 1.0 - Math.exp(-18.0 * dtSec);
                menuSmoothOffset += diff * alpha;
                ou[0] = Math.max(0, Math.min(ou[1], (int) Math.round(menuSmoothOffset)));
            }
        } catch (Throwable ignored) {
            menuSmoothGlideActive = false;
        }
    }

    public static void resetPanSubpixels() {
        panSubpixelX = 0.0;
        panSubpixelY = 0.0;
    }

    /**
     * Sub-pixel floating-point camera pan: preserves fractional logical pixels across high-FPS
     * frames so slow diagonal/curved mouse drags and inertial glides never lose precision!
     */
    public static void panCityCameraSmooth(double dxLogical, double dyLogical) {
        panSubpixelX += dxLogical;
        panSubpixelY += dyLogical;
        int ix = (int) (panSubpixelX >= 0 ? Math.floor(panSubpixelX) : Math.ceil(panSubpixelX));
        int iy = (int) (panSubpixelY >= 0 ? Math.floor(panSubpixelY) : Math.ceil(panSubpixelY));
        if (ix != 0 || iy != 0) {
            panSubpixelX -= ix;
            panSubpixelY -= iy;
            try {
                s.W(ix, iy);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void panCityCamera(int dxScreen, int dyScreen) {
        if (dxScreen == 0 && dyScreen == 0) return;
        try {
            s.W(dxScreen, dyScreen);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Smooth interpolated cursor-anchored zoom: accumulates wheel input into smoothZoomTarget
     * and eases s.BL by fine 1-unit increments across every frame at 81/144/240 FPS!
     */
    public static void zoomCityCamera(double wheelY, int cursorGx, int cursorGy) {
        ensureInit();
        if (!isOnCityMap()) return;
        if (smoothZoomTarget < 0.0) {
            smoothZoomCurrent = s.BL;
            smoothZoomTarget = s.BL;
        }
        double delta = wheelY * 9.0;
        if (Math.abs(delta) < 1.0) {
            delta = wheelY > 0 ? 5.0 : -5.0;
        }
        smoothZoomTarget = Math.max(50.0, Math.min(100.0, smoothZoomTarget + delta));
        zoomAnchorGx = cursorGx;
        zoomAnchorGy = cursorGy;
    }

    private static void tickSmoothZoom(double dtSec) {
        if (smoothZoomTarget < 0.0 || !isOnCityMap() || fieldBH == null || fieldBI == null || methodEo == null) {
            smoothZoomTarget = -1.0;
            return;
        }
        // Sync if player triggered double-tap zoom inside engine
        if (Math.abs(smoothZoomCurrent - s.BL) > 2.5 && Math.abs(smoothZoomTarget - smoothZoomCurrent) < 0.5) {
            smoothZoomCurrent = s.BL;
            smoothZoomTarget = s.BL;
            return;
        }

        double diff = smoothZoomTarget - smoothZoomCurrent;
        if (Math.abs(diff) < 0.25) {
            smoothZoomCurrent = smoothZoomTarget;
        } else {
            double alpha = 1.0 - Math.exp(-20.0 * dtSec);
            smoothZoomCurrent += diff * alpha;
        }

        int newZoom = Math.max(50, Math.min(100, (int) Math.round(smoothZoomCurrent)));
        int oldZoom = s.BL;
        if (newZoom == oldZoom) {
            return;
        }

        try {
            int logW = RenderViewport.getLogicalWidth();
            int logH = RenderViewport.getLogicalHeight();
            int bh = fieldBH.getInt(null);
            int bi = fieldBI.getInt(null);
            int anchorX = Math.max(0, Math.min(logW, zoomAnchorGx));
            int anchorY = Math.max(0, Math.min(logH, zoomAnchorGy));

            int worldX = s.dz(bh + anchorX);
            int worldY = s.dz(bi + anchorY);

            s.BL = newZoom;
            if (fieldBJ != null) {
                fieldBJ.setBoolean(null, s.BL != 100);
            }

            int unscaledBh = worldX - s.dz(anchorX);
            int unscaledBi = worldY - s.dz(anchorY);
            if (fieldCD != null && fieldCE != null) {
                int maxWorldBh = Math.max(0, fieldCD.getInt(null) - s.dz(logW));
                int maxWorldBi = Math.max(0, fieldCE.getInt(null) - s.dz(logH));
                unscaledBh = Math.max(0, Math.min(maxWorldBh, unscaledBh));
                unscaledBi = Math.max(0, Math.min(maxWorldBi, unscaledBi));
            }

            fieldBH.setInt(null, unscaledBh);
            fieldBI.setInt(null, unscaledBi);
            methodEo.invoke(null);

            fieldBH.setInt(null, s.dy(unscaledBh));
            fieldBI.setInt(null, s.dy(unscaledBi));
            s.W(0, 0);

            if (methodAzFa != null) {
                methodAzFa.invoke(null, s.BL);
            }
        } catch (Throwable ignored) {
        }
    }
}
