package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

@Mod(modid = VynxClient.MODID, name = "Vynx Client", version = "1.0",
        acceptableRemoteVersions = "*", acceptedMinecraftVersions = "[1.8.9]")
public class VynxClient {
    public static final String MODID = "vynxclient";
    private static final int MENU_BUTTON_ID = 9100;

    // Module toggles (changed from the menu)
    public static boolean showFps = true, showCps = true, showCoords = true,
            showKeys = true, fullbright = false, zoomEnabled = true,
            perfMode = false, entityCulling = false;

    public static KeyBinding keyMenu, keyZoom;

    private final Minecraft mc = Minecraft.getMinecraft();
    private float savedGamma = -1f;

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        keyMenu = new KeyBinding("Open Vynx Menu", Keyboard.KEY_RSHIFT, "Vynx Client");
        keyZoom = new KeyBinding("Zoom", Keyboard.KEY_C, "Vynx Client");
        ClientRegistry.registerKeyBinding(keyMenu);
        ClientRegistry.registerKeyBinding(keyZoom);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new HudRenderer());
        MinecraftForge.EVENT_BUS.register(new Performance());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.thePlayer == null) return;

        if (keyMenu.isPressed()) mc.displayGuiScreen(new VynxMenu());

        Performance.update();

        // Fullbright: remember the player's gamma, restore when turned off
        if (fullbright) {
            if (savedGamma < 0) savedGamma = mc.gameSettings.gammaSetting;
            mc.gameSettings.gammaSetting = 100f;
        } else if (savedGamma >= 0) {
            mc.gameSettings.gammaSetting = savedGamma;
            savedGamma = -1f;
        }
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        if (zoomEnabled && keyZoom.isKeyDown()) e.fov = e.fov / 4f;
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!e.buttonstate) return;
        if (e.button == 0) HudRenderer.leftClicks.add(System.currentTimeMillis());
        if (e.button == 1) HudRenderer.rightClicks.add(System.currentTimeMillis());
    }

    // Touch-friendly: a "Vynx" button on the pause menu opens the settings (no keyboard needed)
    @SubscribeEvent
    public void onPauseInit(GuiScreenEvent.InitGuiEvent.Post e) {
        if (e.gui instanceof GuiIngameMenu) {
            e.buttonList.add(new GuiButton(MENU_BUTTON_ID, 4, 4, 70, 20, "Vynx"));
        }
    }

    @SubscribeEvent
    public void onPauseClick(GuiScreenEvent.ActionPerformedEvent.Post e) {
        if (e.gui instanceof GuiIngameMenu && e.button.id == MENU_BUTTON_ID) {
            mc.displayGuiScreen(new VynxMenu());
        }
    }
}
