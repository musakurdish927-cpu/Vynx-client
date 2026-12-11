package com.vynx.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/** Settings page only offered to the player named in VynxClient.OWNER_NAME. */
public class VynxOwnerMenu extends GuiScreen {
    private static final int[] TIMEOUTS = {3, 5, 10, 0};

    private final GuiScreen parent;
    private GuiTextField tagField;

    public VynxOwnerMenu(GuiScreen parent) {
        this.parent = parent;
    }

    private String colorLabel() {
        return "HUD Color: " + VynxClient.HUD_COLOR_NAMES[
                Math.max(0, Math.min(VynxClient.hudColorIndex, VynxClient.HUD_COLOR_NAMES.length - 1))];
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
        buttonList.clear();
        int x = width / 2 - 100;
        tagField = new GuiTextField(200, fontRendererObj, x, 50, 200, 20);
        tagField.setMaxStringLength(60);
        tagField.setText(VynxClient.tagline);
        buttonList.add(new GuiButton(1, x, 80, 200, 20, colorLabel()));
        buttonList.add(new GuiButton(2, x, 104, 200, 20, taglineLabel()));
        buttonList.add(new GuiButton(3, x, 128, 200, 20, timeoutLabel()));
        buttonList.add(new GuiButton(100, x, 156, 200, 20, "Done"));
    }

    @Override
    public void updateScreen() {
        if (!VynxClient.isOwner()) {
            mc.displayGuiScreen(parent);
            return;
        }
        tagField.updateCursorCounter();
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        if (b.id == 1) {
            VynxClient.hudColorIndex = (VynxClient.hudColorIndex + 1) % VynxClient.HUD_COLORS.length;
            b.displayString = colorLabel();
        } else if (b.id == 2) {
            VynxClient.showTagline = !VynxClient.showTagline;
            b.displayString = taglineLabel();
        } else if (b.id == 3) {
            int idx = 0;
            for (int i = 0; i < TIMEOUTS.length; i++) {
                if (TIMEOUTS[i] == VynxClient.comboTimeout) idx = i;
            }
            VynxClient.comboTimeout = TIMEOUTS[(idx + 1) % TIMEOUTS.length];
            b.displayString = timeoutLabel();
        } else if (b.id == 100) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
            return;
        }
        tagField.textboxKeyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        tagField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        if (tagField != null) {
            String t = tagField.getText();
            VynxClient.tagline = t.trim().length() == 0 ? VynxClient.DEFAULT_TAGLINE : t;
        }
        VynxConfig.save();
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "\u00a7l\u00a7bOwner Panel", width / 2, 10, 0xFFFFFF);
        drawCenteredString(fontRendererObj, "\u00a77Welcome, " + VynxClient.OWNER_NAME, width / 2, 24, 0xFFFFFF);
        drawString(fontRendererObj, "Menu text:", width / 2 - 100, 39, 0xAAAAAA);
        tagField.drawTextBox();
        super.drawScreen(mx, my, pt);
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
