package lbc.pc;

public final class RenderViewport {
    public static final int BASE_WIDTH = 800;
    public static final int BASE_HEIGHT = 480;
    private static final int MAX_ADAPTIVE_WIDTH = 1000;  // safely < 1024 so tablet-only sprite IDs are not triggered
    private static final int MAX_ADAPTIVE_HEIGHT = 620;

    private static int logicalWidth = 854;
    private static int logicalHeight = 480;

    private static int windowWidth = 1280;
    private static int windowHeight = 720;
    private static int screenWidth = 1280;
    private static int screenHeight = 720;
    private static double dpiScaleX = 1.0;
    private static double dpiScaleY = 1.0;
    private static boolean adaptiveWidescreen = true; // true = Hor+/Vert+ zero-stretch full window; false = fixed 800x480

    private static int viewX = 0;
    private static int viewY = 0;
    private static int viewW = 1280;
    private static int viewH = 720;
    private static float scaleX = 1.5f;
    private static float scaleY = 1.5f;

    private RenderViewport() {
    }

    public static synchronized void update(int fbW, int fbH) {
        updateSizes(fbW, fbH, fbW, fbH);
    }

    /**
     * Updates both physical OpenGL framebuffer pixel dimensions and logical window screen coordinates
     * so macOS Retina (2x) and Linux Wayland HiDPI displays render at full native pixels with exact 1:1 mouse hitboxes.
     */
    public static synchronized void updateSizes(int fbW, int fbH, int winScreenW, int winScreenH) {
        windowWidth = Math.max(1, fbW);
        windowHeight = Math.max(1, fbH);
        screenWidth = Math.max(1, winScreenW);
        screenHeight = Math.max(1, winScreenH);
        dpiScaleX = (double) windowWidth / (double) screenWidth;
        dpiScaleY = (double) windowHeight / (double) screenHeight;
        recompute();
    }

    public static synchronized boolean toggleStretchMode() {
        adaptiveWidescreen = !adaptiveWidescreen;
        recompute();
        return adaptiveWidescreen;
    }

    public static synchronized void setAdaptiveWidescreen(boolean enabled) {
        adaptiveWidescreen = enabled;
        recompute();
    }

    public static synchronized boolean isAdaptiveWidescreen() {
        return adaptiveWidescreen;
    }

    private static void recompute() {
        double winAspect = (double) windowWidth / (double) windowHeight;
        double baseAspect = (double) BASE_WIDTH / (double) BASE_HEIGHT;

        if (adaptiveWidescreen) {
            if (winAspect >= baseAspect) {
                logicalHeight = BASE_HEIGHT;
                int w = (int) Math.round(BASE_HEIGHT * winAspect);
                if ((w & 1) != 0) w++; // keep even width for crisp centered dialogs
                logicalWidth = Math.max(BASE_WIDTH, Math.min(MAX_ADAPTIVE_WIDTH, w));
            } else {
                logicalWidth = BASE_WIDTH;
                int h = (int) Math.round(BASE_WIDTH / winAspect);
                if ((h & 1) != 0) h++;
                logicalHeight = Math.max(BASE_HEIGHT, Math.min(MAX_ADAPTIVE_HEIGHT, h));
            }
        } else {
            logicalWidth = BASE_WIDTH;
            logicalHeight = BASE_HEIGHT;
        }

        // Fit (logicalWidth, logicalHeight) proportionally with uniform 1:1 square pixels (NEVER stretches!)
        double targetAspect = (double) logicalWidth / (double) logicalHeight;
        if (Math.abs(winAspect - targetAspect) < 0.008) {
            viewX = 0;
            viewY = 0;
            viewW = windowWidth;
            viewH = windowHeight;
        } else if (winAspect > targetAspect) {
            viewH = windowHeight;
            viewW = Math.max(1, (int) Math.round(viewH * targetAspect));
            viewX = (windowWidth - viewW) / 2;
            viewY = 0;
        } else {
            viewW = windowWidth;
            viewH = Math.max(1, (int) Math.round(viewW / targetAspect));
            viewX = 0;
            viewY = (windowHeight - viewH) / 2;
        }

        scaleX = (float) viewW / (float) logicalWidth;
        scaleY = (float) viewH / (float) logicalHeight;
        javax.microedition.lcdui.c.setScale(scaleX, scaleY);
        javax.microedition.lcdui.c.bI(viewW, viewH);
        javax.microedition.lcdui.c.p(0, 0, 0, 0);
    }

    public static int getLogicalWidth() {
        return logicalWidth;
    }

    public static int getLogicalHeight() {
        return logicalHeight;
    }

    public static int getWindowWidth() {
        return windowWidth;
    }

    public static int getWindowHeight() {
        return windowHeight;
    }

    public static int getViewX() {
        return viewX;
    }

    public static int getViewY() {
        return viewY;
    }

    public static int getViewW() {
        return viewW;
    }

    public static int getViewH() {
        return viewH;
    }

    public static float getScaleX() {
        return scaleX;
    }

    public static float getScaleY() {
        return scaleY;
    }

    public static double toFramebufferX(double mouseWinX) {
        return mouseWinX * dpiScaleX;
    }

    public static double toFramebufferY(double mouseWinY) {
        return mouseWinY * dpiScaleY;
    }

    public static int toGameX(double mouseX) {
        double fbX = mouseX * dpiScaleX;
        double gx = (fbX - viewX) / scaleX;
        if (gx < 0) gx = 0;
        if (gx >= logicalWidth) gx = logicalWidth - 1;
        return (int) Math.round(gx);
    }

    public static int toGameY(double mouseY) {
        double fbY = mouseY * dpiScaleY;
        double gy = (fbY - viewY) / scaleY;
        if (gy < 0) gy = 0;
        if (gy >= logicalHeight) gy = logicalHeight - 1;
        return (int) Math.round(gy);
    }
}
