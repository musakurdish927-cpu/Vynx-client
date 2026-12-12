package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** In-game overlay. */
public class Hud {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final float[] keyAnim = new float[8];

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (mc.gameSettings.hideGUI || mc.gameSettings.showDebugInfo) return;

        Ui.fade = 1f;
        ScaledResolution sr = e.resolution;
        if (Settings.hudEnabled) drawInfo(sr);
        if (Settings.keystrokes) drawKeys(sr);
        drawCombat(sr);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private int fpsColor(int fps) {
        if (!Settings.fpsColors) return textColor();
        if (fps >= 120) return 0xFF55FF9A;
        if (fps >= 60) return 0xFFB4F25C;
        if (fps >= 30) return 0xFFFFD84D;
        return 0xFFFF5566;
    }

    private int textColor() {
        return Settings.hudTextMode == 1 ? Ui.accent() : 0xFFFFFFFF;
    }

    private void drawInfo(ScaledResolution sr) {
        List<String> lines = new ArrayList<String>();
        List<Integer> colors = new ArrayList<Integer>();
        int tc = textColor();

        if (Settings.showFps) {
            int fps = Minecraft.getDebugFPS();
            lines.add("FPS: " + fps);
            colors.add(fpsColor(fps));
        }
        if (Settings.showCps) {
            lines.add("CPS: " + Features.cps(Features.leftClicks) + " | " + Features.cps(Features.rightClicks));
            colors.add(tc);
        }
        if (Settings.showCoords) {
            lines.add("XYZ: " + MathHelper.floor_double(mc.thePlayer.posX) + " "
                    + MathHelper.floor_double(mc.thePlayer.posY) + " "
                    + MathHelper.floor_double(mc.thePlayer.posZ));
            colors.add(tc);
        }
        if (Settings.showPing && !mc.isSingleplayer() && mc.getNetHandler() != null) {
            NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
            if (info != null) {
                lines.add("Ping: " + info.getResponseTime() + "ms");
                colors.add(tc);
            }
        }
        if (Settings.showCulled) {
            lines.add("Cull" + (Settings.cullMode == 1 ? " (Smart)" : "") + ": " + (!Settings.chunkCulling ? "disabled"
                    : (ChunkCulling.activeY0 == ChunkCulling.OFF ? "idle" : "Y<" + ChunkCulling.activeY0)));
            colors.add(Settings.chunkCulling && ChunkCulling.activeY0 != ChunkCulling.OFF ? 0xFF55FF9A : 0xFF8FA3CC);
        }
        if (Settings.showCulled && Settings.cullMode == 1) {
            lines.add("Hidden: " + SmartCulling.lastHidden);
            colors.add(0xFF8FA3CC);
        }
        if (Settings.showRenderInfo) {
            lines.add(mc.renderGlobal.getDebugInfoRenders());
            colors.add(0xFF8FA3CC);
        }
        if (lines.isEmpty()) return;

        int maxW = 0;
        for (String s : lines) maxW = Math.max(maxW, Ui.width(s));
        int pad = 6;
        int bar = Settings.hudAccentBar ? 3 : 0;
        int w = maxW + pad * 2 + bar;
        int h = lines.size() * 11 + 5;

        float s = Settings.hudScale;
        float sw = sr.getScaledWidth() / s;
        float sh = sr.getScaledHeight() / s;
        int corner = Settings.hudCorner;
        float x = (corner == 1 || corner == 3) ? sw - w - 6 : 6;
        float y = (corner >= 2) ? sh - h - 6 : 6;

        GlStateManager.pushMatrix();
        GlStateManager.scale(s, s, 1f);
        Ui.rrect(x, y, w, h, Settings.hudRadius, Ui.alpha(0x0A1028, (int) (Settings.hudOpacity * 255f)));
        if (Settings.hudAccentBar) Ui.rrect(x + 2, y + 3, 2, h - 6, 1, Ui.accent());
        for (int i = 0; i < lines.size(); i++) {
            Ui.text(lines.get(i), x + pad + bar, y + 4 + i * 11, colors.get(i), Settings.hudShadow);
        }
        GlStateManager.popMatrix();
    }

