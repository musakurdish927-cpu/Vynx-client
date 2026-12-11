package com.vynx.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

public class VynxMenu extends GuiScreen {
    private static final String[] NAMES = {
            "FPS", "CPS", "Coords", "Keystrokes",
            "Fullbright", "Zoom", "Perf Mode", "Entity Cull"};

    private boolean get(int i) {
        switch (i) {
            case 0: return VynxClient.showFps;
            case 1: return VynxClient.showCps;
            case 2: return VynxClient.showCoords;
            case 3: return VynxClient.showKeys;
            case 4: return VynxClient.fullbright;
            case 5: return VynxClient.zoomEnabled;
            case 6: return VynxClient.perfMode;
            default: return VynxClient.entityCulling;
        }
    }

    private void toggle(int i) {
        switch (i) {
            case 0: VynxClient.showFps = !VynxClient.showFps; break;
            case 1: VynxClient.showCps = !VynxClient.showCps; break;
            case 2: VynxClient.showCoords = !VynxClient.showCoords; break;
            case 3: VynxClient.showKeys = !VynxClient.showKeys; break;
            case 4: VynxClient.fullbright = !VynxClient.fullbright; break;
            case 5: VynxClient.zoomEnabled = !VynxClient.zoomEnabled; break;
            case 6: VynxClient.perfMode = !VynxClient.perfMode; break;
            default: VynxClient.entityCulling = !VynxClient.entityCulling;
        }
    }

    private String label(int i) {
        return NAMES[i] + ": " + (get(i) ? "\u00a7aON" : "\u00a7cOFF");
    }

    @Override
    public void initGui() {
        buttonList.clear();
        int rows = (NAMES.length + 1) / 2;
        int top = Math.max(26, height / 2 - (rows * 24 + 30) / 2);
        for (int i = 0; i < NAMES.length; i++) {
            int x = width / 2 - 154 + (i % 2) * 158;
            int y = top + (i / 2) * 24;
            buttonList.add(new GuiButton(i, x, y, 150, 20, label(i)));
        }
        buttonList.add(new GuiButton(100, width / 2 - 100, top + rows * 24 + 6, 200, 20, "Done"));
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        if (b.id == 100) { mc.displayGuiScreen(null); return; }
        toggle(b.id);
        b.displayString = label(b.id);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "\u00a7lVynx Client", width / 2, 8, 0xFFFFFF);
        super.drawScreen(mx, my, pt);
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
