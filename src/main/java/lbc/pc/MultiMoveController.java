package lbc.pc;

import com.gameloft.android.GAND.GloftLCEF.S800x480.aa;
import com.gameloft.android.GAND.GloftLCEF.S800x480.bd;
import com.gameloft.android.GAND.GloftLCEF.S800x480.be;
import com.gameloft.android.GAND.GloftLCEF.S800x480.q;
import com.gameloft.android.GAND.GloftLCEF.S800x480.s;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.BufferUtils;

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
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Smart Multi-Item Selection & Group Relocation ("Mover em Lote Inteligente") for Little Big City PC.
 *
 * Features:
 *  - Marquee drag-box selection, Shift/Ctrl+Click additive toggle, Category Filter (All / Farms /
 *    Decorations / Buildings / Roads), and 1-click "Same Type" smart expansion (screen -> full city).
 *  - Two intelligent placement modes while carrying:
 *      1) Keep Layout (Manter Formato): preserves exact relative isometric tile offsets.
 *      2) Smart Grid (Grade Inteligente): packs items into a clean, resizable isometric rectangle
 *         (adjustable columns via Q/E or -/+, transposable street axis via R) and automatically
 *         flows around obstacles (trees, roads, rivers) on the 66x66 grid.
 *  - 100% Save-Safe & Atomic: never mutates bd.WU to floating state 4 (avoiding be.fg single-YZ/Za bug),
 *    validates every Xd x Xd sub-tile against be.Yl before commit, and atomically restores exact
 *    original (iO, iP) + rebuilds occupancy/road/bonus/traffic graphs on cancel, dialog, or exit.
 */
public final class MultiMoveController {
    // Category filters during selection
    public static final int FILTER_ALL = 0;       // Everything movable EXCEPT roads (keeps streets safe!)
    public static final int FILTER_FARMS = 1;     // Empty & planted farm plots (WY == 5)
    public static final int FILTER_DECOS = 2;     // Trees & decorations (WY == 3 && WX != 300)
    public static final int FILTER_BUILDINGS = 3; // Houses, shops, community, wonders, leisure
    public static final int FILTER_ROADS = 4;     // Asphalt street tiles (WX == 300)

    // Toolbar button IDs
    private static final int BAR_BTN_NONE = 0;
    private static final int BAR_BTN_ENTER_MULTI = 1;
    private static final int BAR_BTN_SAME_NATIVE = 2;
    private static final int BAR_BTN_FILTER = 3;
    private static final int BAR_BTN_SAME_TYPE = 4;
    private static final int BAR_BTN_START_MOVE = 5;
    private static final int BAR_BTN_EXIT = 6;
    private static final int BAR_BTN_TOGGLE_GRID = 7;
    private static final int BAR_BTN_COLS_MINUS = 8;
    private static final int BAR_BTN_COLS_PLUS = 9;
    private static final int BAR_BTN_ROTATE_AXIS = 10;
    private static final int BAR_BTN_CANCEL_CARRY = 11;
    private static final int BAR_BTN_CLONE_NATIVE = 12;
    private static final int BAR_BTN_SELECT_MODE = 13;
    private static final int BAR_BTN_CONNECTED_BLOCK = 14;

    public static final int SELECT_MODE_ISO_GRID = 0; // 45-degree isometric tile rectangle (zero diagonal staircase!)
    public static final int SELECT_MODE_BRUSH = 1;    // Freehand paint / eraser brush over items

    private static boolean initialized = false;

    // Reflection handles into obfuscated engine classes
    private static Field fieldCIo;
    private static Field fieldCIp;
    private static Field fieldCIw;

    private static Field fieldBdWL;
    private static Field fieldBdWU;
    private static Field fieldBdWX;
    private static Field fieldBdWY;
    private static Field fieldBdXd;
    private static Field fieldBdWM;
    private static Method methodBdKk;
    private static Method methodBdJW;

    private static Field fieldBeYd;
    private static Field fieldBeYY;
    private static Field fieldBeZe;
    private static Field fieldBeZy;
    private static Field fieldBeZz;
    private static Field fieldBeYl;
    private static Method methodBeZ;
    private static Method methodBeKw;
    private static Method methodBeKD;
    private static Method methodBeKE;
    private static Method methodBeKN;
    private static Method methodBeSetState;

    private static Field fieldSBH;
    private static Field fieldSBI;
    private static Field fieldSCR;
    private static Field fieldSCB;
    private static Method methodAzH;

    // Live controller state
    private static volatile boolean multiMoveActive = false;
    private static volatile boolean carrying = false;
    private static int selectionMode = SELECT_MODE_ISO_GRID;
    private static int categoryFilter = FILTER_ALL;
    private static boolean smartGridMode = false;
    private static int gridCols = 4;
    private static boolean axisTransposed = false;
    private static boolean lastSameTypeWasScreenOnly = false;

    private static final Set<bd> selectedSet = new LinkedHashSet<>();
    private static final Set<bd> preDragSnapshot = new LinkedHashSet<>();
    private static final List<bd> lastBoxCapturedRaw = new ArrayList<>();
    private static final List<CarriedEntry> carryEntries = new ArrayList<>();

    private static int anchorOrigTx = 0;
    private static int anchorOrigTy = 0;
    private static boolean allCarryValid = false;
    private static int blockedCarryCount = 0;

    // Mouse / isometric marquee / brush interaction state
    private static int lastCursorGx = 400;
    private static int lastCursorGy = 240;
    private static bd hoveredMapItem = null;

    private static boolean mouseDownOwned = false;
    private static int pressedBarBtn = BAR_BTN_NONE;
    private static int hoveredBarBtn = BAR_BTN_NONE;
    private static boolean draggingBox = false;
    private static boolean brushErasing = false;
    private static boolean mouseDownShift = false;
    private static int dragStartGx = 0;
    private static int dragStartGy = 0;
    private static int dragCurGx = 0;
    private static int dragCurGy = 0;
    private static bd dragStartItem = null;
    private static int dragIsoMinTx = 0;
    private static int dragIsoMaxTx = 0;
    private static int dragIsoMinTy = 0;
    private static int dragIsoMaxTy = 0;
    private static boolean dragIsoBoundsValid = false;

    // Double-click to lift group cleanly while single-click adds/removes individual items without Shift!
    private static bd lastSingleClickedItem = null;
    private static long lastSingleClickMs = 0L;

    // Cached 3x-supersampled toolbar texture & clickable hit zones (in unscaled bar width 0..barBaseW)
    private static int texToolbar = 0;
    private static String cachedToolbarKey = "";
    private static int currentBarBaseW = 420;
    private static final int BAR_BASE_H = 36;
    private static final float BAR_TOP_Y = 43f;
    private static final List<BarHitZone> barHitZones = new ArrayList<>();

    private record BarHitZone(int id, float x, float y, float w, float h) {
        boolean contains(float lx, float ly) {
            return lx >= x && lx <= x + w && ly >= y && ly <= y + h;
        }
    }

    private static final class CarriedEntry {
        final bd item;
        final int xd;
        final int wx;
        final int wy;
        final int origIO;
        final int origIP;
        final int origTx;
        final int origTy;
        int candIO;
        int candIP;
        boolean validHere;

        CarriedEntry(bd item, int xd, int wx, int wy, int origIO, int origIP, int origTx, int origTy) {
            this.item = item;
            this.xd = xd;
            this.wx = wx;
            this.wy = wy;
            this.origIO = origIO;
            this.origIP = origIP;
            this.origTx = origTx;
            this.origTy = origTy;
            this.candIO = origIO;
            this.candIP = origIP;
            this.validHere = true;
        }
    }

