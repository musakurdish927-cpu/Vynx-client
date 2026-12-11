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
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.Phase;
import org.lwjgl.input.Keyboard;

@Mod(
   modid = "vynxclient",
   name = "Vynx Client",
   version = "1.2",
   acceptableRemoteVersions = "*",
   acceptedMinecraftVersions = ""
)
public class VynxClient {
   public static final String MODID = "vynxclient";
   public static final String VERSION = "1.2";
   public static final String OWNER_NAME = "V_vynx_V";
   public static final String DEFAULT_TAGLINE = "Got 179 Frames on a Mid-end Phone!";
   private static final int MENU_BUTTON_ID = 9100;

   public static boolean showFps = true;
   public static boolean showCps = true;
   public static boolean showCoords = true;
   public static boolean showKeys = true;
   public static boolean showCombo = true;
   public static boolean showReach = true;
   public static boolean fullbright = false;
   public static boolean zoomEnabled = true;
   public static boolean perfMode = false;
   public static boolean entityCulling = true;
   public static boolean chunkCulling = true;

   public static boolean showTagline = true;
   public static String tagline = DEFAULT_TAGLINE;
   public static int hudColorIndex = 0;
   public static int comboTimeout = 5;

   public static final int[] HUD_COLORS = new int[]{
      16777215, 5636095, 5592575, 5635925, 16733695, 16777045
   };
   public static final String[] HUD_COLOR_NAMES = new String[]{
      "White", "Cyan", "Blue", "Green", "Pink", "Yellow"
   };

   public static KeyBinding keyMenu;
   public static KeyBinding keyZoom;
   private final Minecraft mc = Minecraft.getMinecraft();
   private float savedGamma = -1.0F;

   public static int hudColor() {
      int i = hudColorIndex;
      if (i < 0 || i >= HUD_COLORS.length) {
         i = 0;
      }
      return HUD_COLORS[i];
   }

   public static boolean isOwner() {
      Minecraft mc = Minecraft.getMinecraft();
      return mc.getSession() != null && OWNER_NAME.equals(mc.getSession().getUsername());
   }

   @EventHandler
   public void preInit(FMLPreInitializationEvent e) {
      VynxConfig.init(e.getSuggestedConfigurationFile());
   }

   @EventHandler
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
      if (e.phase == Phase.END && this.mc.thePlayer != null) {
         if (keyMenu.isPressed()) {
            this.mc.displayGuiScreen(new VynxMenu());
         }

         Performance.update();

         if (fullbright) {
            if (this.savedGamma < 0.0F) {
               this.savedGamma = this.mc.gameSettings.gammaSetting;
            }
            this.mc.gameSettings.gammaSetting = 100.0F;
         } else if (this.savedGamma >= 0.0F) {
            this.mc.gameSettings.gammaSetting = this.savedGamma;
            this.savedGamma = -1.0F;
         }
      }
   }

   @SubscribeEvent
   public void onFov(EntityViewRenderEvent.FOVModifier e) {
      if (zoomEnabled && keyZoom.isKeyDown()) {
         e.setFOV(e.getFOV() / 4.0F);
      }
   }

   @SubscribeEvent
   public void onMouse(MouseEvent e) {
      if (e.buttonstate) {
         if (e.button == 0) {
            HudRenderer.leftClicks.add(System.currentTimeMillis());
         }
         if (e.button == 1) {
            HudRenderer.rightClicks.add(System.currentTimeMillis());
         }
      }
   }

   @SubscribeEvent
   public void onPauseInit(GuiScreenEvent.InitGuiEvent.Post e) {
      if (e.gui instanceof GuiIngameMenu) {
         e.buttonList.add(new GuiButton(MENU_BUTTON_ID, 4, 4, 70, 20, "Vynx 1.2"));
      }
   }

   @SubscribeEvent
   public void onPauseClick(GuiScreenEvent.ActionPerformedEvent.Post e) {
      if (e.gui instanceof GuiIngameMenu && e.button.id == MENU_BUTTON_ID) {
         this.mc.displayGuiScreen(new VynxMenu());
      }
   }
}

