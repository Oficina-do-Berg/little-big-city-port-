package lbc.pc;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/**
 * Renders native-art-styled PC HUD buttons docked cleanly along the bottom-right bar
 * immediately to the left of the orange MENU button (never overlapping Pause, Gameloft G,
 * top resource bars, MISSÃO, or the expanded MENU drawer, and aspect-corrected in 16:9 fullscreen!):
 *  1) Auto Coleta (toggle ON/OFF, shows ready-loot red badge when OFF & loot is waiting)
 *  2) Energia Infinita (toggle ON/OFF, keeps energy bar permanently full)
 *  3) Passar Tempo (+30m fast-forward on click, with crisp flash feedback)
 */
public final class HudOverlay {
    // MENU button & drawer always occupy [logicalW - 120 .. logicalW - 4], bottom baseline [logicalH - 5].
    // Anchor the 3 buttons horizontally just to the left of MENU at [logicalW - 130], [logicalH - 49]!
    private static final int RIGHT_MARGIN_FROM_EDGE = 130;
    private static final int BOTTOM_MARGIN_FROM_EDGE = 49;
    private static final int BTN_W = 46;
    private static final int BTN_H = 44;
    private static final int BTN_GAP = 6;

    // 4x supersampled icon dimensions for razor-sharp edges at any window resolution
    private static final int TEX_W = BTN_W * 4;
    private static final int TEX_H = BTN_H * 4;

    private static final int TOOLTIP_W = 158;
    private static final int TOOLTIP_H = 27;

    private static final int BTN_NONE = 0;
    private static final int BTN_AUTO_LOOT = 1;
    private static final int BTN_INF_ENERGY = 2;
    private static final int BTN_SKIP_TIME = 3;
    private static final int BTN_PAUSE_PC_SETTINGS = 4;
    private static final int BTN_MULTI_MOVE = 5;

    private static boolean texturesReady = false;
    private static int texMultiMove = 0;
    private static int texLootOff = 0;
    private static int texLootOn = 0;
    private static int texLootWaitEnergy = 0;
    private static int texEnergyOff = 0;
    private static int texEnergyOn = 0;
    private static int texSkipTimeOff = 0;
    private static int texSkipTimeOn = 0;

    private static int texTooltipMultiMove = 0;
    private static int texTooltipLootOff = 0;
    private static int texTooltipLootOn = 0;
    private static int texTooltipLootNoEnergy = 0;
    private static int texTooltipEnergyOff = 0;
    private static int texTooltipEnergyOn = 0;
    private static int texTooltipSkipOff = 0;
    private static int texTooltipSkipOn = 0;
    private static int texTooltipVsyncFps = 0;
    private static int texTooltipTurbo240 = 0;
    private static int texTooltip25Fps = 0;
    private static int texTooltipHdXbr = 0;
    private static int texTooltipHdCrisp = 0;
    private static int texTooltipHdOrig = 0;

    // Dynamic badge, live FPS counter & Pause Menu PC Settings tile textures
    private static int texBadge = 0;
    private static int cachedBadgeCount = -1;
    private static int texFpsPill = 0;
    private static int cachedFpsValue = -1;
    private static int texPausePcNormal = 0;
    private static int texPausePcHover = 0;
    private static String cachedPausePcLabel = null;

    private static volatile int hoveredButton = BTN_NONE;
    private static volatile int pressedButton = BTN_NONE;
    private static volatile long fpsToastUntilMs = 0L;
    private static volatile long hdToastUntilMs = 0L;

    private static final IntBuffer viewportBuf = BufferUtils.createIntBuffer(4);

    private HudOverlay() {
    }

    public static void updateHover(int gx, int gy) {
        if (GameStateBridge.isPauseMenuVisible()) {
            hoveredButton = hitTestPausePc(gx, gy) ? BTN_PAUSE_PC_SETTINGS : BTN_NONE;
            return;
        }
        if (!GameStateBridge.areAssistButtonsAllowed() || !GameStateBridge.isCityHudVisible()) {
            hoveredButton = BTN_NONE;
            return;
        }
        hoveredButton = hitTest(gx, gy);
    }

    public static boolean onMouseDown(int gx, int gy) {
        if (GameStateBridge.isPauseMenuVisible()) {
            if (hitTestPausePc(gx, gy)) {
                pressedButton = BTN_PAUSE_PC_SETTINGS;
                hoveredButton = BTN_PAUSE_PC_SETTINGS;
                return true;
            }
            pressedButton = BTN_NONE;
            return false;
        }
        if (!GameStateBridge.areAssistButtonsAllowed() || !GameStateBridge.isCityHudVisible()) {
            pressedButton = BTN_NONE;
            return false;
        }
        int hit = hitTest(gx, gy);
        if (hit != BTN_NONE) {
            pressedButton = hit;
            hoveredButton = hit;
            return true;
        }
        pressedButton = BTN_NONE;
        return false;
    }

    public static boolean onMouseUp(int gx, int gy) {
        int wasPressed = pressedButton;
        pressedButton = BTN_NONE;
        if (wasPressed == BTN_PAUSE_PC_SETTINGS) {
            if (GameStateBridge.isPauseMenuVisible() && hitTestPausePc(gx, gy)) {
                hoveredButton = BTN_NONE;
                StartupScreen.openInGameModal();
            }
            return true;
        }
        if (wasPressed == BTN_NONE || !GameStateBridge.areAssistButtonsAllowed()) {
            return false;
        }
        if (GameStateBridge.isCityHudVisible() && hitTest(gx, gy) == wasPressed) {
            triggerButton(wasPressed);
        }
        return true;
    }

    private static boolean hitTestPausePc(int gx, int gy) {
        int[] r = GameStateBridge.getPausePcButtonRect();
        return gx >= r[0] && gx <= r[0] + r[2] && gy >= r[1] && gy <= r[1] + r[3];
    }

    public static void triggerAutoLootHotkey() {
        if (GameStateBridge.areAssistButtonsAllowed() && GameStateBridge.isCityHudVisible()) {
            triggerButton(BTN_AUTO_LOOT);
        }
    }

