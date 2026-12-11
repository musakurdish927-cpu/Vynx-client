package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HudRenderer {
    public static final List<Long> leftClicks = new ArrayList<Long>();
    public static final List<Long> rightClicks = new ArrayList<Long>();

    private static int cps(List<Long> clicks) {
        long now = System.currentTimeMillis();
        for (int i = clicks.size() - 1; i >= 0; i--) {
            if (now - clicks.get(i) > 1000) clicks.remove(i);
        }
        return clicks.size();
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;

        FontRenderer fr = mc.fontRendererObj;
        ScaledResolution sr = new ScaledResolution(mc);
        int y = 4;
        int color = VynxClient.hudColor();

        if (VynxClient.showFps) {
            fr.drawStringWithShadow("FPS: " + Minecraft.getDebugFPS(), 4, y, color);
            y += 11;
        }
        if (VynxClient.showCps) {
            fr.drawStringWithShadow("CPS: " + cps(leftClicks) + " | " + cps(rightClicks), 4, y, color);
            y += 11;
        }
        if (VynxClient.showCoords) {
            fr.drawStringWithShadow(String.format(Locale.US, "XYZ: %.1f / %.1f / %.1f",
                    mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ), 4, y, color);
        }

        drawCombat(fr, sr, color);
        if (VynxClient.showKeys) drawKeystrokes(mc, fr, sr);
    }

    // "Combo: N" and "Reach: X.XX" sit side by side above the hotbar
    private void drawCombat(FontRenderer fr, ScaledResolution sr, int color) {
        int cx = sr.getScaledWidth() / 2;
        int y = sr.getScaledHeight() - 62;
        if (VynxClient.showCombo) {
            String s = "Combo: " + CombatTracker.combo;
            fr.drawStringWithShadow(s, cx - 8 - fr.getStringWidth(s), y, color);
        }
        if (VynxClient.showReach) {
            String s = "Reach: " + String.format(Locale.US, "%.2f", CombatTracker.reach);
            fr.drawStringWithShadow(s, cx + 8, y, color);
        }
    }

    private void drawKeystrokes(Minecraft mc, FontRenderer fr, ScaledResolution sr) {
        GameSettings gs = mc.gameSettings;
        int size = 20, gap = 2;
        int baseX = 6;
        int baseY = sr.getScaledHeight() - (size * 3 + gap * 3 + 8) - 4;

        key(fr, "W", gs.keyBindForward, baseX + size + gap, baseY, size);
        key(fr, "A", gs.keyBindLeft, baseX, baseY + size + gap, size);
        key(fr, "S", gs.keyBindBack, baseX + size + gap, baseY + size + gap, size);
        key(fr, "D", gs.keyBindRight, baseX + (size + gap) * 2, baseY + size + gap, size);

        int w = size * 3 + gap * 2;
        int y2 = baseY + (size + gap) * 2;
        box(fr, "LMB", Mouse.isButtonDown(0), baseX, y2, (w - gap) / 2, 16);
        box(fr, "RMB", Mouse.isButtonDown(1), baseX + (w - gap) / 2 + gap, y2, (w - gap) / 2, 16);
    }

    private void key(FontRenderer fr, String label, KeyBinding kb, int x, int y, int size) {
        box(fr, label, kb.isKeyDown(), x, y, size, size);
    }

    private void box(FontRenderer fr, String label, boolean down, int x, int y, int w, int h) {
        Gui.drawRect(x, y, x + w, y + h, down ? 0xAAFFFFFF : 0x80000000);
        int tc = down ? 0x000000 : 0xFFFFFF;
        fr.drawString(label, x + (w - fr.getStringWidth(label)) / 2, y + (h - 8) / 2, tc);
    }
}
