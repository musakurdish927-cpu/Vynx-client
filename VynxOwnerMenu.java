package com.vynx.client;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

public class VynxOwnerMenu extends GuiScreen {
   private static final int[] TIMEOUTS = new int[]{3, 5, 10, 0};
   private final GuiScreen parent;
   private GuiTextField tagField;

   public VynxOwnerMenu(GuiScreen parent) {
      this.parent = parent;
   }

   private String colorLabel() {
      return "HUD Color: " + VynxClient.HUD_COLOR_NAMES[Math.max(0, Math.min(VynxClient.hudColorIndex, VynxClient.HUD_COLOR_NAMES.length - 1))];
   }

   private String taglineLabel() {
      return "Menu Text: " + (VynxClient.showTagline ? "\u00a7aON" : "\u00a7cOFF");
   }

   private String timeoutLabel() {
      return "Combo Reset: " + (VynxClient.comboTimeout == 0 ? "Never" : VynxClient.comboTimeout + "s");
   }

   @Override
   public void initGui() {
      Keyboard.enableRepeatEvents(true);
      this.buttonList.clear();
      int x = this.width / 2 - 100;
      this.tagField = new GuiTextField(200, this.fontRendererObj, x, 50, 200, 20);
      this.tagField.setMaxStringLength(60);
      this.tagField.setText(VynxClient.tagline);

      this.buttonList.add(new GuiButton(1, x, 80, 200, 20, this.colorLabel()));
      this.buttonList.add(new GuiButton(2, x, 104, 200, 20, this.taglineLabel()));
      this.buttonList.add(new GuiButton(3, x, 128, 200, 20, this.timeoutLabel()));
      this.buttonList.add(new GuiButton(100, x, 156, 200, 20, "Done"));
   }

   @Override
   public void updateScreen() {
      if (!VynxClient.isOwner()) {
         this.mc.displayGuiScreen(this.parent);
      } else {
         this.tagField.updateCursorCounter();
      }
   }

   @Override
   protected void actionPerformed(GuiButton b) throws IOException {
      if (b.id == 1) {
         VynxClient.hudColorIndex = (VynxClient.hudColorIndex + 1) % VynxClient.HUD_COLORS.length;
         b.displayString = this.colorLabel();
      } else if (b.id == 2) {
         VynxClient.showTagline = !VynxClient.showTagline;
         b.displayString = this.taglineLabel();
      } else if (b.id == 3) {
         int idx = 0;
         for (int i = 0; i < TIMEOUTS.length; ++i) {
            if (TIMEOUTS[i] == VynxClient.comboTimeout) {
               idx = i;
            }
         }
         VynxClient.comboTimeout = TIMEOUTS[(idx + 1) % TIMEOUTS.length];
         b.displayString = this.timeoutLabel();
      } else if (b.id == 100) {
         this.mc.displayGuiScreen(this.parent);
      }
   }

   @Override
   protected void keyTyped(char typedChar, int keyCode) throws IOException {
      if (keyCode == 1) {
         this.mc.displayGuiScreen(this.parent);
      } else {
         this.tagField.textboxKeyTyped(typedChar, keyCode);
      }
   }

   @Override
   protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
      super.mouseClicked(mouseX, mouseY, mouseButton);
      this.tagField.mouseClicked(mouseX, mouseY, mouseButton);
   }

   @Override
   public void onGuiClosed() {
      Keyboard.enableRepeatEvents(false);
      if (this.tagField != null) {
         String t = this.tagField.getText();
         VynxClient.tagline = t.trim().length() == 0 ? VynxClient.DEFAULT_TAGLINE : t;
      }
      VynxConfig.save();
   }

   @Override
   public void drawScreen(int mx, int my, float pt) {
      this.drawDefaultBackground();
      this.drawCenteredString(this.fontRendererObj, "\u00a7l\u00a7bOwner Panel", this.width / 2, 10, 16777215);
      this.drawCenteredString(this.fontRendererObj, "\u00a77Welcome, V_vynx_V", this.width / 2, 24, 16777215);
      this.drawString(this.fontRendererObj, "Menu text:", this.width / 2 - 100, 39, 11184810);
      this.tagField.drawTextBox();
      super.drawScreen(mx, my, pt);
   }

   @Override
   public boolean doesGuiPauseGame() {
      return false;
   }
}

