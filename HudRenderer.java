package com.vynx.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Mouse;

public class HudRenderer {
   public static final List<Long> leftClicks = new ArrayList<Long>();
   public static final List<Long> rightClicks = new ArrayList<Long>();

   private static int cps(List<Long> clicks) {
      long now = System.currentTimeMillis();
      for (int i = clicks.size() - 1; i >= 0; --i) {
         if (now - clicks.get(i) > 1000L) {
            clicks.remove(i);
         }
      }
      return clicks.size();
   }

   @SubscribeEvent
   public void onRender(RenderGameOverlayEvent.Post e) {
      if (e.type == ElementType.ALL) {
         Minecraft mc = Minecraft.getMinecraft();
         if (mc.thePlayer != null && !mc.gameSettings.showDebugInfo) {
            FontRenderer fr = mc.fontRendererObj;
            ScaledResolution sr = new ScaledResolution(mc);
            int y = 4;
            int color = VynxClient.hudColor();

            if (VynxClient.showFps) {
               fr.drawStringWithShadow("FPS: " + Minecraft.getDebugFPS(), 4.0F, (float) y, color);
               y += 11;
            }

            if (VynxClient.showCps) {
               fr.drawStringWithShadow("CPS: " + cps(leftClicks) + " | " + cps(rightClicks), 4.0F, (float) y, color);
               y += 11;
            }

            if (VynxClient.showCoords) {
               fr.drawStringWithShadow(
                  String.format(Locale.US, "XYZ: %.1f / %.1f / %.1f", mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ),
                  4.0F, (float) y, color
               );
            }

            this.drawCombat(fr, sr, color);
            if (VynxClient.showKeys) {
               this.drawKeystrokes(mc, fr, sr);
            }
         }
      }
   }

   private void drawCombat(FontRenderer fr, ScaledResolution sr, int color) {
      int cx = sr.getScaledWidth() / 2;
      int y = sr.getScaledHeight() - 62;
      if (VynxClient.showCombo) {
         String s = "Combo: " + CombatTracker.combo;
         fr.drawStringWithShadow(s, (float) (cx - 8 - fr.getStringWidth(s)), (float) y, color);
      }
      if (VynxClient.showReach) {
         String s = "Reach: " + String.format(Locale.US, "%.2f", CombatTracker.reach);
         fr.drawStringWithShadow(s, (float) (cx + 8), (float) y, color);
      }
   }

   private void drawKeystrokes(Minecraft mc, FontRenderer fr, ScaledResolution sr) {
      GameSettings gs = mc.gameSettings;
      int size = 20;
      int gap = 2;
      int baseX = 6;
      int baseY = sr.getScaledHeight() - (size * 3 + gap * 3 + 8) - 4;

      this.key(fr, "W", gs.keyBindForward, baseX + size + gap, baseY, size);
      this.key(fr, "A", gs.keyBindLeft, baseX, baseY + size + gap, size);
      this.key(fr, "S", gs.keyBindBack, baseX + size + gap, baseY + size + gap, size);
      this.key(fr, "D", gs.keyBindRight, baseX + (size + gap) * 2, baseY + size + gap, size);

      int w = size * 3 + gap * 2;
      int y2 = baseY + (size + gap) * 2;
      this.box(fr, "LMB", Mouse.isButtonDown(0), baseX, y2, (w - gap) / 2, 16);
      this.box(fr, "RMB", Mouse.isButtonDown(1), baseX + (w - gap) / 2 + gap, y2, (w - gap) / 2, 16);
   }

   private void key(FontRenderer fr, String label, KeyBinding kb, int x, int y, int size) {
      this.box(fr, label, kb.isKeyDown(), x, y, size, size);
   }

   private void box(FontRenderer fr, String label, boolean down, int x, int y, int w, int h) {
      Gui.drawRect(x, y, x + w, y + h, down ? -1426063361 : Integer.MIN_VALUE);
      int tc = down ? 0 : 16777215;
      fr.drawString(label, x + (w - fr.getStringWidth(label)) / 2, y + (h - 8) / 2, tc);
   }
}

