package lbc.pc;

import org.lwjgl.glfw.GLFW;

public final class InputController {
    private static final int KEY_BACK = -8;
    private static final int KEY_OK = -5;

    private double lastMouseWinX = 640;
    private double lastMouseWinY = 360;

    // Left mouse (native tap & drag with zero-drop click protection for fast PC clicks!)
    private boolean leftPressed = false;
    private boolean leftPressedThisFrame = false;
    private boolean deferredLeftRelease = false;
    private int deferredReleaseGx = 0;
    private int deferredReleaseGy = 0;
    private boolean hudConsumedLeftPress = false;
    private boolean multiMoveConsumedLeftPress = false;
    private boolean smartBuyConsumedLeftPress = false;

    // Coalesced left-drag move so 1000Hz gaming mice never lose intermediate deltas in GLLib!
    private boolean pendingLeftMove = false;
    private int pendingLeftMoveGx = 0;
    private int pendingLeftMoveGy = 0;

    // Right mouse (exact sub-pixel camera pan + silky momentum glide on flick!)
    private boolean rightButtonDown = false;
    private double rightLastWinX = 0.0;
    private double rightLastWinY = 0.0;
    private final Object panLock = new Object();
    private double pendingRightWinDx = 0.0;
    private double pendingRightWinDy = 0.0;
    private double inertiaVelX = 0.0;
    private double inertiaVelY = 0.0;

    // WASD / Arrow smooth velocity camera pan (on map) or menu scroll (in shop)
    private boolean keyW, keyA, keyS, keyD;
    private double wasdVelX = 0.0;
    private double wasdVelY = 0.0;
    private double menuKeyRepeatTimer = 0.0;

    // Queued mouse-wheel scroll (processed safely on main game thread)
    private final Object scrollLock = new Object();
    private double pendingWheelX = 0.0;
    private double pendingWheelY = 0.0;

    public interface WindowActionCallbacks {
        void onToggleStretch();

        void onToggleFullscreen();

        void onFpsModeChanged(int newFpsMode);
    }

