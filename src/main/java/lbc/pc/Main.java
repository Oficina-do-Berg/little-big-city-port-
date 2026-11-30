package lbc.pc;

import com.gameloft.android.GAND.GloftLCEF.S800x480.GloftLCEF;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import javax.microedition.khronos.opengles.GL10;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.lwjgl.system.MemoryUtil.NULL;

public final class Main {
    private static volatile boolean closeRequested = false;
    private static long window = NULL;
    private static boolean fullscreen = false;
    private static int windowedX = 100;
    private static int windowedY = 100;
    private static int windowedW = 1280;
    private static int windowedH = 720;
    private static volatile boolean viewportDirty = false;
    private static volatile boolean swapIntervalDirty = false;
    private static volatile boolean windowFocused = true;
    private static volatile boolean pauseOnAltTab = false;

    public static void main(String[] args) {
        parseLauncherArgs(args);
        configureSystemProperties();
        configureLauncherLoggingIfNeeded();
        AudioEngine.init();

        GLFWErrorCallback.createPrint(System.err).set();
        if (!GLFW.glfwInit()) {
            throw new IllegalStateException("Unable to initialize GLFW");
        }

        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_RESIZABLE, GLFW.GLFW_TRUE);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 2);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 1);
        if (ProjectPaths.isMacOs()) {
            GLFW.glfwWindowHint(GLFW.GLFW_COCOA_RETINA_FRAMEBUFFER, GLFW.GLFW_TRUE);
        }

        window = GLFW.glfwCreateWindow(windowedW, windowedH, "Little Big City (PC Port)", NULL, NULL);
        if (window == NULL) {
            GLFW.glfwTerminate();
            throw new RuntimeException("Failed to create the GLFW window");
        }

        centerWindowOnMonitor();
        loadWindowIcon();
        syncWindowViewport();

        GLFW.glfwSetFramebufferSizeCallback(window, (win, width, height) -> {
            if (width > 0 && height > 0) {
                syncWindowViewport();
                viewportDirty = true;
            }
        });
        GLFW.glfwSetWindowSizeCallback(window, (win, width, height) -> {
            if (width > 0 && height > 0) {
                syncWindowViewport();
                viewportDirty = true;
            }
        });

        // Keep city running in background on Alt+Tab (or pause if configured in Launcher), muting audio optionally!
        GLFW.glfwSetWindowFocusCallback(window, (win, focused) -> {
            windowFocused = focused;
            AudioEngine.setBackgroundMuted(!focused);
        });

        GLFW.glfwMakeContextCurrent(window);
        GLFW.glfwSwapInterval(1); // VSync enabled
        GL.createCapabilities();

        // Pre-game launcher & settings dashboard (Resolution, Display, Language, FPS, Audio, Assists, GitHub)
        if (!StartupScreen.showAndWait(window, Main::applyLauncherWindowConfig)) {
            AudioEngine.shutdown();
            GLFW.glfwDestroyWindow(window);
            GLFW.glfwTerminate();
            System.exit(0);
            return;
        }
        GLFW.glfwSwapInterval(
                GameStateBridge.getFpsMode() == GameStateBridge.FPS_MODE_TURBO_240 ? 0 : 1
        );
        StartupScreen.configureInGameModal(
                window,
                Main::applyLauncherWindowConfig,
                () -> viewportDirty = true,
                () -> swapIntervalDirty = true
        );

        InputController input = new InputController();
        input.installCallbacks(window, new InputController.WindowActionCallbacks() {
            @Override
            public void onToggleStretch() {
                RenderViewport.toggleStretchMode();
                viewportDirty = true;
            }

            @Override
            public void onToggleFullscreen() {
                toggleFullscreen();
            }

            @Override
            public void onFpsModeChanged(int newFpsMode) {
                swapIntervalDirty = true;
            }
        });

        javax.microedition.c.e.setExitCallback(() -> closeRequested = true);

        // Initialize core MIDlet at the exact native widescreen aspect ratio of the window (zero stretch!)
        System.setProperty("microedition.width", String.valueOf(RenderViewport.getLogicalWidth()));
        System.setProperty("microedition.height", String.valueOf(RenderViewport.getLogicalHeight()));
        GloftLCEF midlet = new GloftLCEF();
        midlet.hh();

        javax.microedition.lcdui.c canvas = javax.microedition.lcdui.c.aoP;
        if (canvas == null) {
            throw new IllegalStateException("Game canvas failed to initialize");
        }

        canvas.a(GL10.INSTANCE);
        canvas.ca();
        canvas.Y(true);

        GLFW.glfwShowWindow(window);

        long prevFrameNs = System.nanoTime();
        long fpsWindowStartNs = prevFrameNs;
        int fpsWindowFrames = 0;
        double liveFps = 81.0;

        while (!GLFW.glfwWindowShouldClose(window) && !closeRequested) {
            long frameStartNs = System.nanoTime();
            double dtSec = (frameStartNs - prevFrameNs) / 1_000_000_000.0;
            prevFrameNs = frameStartNs;

            if (swapIntervalDirty) {
                swapIntervalDirty = false;
                int mode = GameStateBridge.getFpsMode();
                GLFW.glfwSwapInterval(mode == GameStateBridge.FPS_MODE_TURBO_240 ? 0 : 1);
            }

            GLFW.glfwPollEvents();
            if (pauseOnAltTab && !windowFocused) {
                GLFW.glfwWaitEventsTimeout(0.05);
                prevFrameNs = System.nanoTime();
                fpsWindowStartNs = prevFrameNs;
                fpsWindowFrames = 0;
                continue;
            }
            input.updatePerFrame(dtSec);
            GameStateBridge.tickPerFrame(dtSec, liveFps);

            if (viewportDirty) {
                viewportDirty = false;
                GameStateBridge.syncLogicalResolution(
                        RenderViewport.getLogicalWidth(),
                        RenderViewport.getLogicalHeight()
                );
                canvas.ca();
            }

            // Clear full window (including pillarbox/letterbox borders) before game renders
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glViewport(0, 0, RenderViewport.getWindowWidth(), RenderViewport.getWindowHeight());
            GL11.glClearColor(0f, 0f, 0f, 1f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);

            // Restore exact active game viewport before GLLib renders so maximized/fullscreen never drifts!
            GL11.glViewport(
                    RenderViewport.getViewX(),
                    RenderViewport.getViewY(),
                    RenderViewport.getViewW(),
                    RenderViewport.getViewH()
            );

            canvas.bZ();
            SmartBuyController.syncPlacementState();
            if (StartupScreen.isInGameModalOpen()) {
                StartupScreen.renderInGameModal(dtSec);
            } else {
                HudOverlay.render();
            }

            GLFW.glfwSwapBuffers(window);

            // In Native VSync mode (default), NEVER sleep after glfwSwapBuffers so 75Hz/81Hz/120Hz/144Hz/240Hz
            // monitors lock 1:1 to every hardware refresh with zero VSync judder!
            // In Turbo 240 FPS mode (VSync off), pace cleanly to 240 FPS (4.166ms) without burning 100% CPU.
            if (GameStateBridge.getFpsMode() == GameStateBridge.FPS_MODE_TURBO_240) {
                long targetTurboNs = 4_166_667L;
                long elapsedNs = System.nanoTime() - frameStartNs;
                if (elapsedNs < targetTurboNs) {
                    long remNs = targetTurboNs - elapsedNs;
                    if (remNs > 2_000_000L) {
                        try {
                            Thread.sleep((remNs - 1_500_000L) / 1_000_000L);
                        } catch (InterruptedException ignored) {
                        }
                    }
                    while (System.nanoTime() - frameStartNs < targetTurboNs) {
                        Thread.onSpinWait();
                    }
                }
            }

            fpsWindowFrames++;
            long nowNs = System.nanoTime();
            long windowElapsedNs = nowNs - fpsWindowStartNs;
            if (windowElapsedNs >= 250_000_000L) {
                liveFps = (fpsWindowFrames * 1_000_000_000.0) / windowElapsedNs;
                GameStateBridge.setMeasuredFps((int) Math.round(liveFps));
                fpsWindowFrames = 0;
                fpsWindowStartNs = nowNs;
            }
        }

        try {
            MultiMoveController.abortCarryAndExit();
            canvas.Y(false);
        } catch (Throwable ignored) {
        }
        AudioEngine.shutdown();
        GLFW.glfwDestroyWindow(window);
        GLFW.glfwTerminate();
        System.exit(0);
    }

    private static void parseLauncherArgs(String[] args) {
        if (args == null) return;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("--skip-launcher".equals(arg)) {
                System.setProperty("lbc.skipLauncher", "true");
            } else if ("--data".equals(arg) && i + 1 < args.length) {
                System.setProperty("lbc.data", args[++i]);
            } else if (arg.startsWith("--data=")) {
                String val = arg.substring("--data=".length()).trim();
                if (!val.isEmpty()) {
                    System.setProperty("lbc.data", val);
                }
            }
        }
    }

    private static void configureLauncherLoggingIfNeeded() {
        boolean underLauncher = "1".equals(System.getenv("RECOMPLAUNCHER"))
                || System.getProperty("lbc.data") != null
                || (System.getenv("RECOMPLAUNCHER_DATA") != null && !System.getenv("RECOMPLAUNCHER_DATA").isBlank());
        if (!underLauncher) {
            return;
        }
        try {
            Files.createDirectories(ProjectPaths.LOGS_DIR);
            Path logFile = ProjectPaths.LOGS_DIR.resolve("little-big-city.log");
            Path prevLog = ProjectPaths.LOGS_DIR.resolve("little-big-city.prev.log");
            if (Files.exists(logFile)) {
                Files.move(logFile, prevLog, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            java.io.PrintStream fileOut = new java.io.PrintStream(
                    Files.newOutputStream(logFile), true, java.nio.charset.StandardCharsets.UTF_8);
            java.io.PrintStream origErr = System.err;
            System.setErr(new java.io.PrintStream(new java.io.OutputStream() {
                @Override
                public void write(int b) {
                    origErr.write(b);
                    fileOut.write(b);
                }

                @Override
                public void write(byte[] b, int off, int len) {
                    origErr.write(b, off, len);
                    fileOut.write(b, off, len);
                }

                @Override
                public void flush() {
                    origErr.flush();
                    fileOut.flush();
                }
            }, true, java.nio.charset.StandardCharsets.UTF_8));
            Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
                System.err.println("[LBC-PC] Uncaught exception on thread " + t.getName() + ":");
                e.printStackTrace(System.err);
            });
        } catch (Throwable ignored) {
        }
    }

    private static void configureSystemProperties() {
        System.setProperty("java.awt.headless", "true");
        System.setProperty("microedition.locale", System.getProperty("lbc.locale", "pt-BR"));
        System.setProperty("microedition.locale.country", "BR");
        System.setProperty("microedition.locale.simcountry", "BR");
        System.setProperty("microedition.locale.usercountry", "BR");
        System.setProperty("microedition.sensor.version", "1.0");
        System.setProperty("microedition.device", ProjectPaths.platformTag());
        System.setProperty("microedition.device.version", "11");
        System.setProperty("HDIDFV", "PC_HDIDFV_0001");
        System.setProperty("AndroidID", "pc00000000000001");
        System.setProperty("Serial", "LBC000000001");
        System.setProperty("IMEI", "000000000000000");
        System.setProperty("DebugMode", "false");
        System.setProperty("isDeviceRooted", "0");
        System.setProperty("supports.mixing", "true");
        System.setProperty("microedition.media.version", "1.1");
        System.setProperty("microedition.width", "800");
        System.setProperty("microedition.height", "480");
        System.setProperty("microedition.screen.virtual", "true");
    }

    private static boolean isWaylandSession() {
        try {
            return GLFW.glfwGetPlatform() == GLFW.GLFW_PLATFORM_WAYLAND;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void syncWindowViewport() {
        IntBuffer fbW = BufferUtils.createIntBuffer(1);
        IntBuffer fbH = BufferUtils.createIntBuffer(1);
        IntBuffer winW = BufferUtils.createIntBuffer(1);
        IntBuffer winH = BufferUtils.createIntBuffer(1);
        GLFW.glfwGetFramebufferSize(window, fbW, fbH);
        GLFW.glfwGetWindowSize(window, winW, winH);
        if (fbW.get(0) > 0 && fbH.get(0) > 0) {
            int sw = winW.get(0) > 0 ? winW.get(0) : fbW.get(0);
            int sh = winH.get(0) > 0 ? winH.get(0) : fbH.get(0);
            RenderViewport.updateSizes(fbW.get(0), fbH.get(0), sw, sh);
        }
    }

    private static void centerWindowOnMonitor() {
        if (isWaylandSession()) {
            return; // Wayland compositors position top-level windows themselves
        }
        long monitor = GLFW.glfwGetPrimaryMonitor();
        if (monitor != NULL) {
            GLFWVidMode vid = GLFW.glfwGetVideoMode(monitor);
            if (vid != null) {
                windowedX = Math.max(0, (vid.width() - windowedW) / 2);
                windowedY = Math.max(24, (vid.height() - windowedH) / 2);
                GLFW.glfwSetWindowPos(window, windowedX, windowedY);
            }
        }
    }

    private static void applyLauncherWindowConfig(int displayMode, int targetW, int targetH, boolean pauseWhenUnfocused) {
        pauseOnAltTab = pauseWhenUnfocused;
        long monitor = GLFW.glfwGetPrimaryMonitor();
        GLFWVidMode vid = (monitor != NULL) ? GLFW.glfwGetVideoMode(monitor) : null;

        if (displayMode == 2 && monitor != NULL && vid != null) {
            // Fullscreen
            if (!fullscreen) {
                windowedW = targetW;
                windowedH = targetH;
                fullscreen = true;
                GLFW.glfwSetWindowMonitor(window, monitor, 0, 0, vid.width(), vid.height(), vid.refreshRate());
            }
        } else {
            if (fullscreen) {
                fullscreen = false;
                GLFW.glfwSetWindowMonitor(window, NULL, windowedX, windowedY, targetW, targetH, 0);
            }
            if (displayMode == 1) {
                // Maximized window
                windowedW = targetW;
                windowedH = targetH;
                GLFW.glfwMaximizeWindow(window);
            } else {
                // Normal windowed mode at chosen resolution
                if (GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE) {
                    GLFW.glfwRestoreWindow(window);
                }
                windowedW = targetW;
                windowedH = targetH;
                GLFW.glfwSetWindowSize(window, targetW, targetH);
                centerWindowOnMonitor();
            }
        }

        syncWindowViewport();
        viewportDirty = true;
    }

    private static void toggleFullscreen() {
        fullscreen = !fullscreen;
        long monitor = GLFW.glfwGetPrimaryMonitor();
        if (monitor == NULL) return;
        GLFWVidMode vid = GLFW.glfwGetVideoMode(monitor);
        if (vid == null) return;

        if (fullscreen) {
            IntBuffer pw = BufferUtils.createIntBuffer(1);
            IntBuffer ph = BufferUtils.createIntBuffer(1);
            GLFW.glfwGetWindowSize(window, pw, ph);
            if (pw.get(0) > 0 && ph.get(0) > 0) {
                windowedW = pw.get(0);
                windowedH = ph.get(0);
            }
            if (!isWaylandSession()) {
                IntBuffer px = BufferUtils.createIntBuffer(1);
                IntBuffer py = BufferUtils.createIntBuffer(1);
                GLFW.glfwGetWindowPos(window, px, py);
                windowedX = px.get(0);
                windowedY = py.get(0);
            }
            GLFW.glfwSetWindowMonitor(window, monitor, 0, 0, vid.width(), vid.height(), vid.refreshRate());
        } else {
            GLFW.glfwSetWindowMonitor(window, NULL, windowedX, windowedY, windowedW, windowedH, 0);
        }
        syncWindowViewport();
        GLFW.glfwSwapInterval(
                GameStateBridge.getFpsMode() == GameStateBridge.FPS_MODE_TURBO_240 ? 0 : 1
        );
        StartupScreen.configureInGameModal(
                window,
                Main::applyLauncherWindowConfig,
                () -> viewportDirty = true,
                () -> swapIntervalDirty = true
        );
        viewportDirty = true;
    }

    private static void loadWindowIcon() {
        if (ProjectPaths.isMacOs() || isWaylandSession()) {
            // macOS Cocoa and Wayland compositors do not support per-window titlebar icons via glfwSetWindowIcon
            return;
        }
        Path iconPath = ProjectPaths.resolveResource(ProjectPaths.RESOURCES_DIR, "res/drawable-xhdpi/icon.png");
        if (!Files.exists(iconPath)) {
            return;
        }
        try {
            BufferedImage img = ImageIO.read(iconPath.toFile());
            if (img == null) return;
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
            try (GLFWImage.Buffer icons = GLFWImage.malloc(1)) {
                icons.position(0).width(w).height(h).pixels(rgba);
                GLFW.glfwSetWindowIcon(window, icons);
            }
        } catch (Exception ignored) {
        }
    }
}
