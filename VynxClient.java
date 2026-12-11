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
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

@Mod(modid = VynxClient.MODID, name = "Vynx Client", version = "1.1",
        acceptableRemoteVersions = "*", acceptedMinecraftVersions = "[1.8.9]")
public class VynxClient {
    public static final String MODID = "vynxclient";
    public static final String OWNER_NAME = "V_vynx_V";
    public static final String DEFAULT_TAGLINE = "Got 179 Frames on a Mid-end Phone!";
    private static final int MENU_BUTTON_ID = 9100;

    // Module toggles (saved to config/vynxclient.cfg)
    public static boolean showFps = true, showCps = true, showCoords = true, showKeys = true,
            showCombo = true, showReach = true, fullbright = false, zoomEnabled = true,
            perfMode = false, entityCulling = false;

    // Owner-panel settings (also saved)
    public static boolean showTagline = true;
    public static String tagline = DEFAULT_TAGLINE;
    public static int hudColorIndex = 0;
    public static int comboTimeout = 5; // seconds, 0 = never reset by time

    public static final int[] HUD_COLORS = {0xFFFFFF, 0x55FFFF, 0x5555FF, 0x55FF55, 0xFF55FF, 0xFFFF55};
    public static final String[] HUD_COLOR_NAMES = {"White", "Cyan", "Blue", "Green", "Pink", "Yellow"};

    public static int hudColor() {
        int i = hudColorIndex;
        if (i < 0 || i >= HUD_COLORS.length) i = 0;
        return HUD_COLORS[i];
    }

    /** Client-side check only: it matches the logged-in username. */
    public static boolean isOwner() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.getSession() != null && OWNER_NAME.equals(mc.getSession().getUsername());
    }

    public static KeyBinding keyMenu, keyZoom;

    private final Minecraft mc = Minecraft.getMinecraft();
    private float savedGamma = -1f;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        VynxConfig.init(e.getSuggestedConfigurationFile());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        keyMenu = new KeyBinding("Open Vynx Menu", Keyboard.KEY_RSHIFT, "Vynx Client");
        keyZoom = new KeyBinding("Zoom", Keyboard.KEY_C, "Vynx Client");
        ClientRegistry.registerKeyBinding(keyMenu);
        ClientRegistry.registerKeyBinding(keyZoom);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new HudRenderer());
        MinecraftForge.EVENT_BUS.register(new Performance());
        MinecraftForge.EVENT_BUS.register(new CombatTracker());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.thePlayer == null) return;

        if (keyMenu.isPressed()) mc.displayGuiScreen(new VynxMenu());

        Performance.update();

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
        if (zoomEnabled && keyZoom.isKeyDown()) e.setFOV(e.getFOV() / 4f);
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!e.buttonstate) return;
        if (e.button == 0) HudRenderer.leftClicks.add(System.currentTimeMillis());
        if (e.button == 1) HudRenderer.rightClicks.add(System.currentTimeMillis());
    }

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
