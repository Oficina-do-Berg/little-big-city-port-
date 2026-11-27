package lbc.pc;

import com.gameloft.android.GAND.GloftLCEF.S800x480.aa;
import com.gameloft.android.GAND.GloftLCEF.S800x480.bd;
import com.gameloft.android.GAND.GloftLCEF.S800x480.be;
import com.gameloft.android.GAND.GloftLCEF.S800x480.n;
import com.gameloft.android.GAND.GloftLCEF.S800x480.s;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Smart Continuous Shop Buying & Road-Aware Auto-Stepping ("Compra Inteligente em Sequência").
 *
 * Makes buying Houses, Businesses, Community Buildings, Decorations/Trees, Wonders, and Leisure items
 * work continuously just like Farm Plots — without having to reopen the Shop after every single item!
 *
 * Intelligence features:
 *  1) Automatic Chain Placement (ON by default, toggleable via 'C' or top bar):
 *     Detects when be.kR() commits a newly purchased building (whether via the native green ✓ button
 *     or Space/Enter) and immediately spawns the next ghost if unlocked, affordable, and within
 *     population/object limits.
 *  2) Smart Line & Road-Aware Next-Tile Predictor:
 *     - If you place 2+ items in a line, automatically steps along your exact direction & spacing!
 *     - Otherwise, for Houses & Businesses (which require road access), prioritizes an adjacent free
 *       footprint that touches an existing street!
 *     - Keeps the camera rock-steady (preventing be.d's jarring camera snap unless near screen edge).
 *  3) Quick Eyedropper / Clone ('B' key on any existing building on the map):
 *     Starts buying another copy of the hovered/selected building directly without opening the Shop!
 */
public final class SmartBuyController {
    private static final int BTN_NONE = 0;
    private static final int BTN_TOGGLE_CHAIN = 1;
    private static final int BTN_CONFIRM_PLACE = 2;
    private static final int BTN_STOP_BUY = 3;

    private static boolean initialized = false;

    private static Field fieldCIo;
    private static Field fieldCIp;

    private static Field fieldBdWR;
    private static Field fieldBdWU;
    private static Field fieldBdWX;
    private static Field fieldBdWY;
    private static Field fieldBdXd;
    private static Field fieldBdWL;

    private static Field fieldBeYY;
    private static Field fieldBeYD;
    private static Field fieldBeYd;
    private static Field fieldBeZe;
    private static Field fieldBeZy;
    private static Field fieldBeZz;
    private static Field fieldBeYl;
    private static Method methodBeU;
    private static Method methodBeT;
    private static Method methodBeKx;
    private static Method methodBeBf;

    private static Field fieldSBH;
    private static Field fieldSBI;
    private static Field fieldSCR;
    private static Field fieldSCa;
    private static Field fieldSCc;
    private static Field fieldSCg;
    private static Field fieldSCh;
    private static Field fieldSAA;
    private static Field fieldSDM;
    private static Method methodSDm;

    private static Method methodAaEc;
    private static Method methodAaA;

    // Continuous buy state (ON by default as requested!)
    private static volatile boolean continuousBuyEnabled = true;

    // Tracked active ghost in be.YY == 2 so we detect exact kR() commits vs kS() cancels
    private static bd trackedGhost = null;
    private static int trackedWr = -1;
    private static int trackedWx = -1;
    private static int trackedWy = -1;
    private static int trackedXd = 1;
    private static int trackedLastIO = 0;
    private static int trackedLastIP = 0;

    // Smart line-stepping memory across consecutive placements of the same WX
    private static int lastCommittedWx = -1;
    private static int lastCommittedTx = -1;
    private static int lastCommittedTy = -1;
    private static int stepVecTx = 0;
    private static int stepVecTy = 0;
    private static boolean hasStepVec = false;

    // Top bar UI state
    private static int hoveredBtn = BTN_NONE;
    private static int pressedBtn = BTN_NONE;
    private static boolean mouseDownOwned = false;

    private static int texToolbar = 0;
    private static String cachedBarKey = "";
    private static int currentBarBaseW = 420;
    private static final int BAR_BASE_H = 36;
    private static final float BAR_TOP_Y = 43f;
    private static final List<HitZone> hitZones = new ArrayList<>();

    private record HitZone(int id, float x, float y, float w, float h) {
        boolean contains(float lx, float ly) {
            return lx >= x && lx <= x + w && ly >= y && ly <= y + h;
        }
    }

    private SmartBuyController() {
    }

    private static synchronized void ensureInit() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> cClass = Class.forName("com.gameloft.android.GAND.GloftLCEF.S800x480.c");
            fieldCIo = cClass.getDeclaredField("iO");
            fieldCIo.setAccessible(true);
            fieldCIp = cClass.getDeclaredField("iP");
            fieldCIp.setAccessible(true);