    public static void triggerInfiniteEnergyHotkey() {
        if (GameStateBridge.areAssistButtonsAllowed() && GameStateBridge.isCityHudVisible()) {
            triggerButton(BTN_INF_ENERGY);
        }
    }

    public static void triggerSkipTimeHotkey() {
        if (GameStateBridge.areAssistButtonsAllowed() && GameStateBridge.isCityHudVisible()) {
            triggerButton(BTN_SKIP_TIME);
        }
    }

    public static void notifyFpsModeToggled() {
        fpsToastUntilMs = System.currentTimeMillis() + 1300L;
    }

    public static void notifyHdModeToggled() {
        hdToastUntilMs = System.currentTimeMillis() + 1400L;
    }

    private static void triggerButton(int btn) {
        if (btn == BTN_MULTI_MOVE) {
            MultiMoveController.toggleMultiMove();
        } else if (btn == BTN_AUTO_LOOT) {
            GameStateBridge.toggleAutoLoot();
        } else if (btn == BTN_INF_ENERGY) {
            GameStateBridge.toggleInfiniteEnergy();
        } else if (btn == BTN_SKIP_TIME) {
            GameStateBridge.toggleAutoSkipTime();
        }
    }

    /**
     * Keeps buttons Crisp & Square even when 16:9 Widescreen stretch is active (scaleX != scaleY),
     * anchored right next to the left edge of the MENU button (RIGHT_ANCHOR_X = 670).
     */
    private static float getEffectiveAspectRatio() {
        float sx = RenderViewport.getScaleX();
        float sy = RenderViewport.getScaleY();
        if (sx <= 0.001f || sy <= 0.001f) return 1.0f;
        float ratio = sy / sx; // e.g. ~0.9375 on 16:9 fullscreen -> un-stretches X back to 1:1 square!
        return Math.max(0.65f, Math.min(1.25f, ratio));
    }

    private static float getButtonW() {
        return BTN_W * getEffectiveAspectRatio();
    }

    private static float getButtonGap() {
        return BTN_GAP * getEffectiveAspectRatio();
    }

    private static float getRightAnchorX() {
        return RenderViewport.getLogicalWidth() - RIGHT_MARGIN_FROM_EDGE;
    }

    private static float getBtnY() {
        return RenderViewport.getLogicalHeight() - BOTTOM_MARGIN_FROM_EDGE;
    }

    // Order from left to right: [Mover em Lote]  [Auto Coleta]  [Energia Infinita]  [Passar +30m]  | MENU
    private static float getButtonX(int btn) {
        float rightAnchor = getRightAnchorX();
        float bw = getButtonW();
        float gap = getButtonGap();
        return switch (btn) {
            case BTN_SKIP_TIME -> rightAnchor - bw;
            case BTN_INF_ENERGY -> rightAnchor - bw * 2f - gap;
            case BTN_AUTO_LOOT -> rightAnchor - bw * 3f - gap * 2f;
            case BTN_MULTI_MOVE -> rightAnchor - bw * 4f - gap * 3f;
            default -> rightAnchor;
        };
    }

    private static int hitTest(int gx, int gy) {
        float btnY = getBtnY();
        if (gy < btnY - 2 || gy > btnY + BTN_H + 2) {
            return BTN_NONE;
        }
        float bw = getButtonW();
        for (int btn : new int[]{BTN_MULTI_MOVE, BTN_AUTO_LOOT, BTN_INF_ENERGY, BTN_SKIP_TIME}) {
            float bx = getButtonX(btn);
            if (gx >= bx - 1.5f && gx <= bx + bw + 1.5f) {
                return btn;
            }
        }
        return BTN_NONE;
    }

