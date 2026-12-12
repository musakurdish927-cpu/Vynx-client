package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

@Mod(modid = VynxClient.MODID, name = "Vynx Client", version = VynxClient.VERSION,
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class VynxClient {
    public static final String MODID = "vynxclient";
    public static final String VERSION = "1.3";
    public static final String CREDIT = "Made By Flonker";

    public static KeyBinding keyMenu, keyZoom, keyFullbright;
    /** Set by /vynx so the menu opens after the chat screen has closed. */
    public static volatile boolean openMenuNextTick;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        Settings.init(e.getSuggestedConfigurationFile());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        keyMenu = new KeyBinding("Open Vynx Menu", Keyboard.KEY_RSHIFT, "Vynx Client");
        keyZoom = new KeyBinding("Zoom (hold)", Keyboard.KEY_C, "Vynx Client");
        keyFullbright = new KeyBinding("Toggle Fullbright", Keyboard.KEY_B, "Vynx Client");
        ClientRegistry.registerKeyBinding(keyMenu);
        ClientRegistry.registerKeyBinding(keyZoom);
        ClientRegistry.registerKeyBinding(keyFullbright);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new Features());
        MinecraftForge.EVENT_BUS.register(new Hud());
        MinecraftForge.EVENT_BUS.register(new ChunkCulling());
        MinecraftForge.EVENT_BUS.register(new SmartCulling());

        ClientCommandHandler.instance.registerCommand(new VynxCommand());

        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                Settings.save();
            }
        }));
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (keyMenu.isPressed() && mc.currentScreen == null) {
            mc.displayGuiScreen(new MenuScreen());
        }
        if (keyFullbright.isPressed()) {
            Settings.fullbright = !Settings.fullbright;
            Settings.save();
        }
    }

    /** "Made By Flonker" on the title screen. */
    @SubscribeEvent
    public void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Post e) {
        if (e.gui instanceof GuiMainMenu) {
            Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(
                    "Vynx Client v" + VERSION + " - " + CREDIT, 4, 4, Ui.accent());
        }
    }

    /** /vynx opens the menu (handy on mobile where Right Shift is awkward). */
    public static class VynxCommand extends CommandBase {
        @Override
        public String getCommandName() {
            return "vynx";
        }

        @Override
        public String getCommandUsage(ICommandSender sender) {
            return "/vynx";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean canCommandSenderUseCommand(ICommandSender sender) {
            return true;
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            openMenuNextTick = true;
        }
    }
}