            fieldBdWR = bd.class.getDeclaredField("WR");
            fieldBdWR.setAccessible(true);
            fieldBdWU = bd.class.getDeclaredField("WU");
            fieldBdWU.setAccessible(true);
            fieldBdWX = bd.class.getDeclaredField("WX");
            fieldBdWX.setAccessible(true);
            fieldBdWY = bd.class.getDeclaredField("WY");
            fieldBdWY.setAccessible(true);
            fieldBdXd = bd.class.getDeclaredField("Xd");
            fieldBdXd.setAccessible(true);
            fieldBdWL = bd.class.getDeclaredField("WL");
            fieldBdWL.setAccessible(true);

            fieldBeYY = be.class.getDeclaredField("YY");
            fieldBeYY.setAccessible(true);
            fieldBeYD = be.class.getDeclaredField("YD");
            fieldBeYD.setAccessible(true);
            fieldBeYd = be.class.getDeclaredField("Yd");
            fieldBeYd.setAccessible(true);
            fieldBeZe = be.class.getDeclaredField("Ze");
            fieldBeZe.setAccessible(true);
            fieldBeZy = be.class.getDeclaredField("Zy");
            fieldBeZy.setAccessible(true);
            fieldBeZz = be.class.getDeclaredField("Zz");
            fieldBeZz.setAccessible(true);
            fieldBeYl = be.class.getDeclaredField("Yl");
            fieldBeYl.setAccessible(true);

            methodBeU = be.class.getDeclaredMethod("u", bd.class);
            methodBeU.setAccessible(true);
            methodBeT = be.class.getDeclaredMethod("t", bd.class);
            methodBeT.setAccessible(true);
            methodBeKx = be.class.getDeclaredMethod("kx");
            methodBeKx.setAccessible(true);
            methodBeBf = be.class.getDeclaredMethod("bf", int.class, int.class);
            methodBeBf.setAccessible(true);

            fieldSBH = s.class.getDeclaredField("BH");
            fieldSBH.setAccessible(true);
            fieldSBI = s.class.getDeclaredField("BI");
            fieldSBI.setAccessible(true);
            fieldSCR = s.class.getDeclaredField("CR");
            fieldSCR.setAccessible(true);
            fieldSCa = s.class.getDeclaredField("Ca");
            fieldSCa.setAccessible(true);
            fieldSCc = s.class.getDeclaredField("Cc");
            fieldSCc.setAccessible(true);
            fieldSCg = s.class.getDeclaredField("Cg");
            fieldSCg.setAccessible(true);
            fieldSCh = s.class.getDeclaredField("Ch");
            fieldSCh.setAccessible(true);
            fieldSAA = s.class.getDeclaredField("AA");
            fieldSAA.setAccessible(true);
            fieldSDM = s.class.getDeclaredField("DM");
            fieldSDM.setAccessible(true);
            methodSDm = s.class.getDeclaredMethod("dm", int.class);
            methodSDm.setAccessible(true);