    private MultiMoveController() {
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
            fieldCIw = cClass.getDeclaredField("iW");
            fieldCIw.setAccessible(true);

            fieldBdWL = bd.class.getDeclaredField("WL");
            fieldBdWL.setAccessible(true);
            fieldBdWU = bd.class.getDeclaredField("WU");
            fieldBdWU.setAccessible(true);
            fieldBdWX = bd.class.getDeclaredField("WX");
            fieldBdWX.setAccessible(true);
            fieldBdWY = bd.class.getDeclaredField("WY");
            fieldBdWY.setAccessible(true);
            fieldBdXd = bd.class.getDeclaredField("Xd");
            fieldBdXd.setAccessible(true);
            fieldBdWM = bd.class.getDeclaredField("WM");
            fieldBdWM.setAccessible(true);
            methodBdKk = bd.class.getDeclaredMethod("kk");
            methodBdKk.setAccessible(true);
            methodBdJW = bd.class.getDeclaredMethod("jW");
            methodBdJW.setAccessible(true);

            fieldBeYd = be.class.getDeclaredField("Yd");
            fieldBeYd.setAccessible(true);
            fieldBeYY = be.class.getDeclaredField("YY");
            fieldBeYY.setAccessible(true);
            fieldBeZe = be.class.getDeclaredField("Ze");
            fieldBeZe.setAccessible(true);
            fieldBeZy = be.class.getDeclaredField("Zy");
            fieldBeZy.setAccessible(true);
            fieldBeZz = be.class.getDeclaredField("Zz");
            fieldBeZz.setAccessible(true);
            fieldBeYl = be.class.getDeclaredField("Yl");
            fieldBeYl.setAccessible(true);

            methodBeZ = be.class.getDeclaredMethod("z", int.class, int.class, int.class);
            methodBeZ.setAccessible(true);
            methodBeKw = be.class.getDeclaredMethod("kw");
            methodBeKw.setAccessible(true);
            methodBeKD = be.class.getDeclaredMethod("kD");
            methodBeKD.setAccessible(true);
            methodBeKE = be.class.getDeclaredMethod("kE");
            methodBeKE.setAccessible(true);
            methodBeKN = be.class.getDeclaredMethod("kN");
            methodBeKN.setAccessible(true);
            methodBeSetState = be.class.getDeclaredMethod("setState", int.class);
            methodBeSetState.setAccessible(true);

            fieldSBH = s.class.getDeclaredField("BH");
            fieldSBH.setAccessible(true);
            fieldSBI = s.class.getDeclaredField("BI");
            fieldSBI.setAccessible(true);
            fieldSCR = s.class.getDeclaredField("CR");
            fieldSCR.setAccessible(true);
            fieldSCB = s.class.getDeclaredField("CB");
            fieldSCB.setAccessible(true);

            Class<?> azClass = Class.forName("com.gameloft.android.GAND.GloftLCEF.S800x480.az");
            methodAzH = azClass.getDeclaredMethod("h", bd.class);
            methodAzH.setAccessible(true);
        } catch (Throwable t) {
            System.err.println("[MultiMoveController] Init warning: " + t.getMessage());
        }
    }

    public static boolean isActive() {
        return multiMoveActive;
    }

    public static boolean isCarrying() {
        return multiMoveActive && carrying;
    }

    private static boolean isOwnCityInteractive() {
        ensureInit();
        try {
            boolean visiting = fieldSCR != null && fieldSCR.getBoolean(null);
            return s.AZ == 25 && !s.IQ && !aa.Os && !visiting && !s.BB && s.ec() != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isNativeMoveModeActive() {
        if (!isOwnCityInteractive() || fieldBeYY == null) return false;
        try {
            be city = s.ec();
            return city != null && fieldBeYY.getInt(city) == 1;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static bd getNativePickedItem() {
        if (fieldBeZe == null) return null;
        try {
            be city = s.ec();
            return city != null ? (bd) fieldBeZe.get(city) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isToolbarVisible() {
        return isOwnCityInteractive() && (multiMoveActive || isNativeMoveModeActive());
    }

    /**
     * Atomically cancels any in-progress carry and exits Multi-Move so game saves, dialogs,
     * pause menus, or window shutdowns ALWAYS see 100% valid, committed grid positions.
     */
    public static void abortCarryAndExit() {
        if (carrying) {
            cancelCarryRestorePositions();
        }
        multiMoveActive = false;
        carrying = false;
        draggingBox = false;
        mouseDownOwned = false;
        pressedBarBtn = BAR_BTN_NONE;
        hoveredBarBtn = BAR_BTN_NONE;
        hoveredMapItem = null;
        selectedSet.clear();
        lastBoxCapturedRaw.clear();
    }

    public static boolean toggleMultiMove() {
        ensureInit();
        if (multiMoveActive) {
            abortCarryAndExit();
            playSoundSafe(16);
            return false;
        }
        if (!isOwnCityInteractive()) {
            return false;
        }
        enterMultiMoveFromCurrentState(false);
        return true;
    }

    private static void enterMultiMoveFromCurrentState(boolean expandNativeToSameType) {
        ensureInit();
        be city = s.ec();
        if (city == null) return;

        bd seedItem = null;
        try {
            int yy = fieldBeYY.getInt(city);
            if (yy == 1) {
                bd ze = (bd) fieldBeZe.get(city);
                if (ze != null) {
                    seedItem = ze;
                    methodBeKN.invoke(city); // Restores Ze cleanly to (YZ, Za) and re-commits its grid cell
                }
                methodBeSetState.invoke(city, 0);
            } else if (yy != 0) {
                return; // Don't interrupt active Shop Buy/Sell confirmation modes (YY == 2, 3, 4, 5)
            }
        } catch (Throwable ignored) {
        }

        multiMoveActive = true;
        carrying = false;
        draggingBox = false;
        selectedSet.clear();
        lastBoxCapturedRaw.clear();
        lastSameTypeWasScreenOnly = false;

        if (seedItem != null && isItemMovable(seedItem, true)) {
            try {
                int wx = fieldBdWX.getInt(seedItem);
                if (wx == 300) {
                    categoryFilter = FILTER_ROADS;
                } else if (categoryFilter == FILTER_ROADS) {
                    categoryFilter = FILTER_ALL;
                }
            } catch (Throwable ignored) {
            }
            selectedSet.add(seedItem);
            if (expandNativeToSameType) {
                selectSameTypeInternal();
            }
        } else if (categoryFilter == FILTER_ROADS) {
            categoryFilter = FILTER_ALL;
        }
        playSoundSafe(1);
    }

    /**
     * Called once per frame on the main game thread.
     * Enforces save-safety invariants and updates floating group positions smoothly when panning with WASD/Right-Click.
     */
    public static void tickPerFrame(int cursorGx, int cursorGy) {
        lastCursorGx = cursorGx;
        lastCursorGy = cursorGy;

        if (!multiMoveActive && !isNativeMoveModeActive()) {
            return;
        }
        if (!isOwnCityInteractive()) {
            if (multiMoveActive) {
                abortCarryAndExit();
            }
            return;
        }

        // Prune any item that became null or detached
        if (multiMoveActive && !carrying && !selectedSet.isEmpty()) {
            selectedSet.removeIf(item -> !isItemStillInCity(item));
        }

        if (multiMoveActive && carrying) {
            updateCarryPreview(cursorGx, cursorGy);
        } else if (multiMoveActive && !draggingBox) {
            hoveredMapItem = findTopMovableAtScreen(cursorGx, cursorGy);
        } else {
            hoveredMapItem = null;
        }
    }

    public static void onMouseMove(int gx, int gy) {
        lastCursorGx = gx;
        lastCursorGy = gy;

        if (!isToolbarVisible()) {
            hoveredBarBtn = BAR_BTN_NONE;
            return;
        }
        hoveredBarBtn = hitTestToolbar(gx, gy);

        if (draggingBox && multiMoveActive && !carrying) {
            dragCurGx = gx;
            dragCurGy = gy;
            if (selectionMode == SELECT_MODE_BRUSH) {
                if (Math.hypot(dragCurGx - dragStartGx, dragCurGy - dragStartGy) >= 4.0) {
                    applyBrushStrokeAt(gx, gy);
                }
            } else if (Math.hypot(dragCurGx - dragStartGx, dragCurGy - dragStartGy) >= 6.0) {
                applyIsometricGridSelection(dragStartGx, dragStartGy, dragCurGx, dragCurGy);
            }
        } else if (multiMoveActive && carrying) {
            updateCarryPreview(gx, gy);
        }
    }

    public static boolean onMouseDown(int gx, int gy, boolean shiftOrCtrlHeld) {
        lastCursorGx = gx;
        lastCursorGy = gy;

        if (!isOwnCityInteractive()) {
            return false;
        }

        // 1. Check Top Multi-Move Bar clicks first (both in passive YY==1 prompt and active Multi-Move)
        if (isToolbarVisible()) {
            int hitBar = hitTestToolbar(gx, gy);
            if (hitBar != BAR_BTN_NONE) {
                pressedBarBtn = hitBar;
                hoveredBarBtn = hitBar;
                mouseDownOwned = true;
                return true;
            }
        }

        // 2. Shift/Ctrl + Left-Drag shortcut directly from normal City View (YY == 0) or native Move Mode (YY == 1)!
        if (!multiMoveActive && shiftOrCtrlHeld) {
            be city = s.ec();
            try {
                int yy = fieldBeYY.getInt(city);
                if (yy == 0 || yy == 1) {
                    enterMultiMoveFromCurrentState(false);
                }
            } catch (Throwable ignored) {
            }
        }

        if (!multiMoveActive) {
            return false;
        }

        // 3. Inside active Multi-Move: own all map left-clicks so buildings never trigger harvest/dialogs!
        mouseDownOwned = true;
        pressedBarBtn = BAR_BTN_NONE;
        mouseDownShift = shiftOrCtrlHeld;

        if (carrying) {
            // Left-click drops the group if all footprints are valid!
            updateCarryPreview(gx, gy);
            if (allCarryValid) {
                commitCarryPlacement();
            } else {
                playSoundSafe(24); // Blocked placement buzz
            }
            return true;
        }

        // SELECTING phase: prepare isometric marquee or freehand paint/erase brush
        dragStartGx = gx;
        dragStartGy = gy;
        dragCurGx = gx;
        dragCurGy = gy;
        dragStartItem = findTopMovableAtScreen(gx, gy);
        dragIsoBoundsValid = false;
        preDragSnapshot.clear();
        preDragSnapshot.addAll(selectedSet);
        if (selectionMode == SELECT_MODE_BRUSH) {
            brushErasing = (dragStartItem != null && selectedSet.contains(dragStartItem));
        }
        draggingBox = true;
        return true;
    }

    public static boolean onMouseUp(int gx, int gy, boolean shiftOrCtrlHeld) {
        lastCursorGx = gx;
        lastCursorGy = gy;
        if (!mouseDownOwned) {
            return false;
        }
        mouseDownOwned = false;

        if (pressedBarBtn != BAR_BTN_NONE) {
            int wasBtn = pressedBarBtn;
            pressedBarBtn = BAR_BTN_NONE;
            if (isToolbarVisible() && hitTestToolbar(gx, gy) == wasBtn) {
                executeToolbarButton(wasBtn);
            }
            return true;
        }

        if (!multiMoveActive) {
            draggingBox = false;
            dragIsoBoundsValid = false;
            return true;
        }

        if (draggingBox) {
            draggingBox = false;
            dragIsoBoundsValid = false;
            double dist = Math.hypot(gx - dragStartGx, gy - dragStartGy);
            if (dist >= 6.0) {
                if (selectionMode == SELECT_MODE_BRUSH) {
                    applyBrushStrokeAt(gx, gy);
                } else {
                    applyIsometricGridSelection(dragStartGx, dragStartGy, gx, gy);
                }
                if (!selectedSet.isEmpty()) {
                    playSoundSafe(15);
                }
            } else {
                handleSingleMapClick(gx, gy);
            }
        }
        return true;
    }

    public static boolean onKeyPress(int key, int mods) {
        if (!isOwnCityInteractive()) {
            return false;
        }

        // 'M' toggles Multi-Move anytime on the city map (when not in Shop placement YY == 2/3/4/5)
        if (key == GLFW.GLFW_KEY_M) {
            be city = s.ec();
            try {
                int yy = city != null ? fieldBeYY.getInt(city) : -1;
                if (multiMoveActive || yy == 0 || yy == 1) {
                    toggleMultiMove();
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }

        // 'N' in native Move Mode when a single item is picked -> instant "Select Same Type"!
        if (!multiMoveActive && isNativeMoveModeActive() && key == GLFW.GLFW_KEY_N) {
            if (getNativePickedItem() != null) {
                enterMultiMoveFromCurrentState(true);
                return true;
            }
        }

        if (!multiMoveActive) {
            return false;
        }

        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_BACKSPACE -> {
                if (carrying) {
                    cancelCarryRestorePositions();
                    playSoundSafe(16);
                } else {
                    abortCarryAndExit();
                    playSoundSafe(16);
                }
                return true;
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (carrying) {
                    updateCarryPreview(lastCursorGx, lastCursorGy);
                    if (allCarryValid) {
                        commitCarryPlacement();
                    } else {
                        playSoundSafe(24);
                    }
                } else if (!selectedSet.isEmpty()) {
                    startCarryingGroup(null);
                }
                return true;
            }
            case GLFW.GLFW_KEY_P -> {
                if (!carrying) {
                    selectionMode = (selectionMode == SELECT_MODE_ISO_GRID) ? SELECT_MODE_BRUSH : SELECT_MODE_ISO_GRID;
                    playSoundSafe(1);
                }
                return true;
            }
            case GLFW.GLFW_KEY_V -> {
                if (!carrying) {
                    selectConnectedClusterInternal();
                }
                return true;
            }
            case GLFW.GLFW_KEY_N -> {
                if (!carrying && !selectedSet.isEmpty()) {
                    selectSameTypeInternal();
                } else if (!carrying && hoveredMapItem != null) {
                    selectedSet.add(hoveredMapItem);
                    selectSameTypeInternal();
                }
                return true;
            }
            case GLFW.GLFW_KEY_F -> {
                if (!carrying) {
                    cycleFilterInternal();
                }
                return true;
            }
            case GLFW.GLFW_KEY_G -> {
                smartGridMode = !smartGridMode;
                if (carrying) {
                    updateCarryPreview(lastCursorGx, lastCursorGy);
                }
                playSoundSafe(1);
                return true;
            }
            case GLFW.GLFW_KEY_R -> {
                smartGridMode = true;
                axisTransposed = !axisTransposed;
                if (carrying) {
                    updateCarryPreview(lastCursorGx, lastCursorGy);
                }
                playSoundSafe(1);
                return true;
            }
            case GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_LEFT_BRACKET, GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_KP_SUBTRACT -> {
                adjustGridCols(-1);
                return true;
            }
            case GLFW.GLFW_KEY_E, GLFW.GLFW_KEY_RIGHT_BRACKET, GLFW.GLFW_KEY_EQUAL, GLFW.GLFW_KEY_KP_ADD -> {
                adjustGridCols(1);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static void executeToolbarButton(int btn) {
        switch (btn) {
            case BAR_BTN_ENTER_MULTI -> enterMultiMoveFromCurrentState(false);
            case BAR_BTN_SAME_NATIVE -> enterMultiMoveFromCurrentState(true);
            case BAR_BTN_CLONE_NATIVE -> SmartBuyController.triggerEyedropperCloneAt(lastCursorGx, lastCursorGy);
            case BAR_BTN_SELECT_MODE -> {
                selectionMode = (selectionMode == SELECT_MODE_ISO_GRID) ? SELECT_MODE_BRUSH : SELECT_MODE_ISO_GRID;
                playSoundSafe(1);
            }
            case BAR_BTN_CONNECTED_BLOCK -> selectConnectedClusterInternal();
            case BAR_BTN_FILTER -> cycleFilterInternal();
            case BAR_BTN_SAME_TYPE -> {
                if (!selectedSet.isEmpty()) {
                    selectSameTypeInternal();
                }
            }
            case BAR_BTN_START_MOVE -> {
                if (!selectedSet.isEmpty()) {
                    startCarryingGroup(null);
                }
            }
            case BAR_BTN_EXIT -> {
                abortCarryAndExit();
                playSoundSafe(16);
            }
            case BAR_BTN_TOGGLE_GRID -> {
                smartGridMode = !smartGridMode;
                if (carrying) {
                    updateCarryPreview(lastCursorGx, lastCursorGy);
                }
                playSoundSafe(1);
            }
            case BAR_BTN_COLS_MINUS -> adjustGridCols(-1);
            case BAR_BTN_COLS_PLUS -> adjustGridCols(1);
            case BAR_BTN_ROTATE_AXIS -> {
                smartGridMode = true;
                axisTransposed = !axisTransposed;
                if (carrying) {
                    updateCarryPreview(lastCursorGx, lastCursorGy);
                }
                playSoundSafe(1);
            }
            case BAR_BTN_CANCEL_CARRY -> {
                cancelCarryRestorePositions();
                playSoundSafe(16);
            }
            default -> {
            }
        }
    }

    private static void adjustGridCols(int delta) {
        smartGridMode = true;
        int maxCols = Math.max(1, carrying ? carryEntries.size() : Math.max(1, selectedSet.size()));
        gridCols = Math.max(1, Math.min(Math.min(28, maxCols), gridCols + delta));
        if (carrying) {
            updateCarryPreview(lastCursorGx, lastCursorGy);
        }
        playSoundSafe(1);
    }

    private static void cycleFilterInternal() {
        categoryFilter = (categoryFilter + 1) % 5;
        lastSameTypeWasScreenOnly = false;
        if (!lastBoxCapturedRaw.isEmpty()) {
            // Smart live re-filter of the last marquee box so you don't even have to redraw the box!
            selectedSet.clear();
            for (bd item : lastBoxCapturedRaw) {
                if (isItemStillInCity(item) && matchesCategoryFilter(item, categoryFilter)) {
                    selectedSet.add(item);
                }
            }
        } else if (!selectedSet.isEmpty()) {
            selectedSet.removeIf(item -> !matchesCategoryFilter(item, categoryFilter));
        }
        playSoundSafe(1);
    }

    /**
     * 1st click selects all matching items currently visible in the viewport;
     * 2nd consecutive click expands to ALL matching items across the entire city!
     */
    private static void selectSameTypeInternal() {
        be city = s.ec();
        if (city == null || selectedSet.isEmpty()) return;

        try {
            bd[] yd = (bd[]) fieldBeYd.get(city);
            if (yd == null) return;

            boolean matchAllFarms = false;
            Set<Integer> targetWxSet = new LinkedHashSet<>();
            for (bd sel : selectedSet) {
                int wx = fieldBdWX.getInt(sel);
                int wy = fieldBdWY.getInt(sel);
                if (wy == 5) {
                    matchAllFarms = true; // Smartly group empty soil (500) + planted crops (501..549) together!
                } else {
                    targetWxSet.add(wx);
                }
            }

            int beforeCount = selectedSet.size();
            boolean screenOnly = !lastSameTypeWasScreenOnly;
            int logW = RenderViewport.getLogicalWidth();
            int logH = RenderViewport.getLogicalHeight();

            for (int Pass = 0; Pass < 2; Pass++) {
                for (bd cand : yd) {
                    if (!isItemMovable(cand, targetWxSet.contains(300))) continue;
                    int wx = fieldBdWX.getInt(cand);
                    int wy = fieldBdWY.getInt(cand);
                    boolean matches = (matchAllFarms && wy == 5) || targetWxSet.contains(wx);
                    if (!matches) continue;

                    if (screenOnly) {
                        float[] center = getDiamondScreenCenter(cand);
                        if (center[0] < -40 || center[0] > logW + 40 || center[1] < -40 || center[1] > logH + 40) {
                            continue;
                        }
                    }
                    selectedSet.add(cand);
                }
                if (selectedSet.size() > beforeCount || !screenOnly) {
                    break;
                }
                // If all visible ones were already selected, automatically expand to the whole city!
                screenOnly = false;
            }
            lastSameTypeWasScreenOnly = screenOnly;
            lastBoxCapturedRaw.clear();
            playSoundSafe(15);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Forgiving Single-Click vs Double-Click:
     *  - Single click on an UNSELECTED item -> ADDS it to the selection (no Shift needed!).
     *  - Single click on a SELECTED item -> UNSELECTS just that 1 item so fixing extra tiles takes 1 click!
     *  - Double-click on an item -> immediately lifts the selected group to move!
     *  - Single click on empty grass -> clears selection.
     */
    private static void handleSingleMapClick(int gx, int gy) {
        lastSameTypeWasScreenOnly = false;
        bd hit = findTopMovableAtScreen(gx, gy);
        long now = System.currentTimeMillis();

        if (hit != null) {
            if (hit == lastSingleClickedItem && (now - lastSingleClickMs) <= 380L) {
                lastSingleClickedItem = null;
                lastSingleClickMs = 0L;
                selectedSet.add(hit);
                startCarryingGroup(hit);
                return;
            }
            lastSingleClickedItem = hit;
            lastSingleClickMs = now;

            if (selectedSet.contains(hit)) {
                selectedSet.remove(hit);
            } else {
                selectedSet.add(hit);
            }
            lastBoxCapturedRaw.clear();
            playSoundSafe(15);
        } else {
            lastSingleClickedItem = null;
            if (!mouseDownShift) {
                selectedSet.clear();
                lastBoxCapturedRaw.clear();
            }
        }
    }

    private static void applyBrushStrokeAt(int gx, int gy) {
        bd hit = findTopMovableAtScreen(gx, gy);
        if (hit == null) return;
        if (brushErasing) {
            selectedSet.remove(hit);
        } else if (matchesCategoryFilter(hit, categoryFilter)) {
            selectedSet.add(hit);
        }
        lastBoxCapturedRaw.clear();
        lastSameTypeWasScreenOnly = false;
    }

    /**
     * 45-Degree Isometric Tile-Aligned Selection:
     * Snaps the start & end points to the exact isometric grid bounds of the start/end items (or cursor tiles)
     * and selects ONLY items whose centers lie inside [minTx..maxTx] x [minTy..maxTy].
     * Eliminates 100% of diagonal screen-box staircase artifacts!
     */
    private static void applyIsometricGridSelection(int x1, int y1, int x2, int y2) {
        be city = s.ec();
        if (city == null) return;

        try {
            bd[] yd = (bd[]) fieldBeYd.get(city);
            if (yd == null) return;

            int zy = fieldBeZy.getInt(city);
            int zz = fieldBeZz.getInt(city);
            float scale = Math.max(0.1f, s.BL / 100.0f);
            int camX = getCamBH();
            int camY = getCamBI();

            int w1x = Math.round((x1 + camX) / scale);
            int w1y = Math.round((y1 + camY) / scale);
            int w2x = Math.round((x2 + camX) / scale);
            int w2y = Math.round((y2 + camY) / scale);

            int sMinTx, sMaxTx, sMinTy, sMaxTy;
            if (dragStartItem != null && isItemStillInCity(dragStartItem)) {
                int sio = fieldCIo.getInt(dragStartItem);
                int sip = fieldCIp.getInt(dragStartItem);
                int sxd = Math.max(1, fieldBdXd.getInt(dragStartItem));
                int stx = worldToTileX(sio, sip, zy, zz);
                int sty = worldToTileY(sio, sip, zy, zz);
                sMinTx = stx;
                sMaxTx = stx + sxd - 1;
                sMinTy = sty - sxd + 1;
                sMaxTy = sty;
            } else {
                int stx = Math.max(0, Math.min(65, worldToTileX(w1x, w1y, zy, zz)));
                int sty = Math.max(0, Math.min(65, worldToTileY(w1x, w1y, zy, zz)));
                sMinTx = sMaxTx = stx;
                sMinTy = sMaxTy = sty;
            }

            bd endItem = findTopMovableAtScreen(x2, y2);
            int eMinTx, eMaxTx, eMinTy, eMaxTy;
            if (endItem != null) {
                int eio = fieldCIo.getInt(endItem);
                int eip = fieldCIp.getInt(endItem);
                int exd = Math.max(1, fieldBdXd.getInt(endItem));
                int etx = worldToTileX(eio, eip, zy, zz);
                int ety = worldToTileY(eio, eip, zy, zz);
                eMinTx = etx;
                eMaxTx = etx + exd - 1;
                eMinTy = ety - exd + 1;
                eMaxTy = ety;
            } else {
                int etx = Math.max(0, Math.min(65, worldToTileX(w2x, w2y, zy, zz)));
                int ety = Math.max(0, Math.min(65, worldToTileY(w2x, w2y, zy, zz)));
                eMinTx = eMaxTx = etx;
                eMinTy = eMaxTy = ety;
            }

            dragIsoMinTx = Math.max(0, Math.min(sMinTx, eMinTx));
            dragIsoMaxTx = Math.min(65, Math.max(sMaxTx, eMaxTx));
            dragIsoMinTy = Math.max(0, Math.min(sMinTy, eMinTy));
            dragIsoMaxTy = Math.min(65, Math.max(sMaxTy, eMaxTy));
            dragIsoBoundsValid = true;

            selectedSet.clear();
            if (mouseDownShift) {
                selectedSet.addAll(preDragSnapshot);
            }
            lastBoxCapturedRaw.clear();

            for (bd cand : yd) {
                if (!isItemMovable(cand, true)) continue;
                int cio = fieldCIo.getInt(cand);
                int cip = fieldCIp.getInt(cand);
                int cxd = Math.max(1, fieldBdXd.getInt(cand));
                int ctx = worldToTileX(cio, cip, zy, zz);
                int cty = worldToTileY(cio, cip, zy, zz);

                // Test exact footprint center so diagonal neighbor plots are NEVER clipped by accident!
                float centerTx = ctx + (cxd - 1) * 0.5f;
                float centerTy = cty - (cxd - 1) * 0.5f;
                if (centerTx >= dragIsoMinTx - 0.05f && centerTx <= dragIsoMaxTx + 0.05f
                        && centerTy >= dragIsoMinTy - 0.05f && centerTy <= dragIsoMaxTy + 0.05f) {
                    lastBoxCapturedRaw.add(cand);
                    if (matchesCategoryFilter(cand, categoryFilter)) {
                        selectedSet.add(cand);
                    }
                }
            }
            lastSameTypeWasScreenOnly = false;
        } catch (Throwable ignored) {
        }
    }

    /**
     * 1-Click Connected Island Flood-Fill ('Bloco' / Key V):
     * Selects all edge-touching items of the same type/category (e.g., an entire contiguous farm block),
     * stopping cleanly at streets or empty grass!
     */
    private static void selectConnectedClusterInternal() {
        be city = s.ec();
        if (city == null) return;
        try {
            if (selectedSet.isEmpty() && hoveredMapItem != null) {
                selectedSet.add(hoveredMapItem);
            }
            if (selectedSet.isEmpty()) return;

            bd[] yd = (bd[]) fieldBeYd.get(city);
            if (yd == null) return;
            int zy = fieldBeZy.getInt(city);
            int zz = fieldBeZz.getInt(city);

            boolean matchFarms = false;
            Set<Integer> targetWx = new LinkedHashSet<>();
            for (bd sItem : selectedSet) {
                int wx = fieldBdWX.getInt(sItem);
                int wy = fieldBdWY.getInt(sItem);
                if (wy == 5) matchFarms = true;
                else targetWx.add(wx);
            }

            // Map every matching item onto a 66x66 lookup grid
            bd[][] gridOwner = new bd[66][66];
            for (bd cand : yd) {
                if (!isItemMovable(cand, targetWx.contains(300))) continue;
                int wx = fieldBdWX.getInt(cand);
                int wy = fieldBdWY.getInt(cand);
                if (!((matchFarms && wy == 5) || targetWx.contains(wx))) continue;

                int io = fieldCIo.getInt(cand);
                int ip = fieldCIp.getInt(cand);
                int xd = Math.max(1, fieldBdXd.getInt(cand));
                int tx0 = worldToTileX(io, ip, zy, zz);
                int ty0 = worldToTileY(io, ip, zy, zz);
                for (int r = Math.max(0, ty0 - xd + 1); r <= Math.min(65, ty0); r++) {
                    for (int c = Math.max(0, tx0); c < Math.min(66, tx0 + xd); c++) {
                        gridOwner[r][c] = cand;
                    }
                }
            }

            List<bd> queue = new ArrayList<>(selectedSet);
            int head = 0;
            while (head < queue.size()) {
                bd cur = queue.get(head++);
                int io = fieldCIo.getInt(cur);
                int ip = fieldCIp.getInt(cur);
                int xd = Math.max(1, fieldBdXd.getInt(cur));
                int tx0 = worldToTileX(io, ip, zy, zz);
                int ty0 = worldToTileY(io, ip, zy, zz);

                // Expand 1 tile outward in all 4 cardinal isometric directions
                for (int r = Math.max(0, ty0 - xd); r <= Math.min(65, ty0 + 1); r++) {
                    for (int c = Math.max(0, tx0 - 1); c <= Math.min(65, tx0 + xd); c++) {
                        // Cardinal adjacency (exclude pure diagonal corners unless desired)
                        boolean onVertBand = (c >= tx0 && c < tx0 + xd);
                        boolean onHorzBand = (r >= ty0 - xd + 1 && r <= ty0);
                        if (!onVertBand && !onHorzBand) continue;
                        bd neighbor = gridOwner[r][c];
                        if (neighbor != null && selectedSet.add(neighbor)) {
                            queue.add(neighbor);
                        }
                    }
                }
            }
            lastBoxCapturedRaw.clear();
            playSoundSafe(15);
        } catch (Throwable ignored) {
        }
    }

    private static void startCarryingGroup(bd clickedAnchor) {
        be city = s.ec();
        if (city == null || selectedSet.isEmpty()) return;

        try {
            int zy = fieldBeZy.getInt(city);
            int zz = fieldBeZz.getInt(city);
            carryEntries.clear();

            int sumTx = 0;
            int sumTy = 0;
            bd anchorItem = (clickedAnchor != null && selectedSet.contains(clickedAnchor)) ? clickedAnchor : null;

            for (bd item : selectedSet) {
                if (!isItemStillInCity(item)) continue;
                int io = fieldCIo.getInt(item);
                int ip = fieldCIp.getInt(item);
                int xd = Math.max(1, fieldBdXd.getInt(item));
                int wx = fieldBdWX.getInt(item);
                int wy = fieldBdWY.getInt(item);
                int tx = worldToTileX(io, ip, zy, zz);
                int ty = worldToTileY(io, ip, zy, zz);
                carryEntries.add(new CarriedEntry(item, xd, wx, wy, io, ip, tx, ty));
                sumTx += tx;
                sumTy += ty;
            }

            if (carryEntries.isEmpty()) {
                return;
            }

            if (anchorItem != null) {
                int aio = fieldCIo.getInt(anchorItem);
                int aip = fieldCIp.getInt(anchorItem);
                anchorOrigTx = worldToTileX(aio, aip, zy, zz);
                anchorOrigTy = worldToTileY(aio, aip, zy, zz);
            } else {
                anchorOrigTx = Math.round(sumTx / (float) carryEntries.size());
                anchorOrigTy = Math.round(sumTy / (float) carryEntries.size());
            }

            // Initialize sensible default column count for Smart Grid mode
            gridCols = Math.max(1, (int) Math.ceil(Math.sqrt(carryEntries.size())));

            // Clear ONLY the lifted items' old footprints from be.Yl so they can shift by even 1 tile cleanly!
            for (CarriedEntry ce : carryEntries) {
                methodBeZ.invoke(city, ce.origIO, ce.origIP, ce.xd);
            }

            carrying = true;
            updateCarryPreview(lastCursorGx, lastCursorGy);
            playSoundSafe(15);
        } catch (Throwable t) {
            System.err.println("[MultiMoveController] startCarryingGroup error: " + t.getMessage());
            cancelCarryRestorePositions();
        }
    }

    private static void updateCarryPreview(int gx, int gy) {
        be city = s.ec();
        if (city == null || !carrying || carryEntries.isEmpty()) return;

        try {
            int zy = fieldBeZy.getInt(city);
            int zz = fieldBeZz.getInt(city);
            int[][] yl = (int[][]) fieldBeYl.get(city);
            if (yl == null) return;

            float scale = Math.max(0.1f, s.BL / 100.0f);
            int camX = getCamBH();
            int camY = getCamBI();
            int cursorWorldX = Math.round((gx + camX) / scale);
            int cursorWorldY = Math.round((gy + camY) / scale);
            int cursorTx = Math.max(0, Math.min(65, worldToTileX(cursorWorldX, cursorWorldY, zy, zz)));
            int cursorTy = Math.max(0, Math.min(65, worldToTileY(cursorWorldX, cursorWorldY, zy, zz)));

            boolean[][] claimed = new boolean[66][66];

            if (!smartGridMode) {
                // MODE 1: Keep Exact Relative Layout + Magnetic 1-Subtile Flush Snap against Roads/Neighbors!
                int rawDtx = cursorTx - anchorOrigTx;
                int rawDty = cursorTy - anchorOrigTy;
                int bestDtx = rawDtx;
                int bestDty = rawDty;

                if (!canRigidGroupFitAtDelta(yl, rawDtx, rawDty)) {
                    int[][] snapNudges = {
                            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
                            {1, 1}, {-1, -1}, {1, -1}, {-1, 1}
                    };
                    for (int[] nudge : snapNudges) {
                        if (canRigidGroupFitAtDelta(yl, rawDtx + nudge[0], rawDty + nudge[1])) {
                            bestDtx = rawDtx + nudge[0];
                            bestDty = rawDty + nudge[1];
                            break;
                        }
                    }
                }

                int dio = (bestDtx - bestDty) * 48;
                int dip = (bestDtx + bestDty) * 24;

                int invalid = 0;
                for (CarriedEntry ce : carryEntries) {
                    int tx = ce.origTx + bestDtx;
                    int ty = ce.origTy + bestDty;
                    ce.candIO = ce.origIO + dio;
                    ce.candIP = ce.origIP + dip;
                    fieldCIo.setInt(ce.item, ce.candIO);
                    fieldCIp.setInt(ce.item, ce.candIP);

                    if (isFootprintFree(yl, claimed, tx, ty, ce.xd)) {
                        markClaimed(claimed, tx, ty, ce.xd);
                        ce.validHere = true;
                    } else {
                        ce.validHere = false;
                        invalid++;
                    }
                }
                blockedCarryCount = invalid;
                allCarryValid = (invalid == 0);
            } else {
                // MODE 2: Smart Grid Auto-Pack + Automatic Obstacle Flow (Grade Inteligente)
                List<CarriedEntry> sorted = new ArrayList<>(carryEntries);
                sorted.sort(Comparator
                        .comparingInt((CarriedEntry e) -> -e.xd)
                        .thenComparingInt(e -> e.wy == 5 ? 500 : e.wx)
                        .thenComparingInt(e -> e.origTy)
                        .thenComparingInt(e -> e.origTx));

                int maxXd = 1;
                for (CarriedEntry e : sorted) {
                    if (e.xd > maxXd) maxXd = e.xd;
                }

                int cols = Math.max(1, Math.min(sorted.size(), gridCols));
                int approxRows = (sorted.size() + cols - 1) / cols;
                int spanMajor = Math.max(maxXd, cols * maxXd);
                int spanMinor = Math.max(maxXd, approxRows * maxXd);

                int startTx;
                int startTy;
                if (!axisTransposed) {
                    startTx = Math.max(0, Math.min(66 - maxXd, cursorTx - spanMajor / 2));
                    startTy = Math.max(maxXd - 1, Math.min(65, cursorTy - spanMinor / 2 + (maxXd - 1)));
                } else {
                    startTx = Math.max(0, Math.min(66 - maxXd, cursorTx - spanMinor / 2));
                    startTy = Math.max(maxXd - 1, Math.min(65, cursorTy - spanMajor / 2 + (maxXd - 1)));
                }

                int invalid = 0;
                for (int idx = 0; idx < sorted.size(); idx++) {
                    CarriedEntry ce = sorted.get(idx);
                    int sz = ce.xd;
                    int placedTx = -1;
                    int placedTy = -1;

                    // Scan neat rectangular band of width spanMajor, automatically stepping around obstacles!
                    outerScan:
                    for (int minor = 0; minor < 66; minor++) {
                        for (int major = 0; major < spanMajor; major++) {
                            int tx = !axisTransposed ? (startTx + major) : (startTx + minor);
                            int ty = !axisTransposed ? (startTy + minor) : (startTy + major);
                            if (tx >= 66 || ty >= 66) continue;
                            if (isFootprintFree(yl, claimed, tx, ty, sz)) {
                                placedTx = tx;
                                placedTy = ty;
                                break outerScan;
                            }
                        }
                    }

                    if (placedTx != -1) {
                        markClaimed(claimed, placedTx, placedTy, sz);
                        ce.candIO = tileToWorldX(placedTx, placedTy, zy);
                        ce.candIP = tileToWorldY(placedTx, placedTy, zz);
                        ce.validHere = true;
                    } else {
                        // Fallback visual slot when cursor is over ocean/locked land
                        int r = idx / cols;
                        int c = idx % cols;
                        int fTx = !axisTransposed ? (startTx + c * maxXd) : (startTx + r * maxXd);
                        int fTy = !axisTransposed ? (startTy + r * maxXd) : (startTy + c * maxXd);
                        fTx = Math.max(0, Math.min(66 - sz, fTx));
                        fTy = Math.max(sz - 1, Math.min(65, fTy));
                        ce.candIO = tileToWorldX(fTx, fTy, zy);
                        ce.candIP = tileToWorldY(fTx, fTy, zz);
                        ce.validHere = false;
                        invalid++;
                    }
                    fieldCIo.setInt(ce.item, ce.candIO);
                    fieldCIp.setInt(ce.item, ce.candIP);
                }
                blockedCarryCount = invalid;
                allCarryValid = (invalid == 0);
            }
        } catch (Throwable t) {
            System.err.println("[MultiMoveController] updateCarryPreview warning: " + t.getMessage());
        }
    }

    private static void commitCarryPlacement() {
        be city = s.ec();
        if (city == null || !carrying || !allCarryValid) return;

        try {
            long nowCb = fieldSCB != null ? fieldSCB.getLong(null) : System.currentTimeMillis();
            for (CarriedEntry ce : carryEntries) {
                fieldCIo.setInt(ce.item, ce.candIO);
                fieldCIp.setInt(ce.item, ce.candIP);
                if (methodAzH != null) {
                    try {
                        methodAzH.invoke(null, ce.item);
                    } catch (Throwable ignored) {
                    }
                }
                if (methodBdKk != null && (Boolean) methodBdKk.invoke(ce.item)) {
                    fieldCIw.setBoolean(ce.item, true);
                    fieldBdWM.setLong(ce.item, nowCb + 5000L);
                }
                if (methodBdJW != null) {
                    methodBdJW.invoke(ce.item);
                }
            }

            rebuildCityOccupancyAndBonuses(city);
            carrying = false;
            carryEntries.clear();
            playSoundSafe(14);
        } catch (Throwable t) {
            System.err.println("[MultiMoveController] commitCarryPlacement error: " + t.getMessage());
            cancelCarryRestorePositions();
        }
    }

    private static void cancelCarryRestorePositions() {
        be city = s.ec();
        try {
            for (CarriedEntry ce : carryEntries) {
                if (ce.item != null) {
                    fieldCIo.setInt(ce.item, ce.origIO);
                    fieldCIp.setInt(ce.item, ce.origIP);
                    if (methodBdJW != null) {
                        methodBdJW.invoke(ce.item);
                    }
                }
            }
            if (city != null) {
                rebuildCityOccupancyAndBonuses(city);
            }
        } catch (Throwable t) {
            System.err.println("[MultiMoveController] cancelCarryRestorePositions warning: " + t.getMessage());
        } finally {
            carrying = false;
            carryEntries.clear();
            allCarryValid = false;
            blockedCarryCount = 0;
        }
    }

    /**
     * Rebuilds the entire 66x66 occupancy matrix from scratch (preserving terrain/water lock code 8),
     * recomputes road curb/intersection bitmasks, house/business road connectivity, decoration % bonuses,
     * and pedestrian/car street graph. Guarantees zero ghost/orphan cells ever!
     */
    private static void rebuildCityOccupancyAndBonuses(be city) throws Exception {
        int[][] yl = (int[][]) fieldBeYl.get(city);
        if (yl != null) {
            for (int r = 0; r < yl.length; r++) {
                int[] row = yl[r];
                if (row == null) continue;
                for (int c = 0; c < row.length; c++) {
                    if ((row[c] & 0xFF) != 8) {
                        row[c] = 0;
                    }
                }
            }
        }
        methodBeKw.invoke(city);
        methodBeKD.invoke(city);
        methodBeKE.invoke(city);
        try {
            s.q(false);
        } catch (Throwable ignored) {
        }
        try {
            q.bY(0);
            s.er();
        } catch (Throwable ignored) {
        }
    }

    private static boolean canRigidGroupFitAtDelta(int[][] yl, int dtx, int dty) {
        boolean[][] tempClaim = new boolean[66][66];
        for (CarriedEntry ce : carryEntries) {
            int tx = ce.origTx + dtx;
            int ty = ce.origTy + dty;
            if (!isFootprintFree(yl, tempClaim, tx, ty, ce.xd)) {
                return false;
            }
            markClaimed(tempClaim, tx, ty, ce.xd);
        }
        return true;
    }

    private static boolean isFootprintFree(int[][] yl, boolean[][] claimed, int tx0, int ty0, int xd) {
        if (tx0 < 0 || tx0 + xd > 66 || ty0 - xd + 1 < 0 || ty0 >= 66) {
            return false;
        }
        for (int r = ty0 - xd + 1; r <= ty0; r++) {
            for (int c = tx0; c < tx0 + xd; c++) {
                if (claimed[r][c] || (yl[r][c] & 0xFF) != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void markClaimed(boolean[][] claimed, int tx0, int ty0, int xd) {
        for (int r = ty0 - xd + 1; r <= ty0; r++) {
            for (int c = tx0; c < tx0 + xd; c++) {
                claimed[r][c] = true;
            }
        }
    }

    // Exact isometric grid math matching be.bu / be.bv / be.bA / be.bB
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

    private static boolean isItemStillInCity(bd item) {
        if (item == null) return false;
        try {
            be city = s.ec();
            if (city == null) return false;
            bd[] yd = (bd[]) fieldBeYd.get(city);
            if (yd == null) return false;
            for (bd cand : yd) {
                if (cand == item) {
                    return isItemMovable(item, true);
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean isItemMovable(bd item, boolean allowRoads) {
        if (item == null) return false;
        try {
            if (fieldBdWL.getBoolean(item)) return false; // Static border prop on locked terrain
            int wu = fieldBdWU.getInt(item);
            // Skip shop unbought preview (1), active construction (2), transient 1s harvest/clean states (10,11,14)
            if (wu == 1 || wu == 2 || wu == 10 || wu == 11 || wu == 14 || wu == 100) {
                return false;
            }
            int wx = fieldBdWX.getInt(item);
            if (!allowRoads && wx == 300) {
                return false;
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean matchesCategoryFilter(bd item, int filter) {
        if (!isItemMovable(item, filter == FILTER_ROADS)) {
            return false;
        }
        try {
            int wx = fieldBdWX.getInt(item);
            int wy = fieldBdWY.getInt(item);
            return switch (filter) {
                case FILTER_ALL -> wx != 300;
                case FILTER_FARMS -> wy == 5;
                case FILTER_DECOS -> wy == 3 && wx != 300;
                case FILTER_BUILDINGS -> wy == 0 || wy == 1 || wy == 2 || wy == 4 || wy == 6;
                case FILTER_ROADS -> wx == 300;
                default -> wx != 300;
            };
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static int getCamBH() {
        try {
            return fieldSBH != null ? fieldSBH.getInt(null) : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static int getCamBI() {
        try {
            return fieldSBI != null ? fieldSBI.getInt(null) : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static float[] getDiamondScreenCenter(bd item) throws IllegalAccessException {
        float scale = s.BL / 100.0f;
        int io = fieldCIo.getInt(item);
        int ip = fieldCIp.getInt(item);
        int xd = Math.max(1, fieldBdXd.getInt(item));
        float leftX = io * scale - getCamBH();
        float leftY = ip * scale - getCamBI();
        float halfW = xd * 48f * scale;
        return new float[]{leftX + halfW, leftY};
    }

    private static boolean diamondIntersectsScreenRect(bd item, float minX, float minY, float maxX, float maxY) throws IllegalAccessException {
        float scale = s.BL / 100.0f;
        int io = fieldCIo.getInt(item);
        int ip = fieldCIp.getInt(item);
        int xd = Math.max(1, fieldBdXd.getInt(item));
        float leftX = io * scale - getCamBH();
        float leftY = ip * scale - getCamBI();
        float halfW = xd * 48f * scale;
        float halfH = xd * 24f * scale;
        float cx = leftX + halfW;
        float cy = leftY;

        // Check center or any of the 4 diamond vertices inside marquee box, or marquee inside large building diamond
        if (cx >= minX && cx <= maxX && cy >= minY && cy <= maxY) return true;
        if (leftX + halfW * 0.45f <= maxX && leftX + halfW * 1.55f >= minX
                && cy - halfH * 0.55f <= maxY && cy + halfH * 0.55f >= minY) {
            return true;
        }
        return pointInDiamond(minX, minY, cx, cy, halfW, halfH);
    }

    private static boolean pointInDiamond(float px, float py, float cx, float cy, float halfW, float halfH) {
        if (halfW <= 0.1f || halfH <= 0.1f) return false;
        return (Math.abs(px - cx) / halfW + Math.abs(py - cy) / halfH) <= 1.05f;
    }

    private static bd findTopMovableAtScreen(int gx, int gy) {
        be city = s.ec();
        if (city == null) return null;
        try {
            bd[] yd = (bd[]) fieldBeYd.get(city);
            if (yd == null) return null;

            float scale = s.BL / 100.0f;
            boolean allowRoads = (categoryFilter == FILTER_ROADS);
            bd best = null;
            int bestDepth = Integer.MIN_VALUE;

            for (bd cand : yd) {
                if (!isItemMovable(cand, true)) continue;
                int wx = fieldBdWX.getInt(cand);
                if (wx == 300 && !allowRoads && !selectedSet.contains(cand)) {
                    continue;
                }
                int io = fieldCIo.getInt(cand);
                int ip = fieldCIp.getInt(cand);
                int xd = Math.max(1, fieldBdXd.getInt(cand));
                float leftX = io * scale - getCamBH();
                float leftY = ip * scale - getCamBI();
                float halfW = xd * 48f * scale;
                float halfH = xd * 24f * scale;
                float cx = leftX + halfW;
                float cy = leftY;

                if (pointInDiamond(gx, gy, cx, cy, halfW, halfH)) {
                    int depth = (ip << 10) + io + (wx == 300 ? -500000 : 0);
                    if (depth >= bestDepth) {
                        bestDepth = depth;
                        best = cand;
                    }
                }
            }
            return best;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // =========================================================================
    // OpenGL World Highlights + Minimalist Cartoon Floating Toolbar Rendering
    // =========================================================================

    public static void renderWorldAndToolbar(float aspect) {
        if (!isToolbarVisible()) {
            return;
        }

        // 1. World-space isometric footprint diamonds & marquee drag rectangle
        if (multiMoveActive) {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);

            float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() * 0.007));

            if (carrying) {
                // Draw subtle ghost outlines at original positions for clear spatial reference
                for (CarriedEntry ce : carryEntries) {
                    drawIsometricDiamondWorld(ce.origIO, ce.origIP, ce.xd,
                            1f, 1f, 1f, 0.08f,
                            1f, 1f, 1f, 0.30f, 1.4f);
                }
                // Draw vibrant green (free) or coral-red (blocked) footprints under every carried item
                for (CarriedEntry ce : carryEntries) {
                    if (ce.validHere) {
                        drawIsometricDiamondWorld(ce.candIO, ce.candIP, ce.xd,
                                0.14f, 0.88f, 0.36f, 0.24f + 0.08f * pulse,
                                0.38f, 1.0f, 0.52f, 0.92f, 2.2f);
                    } else {
                        drawIsometricDiamondWorld(ce.candIO, ce.candIP, ce.xd,
                                1.0f, 0.24f, 0.24f, 0.34f + 0.12f * pulse,
                                1.0f, 0.45f, 0.42f, 0.96f, 2.5f);
                    }
                }
            } else {
                // Subtle hover preview diamond
                if (hoveredMapItem != null && !selectedSet.contains(hoveredMapItem) && !draggingBox) {
                    try {
                        drawIsometricDiamondWorld(
                                fieldCIo.getInt(hoveredMapItem),
                                fieldCIp.getInt(hoveredMapItem),
                                Math.max(1, fieldBdXd.getInt(hoveredMapItem)),
                                1.0f, 1.0f, 1.0f, 0.14f,
                                1.0f, 1.0f, 1.0f, 0.65f, 1.6f);
                    } catch (Throwable ignored) {
                    }
                }

                // Selected items glowing sky-cyan diamonds
                for (bd item : selectedSet) {
                    try {
                        drawIsometricDiamondWorld(
                                fieldCIo.getInt(item),
                                fieldCIp.getInt(item),
                                Math.max(1, fieldBdXd.getInt(item)),
                                0.16f, 0.72f, 1.0f, 0.25f + 0.08f * pulse,
                                0.55f, 0.92f, 1.0f, 0.95f, 2.2f);
                    } catch (Throwable ignored) {
                    }
                }

                // Active 45-Degree Isometric Grid Selection Frame (matches city tile axes 100%!)
                if (draggingBox && selectionMode == SELECT_MODE_ISO_GRID && dragIsoBoundsValid) {
                    try {
                        be city = s.ec();
                        if (city != null) {
                            int zy = fieldBeZy.getInt(city);
                            int zz = fieldBeZz.getInt(city);
                            drawIsometricTileRangeQuad(zy, zz, dragIsoMinTx, dragIsoMaxTx, dragIsoMinTy, dragIsoMaxTy);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }

            GL11.glLineWidth(1.0f);
            GL11.glDisable(GL11.GL_LINE_SMOOTH);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
        }

        // 2. Crisp Top Floating Action Bar
        boolean pt = isPortugueseLabels();
        boolean nativeHasPicked = !multiMoveActive && getNativePickedItem() != null;
        ensureToolbarTexture(pt, nativeHasPicked);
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

    private static void drawIsometricTileRangeQuad(int zy, int zz, int minTx, int maxTx, int minTy, int maxTy) {
        float scale = s.BL / 100.0f;
        int camX = getCamBH();
        int camY = getCamBI();

        float topX = (tileToWorldX(minTx, minTy, zy) + 48f) * scale - camX;
        float topY = (tileToWorldY(minTx, minTy, zz) - 24f) * scale - camY;

        float rightX = (tileToWorldX(maxTx, minTy, zy) + 96f) * scale - camX;
        float rightY = tileToWorldY(maxTx, minTy, zz) * scale - camY;

        float botX = (tileToWorldX(maxTx, maxTy, zy) + 48f) * scale - camX;
        float botY = (tileToWorldY(maxTx, maxTy, zz) + 24f) * scale - camY;

        float leftX = tileToWorldX(minTx, maxTy, zy) * scale - camX;
        float leftY = tileToWorldY(minTx, maxTy, zz) * scale - camY;

        GL11.glColor4f(0.14f, 0.70f, 1.0f, 0.16f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(topX, topY);
        GL11.glVertex2f(rightX, rightY);
        GL11.glVertex2f(botX, botY);
        GL11.glVertex2f(leftX, leftY);
        GL11.glEnd();

        GL11.glLineWidth(2.4f);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 0.95f);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex2f(topX, topY);
        GL11.glVertex2f(rightX, rightY);
        GL11.glVertex2f(botX, botY);
        GL11.glVertex2f(leftX, leftY);
        GL11.glEnd();
    }

    private static void drawIsometricDiamondWorld(
            int io, int ip, int xd,
            float fr, float fg, float fb, float fa,
            float lr, float lg, float lb, float la, float lineWidth) {
        float scale = s.BL / 100.0f;
        float lx = io * scale - getCamBH();
        float ly = ip * scale - getCamBI();
        float hw = xd * 48f * scale;
        float hh = xd * 24f * scale;

        float xLeft = lx;
        float yLeft = ly;
        float xTop = lx + hw;
        float yTop = ly - hh;
        float xRight = lx + hw * 2f;
        float yRight = ly;
        float xBot = lx + hw;
        float yBot = ly + hh;

        GL11.glColor4f(fr, fg, fb, fa);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(xLeft, yLeft);
        GL11.glVertex2f(xTop, yTop);
        GL11.glVertex2f(xRight, yRight);
        GL11.glVertex2f(xBot, yBot);
        GL11.glEnd();

        GL11.glLineWidth(lineWidth);
        GL11.glColor4f(lr, lg, lb, la);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex2f(xLeft, yLeft);
        GL11.glVertex2f(xTop, yTop);
        GL11.glVertex2f(xRight, yRight);
        GL11.glVertex2f(xBot, yBot);
        GL11.glEnd();
    }

    private static float getEffectiveAspect() {
        float sx = RenderViewport.getScaleX();
        float sy = RenderViewport.getScaleY();
        if (sx <= 0.001f || sy <= 0.001f) return 1.0f;
        return Math.max(0.65f, Math.min(1.25f, sy / sx));
    }

    private static int hitTestToolbar(int gx, int gy) {
        if (gy < BAR_TOP_Y - 2f || gy > BAR_TOP_Y + BAR_BASE_H + 2f) {
            return BAR_BTN_NONE;
        }
        float aspect = getEffectiveAspect();
        float barW = currentBarBaseW * aspect;
        float barX = (RenderViewport.getLogicalWidth() - barW) * 0.5f;
        if (gx < barX || gx > barX + barW) {
            return BAR_BTN_NONE;
        }
        float localX = (gx - barX) / aspect;
        float localY = gy - BAR_TOP_Y;
        for (BarHitZone z : barHitZones) {
            if (z.contains(localX, localY)) {
                return z.id();
            }
        }
        // Consume clicks anywhere on the bar dock itself so they don't click buildings underneath
        return -1;
    }

    private static boolean isPortugueseLabels() {
        return StartupScreen.isPortugueseUi() || GameStateBridge.getCurrentGameLanguageJl() == 5;
    }

    private static void ensureToolbarTexture(boolean pt, boolean nativeHasPicked) {
        int selCount = carrying ? carryEntries.size() : selectedSet.size();
        String key = (pt ? "PT|" : "EN|")
                + (multiMoveActive ? "MM|" : "NAT|")
                + (nativeHasPicked ? "NP|" : "0|")
                + (carrying ? "C|" : "S|")
                + selectionMode + "|"
                + selCount + "|"
                + categoryFilter + "|"
                + (smartGridMode ? "G|" : "L|")
                + gridCols + "|"
                + (axisTransposed ? "T|" : "N|")
                + (allCarryValid ? "V|" : ("B" + blockedCarryCount + "|"))
                + hoveredBarBtn + "|"
                + pressedBarBtn;

        if (Objects.equals(key, cachedToolbarKey) && texToolbar != 0) {
            return;
        }
        cachedToolbarKey = key;
        if (texToolbar != 0) {
            GL11.glDeleteTextures(texToolbar);
        }
        BufferedImage img = buildToolbarImage(pt, nativeHasPicked, selCount);
        texToolbar = uploadRgbaTexture(img);
    }

    private static BufferedImage buildToolbarImage(boolean pt, boolean nativeHasPicked, int selCount) {
        final int S = 3; // 3x supersampling for razor-sharp UI typography
        barHitZones.clear();

        record PillSpec(int id, String label, Color bgTop, Color bgBot, Color textCol, boolean enabled) {
        }

        List<PillSpec> pills = new ArrayList<>();
        String statusText;
        Color statusBadgeCol;

        if (!multiMoveActive) {
            // Passive prompt inside native Move Mode (be.YY == 1)
            statusText = null;
            statusBadgeCol = null;
            pills.add(new PillSpec(
                    BAR_BTN_ENTER_MULTI,
                    pt ? "Mover em Lote (M)" : "Multi-Move (M)",
                    new Color(0x3B, 0x82, 0xF6), new Color(0x1D, 0x4E, 0xD8), Color.WHITE, true
            ));
            if (nativeHasPicked) {
                pills.add(new PillSpec(
                        BAR_BTN_SAME_NATIVE,
                        pt ? "Selecionar Iguais (N)" : "Same Type (N)",
                        new Color(0x22, 0xC5, 0x5E), new Color(0x15, 0x80, 0x3D), Color.WHITE, true
                ));
                pills.add(new PillSpec(
                        BAR_BTN_CLONE_NATIVE,
                        pt ? "Comprar Igual (B)" : "Buy Copy (B)",
                        new Color(0xF5, 0x9E, 0x0B), new Color(0xD9, 0x77, 0x06), Color.WHITE, true
                ));
            }
        } else if (!carrying) {
            // Active Multi-Move: SELECTING phase
            if (selCount == 0) {
                statusText = selectionMode == SELECT_MODE_BRUSH
                        ? (pt ? "Passe o mouse" : "Paint items")
                        : (pt ? "Arraste na grade" : "Drag grid area");
                statusBadgeCol = new Color(0x47, 0x55, 0x69);
            } else {
                statusText = selCount + (pt ? " sel." : " sel.");
                statusBadgeCol = new Color(0x02, 0x84, 0xC7);
            }

            pills.add(new PillSpec(
                    BAR_BTN_SELECT_MODE,
                    selectionMode == SELECT_MODE_BRUSH
                            ? (pt ? "Modo: Pincel (P)" : "Mode: Brush (P)")
                            : (pt ? "Modo: Grade 45° (P)" : "Mode: Iso Grid (P)"),
                    selectionMode == SELECT_MODE_BRUSH ? new Color(0x8B, 0x5C, 0xF6) : new Color(0xE0, 0xF2, 0xFE),
                    selectionMode == SELECT_MODE_BRUSH ? new Color(0x6D, 0x28, 0xD9) : new Color(0xBA, 0xE6, 0xFD),
                    selectionMode == SELECT_MODE_BRUSH ? Color.WHITE : new Color(0x03, 0x69, 0xA1),
                    true
            ));

            String filterName = switch (categoryFilter) {
                case FILTER_FARMS -> pt ? "Lavouras (F)" : "Farms (F)";
                case FILTER_DECOS -> pt ? "Decorações (F)" : "Decor (F)";
                case FILTER_BUILDINGS -> pt ? "Prédios (F)" : "Buildings (F)";
                case FILTER_ROADS -> pt ? "Ruas (F)" : "Roads (F)";
                default -> pt ? "Tudo (F)" : "All (F)";
            };
            pills.add(new PillSpec(
                    BAR_BTN_FILTER, filterName,
                    new Color(0xF1, 0xF5, 0xF9), new Color(0xE2, 0xE8, 0xF0), new Color(0x1E, 0x29, 0x3B), true
            ));
            pills.add(new PillSpec(
                    BAR_BTN_CONNECTED_BLOCK, pt ? "Bloco (V)" : "Block (V)",
                    (selCount > 0 || hoveredMapItem != null) ? new Color(0xDC, 0xFC, 0xE7) : new Color(0xF1, 0xF5, 0xF9),
                    (selCount > 0 || hoveredMapItem != null) ? new Color(0xBB, 0xF7, 0xD0) : new Color(0xE2, 0xE8, 0xF0),
                    (selCount > 0 || hoveredMapItem != null) ? new Color(0x15, 0x80, 0x3D) : new Color(0x94, 0xA3, 0xB8),
                    true
            ));
            pills.add(new PillSpec(
                    BAR_BTN_SAME_TYPE, pt ? "Iguais (N)" : "Same (N)",
                    selCount > 0 ? new Color(0xE0, 0xF2, 0xFE) : new Color(0xF1, 0xF5, 0xF9),
                    selCount > 0 ? new Color(0xBA, 0xE6, 0xFD) : new Color(0xE2, 0xE8, 0xF0),
                    selCount > 0 ? new Color(0x03, 0x69, 0xA1) : new Color(0x94, 0xA3, 0xB8),
                    selCount > 0
            ));
            pills.add(new PillSpec(
                    BAR_BTN_START_MOVE,
                    pt ? ("Mover (" + selCount + ")") : ("Move (" + selCount + ")"),
                    selCount > 0 ? new Color(0x34, 0xD3, 0x99) : new Color(0xE2, 0xE8, 0xF0),
                    selCount > 0 ? new Color(0x16, 0xA3, 0x4A) : new Color(0xCB, 0xD5, 0xE1),
                    selCount > 0 ? Color.WHITE : new Color(0x94, 0xA3, 0xB8),
                    selCount > 0
            ));
            pills.add(new PillSpec(
                    BAR_BTN_EXIT, pt ? "Sair" : "Done",
                    new Color(0xFE, 0xE2, 0xE2), new Color(0xFE, 0xCA, 0xCA), new Color(0xB9, 0x1C, 0x1C), true
            ));
        } else {
            // Active Multi-Move: CARRYING phase
            if (allCarryValid) {
                statusText = (pt ? "Movendo " : "Moving ") + selCount + (pt ? " • Clique solta" : " • Click drops");
                statusBadgeCol = new Color(0x16, 0xA3, 0x4A);
            } else {
                statusText = blockedCarryCount + (pt ? " bloqueado(s)" : " blocked");
                statusBadgeCol = new Color(0xDC, 0x26, 0x26);
            }

            pills.add(new PillSpec(
                    BAR_BTN_TOGGLE_GRID,
                    smartGridMode
                            ? (pt ? "Grade Inteligente (G)" : "Smart Grid (G)")
                            : (pt ? "Manter Formato (G)" : "Keep Layout (G)"),
                    smartGridMode ? new Color(0x63, 0x66, 0xF1) : new Color(0xF1, 0xF5, 0xF9),
                    smartGridMode ? new Color(0x43, 0x38, 0xCA) : new Color(0xE2, 0xE8, 0xF0),
                    smartGridMode ? Color.WHITE : new Color(0x1E, 0x29, 0x3B),
                    true
            ));

            if (smartGridMode) {
                pills.add(new PillSpec(
                        BAR_BTN_COLS_MINUS, "−",
                        new Color(0xF1, 0xF5, 0xF9), new Color(0xE2, 0xE8, 0xF0), new Color(0x1E, 0x29, 0x3B), true
                ));
                pills.add(new PillSpec(
                        BAR_BTN_COLS_PLUS, gridCols + " col  +",
                        new Color(0xF1, 0xF5, 0xF9), new Color(0xE2, 0xE8, 0xF0), new Color(0x1E, 0x29, 0x3B), true
                ));
                pills.add(new PillSpec(
                        BAR_BTN_ROTATE_AXIS, pt ? "Girar (R)" : "Axis (R)",
                        new Color(0xE0, 0xE7, 0xFF), new Color(0xC7, 0xD2, 0xFE), new Color(0x37, 0x30, 0xA3), true
                ));
            }

            pills.add(new PillSpec(
                    BAR_BTN_CANCEL_CARRY, pt ? "Voltar (ESC)" : "Cancel (ESC)",
                    new Color(0xFE, 0xE2, 0xE2), new Color(0xFE, 0xCA, 0xCA), new Color(0xB9, 0x1C, 0x1C), true
            ));
        }

        // Measure dynamic toolbar width at 1x logical units
        BufferedImage probe = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        Font statusFont = new Font("SansSerif", Font.BOLD, 12 * S);
        Font pillFont = new Font("SansSerif", Font.BOLD, 11 * S);
        FontMetrics fmStatus = pg.getFontMetrics(statusFont);
        FontMetrics fmPill = pg.getFontMetrics(pillFont);

        float totalW = 12f;
        float statusW = 0f;
        if (statusText != null) {
            statusW = (fmStatus.stringWidth(statusText) / (float) S) + 18f;
            totalW += statusW + 6f;
        }
        float[] pillWidths = new float[pills.size()];
        for (int i = 0; i < pills.size(); i++) {
            pillWidths[i] = Math.max(24f, (fmPill.stringWidth(pills.get(i).label()) / (float) S) + 18f);
            totalW += pillWidths[i] + (i + 1 < pills.size() ? 5f : 0f);
        }
        totalW += 12f;
        pg.dispose();

        currentBarBaseW = Math.max(150, Math.min(720, (int) Math.ceil(totalW)));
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

        // Soft drop shadow + crisp porcelain-white cartoon dock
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

        if (statusText != null) {
            int sx = Math.round(curX * S);
            int sy = Math.round(pillY * S);
            int sw = Math.round(statusW * S);
            int sh = Math.round(pillH * S);
            g.setColor(new Color(statusBadgeCol.getRed(), statusBadgeCol.getGreen(), statusBadgeCol.getBlue(), 24));
            g.fillRoundRect(sx, sy, sw, sh, 12 * S, 12 * S);
            g.setFont(statusFont);
            g.setColor(statusBadgeCol);
            int tx = sx + (sw - fmStatus.stringWidth(statusText)) / 2;
            int ty = sy + (sh - fmStatus.getHeight()) / 2 + fmStatus.getAscent();
            g.drawString(statusText, tx, ty);
            curX += statusW + 6f;
        }

        for (int i = 0; i < pills.size(); i++) {
            PillSpec p = pills.get(i);
            float pw = pillWidths[i];
            boolean isHov = p.enabled() && (hoveredBarBtn == p.id());
            boolean isPrs = p.enabled() && (pressedBarBtn == p.id());

            float drawY = pillY + (isPrs ? 1.0f : 0f);
            int px = Math.round(curX * S);
            int py = Math.round(drawY * S);
            int ipw = Math.round(pw * S);
            int iph = Math.round(pillH * S);
            int pArc = 12 * S;

            Color cTop = isHov ? brighten(p.bgTop(), 14) : p.bgTop();
            Color cBot = isHov ? brighten(p.bgBot(), 14) : p.bgBot();
            g.setPaint(new GradientPaint(0, py, cTop, 0, py + iph, cBot));
            g.fill(new RoundRectangle2D.Float(px, py, ipw, iph, pArc, pArc));

            g.setColor(new Color(15, 23, 42, isHov ? 42 : 24));
            g.setStroke(new BasicStroke(1.0f * S));
            g.draw(new RoundRectangle2D.Float(px, py, ipw, iph, pArc, pArc));

            g.setFont(pillFont);
            g.setColor(p.textCol());
            int tx = px + (ipw - fmPill.stringWidth(p.label())) / 2;
            int ty = py + (iph - fmPill.getHeight()) / 2 + fmPill.getAscent();
            g.drawString(p.label(), tx, ty);

            if (p.enabled()) {
                barHitZones.add(new BarHitZone(p.id(), curX, pillY - 2f, pw, pillH + 4f));
            }
            curX += pw + 5f;
        }

        g.dispose();
        return img;
    }

    private static Color brighten(Color c, int delta) {
        return new Color(
                Math.min(255, c.getRed() + delta),
                Math.min(255, c.getGreen() + delta),
                Math.min(255, c.getBlue() + delta),
                c.getAlpha()
        );
    }

    private static int uploadRgbaTexture(BufferedImage img) {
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

        int texId = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba);
        return texId;
    }

    private static void playSoundSafe(int sfxId) {
        try {
            s.ao(sfxId, 1);
        } catch (Throwable ignored) {
        }
    }
}