    public static void render() {
        boolean cityVisible = GameStateBridge.isCityHudVisible();
        boolean multiMoveVisible = MultiMoveController.isToolbarVisible();
        boolean smartBuyVisible = !multiMoveVisible && SmartBuyController.isToolbarVisible();
        boolean pauseVisible = !cityVisible && !multiMoveVisible && !smartBuyVisible && GameStateBridge.isPauseMenuVisible();
        if (!cityVisible && !pauseVisible && !multiMoveVisible && !smartBuyVisible) {
            return;
        }

        // Save all OpenGL state touched by our overlay so GLLib's GLES20 pipeline stays 100% untouched
        int prevProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int prevArrayBuf = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        int prevElemBuf = GL11.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING);
        int prevActiveTex = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int prevTex2DUnit0 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        boolean prevScissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        boolean prevBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean prevDepth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean prevCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean prevTexEnabled = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        viewportBuf.clear();
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewportBuf);
        int prevVx = viewportBuf.get(0);
        int prevVy = viewportBuf.get(1);
        int prevVw = viewportBuf.get(2);
        int prevVh = viewportBuf.get(3);

        try {
            GL20.glUseProgram(0);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            ensureTextures();

            GL11.glViewport(
                    RenderViewport.getViewX(),
                    RenderViewport.getViewY(),
                    RenderViewport.getViewW(),
                    RenderViewport.getViewH()
            );

            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPushMatrix();
            GL11.glLoadIdentity();
            GL11.glOrtho(0.0, RenderViewport.getLogicalWidth(), RenderViewport.getLogicalHeight(), 0.0, -1.0, 1.0);

            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPushMatrix();
            GL11.glLoadIdentity();

            long now = System.currentTimeMillis();
            if (pauseVisible) {
                int[] rect = GameStateBridge.getPausePcButtonRect();
                ensurePausePcTextures(StartupScreen.getPauseTileLabel());
                boolean isHover = (hoveredButton == BTN_PAUSE_PC_SETTINGS);
                boolean isPress = (pressedButton == BTN_PAUSE_PC_SETTINGS);
                int tex = (isHover && !isPress) ? texPausePcHover : texPausePcNormal;
                float pressDy = isPress ? 1.5f : 0f;
                float grow = (isHover && !isPress) ? 1.2f : 0f;
                if (tex != 0) {
                    drawQuad(tex, rect[0] - grow, rect[1] + pressDy - grow, rect[2] + grow * 2f, rect[3] + grow * 2f);
                }
            } else {
                float aspect = getEffectiveAspectRatio();
                if (multiMoveVisible) {
                    MultiMoveController.renderWorldAndToolbar(aspect);
                } else if (smartBuyVisible) {
                    SmartBuyController.renderToolbar(aspect);
                }

                if (cityVisible) {
                    boolean assistsAllowed = GameStateBridge.areAssistButtonsAllowed();
                    float bw = getButtonW();
                    float rightAnchor = getRightAnchorX();
                    float btnY = getBtnY();
                    float multiX = getButtonX(BTN_MULTI_MOVE);
                    float lootX = getButtonX(BTN_AUTO_LOOT);
                    float energyX = getButtonX(BTN_INF_ENERGY);
                    float timeX = getButtonX(BTN_SKIP_TIME);
                    float tipW = TOOLTIP_W * aspect;
                    float tipY = btnY - TOOLTIP_H - 7f;

                    if (assistsAllowed) {
                        boolean lootOn = GameStateBridge.isAutoLootEnabled();
                        boolean infEnergyOn = GameStateBridge.isInfiniteEnergyEnabled();
                        boolean autoTimeOn = GameStateBridge.isAutoSkipTimeEnabled();
                        boolean hasEnergy = GameStateBridge.hasEnergyForCollect();
                        int readyLoot = GameStateBridge.getReadyLootCount();

                        // 0. Smart Multi-Move (LOTE) button
                        float multiYOffset = (pressedButton == BTN_MULTI_MOVE) ? 1.5f : 0f;
                        float multiGrowY = (hoveredButton == BTN_MULTI_MOVE && pressedButton != BTN_MULTI_MOVE) ? 1.4f : 0f;
                        float multiGrowX = multiGrowY * aspect;
                        drawQuad(texMultiMove, multiX - multiGrowX, btnY + multiYOffset - multiGrowY, bw + multiGrowX * 2f, BTN_H + multiGrowY * 2f);

                        // 1. Auto Coleta button
                        int lootTex = lootOn ? (hasEnergy ? texLootOn : texLootWaitEnergy) : texLootOff;
                        float lootYOffset = (pressedButton == BTN_AUTO_LOOT) ? 1.5f : 0f;
                        float lootGrowY = (hoveredButton == BTN_AUTO_LOOT && pressedButton != BTN_AUTO_LOOT) ? 1.4f : 0f;
                        if (lootOn && hasEnergy && lootGrowY == 0f) {
                            lootGrowY = 0.6f * (float) (0.5 + 0.5 * Math.sin(now * 0.006));
                        }
                        float lootGrowX = lootGrowY * aspect;
                        drawQuad(lootTex, lootX - lootGrowX, btnY + lootYOffset - lootGrowY, bw + lootGrowX * 2f, BTN_H + lootGrowY * 2f);

                        if (!lootOn && readyLoot > 0) {
                            ensureBadgeTexture(readyLoot);
                            if (texBadge != 0) {
                                float badgeW = 19f * aspect;
                                drawQuad(texBadge, lootX + bw - badgeW * 0.7f + lootGrowX, btnY - 5f + lootYOffset - lootGrowY, badgeW, 19f);
                            }
                        }

                        // 2. Energia Infinita button
                        int energyTex = infEnergyOn ? texEnergyOn : texEnergyOff;
                        float energyYOffset = (pressedButton == BTN_INF_ENERGY) ? 1.5f : 0f;
                        float energyGrowY = (hoveredButton == BTN_INF_ENERGY && pressedButton != BTN_INF_ENERGY) ? 1.4f : 0f;
                        if (infEnergyOn && energyGrowY == 0f) {
                            energyGrowY = 0.6f * (float) (0.5 + 0.5 * Math.sin(now * 0.006 + 1.5));
                        }
                        float energyGrowX = energyGrowY * aspect;
                        drawQuad(energyTex, energyX - energyGrowX, btnY + energyYOffset - energyGrowY, bw + energyGrowX * 2f, BTN_H + energyGrowY * 2f);

                        // 3. Auto Passar Tempo button
                        int timeTex = autoTimeOn ? texSkipTimeOn : texSkipTimeOff;
                        float timeYOffset = (pressedButton == BTN_SKIP_TIME) ? 1.5f : 0f;
                        float timeGrowY = (hoveredButton == BTN_SKIP_TIME && pressedButton != BTN_SKIP_TIME) ? 1.4f : 0f;
                        if (autoTimeOn && timeGrowY == 0f) {
                            timeGrowY = 0.6f * (float) (0.5 + 0.5 * Math.sin(now * 0.006 + 3.0));
                        }
                        float timeGrowX = timeGrowY * aspect;
                        drawQuad(timeTex, timeX - timeGrowX, btnY + timeYOffset - timeGrowY, bw + timeGrowX * 2f, BTN_H + timeGrowY * 2f);

                        // 4. Clean game-styled tooltip pill centered ABOVE the active button
                        if (hoveredButton == BTN_MULTI_MOVE) {
                            float tipX = Math.min(rightAnchor - tipW, multiX + (bw - tipW) * 0.5f);
                            drawQuad(texTooltipMultiMove, tipX, tipY, tipW, TOOLTIP_H);
                        } else if (hoveredButton == BTN_AUTO_LOOT) {
                            int tipTex = lootOn
                                    ? (hasEnergy ? texTooltipLootOn : texTooltipLootNoEnergy)
                                    : texTooltipLootOff;
                            float tipX = Math.min(rightAnchor - tipW, lootX + (bw - tipW) * 0.5f);
                            drawQuad(tipTex, tipX, tipY, tipW, TOOLTIP_H);
                        } else if (hoveredButton == BTN_INF_ENERGY) {
                            int tipTex = infEnergyOn ? texTooltipEnergyOn : texTooltipEnergyOff;
                            float tipX = Math.min(rightAnchor - tipW, energyX + (bw - tipW) * 0.5f);
                            drawQuad(tipTex, tipX, tipY, tipW, TOOLTIP_H);
                        } else if (hoveredButton == BTN_SKIP_TIME) {
                            int tipTex = autoTimeOn ? texTooltipSkipOn : texTooltipSkipOff;
                            float tipX = Math.min(rightAnchor - tipW, timeX + (bw - tipW) * 0.5f);
                            drawQuad(tipTex, tipX, tipY, tipW, TOOLTIP_H);
                        }
                    }

                    if (hoveredButton == BTN_NONE && now < hdToastUntilMs) {
                        ensureHdTooltips();
                        int hdTip = switch (android.opengl.GLES20.getHdShaderMode()) {
                            case android.opengl.GLES20.HD_SHADER_CRISP_AA -> texTooltipHdCrisp;
                            case android.opengl.GLES20.HD_SHADER_ORIGINAL -> texTooltipHdOrig;
                            default -> texTooltipHdXbr;
                        };
                        float tipX = Math.min(rightAnchor - tipW, energyX + (bw - tipW) * 0.5f);
                        drawQuad(hdTip, tipX, tipY, tipW, TOOLTIP_H);
                    } else if (hoveredButton == BTN_NONE && now < fpsToastUntilMs) {
                        int fpsTip = switch (GameStateBridge.getFpsMode()) {
                            case GameStateBridge.FPS_MODE_TURBO_240 -> texTooltipTurbo240;
                            case GameStateBridge.FPS_MODE_CLASSIC_25 -> texTooltip25Fps;
                            default -> texTooltipVsyncFps;
                        };
                        float tipX = Math.min(rightAnchor - tipW, energyX + (bw - tipW) * 0.5f);
                        drawQuad(fpsTip, tipX, tipY, tipW, TOOLTIP_H);
                    }
                }

                // 5. Optional live FPS counter badge (toggled with F9 — sits cleanly between Gameloft G and MENU drawer!)
                if (GameStateBridge.isShowFpsOverlay()) {
                    ensureFpsPillTexture(GameStateBridge.getMeasuredFps());
                    if (texFpsPill != 0) {
                        float pillW = 78f * aspect;
                        drawQuad(texFpsPill, RenderViewport.getLogicalWidth() - pillW - 4f, 105f, pillW, 21f);
                    }
                }
            }

            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
        } finally {
            GL11.glColor4f(1f, 1f, 1f, 1f);
            GL11.glViewport(prevVx, prevVy, prevVw, prevVh);
            if (!prevTexEnabled) GL11.glDisable(GL11.GL_TEXTURE_2D);
            if (prevCull) GL11.glEnable(GL11.GL_CULL_FACE);
            if (prevDepth) GL11.glEnable(GL11.GL_DEPTH_TEST);
            if (!prevBlend) GL11.glDisable(GL11.GL_BLEND);
            if (prevScissor) GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex2DUnit0);
            GL13.glActiveTexture(prevActiveTex);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, prevArrayBuf);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, prevElemBuf);
            GL20.glUseProgram(prevProgram);
        }
    }

    private static void drawQuad(int texId, float x, float y, float w, float h) {
        if (texId == 0) return;
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, 0f);
        GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(1f, 0f);
        GL11.glVertex2f(x + w, y);
        GL11.glTexCoord2f(1f, 1f);
        GL11.glVertex2f(x + w, y + h);
        GL11.glTexCoord2f(0f, 1f);
        GL11.glVertex2f(x, y + h);
        GL11.glEnd();
    }

    private static void ensureTextures() {
        if (texturesReady) return;
        texturesReady = true;

        // 0. Smart Multi-Move (LOTE) button
        texMultiMove = uploadTexture(createMultiMoveButton(
                new Color(0x36, 0xC8, 0xFF),
                new Color(0x00, 0x82, 0xDC),
                new Color(0x00, 0x4E, 0x8C),
                "LOTE",
                new Color(0xD8, 0xF5, 0xFF)
        ));
        texTooltipMultiMove = uploadTexture(createTooltipPill("Mover em Lote (M)", new Color(0x00, 0x78, 0xC8)));

        // 1. Auto Coleta (Sky-Blue OFF / Emerald Green ON / Teal-Amber waiting energy)
        texLootOff = uploadTexture(createAutoLootButton(
                new Color(0x36, 0xC8, 0xFF),
                new Color(0x00, 0x82, 0xDC),
                new Color(0x00, 0x4E, 0x8C),
                "AUTO",
                new Color(0xD8, 0xF5, 0xFF),
                null
        ));

        texLootOn = uploadTexture(createAutoLootButton(
                new Color(0x5E, 0xEC, 0x3D),
                new Color(0x16, 0xA6, 0x18),
                new Color(0x0B, 0x5E, 0x10),
                "ON",
                new Color(0xFF, 0xF5, 0x99),
                new Color(0x74, 0xFF, 0x4E, 105)
        ));

        texLootWaitEnergy = uploadTexture(createAutoLootButton(
                new Color(0x52, 0xC4, 0x6A),
                new Color(0x28, 0x82, 0x4B),
                new Color(0x13, 0x4B, 0x2B),
                "0 EN",
                new Color(0xFF, 0xDF, 0x6B),
                null
        ));

        // 2. Energia Infinita (Sky-Blue OFF / Electric Violet-Gold ON)
        texEnergyOff = uploadTexture(createInfiniteEnergyButton(
                new Color(0x36, 0xC8, 0xFF),
                new Color(0x00, 0x82, 0xDC),
                new Color(0x00, 0x4E, 0x8C),
                "INF",
                new Color(0xD8, 0xF5, 0xFF),
                false,
                null
        ));

        texEnergyOn = uploadTexture(createInfiniteEnergyButton(
                new Color(0xB8, 0x66, 0xFF),
                new Color(0x69, 0x1E, 0xDB),
                new Color(0x3B, 0x0C, 0x82),
                "ON",
                new Color(0xFF, 0xF0, 0x7A),
                true,
                new Color(0xD5, 0x8C, 0xFF, 115)
        ));

        // 3. Auto Passar Tempo (Sky-Blue OFF matching AUTO & INF / Warm Glowing Orange-Gold ON)
        texSkipTimeOff = uploadTexture(createSkipTimeButton(
                new Color(0x36, 0xC8, 0xFF),
                new Color(0x00, 0x82, 0xDC),
                new Color(0x00, 0x4E, 0x8C),
                "TEMPO",
                new Color(0xD8, 0xF5, 0xFF),
                null
        ));

        texSkipTimeOn = uploadTexture(createSkipTimeButton(
                new Color(0xFF, 0xD2, 0x40),
                new Color(0xEB, 0x77, 0x05),
                new Color(0x8C, 0x3C, 0x00),
                "ON",
                new Color(0xFF, 0xFB, 0xB0),
                new Color(0xFF, 0xCA, 0x3A, 115)
        ));

        texTooltipLootOff = uploadTexture(createTooltipPill("Auto Coleta: OFF", new Color(0x00, 0x78, 0xC8)));
        texTooltipLootOn = uploadTexture(createTooltipPill("Auto Coleta: ON", new Color(0x18, 0x9E, 0x1C)));
        texTooltipLootNoEnergy = uploadTexture(createTooltipPill("Sem energia!", new Color(0xC9, 0x6A, 0x00)));
        texTooltipEnergyOff = uploadTexture(createTooltipPill("Energia Inf: OFF", new Color(0x00, 0x78, 0xC8)));
        texTooltipEnergyOn = uploadTexture(createTooltipPill("Energia Inf: ON", new Color(0x6D, 0x22, 0xD9)));
        texTooltipSkipOff = uploadTexture(createTooltipPill("Auto Tempo: OFF", new Color(0x00, 0x78, 0xC8)));
        texTooltipSkipOn = uploadTexture(createTooltipPill("Auto Tempo: ON", new Color(0xD9, 0x6B, 0x00)));
        texTooltipVsyncFps = uploadTexture(createTooltipPill("VSync Nativo Hz", new Color(0x18, 0x9E, 0x1C)));
        texTooltipTurbo240 = uploadTexture(createTooltipPill("Turbo: 240 FPS", new Color(0x7B, 0x26, 0xE8)));
        texTooltip25Fps = uploadTexture(createTooltipPill("Original: 25 FPS", new Color(0x00, 0x78, 0xC8)));
    }

    private static void ensureFpsPillTexture(int fps) {
        int clamped = Math.max(1, Math.min(999, fps));
        if (clamped == cachedFpsValue && texFpsPill != 0) {
            return;
        }
        cachedFpsValue = clamped;
        if (texFpsPill != 0) {
            GL11.glDeleteTextures(texFpsPill);
        }
        texFpsPill = uploadTexture(createTooltipPill(clamped + " FPS", new Color(0x14, 0x68, 0xA8)));
    }

    private static void ensureBadgeTexture(int count) {
        int clamped = Math.min(99, Math.max(1, count));
        if (clamped == cachedBadgeCount && texBadge != 0) {
            return;
        }
        cachedBadgeCount = clamped;
        if (texBadge != 0) {
            GL11.glDeleteTextures(texBadge);
        }
        texBadge = uploadTexture(createCountBadge(clamped));
    }

    /**
     * Draws the signature Little Big City glossy rounded-square button base:
     * subtle shadow, thick crisp white rim, inner colored border, glossy gradient, and top bubble highlight.
     */
    private static void paintGameButtonBase(Graphics2D g, int w, int h, Color topColor, Color bottomColor, Color rimInnerColor, Color glowColor) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int pad = 5;
        int rw = w - pad * 2;
        int rh = h - pad * 2;
        int arc = 36;

        // Soft drop shadow
        g.setColor(new Color(0, 0, 0, 72));
        g.fillRoundRect(pad, pad + 5, rw, rh, arc, arc);

        // Optional subtle outer halo when active
        if (glowColor != null) {
            g.setColor(glowColor);
            g.setStroke(new BasicStroke(7f));
            g.drawRoundRect(pad - 1, pad - 1, rw + 2, rh + 2, arc + 4, arc + 4);
        }

        // Crisp pure-white outer rim (matches Pause and Gameloft G buttons)
        g.setColor(Color.WHITE);
        g.fillRoundRect(pad, pad, rw, rh, arc, arc);

        // Dark bevel ring inside white rim
        int in1 = pad + 8;
        int rw1 = w - in1 * 2;
        int rh1 = h - in1 * 2;
        g.setColor(rimInnerColor);
        g.fillRoundRect(in1, in1, rw1, rh1, arc - 10, arc - 10);

        // Main glossy gradient body
        int in2 = in1 + 4;
        int rw2 = w - in2 * 2;
        int rh2 = h - in2 * 2;
        g.setPaint(new GradientPaint(0, in2, topColor, 0, in2 + rh2, bottomColor));
        g.fillRoundRect(in2, in2, rw2, rh2, arc - 14, arc - 14);

        // Top curved specular gloss reflection
        Shape prevClip = g.getClip();
        g.setClip(new RoundRectangle2D.Float(in2, in2, rw2, rh2, arc - 14, arc - 14));
        g.setPaint(new GradientPaint(0, in2, new Color(255, 255, 255, 165), 0, in2 + rh2 * 0.48f, new Color(255, 255, 255, 22)));
        g.fillOval(in2 - 18, in2 - rh2 / 3, rw2 + 36, (int) (rh2 * 0.82f));

        // Subtle inner bottom bounce light
        g.setPaint(new GradientPaint(0, in2 + rh2 * 0.78f, new Color(255, 255, 255, 0), 0, in2 + rh2, new Color(255, 255, 255, 65)));
        g.fillRect(in2, in2 + (int) (rh2 * 0.78f), rw2, (int) (rh2 * 0.25f));
        g.setClip(prevClip);
    }

    static BufferedImage createMultiMoveButton(Color top, Color bottom, Color rim, String badgeText, Color badgeTextColor) {
        BufferedImage img = new BufferedImage(TEX_W, TEX_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        paintGameButtonBase(g, TEX_W, TEX_H, top, bottom, rim, null);

        int cx = TEX_W / 2;
        int cy = TEX_H / 2 - 14;

        // Dashed/glowing selection marquee frame around 4 isometric tiles
        g.setColor(new Color(255, 255, 255, 195));
        g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{10f, 8f}, 0f));
        g.drawRoundRect(cx - 46, cy - 38, 92, 74, 16, 16);

        // 4 crisp isometric mini-tiles (emerald & gold) showing a selected group
        int[][] offsets = {{0, -16}, {-22, -2}, {22, -2}, {0, 12}};
        for (int i = 0; i < offsets.length; i++) {
            int tx = cx + offsets[i][0];
            int ty = cy + offsets[i][1];
            Polygon diamond = new Polygon(
                    new int[]{tx, tx + 17, tx, tx - 17},
                    new int[]{ty - 10, ty, ty + 10, ty},
                    4
            );
            g.setColor(new Color(0x0A, 0x35, 0x5C, 175));
            g.setStroke(new BasicStroke(6.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolygon(diamond);
            g.setPaint(new GradientPaint(tx, ty - 10,
                    i == 0 ? new Color(0xFF, 0xF3, 0x80) : new Color(0x78, 0xFA, 0x6E),
                    tx, ty + 10,
                    i == 0 ? new Color(0xF5, 0x9E, 0x0B) : new Color(0x16, 0xA3, 0x4A)));
            g.fillPolygon(diamond);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.4f));
            g.drawPolygon(diamond);
        }

        drawOutlinedText(g, badgeText, cx, TEX_H - 21, new Font("SansSerif", Font.BOLD, 26), badgeTextColor, new Color(0x0B, 0x29, 0x45), 6.2f);
        g.dispose();
        return img;
    }

    static BufferedImage createAutoLootButton(Color top, Color bottom, Color rim, String badgeText, Color badgeTextColor, Color glowColor) {
        BufferedImage img = new BufferedImage(TEX_W, TEX_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        paintGameButtonBase(g, TEX_W, TEX_H, top, bottom, rim, glowColor);

        int cx = TEX_W / 2;
        int cy = TEX_H / 2 - 14;

        // Circular auto-loop arrows around the gold coin
        int ringR = 46;
        g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0, 38, 70, 120));
        g.draw(new Arc2D.Float(cx - ringR, cy - ringR + 3, ringR * 2, ringR * 2, 22, 130, Arc2D.OPEN));
        g.draw(new Arc2D.Float(cx - ringR, cy - ringR + 3, ringR * 2, ringR * 2, 202, 130, Arc2D.OPEN));

        g.setStroke(new BasicStroke(8.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Color.WHITE);
        g.draw(new Arc2D.Float(cx - ringR, cy - ringR, ringR * 2, ringR * 2, 22, 130, Arc2D.OPEN));
        g.draw(new Arc2D.Float(cx - ringR, cy - ringR, ringR * 2, ringR * 2, 202, 130, Arc2D.OPEN));

        Polygon arrow1 = new Polygon(
                new int[]{cx - ringR - 2, cx - ringR + 17, cx - ringR - 14},
                new int[]{cy - 13, cy - 30, cy - 34},
                3
        );
        g.setColor(Color.WHITE);
        g.fillPolygon(arrow1);

        Polygon arrow2 = new Polygon(
                new int[]{cx + ringR + 2, cx + ringR - 17, cx + ringR + 14},
                new int[]{cy + 13, cy + 30, cy + 34},
                3
        );
        g.fillPolygon(arrow2);

        // Chunky cartoon gold coin in center (matching the game's HUD coin!)
        int coinR = 31;
        g.setColor(new Color(0x6E, 0x38, 0x00));
        g.fill(new Ellipse2D.Float(cx - coinR - 4, cy - coinR - 4, (coinR + 4) * 2, (coinR + 4) * 2));

        g.setPaint(new GradientPaint(cx - coinR, cy - coinR, new Color(0xFF, 0xF3, 0x7A), cx + coinR, cy + coinR, new Color(0xEE, 0x90, 0x00)));
        g.fill(new Ellipse2D.Float(cx - coinR, cy - coinR, coinR * 2, coinR * 2));

        g.setColor(new Color(0xFF, 0xD2, 0x26));
        g.setStroke(new BasicStroke(4.5f));
        g.draw(new Ellipse2D.Float(cx - coinR + 7, cy - coinR + 7, (coinR - 7) * 2, (coinR - 7) * 2));

        drawOutlinedText(g, "$", cx, cy + 14, new Font("SansSerif", Font.BOLD, 40), new Color(0xFF, 0xFC, 0xC4), new Color(0x8A, 0x46, 0x00), 6.5f);
        drawOutlinedText(g, badgeText, cx, TEX_H - 21, new Font("SansSerif", Font.BOLD, 28), badgeTextColor, new Color(0x0B, 0x29, 0x45), 6.5f);

        g.dispose();
        return img;
    }

    static BufferedImage createInfiniteEnergyButton(Color top, Color bottom, Color rim, String badgeText, Color badgeTextColor, boolean active, Color glowColor) {
        BufferedImage img = new BufferedImage(TEX_W, TEX_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        paintGameButtonBase(g, TEX_W, TEX_H, top, bottom, rim, glowColor);

        int cx = TEX_W / 2;
        int cy = TEX_H / 2 - 14;

        // Subtle radiant aura behind the lightning bolt when active
        if (active) {
            g.setColor(new Color(0xFF, 0xEB, 0x6E, 75));
            g.fill(new Ellipse2D.Float(cx - 46, cy - 46, 92, 92));
        }

        // Chunky cartoon lightning bolt (matching the game's HUD energy bolt!)
        Polygon bolt = new Polygon(
                new int[]{cx + 12, cx - 26, cx - 2, cx - 16, cx + 28, cx + 4},
                new int[]{cy - 44, cy + 4, cy + 4, cy + 44, cy - 8, cy - 8},
                6
        );

        g.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x45, 0x1A, 0x00));
        g.drawPolygon(bolt);

        g.setPaint(new GradientPaint(cx, cy - 42, new Color(0xFF, 0xFC, 0xB8), cx, cy + 42, new Color(0xFF, 0xB7, 0x00)));
        g.fillPolygon(bolt);

        // Crisp inner highlight line on the lightning bolt
        g.setColor(new Color(255, 255, 255, 190));
        g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolygon(bolt);

        // Small crisp infinity symbol (∞) in top-left corner of the bolt
        drawOutlinedText(g, "\u221E", cx + 36, cy - 14, new Font("SansSerif", Font.BOLD, 34), Color.WHITE, new Color(0x2B, 0x0D, 0x52), 5.5f);

        // Crisp bottom label ("INF" / "ON")
        drawOutlinedText(g, badgeText, cx, TEX_H - 21, new Font("SansSerif", Font.BOLD, 28), badgeTextColor, new Color(0x1E, 0x0B, 0x45), 6.5f);

        g.dispose();
        return img;
    }

    static BufferedImage createSkipTimeButton(Color top, Color bottom, Color rim, String badgeText, Color badgeTextColor, Color glowColor) {
        BufferedImage img = new BufferedImage(TEX_W, TEX_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        paintGameButtonBase(g, TEX_W, TEX_H, top, bottom, rim, glowColor);

        int cx = TEX_W / 2;
        int cy = TEX_H / 2 - 15;

        int dialR = 44;
        g.setColor(new Color(255, 255, 255, 48));
        g.fill(new Ellipse2D.Float(cx - dialR, cy - dialR, dialR * 2, dialR * 2));
        g.setColor(new Color(255, 255, 255, 130));
        g.setStroke(new BasicStroke(4.5f));
        g.draw(new Ellipse2D.Float(cx - dialR, cy - dialR, dialR * 2, dialR * 2));

        int hHalf = 30;
        Polygon leftTri = new Polygon(
                new int[]{cx - 34, cx + 2, cx - 34},
                new int[]{cy - hHalf, cy, cy + hHalf},
                3
        );
        Polygon rightTri = new Polygon(
                new int[]{cx + 2, cx + 38, cx + 2},
                new int[]{cy - hHalf, cy, cy + hHalf},
                3
        );

        g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(glowColor != null ? new Color(0x75, 0x2F, 0x00) : new Color(0x0B, 0x2E, 0x52));
        g.drawPolygon(leftTri);
        g.drawPolygon(rightTri);

        g.setColor(Color.WHITE);
        g.fillPolygon(leftTri);
        g.fillPolygon(rightTri);

        int fontSize = badgeText.length() > 3 ? 24 : 28;
        Color textOutline = glowColor != null ? new Color(0x6E, 0x2A, 0x00) : new Color(0x0B, 0x29, 0x45);
        drawOutlinedText(g, badgeText, cx, TEX_H - 21, new Font("SansSerif", Font.BOLD, fontSize), badgeTextColor, textOutline, 6.2f);

        g.dispose();
        return img;
    }

    private static BufferedImage createCountBadge(int count) {
        int s = 80;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setColor(new Color(0, 0, 0, 80));
        g.fillOval(5, 8, s - 10, s - 10);

        g.setColor(Color.WHITE);
        g.fillOval(4, 4, s - 8, s - 8);

        g.setPaint(new GradientPaint(0, 10, new Color(0xFF, 0x42, 0x38), 0, s - 10, new Color(0xC8, 0x12, 0x12)));
        g.fillOval(10, 10, s - 20, s - 20);

        String txt = count >= 99 ? "99" : String.valueOf(count);
        Font f = new Font("SansSerif", Font.BOLD, txt.length() > 1 ? 34 : 40);
        drawOutlinedText(g, txt, s / 2, s / 2 + 13, f, Color.WHITE, new Color(0x6E, 0x00, 0x00), 4.5f);

        g.dispose();
        return img;
    }

    private static BufferedImage createTooltipPill(String text, Color accentColor) {
        int w = TOOLTIP_W * 3;
        int h = TOOLTIP_H * 3;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int pad = 5;
        int arc = 34;

        g.setColor(new Color(0, 0, 0, 85));
        g.fillRoundRect(pad, pad + 4, w - pad * 2, h - pad * 2, arc, arc);

        g.setColor(Color.WHITE);
        g.fillRoundRect(pad, pad, w - pad * 2, h - pad * 2, arc, arc);

        g.setPaint(new GradientPaint(0, pad + 6, accentColor.brighter(), 0, h - pad - 6, accentColor.darker()));
        g.fillRoundRect(pad + 6, pad + 6, w - (pad + 6) * 2, h - (pad + 6) * 2, arc - 10, arc - 10);

        Font font = new Font("SansSerif", Font.BOLD, 38);
        FontMetrics fm = g.getFontMetrics(font);
        int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
        drawOutlinedText(g, text, w / 2, textY, font, Color.WHITE, new Color(0x0B, 0x22, 0x3A), 5.5f);

        g.dispose();
        return img;
    }

    private static void drawOutlinedText(Graphics2D g, String text, int centerX, int baselineY, Font font, Color fill, Color outline, float strokeWidth) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics(font);
        int textW = fm.stringWidth(text);
        int x = centerX - textW / 2;

        GlyphVector gv = font.createGlyphVector(g.getFontRenderContext(), text);
        Shape shape = gv.getOutline(x, baselineY);
        g.setColor(outline);
        g.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
        g.setColor(fill);
        g.fill(shape);
    }

    private static void ensureHdTooltips() {
        if (texTooltipHdXbr != 0) return;
        texTooltipHdXbr = uploadTexture(createTooltipPill("HD Remaster (xBR)", new Color(0x63, 0x45, 0xE5)));
        texTooltipHdCrisp = uploadTexture(createTooltipPill("HD Crisp (AA)", new Color(0x1E, 0x88, 0xE5)));
        texTooltipHdOrig = uploadTexture(createTooltipPill("Original (2012)", new Color(0x60, 0x7D, 0x8B)));
    }

    private static void ensurePausePcTextures(String label) {
        if (label == null) label = "PC SETTINGS";
        if (texPausePcNormal != 0 && texPausePcHover != 0 && label.equals(cachedPausePcLabel)) {
            return;
        }
        cachedPausePcLabel = label;
        if (texPausePcNormal != 0) GL11.glDeleteTextures(texPausePcNormal);
        if (texPausePcHover != 0) GL11.glDeleteTextures(texPausePcHover);
        texPausePcNormal = uploadTexture(createPausePcTile(label, false));
        texPausePcHover = uploadTexture(createPausePcTile(label, true));
    }

    /**
     * Renders a native-art-matching Pause Menu glossy tile (matching OPTIONS, HELP, ABOUT)
     * in crisp 3x supersampled resolution with a stylized PC Monitor + Gear emblem on the right.
     */
    static BufferedImage createPausePcTile(String label, boolean hovered) {
        int w = 780;
        int h = 324;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int pad = 6;
        int arc = 28;
        int bw = w - pad * 2;
        int bh = h - pad * 2 - 6;

        // Soft drop shadow matching native tiles
        g.setColor(new Color(0, 28, 60, 58));
        g.fillRoundRect(pad, pad + 6, bw, bh, arc, arc);

        // Crisp dark-indigo outer rim (matches OPTIONS dark orange / HELP dark blue borders)
        g.setColor(hovered ? new Color(0x37, 0x29, 0x99) : new Color(0x28, 0x1D, 0x78));
        g.fillRoundRect(pad, pad, bw, bh, arc, arc);

        // Rich vibrant indigo-violet gradient fill
        int inner = 7;
        Color bodyTop = hovered ? new Color(0x88, 0x6C, 0xFF) : new Color(0x73, 0x55, 0xFA);
        Color bodyBot = hovered ? new Color(0x52, 0x3D, 0xE3) : new Color(0x41, 0x2C, 0xC9);
        g.setPaint(new GradientPaint(0, pad + inner, bodyTop, 0, pad + bh - inner, bodyBot));
        g.fillRoundRect(pad + inner, pad + inner, bw - inner * 2, bh - inner * 2, arc - 8, arc - 8);

        // Classic Gameloft glossy upper white shine band (identical visual signature to OPTIONS/HELP/ABOUT!)
        Shape oldClip = g.getClip();
        g.setClip(new RoundRectangle2D.Float(pad + inner, pad + inner, bw - inner * 2, bh - inner * 2, arc - 8, arc - 8));
        g.setPaint(new GradientPaint(0, pad + inner, new Color(255, 255, 255, 215), 0, pad + bh * 0.50f, new Color(255, 255, 255, 22)));
        g.fillRect(pad + inner, pad + inner, bw - inner * 2, (int) (bh * 0.50f));
        g.setClip(oldClip);

        // Subtle inner white highlight border
        g.setColor(new Color(255, 255, 255, 115));
        g.setStroke(new BasicStroke(3.2f));
        g.drawRoundRect(pad + inner + 1, pad + inner + 1, bw - inner * 2 - 2, bh - inner * 2 - 2, arc - 9, arc - 9);

        // Stylized translucent cartoon PC Monitor + Gear emblem on the right side (just like OPTIONS's gears!)
        int mx = w - 245;
        int my = 62;
        int mw = 184;
        int mh = 128;
        Color iconFill = new Color(0x2B, 0x18, 0x99, 128);
        Color iconRim = new Color(255, 255, 255, 130);

        // Monitor body + screen cutout + stand
        g.setColor(iconFill);
        g.fillRoundRect(mx, my, mw, mh, 24, 24);
        g.setColor(iconRim);
        g.setStroke(new BasicStroke(4.5f));
        g.drawRoundRect(mx, my, mw, mh, 24, 24);

        // Inner screen glass highlight
        g.setColor(new Color(0x9E, 0x89, 0xFF, 115));
        g.fillRoundRect(mx + 16, my + 16, mw - 32, mh - 36, 12, 12);

        // Monitor neck & base
        g.setColor(iconFill);
        g.fillRect(mx + mw / 2 - 18, my + mh, 36, 22);
        g.fillRoundRect(mx + mw / 2 - 52, my + mh + 18, 104, 16, 10, 10);
        g.setColor(iconRim);
        g.setStroke(new BasicStroke(3.5f));
        g.drawRoundRect(mx + mw / 2 - 52, my + mh + 18, 104, 16, 10, 10);

        // Crisp slider/gear symbol inside monitor screen
        int gcx = mx + mw / 2;
        int gcy = my + (mh - 4) / 2;
        int gr = 26;
        g.setColor(new Color(255, 255, 255, 210));
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4.0;
            int tx = gcx + (int) Math.round(Math.cos(ang) * (gr + 6));
            int ty = gcy + (int) Math.round(Math.sin(ang) * (gr + 6));
            g.fillOval(tx - 8, ty - 8, 16, 16);
        }
        g.fillOval(gcx - gr, gcy - gr, gr * 2, gr * 2);
        g.setColor(new Color(0x52, 0x3A, 0xD8));
        g.fillOval(gcx - 11, gcy - 11, 22, 22);

        // Bottom-left crisp bold uppercase white label (exact alignment of OPTIONS / HELP / ABOUT)
        String upper = label.toUpperCase();
        int fontSize = 54;
        Font font = new Font("SansSerif", Font.BOLD, fontSize);
        while (fontSize > 30 && g.getFontMetrics(font).stringWidth(upper) > w - 275) {
            fontSize -= 2;
            font = new Font("SansSerif", Font.BOLD, fontSize);
        }
        g.setFont(font);
        int textX = 36;
        int textY = h - 42;
        GlyphVector gv = font.createGlyphVector(g.getFontRenderContext(), upper);
        Shape s = gv.getOutline(textX, textY);
        g.setColor(new Color(0x1E, 0x12, 0x60, 175));
        g.setStroke(new BasicStroke(7.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(s);
        g.setColor(Color.WHITE);
        g.fill(s);

        g.dispose();
        return img;
    }

    private static int uploadTexture(BufferedImage img) {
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
}
