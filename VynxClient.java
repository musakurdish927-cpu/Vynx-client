package com.vynx.client;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

public class VynxMenu extends GuiScreen {
   private static final String[] NAMES = new String[]{
      "FPS", "CPS", "Coords", "Keystrokes",
      "Combo", "Reach", "Fullbright", "Zoom",
      "Perf Mode", "Entity Cull", "Chunk Cull"
   };

   private boolean get(int i) {
      switch (i) {
         case 0: return VynxClient.showFps;
         case 1: return VynxClient.showCps;
         case 2: return VynxClient.showCoords;
         case 3: return VynxClient.showKeys;
         case 4: return VynxClient.showCombo;
         case 5: return VynxClient.showReach;
         case 6: return VynxClient.fullbright;
         case 7: return VynxClient.zoomEnabled;
         case 8: return VynxClient.perfMode;
         case 9: return VynxClient.entityCulling;
         default: return VynxClient.chunkCulling;
      }
   }

   private void toggle(int i) {
      switch (i) {
         case 0: VynxClient.showFps = !VynxClient.showFps; break;
         case 1: VynxClient.showCps = !VynxClient.showCps; break;
         case 2: VynxClient.showCoords = !VynxClient.showCoords; break;
         case 3: VynxClient.showKeys = !VynxClient.showKeys; break;
         case 4: VynxClient.showCombo = !VynxClient.showCombo; break;
         case 5: VynxClient.showReach = !VynxClient.showReach; break;
         case 6: VynxClient.fullbright = !VynxClient.fullbright; break;
         case 7: VynxClient.zoomEnabled = !VynxClient.zoomEnabled; break;
         case 8: VynxClient.perfMode = !VynxClient.perfMode; break;
         case 9: VynxClient.entityCulling = !VynxClient.entityCulling; break;
         default: VynxClient.chunkCulling = !VynxClient.chunkCulling; break;
      }
   }

   private String label(int i) {
      return NAMES[i] + ": " + (this.get(i) ? "\u00a7aON" : "\u00a7cOFF");
   }

   @Override
   public void initGui() {
      this.buttonList.clear();
      int top = 34;

      for (int i = 0; i < NAMES.length; ++i) {
         int x = this.width / 2 - 154 + (i % 2) * 158;
         int y = top + (i / 2) * 22;
         this.buttonList.add(new GuiButton(i, x, y, 150, 20, this.label(i)));
      }

      int rows = (NAMES.length + 1) / 2;
      int rowY = top + rows * 22 + 4;
      boolean owner = VynxClient.isOwner();
      GuiButton ownerBtn = new GuiButton(101, this.width / 2 - 154, rowY, 150, 20, owner ? "Owner Panel" : "Owner Panel (locked)");
      ownerBtn.enabled = owner;
      this.buttonList.add(ownerBtn);
      this.buttonList.add(new GuiButton(100, this.width / 2 + 4, rowY, 150, 20, "Done"));
   }

   @Override
   protected void actionPerformed(GuiButton b) throws IOException {
      if (b.id == 100) {
         this.mc.displayGuiScreen((GuiScreen) null);
      } else if (b.id == 101) {
         if (VynxClient.isOwner()) {
            this.mc.displayGuiScreen(new VynxOwnerMenu(this));
         }
      } else {
         this.toggle(b.id);
         b.displayString = this.label(b.id);
      }
   }

   @Override
   public void onGuiClosed() {
      VynxConfig.save();
   }

   @Override
   public void drawScreen(int mx, int my, float pt) {
      this.drawDefaultBackground();
      String title = "\u00a7l\u00a7bVynx Client 1.2";
      String credit = "\u00a7r\u00a77Made By Flonker";
      String tag = VynxClient.showTagline && VynxClient.tagline.length() > 0 ? "\u00a7o\u00a73" + VynxClient.tagline : "";

      int gap = 8;
      int tw = this.fontRendererObj.getStringWidth(title);
      int cw = this.fontRendererObj.getStringWidth(credit);
      int gw = tag.length() > 0 ? this.fontRendererObj.getStringWidth(tag) : 0;
      int line1 = tw + gap + cw;
      int total = line1 + (gw > 0 ? gap + gw : 0);

      if (total <= this.width - 10) {
         int x = (this.width - total) / 2;
         this.drawString(this.fontRendererObj, title, x, 8, 16777215);
         this.drawString(this.fontRendererObj, credit, x + tw + gap, 8, 16777215);
         if (gw > 0) {
            this.drawString(this.fontRendererObj, tag, x + line1 + gap, 8, 16777215);
         }
      } else {
         int x = (this.width - line1) / 2;
         this.drawString(this.fontRendererObj, title, x, 4, 16777215);
         this.drawString(this.fontRendererObj, credit, x + tw + gap, 4, 16777215);
         if (gw > 0) {
            this.drawCenteredString(this.fontRendererObj, tag, this.width / 2, 16, 16777215);
         }
      }

      super.drawScreen(mx, my, pt);
   }

   @Override
   public boolean doesGuiPauseGame() {
      return false;
   }
}