    public void installCallbacks(long window, WindowActionCallbacks windowActions) {
        GLFW.glfwSetCursorPosCallback(window, (win, xpos, ypos) -> {
            this.lastMouseWinX = xpos;
            this.lastMouseWinY = ypos;
            if (StartupScreen.isInGameModalOpen()) {
                StartupScreen.onInGameMouseMove(win, xpos, ypos);
                return;
            }
            javax.microedition.lcdui.c canvas = javax.microedition.lcdui.c.aoP;
            if (canvas == null) return;

            int gx = RenderViewport.toGameX(xpos);
            int gy = RenderViewport.toGameY(ypos);
            HudOverlay.updateHover(gx, gy);
            MultiMoveController.onMouseMove(gx, gy);
            SmartBuyController.onMouseMove(gx, gy);

            if (multiMoveConsumedLeftPress || smartBuyConsumedLeftPress) {
                return;
            }
            if (leftPressed) {
                pendingLeftMove = true;
                pendingLeftMoveGx = gx;
                pendingLeftMoveGy = gy;
            } else if (rightButtonDown && GameStateBridge.isOnCityMap()) {
                double stepWinX = rightLastWinX - xpos;
                double stepWinY = rightLastWinY - ypos;
                rightLastWinX = xpos;
                rightLastWinY = ypos;
                synchronized (panLock) {
                    pendingRightWinDx += stepWinX;
                    pendingRightWinDy += stepWinY;
                }
            }
        });

        GLFW.glfwSetMouseButtonCallback(window, (win, button, action, mods) -> {
            if (StartupScreen.isInGameModalOpen()) {
                StartupScreen.onInGameMouseButton(win, button, action);
                return;
            }
            javax.microedition.lcdui.c canvas = javax.microedition.lcdui.c.aoP;
            if (canvas == null) return;

            int gx = RenderViewport.toGameX(lastMouseWinX);
            int gy = RenderViewport.toGameY(lastMouseWinY);

            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                boolean shiftOrCtrl = (mods & (GLFW.GLFW_MOD_SHIFT | GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
                if (action == GLFW.GLFW_PRESS) {
                    inertiaVelX = 0.0;
                    inertiaVelY = 0.0;
                    com.gameloft.android2d.c.b.closeOnClickOutside();
                    if (MultiMoveController.onMouseDown(gx, gy, shiftOrCtrl)) {
                        multiMoveConsumedLeftPress = true;
                        hudConsumedLeftPress = true;
                        return;
                    }
                    if (SmartBuyController.onMouseDown(gx, gy)) {
                        smartBuyConsumedLeftPress = true;
                        hudConsumedLeftPress = true;
                        return;
                    }
                    if (HudOverlay.onMouseDown(gx, gy)) {
                        hudConsumedLeftPress = true;
                        return;
                    }
                    GameStateBridge.stopMenuGlideOnPress();
                    leftPressed = true;
                    leftPressedThisFrame = true;
                    deferredLeftRelease = false;
                    pendingLeftMove = false;
                    canvas.pcPointerDown(0, gx, gy);
                } else if (action == GLFW.GLFW_RELEASE) {
                    if (multiMoveConsumedLeftPress) {
                        multiMoveConsumedLeftPress = false;
                        hudConsumedLeftPress = false;
                        MultiMoveController.onMouseUp(gx, gy, shiftOrCtrl);
                        return;
                    }
                    if (smartBuyConsumedLeftPress) {
                        smartBuyConsumedLeftPress = false;
                        hudConsumedLeftPress = false;
                        SmartBuyController.onMouseUp(gx, gy);
                        return;
                    }
                    if (hudConsumedLeftPress) {
                        hudConsumedLeftPress = false;
                        HudOverlay.onMouseUp(gx, gy);
                        return;
                    }
                    if (leftPressed) {
                        leftPressed = false;
                        pendingLeftMove = false;
                        if (leftPressedThisFrame) {
                            // GLLib ignores PointerUp if sent in the exact same frame as PointerDown!
                            deferredLeftRelease = true;
                            deferredReleaseGx = gx;
                            deferredReleaseGy = gy;
                        } else {
                            canvas.pcPointerUp(0, gx, gy);
                        }
                    }
                }
            } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                if (action == GLFW.GLFW_PRESS && !leftPressed && GameStateBridge.isOnCityMap()) {
                    rightButtonDown = true;
                    rightLastWinX = lastMouseWinX;
                    rightLastWinY = lastMouseWinY;
                    inertiaVelX = 0.0;
                    inertiaVelY = 0.0;
                    GameStateBridge.resetPanSubpixels();
                } else if (action == GLFW.GLFW_RELEASE) {
                    rightButtonDown = false;
                }
            }
        });

        GLFW.glfwSetScrollCallback(window, (win, xoffset, yoffset) -> {
            if (StartupScreen.isInGameModalOpen()) {
                StartupScreen.onInGameScroll(yoffset);
                return;
            }
            if (Math.abs(xoffset) < 0.01 && Math.abs(yoffset) < 0.01) {
                return;
            }
            synchronized (scrollLock) {
                pendingWheelX += xoffset;
                pendingWheelY += yoffset;
            }
        });

        GLFW.glfwSetCharCallback(window, (win, codepoint) -> {
            if (com.gameloft.android2d.c.b.isInputActive() && codepoint >= 32 && codepoint < 127) {
                com.gameloft.android2d.c.b.onDigitOrChar((char) codepoint);
            }
        });

        GLFW.glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (StartupScreen.isInGameModalOpen()) {
                StartupScreen.onInGameKey(win, key, action, mods);
                return;
            }
            if (action == GLFW.GLFW_PRESS) {
                if (key == GLFW.GLFW_KEY_F10) {
                    windowActions.onToggleStretch();
                    return;
                }
                if (key == GLFW.GLFW_KEY_F11
                        || (key == GLFW.GLFW_KEY_ENTER && (mods & (GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) != 0)
                        || (key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0 && (mods & GLFW.GLFW_MOD_SUPER) != 0)) {
                    windowActions.onToggleFullscreen();
                    return;
                }
                if (key == GLFW.GLFW_KEY_F4) {
                    int next = switch (android.opengl.GLES20.getHdShaderMode()) {
                        case android.opengl.GLES20.HD_SHADER_REMASTER_XBR -> android.opengl.GLES20.HD_SHADER_CRISP_AA;
                        case android.opengl.GLES20.HD_SHADER_CRISP_AA -> android.opengl.GLES20.HD_SHADER_ORIGINAL;
                        default -> android.opengl.GLES20.HD_SHADER_REMASTER_XBR;
                    };
                    android.opengl.GLES20.setHdShaderMode(next);
                    HudOverlay.notifyHdModeToggled();
                    return;
                }
                if (key == GLFW.GLFW_KEY_F5) {
                    HudOverlay.triggerAutoLootHotkey();
                    return;
                }
                if (key == GLFW.GLFW_KEY_F6) {
                    HudOverlay.triggerInfiniteEnergyHotkey();
                    return;
                }
                if (key == GLFW.GLFW_KEY_F7) {
                    HudOverlay.triggerSkipTimeHotkey();
                    return;
                }
                if (key == GLFW.GLFW_KEY_F8) {
                    int mode = GameStateBridge.cycleFpsMode();
                    windowActions.onFpsModeChanged(mode);
                    HudOverlay.notifyFpsModeToggled();
                    return;
                }
                if (key == GLFW.GLFW_KEY_F9) {
                    GameStateBridge.toggleShowFpsOverlay();
                    return;
                }
                if (!com.gameloft.android2d.c.b.isInputActive()) {
                    if (MultiMoveController.onKeyPress(key, mods)) {
                        return;
                    }
                    int curGx = RenderViewport.toGameX(lastMouseWinX);
                    int curGy = RenderViewport.toGameY(lastMouseWinY);
                    if (SmartBuyController.onKeyPress(key, curGx, curGy)) {
                        return;
                    }
                }
            }

            if (com.gameloft.android2d.c.b.isInputActive()) {
                if (action == GLFW.GLFW_PRESS || action == GLFW.GLFW_REPEAT) {
                    if (key == GLFW.GLFW_KEY_BACKSPACE) {
                        com.gameloft.android2d.c.b.onBackspace();
                    } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                        com.gameloft.android2d.c.b.onConfirm();
                    } else if (key == GLFW.GLFW_KEY_ESCAPE) {
                        com.gameloft.android2d.c.b.onCancel();
                    }
                }
                return;
            }

            javax.microedition.lcdui.c canvas = javax.microedition.lcdui.c.aoP;
            boolean down = (action == GLFW.GLFW_PRESS || action == GLFW.GLFW_REPEAT);
            if (action == GLFW.GLFW_PRESS || action == GLFW.GLFW_RELEASE) {
                switch (key) {
                    case GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_UP -> keyW = down;
                    case GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_DOWN -> keyS = down;
                    case GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_LEFT -> keyA = down;
                    case GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_RIGHT -> keyD = down;
                    case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_BACKSPACE -> {
                        if (canvas != null) {
                            if (action == GLFW.GLFW_PRESS) canvas.pcKeyDown(KEY_BACK);
                            else canvas.pcKeyUp(KEY_BACK);
                        }
                    }
                    case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                        if (canvas != null) {
                            if (action == GLFW.GLFW_PRESS) canvas.pcKeyDown(KEY_OK);
                            else canvas.pcKeyUp(KEY_OK);
                        }
                    }
                    default -> {
                    }
                }
            }
        });
    }

    public void updatePerFrame(double dtSec) {
        javax.microedition.lcdui.c canvas = javax.microedition.lcdui.c.aoP;
        if (canvas == null) return;

        double dt = Math.max(0.001, Math.min(0.1, dtSec));

        // Deliver coalesced left-drag move or next-frame deferred click release cleanly to GLLib
        if (deferredLeftRelease && !leftPressedThisFrame) {
            deferredLeftRelease = false;
            canvas.pcPointerUp(0, deferredReleaseGx, deferredReleaseGy);
        } else if (pendingLeftMove && !leftPressedThisFrame) {
            pendingLeftMove = false;
            canvas.pcPointerMove(0, pendingLeftMoveGx, pendingLeftMoveGy);
        }
        leftPressedThisFrame = false;

        boolean onCityMap = GameStateBridge.isOnCityMap();
        MultiMoveController.tickPerFrame(
                RenderViewport.toGameX(lastMouseWinX),
                RenderViewport.toGameY(lastMouseWinY)
        );

        // 1. Sub-pixel Right-Click Camera Drag + Smooth Inertial Momentum on City Map
        double rWinDx, rWinDy;
        synchronized (panLock) {
            rWinDx = pendingRightWinDx;
            rWinDy = pendingRightWinDy;
            pendingRightWinDx = 0.0;
            pendingRightWinDy = 0.0;
        }

        if (onCityMap) {
            if (rightButtonDown) {
                double sx = Math.max(0.1, RenderViewport.getScaleX());
                double sy = Math.max(0.1, RenderViewport.getScaleY());
                double logDx = RenderViewport.toFramebufferX(rWinDx) / sx;
                double logDy = RenderViewport.toFramebufferY(rWinDy) / sy;
                if (Math.abs(logDx) > 0.0001 || Math.abs(logDy) > 0.0001) {
                    GameStateBridge.panCityCameraSmooth(logDx, logDy);
                }
                double instVx = logDx / dt;
                double instVy = logDy / dt;
                double blend = 1.0 - Math.exp(-22.0 * dt);
                inertiaVelX += (instVx - inertiaVelX) * blend;
                inertiaVelY += (instVy - inertiaVelY) * blend;
            } else if (!leftPressed && (Math.abs(inertiaVelX) > 4.0 || Math.abs(inertiaVelY) > 4.0)) {
                GameStateBridge.panCityCameraSmooth(inertiaVelX * dt, inertiaVelY * dt);
                double decay = Math.exp(-9.5 * dt);
                inertiaVelX *= decay;
                inertiaVelY *= decay;
            } else {
                inertiaVelX = 0.0;
                inertiaVelY = 0.0;
            }
        } else {
            inertiaVelX = 0.0;
            inertiaVelY = 0.0;
        }

        // 2. Mouse Wheel: Smooth 50-Step Zoom on City Map, or Exponential Glide Scroll in Shop/Menus
        double wheelX;
        double wheelY;
        synchronized (scrollLock) {
            wheelX = pendingWheelX;
            wheelY = pendingWheelY;
            pendingWheelX = 0.0;
            pendingWheelY = 0.0;
        }

        if ((Math.abs(wheelX) > 0.001 || Math.abs(wheelY) > 0.001) && !leftPressed) {
            if (onCityMap) {
                int cursorGx = RenderViewport.toGameX(lastMouseWinX);
                int cursorGy = RenderViewport.toGameY(lastMouseWinY);
                GameStateBridge.zoomCityCamera(wheelY, cursorGx, cursorGy);
            } else {
                double forwardSteps = (-wheelY) + wheelX;
                GameStateBridge.scrollActiveMenu(forwardSteps);
            }
        }

        // 3. WASD / Arrow Keys: Smooth Accelerated Velocity Pan on Map, or Smooth Step Scroll in Shop
        if (!leftPressed && !rightButtonDown) {
            if (onCityMap) {
                double targetVx = ((keyD ? 1 : 0) - (keyA ? 1 : 0)) * 430.0;
                double targetVy = ((keyS ? 1 : 0) - (keyW ? 1 : 0)) * 430.0;
                double accel = 1.0 - Math.exp(-16.0 * dt);
                wasdVelX += (targetVx - wasdVelX) * accel;
                wasdVelY += (targetVy - wasdVelY) * accel;
                if (Math.abs(wasdVelX) > 2.0 || Math.abs(wasdVelY) > 2.0) {
                    inertiaVelX = 0.0;
                    inertiaVelY = 0.0;
                    GameStateBridge.panCityCameraSmooth(wasdVelX * dt, wasdVelY * dt);
                } else {
                    wasdVelX = 0.0;
                    wasdVelY = 0.0;
                }
            } else {
                wasdVelX = 0.0;
                wasdVelY = 0.0;
                if (menuKeyRepeatTimer > 0.0) {
                    menuKeyRepeatTimer -= dt;
                } else {
                    int dir = (keyD || keyS ? 1 : 0) - (keyA || keyW ? 1 : 0);
                    if (dir != 0) {
                        GameStateBridge.scrollActiveMenu(dir);
                        menuKeyRepeatTimer = 0.16;
                    }
                }
            }
        } else {
            wasdVelX = 0.0;
            wasdVelY = 0.0;
        }
    }
}