            methodAaEc = aa.class.getDeclaredMethod("ec", int.class);
            methodAaEc.setAccessible(true);
            methodAaA = aa.class.getDeclaredMethod("a", int.class, int.class, boolean.class, boolean.class);
            methodAaA.setAccessible(true);
        } catch (Throwable t) {
            System.err.println("[SmartBuyController] Init warning: " + t.getMessage());
        }
    }

    public static boolean isContinuousBuyEnabled() {
        return continuousBuyEnabled;
    }

    public static boolean isShopPlacementActive() {
        ensureInit();
        try {
            boolean visiting = fieldSCR != null && fieldSCR.getBoolean(null);
            if (s.AZ != 25 || s.IQ || aa.Os || visiting || s.BB) {
                return false;
            }
            be city = s.ec();
            return city != null && fieldBeYY.getInt(city) == 2 && fieldBeZe.get(city) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isToolbarVisible() {
        return !MultiMoveController.isActive() && isShopPlacementActive();
    }

    /**
     * Called right after canvas.bZ() (and on frame tick) so if the player just clicked the green ✓
     * button to place a House, Shop, Tree, Community Building, Wonder, or Leisure item, we immediately
     * spawn the next smart-positioned ghost in the same beat with zero HUD flicker!
     */
    public static void syncPlacementState() {
        ensureInit();
        try {
            boolean visiting = fieldSCR != null && fieldSCR.getBoolean(null);
            if (s.AZ != 25 || visiting || s.BB) {
                clearTracking();
                return;
            }
            be city = s.ec();
            if (city == null) {
                clearTracking();
                return;
            }

            int yy = fieldBeYY.getInt(city);
            bd ze = (bd) fieldBeZe.get(city);

            if (yy == 2 && ze != null) {
                // Actively positioning a Shop item (WU == 1)
                trackedGhost = ze;
                trackedWr = fieldBdWR.getInt(ze);
                trackedWx = fieldBdWX.getInt(ze);
                trackedWy = fieldBdWY.getInt(ze);
                trackedXd = Math.max(1, fieldBdXd.getInt(ze));
                trackedLastIO = fieldCIo.getInt(ze);
                trackedLastIP = fieldCIp.getInt(ze);
                return;
            }

            // Detect transition out of YY == 2!
            if (trackedGhost != null) {
                bd justHandled = trackedGhost;
                int wr = trackedWr;
                int wx = trackedWx;
                int wy = trackedWy;
                int xd = trackedXd;
                int placedIO = trackedLastIO;
                int placedIP = trackedLastIP;
                trackedGhost = null;
                trackedWr = -1;

                // Did be.kR() commit it (still in Yd[wr] with WU != 1) vs be.kS() cancel it (Yd[wr] == null)?
                bd[] yd = (bd[]) fieldBeYd.get(city);
                boolean wasCommitted = (yy == 0 && yd != null && wr >= 0 && wr < yd.length
                        && yd[wr] == justHandled && fieldBdWU.getInt(justHandled) != 1);

                // Note: Roads (300) and Farms/Crops (WY == 5) already loop inside native be.kR() when affordable!
                if (wasCommitted && wx != 300 && wy != 5) {
                    int zy = fieldBeZy.getInt(city);
                    int zz = fieldBeZz.getInt(city);
                    int placedTx = worldToTileX(placedIO, placedIP, zy, zz);
                    int placedTy = worldToTileY(placedIO, placedIP, zy, zz);
                    recordPlacementStep(wx, xd, placedTx, placedTy);

                    if (continuousBuyEnabled && !s.IQ && !aa.Os && canBuyAnother(city, wx, true)) {
                        int[] nextTile = findSmartNextSlot(city, wx, wy, xd, placedTx, placedTy);
                        if (nextTile != null) {
                            spawnNextGhostAtTile(city, wx, nextTile[0], nextTile[1]);
                        }
                    }
                } else if (!wasCommitted) {
                    resetStepMemory();
                }
            } else if (yy != 2) {
                hoveredBtn = BTN_NONE;
                pressedBtn = BTN_NONE;
            }
        } catch (Throwable t) {
            System.err.println("[SmartBuyController] syncPlacementState warning: " + t.getMessage());
            clearTracking();
        }
    }

    private static void clearTracking() {
        trackedGhost = null;
        trackedWr = -1;
        hoveredBtn = BTN_NONE;
        pressedBtn = BTN_NONE;
    }

    private static void resetStepMemory() {
        lastCommittedWx = -1;
        lastCommittedTx = -1;
        lastCommittedTy = -1;
        stepVecTx = 0;
        stepVecTy = 0;
        hasStepVec = false;
    }

    private static void recordPlacementStep(int wx, int xd, int placedTx, int placedTy) {
        if (lastCommittedWx == wx && lastCommittedTx >= 0 && lastCommittedTy >= 0) {
            int dx = placedTx - lastCommittedTx;
            int dy = placedTy - lastCommittedTy;
            int maxStep = Math.max(4, xd * 3);
            if ((dx != 0 || dy != 0) && Math.abs(dx) <= maxStep && Math.abs(dy) <= maxStep) {
                stepVecTx = dx;
                stepVecTy = dy;
                hasStepVec = true;
            }
        } else {
            hasStepVec = false;
        }
        lastCommittedWx = wx;
        lastCommittedTx = placedTx;
        lastCommittedTy = placedTy;
    }

    /**
     * Checks Shop unlock, Coins/Cash affordability, City object limit, and Population Cap!
     */
    private static boolean canBuyAnother(be city, int wx, boolean notifyIfPopCap) {
        try {
            // 1. Unlocked in Shop?
            if (methodAaEc != null && !(Boolean) methodAaEc.invoke(null, wx)) {
                return false;
            }
            // 2. Coins / Cash sufficient? (Silent check via s.cv!)
            if (!s.cv(wx)) {
                return false;
            }
            // 3. City building slot limit (s.DM)?
            int dm = fieldSDM.getInt(null);
            int curCount = (Integer) methodBeKx.invoke(city);
            if (curCount >= dm) {
                return false;
            }
            // 4. Population Cap check for Houses (WY == 0) & Residential Wonders (WY == 4, subcat 4)
            int wy = wx / 100;
            int subType = (Integer) methodBeBf.invoke(null, wx, 9);
            if (wy == 0 || (wy == 4 && subType == 4)) {
                int popAdd = (Integer) methodBeBf.invoke(null, wx, 13);
                int curPop = (Integer) methodSDm.invoke(null, fieldSCg.getInt(null));
                int maxPop = (Integer) methodSDm.invoke(null, fieldSCh.getInt(null));
                if (popAdd + curPop > maxPop) {
                    if (notifyIfPopCap && methodAaA != null) {
                        methodAaA.invoke(null, 1, 13346, true, true);
                    }
                    return false;
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Finds the smartest free tile for the next copy of the item:
     *  1) Continues your exact line/spacing vector if you placed 2+ in a row!
     *  2) Checks the 4 flush neighbor slots (±xd, 0) and (0, ±xd), prioritizing road-connected slots for Houses/Shops!
     *  3) Spirals outward up to radius 22 (still preferring road-connected tiles for Houses/Shops).
     */
    private static int[] findSmartNextSlot(be city, int wx, int wy, int xd, int baseTx, int baseTy) throws IllegalAccessException {
        int[][] yl = (int[][]) fieldBeYl.get(city);
        if (yl == null) return null;

        boolean wantsRoad = (wy == 0 || wy == 1);

        // 1. Continue player's deliberate line direction if free!
        if (hasStepVec) {
            int linTx = baseTx + stepVecTx;
            int linTy = baseTy + stepVecTy;
            if (isFootprintFree(yl, linTx, linTy, xd)) {
                return new int[]{linTx, linTy};
            }
        }

        // 2. Check the 4 flush cardinal neighbor slots around the item just placed
        int[][] cardinalOffsets = {
                {xd, 0},
                {-xd, 0},
                {0, xd},
                {0, -xd}
        };
        int[] bestCardinal = null;
        int bestScore = Integer.MIN_VALUE;
        for (int[] off : cardinalOffsets) {
            int cx = baseTx + off[0];
            int cy = baseTy + off[1];
            if (!isFootprintFree(yl, cx, cy, xd)) continue;
            int score = 0;
            if (wantsRoad && touchesRoad(yl, cx, cy, xd)) {
                score += 100;
            }
            if (score > bestScore) {
                bestScore = score;
                bestCardinal = new int[]{cx, cy};
            }
        }
        if (bestCardinal != null) {
            return bestCardinal;
        }

        // 3. Concentric spiral fallback around (baseTx, baseTy)
        int[] fallbackFree = null;
        for (int rad = 1; rad <= 24; rad++) {
            for (int dy = -rad; dy <= rad; dy++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (Math.abs(dx) != rad && Math.abs(dy) != rad) continue;
                    int cx = baseTx + dx;
                    int cy = baseTy + dy;
                    if (!isFootprintFree(yl, cx, cy, xd)) continue;
                    if (!wantsRoad || touchesRoad(yl, cx, cy, xd)) {
                        return new int[]{cx, cy};
                    }
                    if (fallbackFree == null) {
                        fallbackFree = new int[]{cx, cy};
                    }
                }
            }
            if (fallbackFree != null && rad >= 6) {
                return fallbackFree;
            }
        }
        return fallbackFree;
    }

    private static void spawnNextGhostAtTile(be city, int wx, int targetTx, int targetTy) throws Exception {
        int zy = fieldBeZy.getInt(city);
        int zz = fieldBeZz.getInt(city);
        int exactIO = tileToWorldX(targetTx, targetTy, zy);
        int exactIP = tileToWorldY(targetTx, targetTy, zz);

        int prevBH = fieldSBH.getInt(null);
        int prevBI = fieldSBI.getInt(null);

        city.Yg = false;
        city.d(wx, exactIO, exactIP, false);

        bd ze = (bd) fieldBeZe.get(city);
        if (ze != null) {
            int xd = Math.max(1, fieldBdXd.getInt(ze));
            fieldCIo.setInt(ze, exactIO);
            fieldCIp.setInt(ze, exactIP);
            methodBeU.invoke(city, ze);
            city.F(exactIO, exactIP, xd);
            methodBeT.invoke(city, ze);

            // Keep camera rock-steady instead of snapping to screen center, gently nudging only near edges!
            fieldSBH.setInt(null, prevBH);
            fieldSBI.setInt(null, prevBI);
            float scale = s.BL / 100.0f;
            int screenCx = Math.round((exactIO + xd * 48f) * scale) - prevBH;
            int screenCy = Math.round(exactIP * scale) - prevBI;
            int logW = n.rn;
            int logH = n.ro;
            int panDx = 0;
            int panDy = 0;
            if (screenCx < 110) panDx = screenCx - 150;
            else if (screenCx > logW - 110) panDx = screenCx - (logW - 150);
            if (screenCy < 95) panDy = screenCy - 135;
            else if (screenCy > logH - 135) panDy = screenCy - (logH - 165);
            s.W(panDx, panDy);

            // Track the newly spawned ghost immediately
            trackedGhost = ze;
            trackedWr = fieldBdWR.getInt(ze);
            trackedWx = wx;
            trackedWy = fieldBdWY.getInt(ze);
            trackedXd = xd;
            trackedLastIO = exactIO;
            trackedLastIP = exactIP;
        }
    }

    /**
     * Eyedropper / Clone ("Comprar Igual" — Tecla B):
     * Picks the building under the cursor in YY == 0 (or selected in YY == 1) and immediately enters
     * Shop Placement (YY == 2) for a brand-new copy right next to it without opening the Shop UI!
     */
    public static boolean triggerEyedropperCloneAt(int gx, int gy) {
        ensureInit();
        try {
            boolean visiting = fieldSCR != null && fieldSCR.getBoolean(null);
            if (s.AZ != 25 || s.IQ || aa.Os || visiting || s.BB || MultiMoveController.isActive()) {
                return false;
            }
            be city = s.ec();
            if (city == null) return false;
            int yy = fieldBeYY.getInt(city);
            if (yy != 0 && yy != 1) return false;

            bd target = (yy == 1 && fieldBeZe.get(city) != null)
                    ? (bd) fieldBeZe.get(city)
                    : findTopBuildingAtScreen(city, gx, gy);
            if (target == null) return false;

            int wx = fieldBdWX.getInt(target);
            int wy = fieldBdWY.getInt(target);
            // Planted crops (501..549) clone as empty plowed soil (500)
            if (wy == 5 && wx != 500) {
                wx = 500;
            }

            if (methodAaEc != null && !(Boolean) methodAaEc.invoke(null, wx)) {
                playSoundSafe(24);
                return true;
            }
            if (!s.cw(wx)) {
                return true; // s.cw already displays native "Need Coins / Cash / Population" dialog!
            }

            int srcIO = fieldCIo.getInt(target);
            int srcIP = fieldCIp.getInt(target);
            int xd = Math.max(1, fieldBdXd.getInt(target));
            if (yy == 1) {
                city.kM(); // Cleanly restore native Move Mode item first
            }

            int zy = fieldBeZy.getInt(city);
            int zz = fieldBeZz.getInt(city);
            int baseTx = worldToTileX(srcIO, srcIP, zy, zz);
            int baseTy = worldToTileY(srcIO, srcIP, zy, zz);
            resetStepMemory();
            lastCommittedWx = wx;
            lastCommittedTx = baseTx;
            lastCommittedTy = baseTy;

            if (wx == 300 || wx == 500) {
                s.Z(wx, wy);
            } else {
                int[] nextSlot = findSmartNextSlot(city, wx, wy, xd, baseTx, baseTy);
                if (nextSlot != null) {
                    spawnNextGhostAtTile(city, wx, nextSlot[0], nextSlot[1]);
                } else {
                    s.Z(wx, wy);
                }
            }
            playSoundSafe(1);
            return true;
        } catch (Throwable t) {
            System.err.println("[SmartBuyController] Eyedropper warning: " + t.getMessage());
            return false;
        }
    }

    private static bd findTopBuildingAtScreen(be city, int gx, int gy) throws IllegalAccessException {
        bd[] yd = (bd[]) fieldBeYd.get(city);
        if (yd == null) return null;
        float scale = s.BL / 100.0f;
        int camX = fieldSBH.getInt(null);
        int camY = fieldSBI.getInt(null);
        bd best = null;
        int bestDepth = Integer.MIN_VALUE;

        for (bd cand : yd) {
            if (cand == null || fieldBdWL.getBoolean(cand)) continue;
            int wu = fieldBdWU.getInt(cand);
            if (wu == 1 || wu == 100) continue;
            int wx = fieldBdWX.getInt(cand);
            int io = fieldCIo.getInt(cand);
            int ip = fieldCIp.getInt(cand);
            int xd = Math.max(1, fieldBdXd.getInt(cand));
            float cx = (io + xd * 48f) * scale - camX;
            float cy = ip * scale - camY;
            float hw = xd * 48f * scale;
            float hh = xd * 24f * scale;
            if (hw > 0.1f && hh > 0.1f && (Math.abs(gx - cx) / hw + Math.abs(gy - cy) / hh) <= 1.05f) {
                int depth = (ip << 10) + io + (wx == 300 ? -500000 : 0);
                if (depth >= bestDepth) {
                    bestDepth = depth;
                    best = cand;
                }
            }
        }
        return best;
    }

    // =========================================================================
    // Input & Top Toolbar Handling during Shop Placement (be.YY == 2)
    // =========================================================================

    public static void onMouseMove(int gx, int gy) {
        if (!isToolbarVisible()) {
            hoveredBtn = BTN_NONE;
            return;
        }
        hoveredBtn = hitTestToolbar(gx, gy);
    }

    public static boolean onMouseDown(int gx, int gy) {
        if (!isToolbarVisible()) {
            return false;
        }
        int hit = hitTestToolbar(gx, gy);
        if (hit != BTN_NONE) {
            pressedBtn = hit;
            hoveredBtn = hit;
            mouseDownOwned = true;
            return true;
        }
        return false;
    }

    public static boolean onMouseUp(int gx, int gy) {
        if (!mouseDownOwned) {
            return false;
        }
        mouseDownOwned = false;
        int wasPressed = pressedBtn;
        pressedBtn = BTN_NONE;
        if (wasPressed > 0 && isToolbarVisible() && hitTestToolbar(gx, gy) == wasPressed) {
            executeToolbarAction(wasPressed);
        }
        return true;
    }

    public static boolean onKeyPress(int key, int gx, int gy) {
        if (key == GLFW.GLFW_KEY_B && !isShopPlacementActive()) {
            return triggerEyedropperCloneAt(gx, gy);
        }
        if (!isToolbarVisible()) {
            return false;
        }
        switch (key) {
            case GLFW.GLFW_KEY_C -> {
                continuousBuyEnabled = !continuousBuyEnabled;
                playSoundSafe(1);
                return true;
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                confirmCurrentGhostIfValid();
                return true;
            }
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_BACKSPACE -> {
                cancelCurrentGhostAndStop();
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static void executeToolbarAction(int btn) {
        switch (btn) {
            case BTN_TOGGLE_CHAIN -> {
                continuousBuyEnabled = !continuousBuyEnabled;
                playSoundSafe(1);
            }
            case BTN_CONFIRM_PLACE -> confirmCurrentGhostIfValid();
            case BTN_STOP_BUY -> cancelCurrentGhostAndStop();
            default -> {
            }
        }
    }

    private static void confirmCurrentGhostIfValid() {
        try {
            be city = s.ec();
            if (city == null || fieldBeZe.get(city) == null) return;
            if (!be.Zh && !s.fD()) {
                s.eq();
                city.kR();
                syncPlacementState();
            } else {
                playSoundSafe(24);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void cancelCurrentGhostAndStop() {
        try {
            be city = s.ec();
            if (city != null && !s.fD()) {
                clearTracking();
                resetStepMemory();
                s.eq();
                city.kS();
                playSoundSafe(16);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void renderToolbar(float aspect) {
        if (!isToolbarVisible()) {
            return;
        }
        boolean pt = StartupScreen.isPortugueseUi() || GameStateBridge.getCurrentGameLanguageJl() == 5;
        ensureToolbarTexture(pt);
        if (texToolbar != 0) {
            float barW = currentBarBaseW * aspect;
            float barX = (RenderViewport.getLogicalWidth() - barW) * 0.5f;
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texToolbar);
            GL11.glColor4f(1f, 1f, 1f, 1f);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2f(0f, 0f);
            GL11.glVertex2f(barX, BAR_TOP_Y);
            GL11.glTexCoord2f(1f, 0f);
            GL11.glVertex2f(barX + barW, BAR_TOP_Y);
            GL11.glTexCoord2f(1f, 1f);
            GL11.glVertex2f(barX + barW, BAR_TOP_Y + BAR_BASE_H);
            GL11.glTexCoord2f(0f, 1f);
            GL11.glVertex2f(barX, BAR_TOP_Y + BAR_BASE_H);
            GL11.glEnd();
        }
    }

    private static int hitTestToolbar(int gx, int gy) {
        if (gy < BAR_TOP_Y - 2f || gy > BAR_TOP_Y + BAR_BASE_H + 2f) {
            return BTN_NONE;
        }
        float sx = RenderViewport.getScaleX();
        float sy = RenderViewport.getScaleY();
        float aspect = (sx > 0.001f && sy > 0.001f) ? Math.max(0.65f, Math.min(1.25f, sy / sx)) : 1.0f;
        float barW = currentBarBaseW * aspect;
        float barX = (RenderViewport.getLogicalWidth() - barW) * 0.5f;
        if (gx < barX || gx > barX + barW) {
            return BTN_NONE;
        }
        float lx = (gx - barX) / aspect;
        float ly = gy - BAR_TOP_Y;
        for (HitZone z : hitZones) {
            if (z.contains(lx, ly)) {
                return z.id();
            }
        }
        return -1;
    }

    private static int computeAffordableCopies(int wx) {
        try {
            int aaBase = fieldSAA.getInt(null);
            int currType = (Integer) methodBeBf.invoke(null, wx, aaBase + 6);
            int unitPrice = (Integer) methodBeBf.invoke(null, wx, aaBase + 10);
            if (currType == -1) return 0;
            if (unitPrice <= 0) return 99;
            int balance = (Integer) methodSDm.invoke(null, currType == 0 ? fieldSCa.getInt(null) : fieldSCc.getInt(null));
            return Math.max(0, Math.min(999, balance / unitPrice));
        } catch (Throwable ignored) {
            return 1;
        }
    }

    private static String safeItemName(int wx, boolean pt) {
        try {
            String raw = aa.eh(wx);
            if (raw != null && !raw.isBlank()) {
                String clean = raw.replace('\n', ' ').trim();
                return clean.length() > 22 ? clean.substring(0, 21) + "…" : clean;
            }
        } catch (Throwable ignored) {
        }
        return pt ? "Construção" : "Building";
    }

    private static void ensureToolbarTexture(boolean pt) {
        int wx = trackedWx;
        try {
            be city = s.ec();
            if (city != null && fieldBeZe.get(city) != null) {
                wx = fieldBdWX.getInt(fieldBeZe.get(city));
            }
        } catch (Throwable ignored) {
        }
        int afford = computeAffordableCopies(wx);
        boolean validSpot = !be.Zh;
        String key = (pt ? "PT|" : "EN|") + wx + "|" + afford + "|" + (continuousBuyEnabled ? "ON|" : "1X|")
                + (validSpot ? "V|" : "B|") + hoveredBtn + "|" + pressedBtn;
        if (Objects.equals(key, cachedBarKey) && texToolbar != 0) {
            return;
        }
        cachedBarKey = key;
        if (texToolbar != 0) {
            GL11.glDeleteTextures(texToolbar);
        }
        texToolbar = uploadRgba(buildToolbarImage(pt, wx, afford, validSpot));
    }

    private static BufferedImage buildToolbarImage(boolean pt, int wx, int afford, boolean validSpot) {
        final int S = 3;
        hitZones.clear();

        record Pill(int id, String label, Color top, Color bot, Color text, boolean enabled) {
        }

        String itemName = safeItemName(wx, pt);
        String status = itemName + " (×" + afford + ")";

        List<Pill> pills = new ArrayList<>();
        pills.add(new Pill(
                BTN_TOGGLE_CHAIN,
                continuousBuyEnabled
                        ? (pt ? "Compra Contínua: ON (C)" : "Chain Buy: ON (C)")
                        : (pt ? "Compra: 1 por vez (C)" : "Buy: Single 1x (C)"),
                continuousBuyEnabled ? new Color(0x3B, 0x82, 0xF6) : new Color(0xF1, 0xF5, 0xF9),
                continuousBuyEnabled ? new Color(0x1D, 0x4E, 0xD8) : new Color(0xE2, 0xE8, 0xF0),
                continuousBuyEnabled ? Color.WHITE : new Color(0x33, 0x41, 0x55),
                true
        ));
        pills.add(new Pill(
                BTN_CONFIRM_PLACE,
                pt ? "Colocar (Espaço)" : "Place (Space)",
                validSpot ? new Color(0x34, 0xD3, 0x99) : new Color(0xE2, 0xE8, 0xF0),
                validSpot ? new Color(0x16, 0xA3, 0x4A) : new Color(0xCB, 0xD5, 0xE1),
                validSpot ? Color.WHITE : new Color(0x94, 0xA3, 0xB8),
                validSpot
        ));
        pills.add(new Pill(
                BTN_STOP_BUY,
                pt ? "Parar (ESC)" : "Stop (ESC)",
                new Color(0xFE, 0xE2, 0xE2), new Color(0xFE, 0xCA, 0xCA), new Color(0xB9, 0x1C, 0x1C),
                true
        ));

        BufferedImage probe = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        Font statusFont = new Font("SansSerif", Font.BOLD, 12 * S);
        Font pillFont = new Font("SansSerif", Font.BOLD, 11 * S);
        FontMetrics fmStatus = pg.getFontMetrics(statusFont);
        FontMetrics fmPill = pg.getFontMetrics(pillFont);

        float statusW = (fmStatus.stringWidth(status) / (float) S) + 18f;
        float totalW = 12f + statusW + 6f;
        float[] pWidths = new float[pills.size()];
        for (int i = 0; i < pills.size(); i++) {
            pWidths[i] = (fmPill.stringWidth(pills.get(i).label()) / (float) S) + 18f;
            totalW += pWidths[i] + (i + 1 < pills.size() ? 5f : 0f);
        }
        totalW += 12f;
        pg.dispose();

        currentBarBaseW = Math.max(220, Math.min(720, (int) Math.ceil(totalW)));
        int imgW = currentBarBaseW * S;
        int imgH = BAR_BASE_H * S;

        BufferedImage img = new BufferedImage(imgW, imgH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int pad = 2 * S;
        int arc = 18 * S;
        int cardW = imgW - pad * 2;
        int cardH = imgH - pad * 2 - 2 * S;

        g.setColor(new Color(15, 23, 42, 68));
        g.fillRoundRect(pad, pad + 2 * S, cardW, cardH, arc, arc);
        g.setColor(new Color(255, 255, 255, 246));
        g.fillRoundRect(pad, pad, cardW, cardH, arc, arc);
        g.setColor(new Color(0xCB, 0xD5, 0xE1));
        g.setStroke(new BasicStroke(1.3f * S));
        g.drawRoundRect(pad, pad, cardW, cardH, arc, arc);

        float curX = 8f;
        float pillY = 5.5f;
        float pillH = 23f;

        int sx = Math.round(curX * S);
        int sy = Math.round(pillY * S);
        int sw = Math.round(statusW * S);
        int sh = Math.round(pillH * S);
        g.setColor(new Color(0x0F, 0x17, 0x2A, 18));
        g.fillRoundRect(sx, sy, sw, sh, 12 * S, 12 * S);
        g.setFont(statusFont);
        g.setColor(new Color(0x0F, 0x17, 0x2A));
        g.drawString(status, sx + (sw - fmStatus.stringWidth(status)) / 2, sy + (sh - fmStatus.getHeight()) / 2 + fmStatus.getAscent());
        curX += statusW + 6f;

        for (int i = 0; i < pills.size(); i++) {
            Pill p = pills.get(i);
            float pw = pWidths[i];
            boolean isHov = p.enabled() && hoveredBtn == p.id();
            boolean isPrs = p.enabled() && pressedBtn == p.id();
            int px = Math.round(curX * S);
            int py = Math.round((pillY + (isPrs ? 1.0f : 0f)) * S);
            int ipw = Math.round(pw * S);
            int iph = Math.round(pillH * S);
            int pArc = 12 * S;

            Color cTop = isHov ? brighten(p.top(), 14) : p.top();
            Color cBot = isHov ? brighten(p.bot(), 14) : p.bot();
            g.setPaint(new GradientPaint(0, py, cTop, 0, py + iph, cBot));
            g.fill(new RoundRectangle2D.Float(px, py, ipw, iph, pArc, pArc));
            g.setColor(new Color(15, 23, 42, isHov ? 42 : 24));
            g.setStroke(new BasicStroke(1.0f * S));
            g.draw(new RoundRectangle2D.Float(px, py, ipw, iph, pArc, pArc));

            g.setFont(pillFont);
            g.setColor(p.text());
            g.drawString(p.label(), px + (ipw - fmPill.stringWidth(p.label())) / 2, py + (iph - fmPill.getHeight()) / 2 + fmPill.getAscent());

            if (p.enabled()) {
                hitZones.add(new HitZone(p.id(), curX, pillY - 2f, pw, pillH + 4f));
            }
            curX += pw + 5f;
        }

        g.dispose();
        return img;
    }

    private static Color brighten(Color c, int d) {
        return new Color(Math.min(255, c.getRed() + d), Math.min(255, c.getGreen() + d), Math.min(255, c.getBlue() + d), c.getAlpha());
    }

    private static int uploadRgba(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] argb = new int[w * h];
        img.getRGB(0, 0, w, h, argb, 0, w);
        ByteBuffer rgba = BufferUtils.createByteBuffer(w * h * 4);
        for (int px : argb) {
            rgba.put((byte) ((px >> 16) & 0xFF));
            rgba.put((byte) ((px >> 8) & 0xFF));
            rgba.put((byte) (px & 0xFF));
            rgba.put((byte) ((px >> 24) & 0xFF));
        }
        rgba.flip();
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba);
        return tex;
    }

    private static boolean isFootprintFree(int[][] yl, int tx0, int ty0, int xd) {
        if (tx0 < 0 || tx0 + xd > 66 || ty0 - xd + 1 < 0 || ty0 >= 66) {
            return false;
        }
        for (int r = ty0 - xd + 1; r <= ty0; r++) {
            for (int c = tx0; c < tx0 + xd; c++) {
                if ((yl[r][c] & 0xFF) != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean touchesRoad(int[][] yl, int tx0, int ty0, int xd) {
        int rMin = ty0 - xd + 1;
        int rMax = ty0;
        int cMin = tx0;
        int cMax = tx0 + xd - 1;
        for (int c = cMin; c <= cMax; c++) {
            if (isRoadCell(yl, rMin - 1, c) || isRoadCell(yl, rMax + 1, c)) return true;
        }
        for (int r = rMin; r <= rMax; r++) {
            if (isRoadCell(yl, r, cMin - 1) || isRoadCell(yl, r, cMax + 1)) return true;
        }
        return false;
    }

    private static boolean isRoadCell(int[][] yl, int r, int c) {
        return r >= 0 && r < 66 && c >= 0 && c < 66 && (yl[r][c] & 0xFF) == 1;
    }

    private static int worldToTileX(int wx, int wy, int zy, int zz) {
        return ((wx + 1 - zy) * 24 + (wy - zz) * 48) / 2304;
    }

    private static int worldToTileY(int wx, int wy, int zy, int zz) {
        return ((wy - zz) * 48 - (wx + 1 - zy) * 24) / 2304;
    }

    private static int tileToWorldX(int tx, int ty, int zy) {
        return zy + (tx - ty) * 48 - 48;
    }

    private static int tileToWorldY(int tx, int ty, int zz) {
        return zz + (tx + ty) * 24 + 24;
    }

    private static void playSoundSafe(int sfxId) {
        try {
            s.ao(sfxId, 1);
        } catch (Throwable ignored) {
        }
    }
}