    private void key(int slot, float x, float y, float w, float h, String label, boolean down, String sub) {
        keyAnim[slot] += ((down ? 1f : 0f) - keyAnim[slot]) * 0.35f;
        float t = keyAnim[slot];
        int bg = Ui.lerp(Ui.alpha(0x0A1028, (int) (Settings.hudOpacity * 255f) + 20), Ui.alpha(Ui.accent(), 215), t);
        Ui.rrect(x, y, w, h, Settings.hudRadius, bg);
        int fg = Ui.lerp(0xFFFFFFFF, 0xFF0A1028, t);
        if (sub == null) {
            Ui.textCentered(label, x + w / 2f, y + (h - 8) / 2f, fg, false);
        } else {
            Ui.textCentered(label, x + w / 2f, y + 4, fg, false);
            Ui.textCentered(sub, x + w / 2f, y + 14, Ui.lerp(0xFF8FA3CC, 0xFF0A1028, t), false);
        }
    }

    private void drawKeys(ScaledResolution sr) {
        float s = Settings.ksScale;
        float k = 20, gap = 2;
        float totalW = k * 3 + gap * 2;
        float sw = sr.getScaledWidth() / s;
        float sh = sr.getScaledHeight() / s;
        float x0 = Settings.ksSide == 0 ? 8 : sw - totalW - 8;
        float y0 = sh / 2f - 30;

        GlStateManager.pushMatrix();
        GlStateManager.scale(s, s, 1f);
        key(0, x0 + k + gap, y0, k, k, "W", mc.gameSettings.keyBindForward.isKeyDown(), null);
        float y1 = y0 + k + gap;
        key(1, x0, y1, k, k, "A", mc.gameSettings.keyBindLeft.isKeyDown(), null);
        key(2, x0 + k + gap, y1, k, k, "S", mc.gameSettings.keyBindBack.isKeyDown(), null);
        key(3, x0 + (k + gap) * 2, y1, k, k, "D", mc.gameSettings.keyBindRight.isKeyDown(), null);
        float y2 = y1 + k + gap;
        if (Settings.ksMouse) {
            float mw = (totalW - gap) / 2f;
            float mh = Settings.ksCps ? 26 : 20;
            key(4, x0, y2, mw, mh, "LMB", Mouse.isButtonDown(0), Settings.ksCps ? String.valueOf(Features.cps(Features.leftClicks)) : null);
            key(5, x0 + mw + gap, y2, mw, mh, "RMB", Mouse.isButtonDown(1), Settings.ksCps ? String.valueOf(Features.cps(Features.rightClicks)) : null);
            y2 += mh + gap;
        }
        if (Settings.ksSpace) {
            KeyBinding jump = mc.gameSettings.keyBindJump;
            keyAnim[6] += ((jump.isKeyDown() ? 1f : 0f) - keyAnim[6]) * 0.35f;
            float t = keyAnim[6];
            Ui.rrect(x0, y2, totalW, 12, Settings.hudRadius, Ui.lerp(Ui.alpha(0x0A1028, (int) (Settings.hudOpacity * 255f) + 20), Ui.alpha(Ui.accent(), 215), t));
            Ui.rrect(x0 + totalW / 2f - 12, y2 + 5, 24, 2, 1, Ui.lerp(0xFFFFFFFF, 0xFF0A1028, t));
        }
        GlStateManager.popMatrix();
    }

    private void drawCombat(ScaledResolution sr) {
        long now = System.currentTimeMillis();
        boolean showCombo = Settings.comboCounter && Features.combo > 0;
        boolean showReach = Settings.reachDisplay && Features.lastReach >= 0 && now - Features.lastReachTime < 6000L;
        if (!showCombo && !showReach) return;

        String a = showCombo ? "Combo " + Features.combo : null;
        String b = showReach ? String.format(Locale.US, "Reach %.2f", Features.lastReach) : null;
        int wa = a == null ? 0 : Ui.width(a);
        int wb = b == null ? 0 : Ui.width(b);
        int sep = (a != null && b != null) ? 12 : 0;
        float w = wa + wb + sep + 14;
        float h = 15;
        float x = sr.getScaledWidth() / 2f - w / 2f;
        float y = sr.getScaledHeight() - 74;

        Ui.rrect(x, y, w, h, Settings.hudRadius + 2, Ui.alpha(0x0A1028, (int) (Settings.hudOpacity * 255f) + 30));
        float cx = x + 7;
        if (a != null) {
            Ui.text(a, cx, y + 3.5f, Ui.accent(), Settings.hudShadow);
            cx += wa + sep / 2f;
        }
        if (a != null && b != null) {
            Ui.rrect(cx - 0.5f, y + 3, 1, h - 6, 0, 0x55FFFFFF);
            cx += sep / 2f;
        }
        if (b != null) Ui.text(b, cx, y + 3.5f, 0xFFFFFFFF, Settings.hudShadow);
    }
}
