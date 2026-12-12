package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.util.LinkedList;
import java.util.List;

/** Gameplay features: CPS, combo, reach, zoom, fullbright, toggle sprint and entity culling. */
public class Features {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public static final LinkedList<Long> leftClicks = new LinkedList<Long>();
    public static final LinkedList<Long> rightClicks = new LinkedList<Long>();

    public static int combo;
    public static long lastHit;
    public static double lastReach = -1;
    public static long lastReachTime;

    private static float zoomMul = 1f;
    private static boolean wasZooming, prevSmooth;
    private static float savedGamma = -1f;
    private static int lastHurt;

    public static int cps(List<Long> clicks) {
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.get(0) > 1000L) clicks.remove(0);
        return clicks.size();
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        long now = System.currentTimeMillis();
        if (e.buttonstate) {
            if (e.button == 0) leftClicks.add(now);
            else if (e.button == 1) rightClicks.add(now);
        }
        if (e.dwheel != 0 && Settings.zoomEnabled && Settings.zoomScroll && wasZooming) {
            float step = e.dwheel > 0 ? 0.5f : -0.5f;
            Settings.zoomFactor = Math.max(1.5f, Math.min(10f, Settings.zoomFactor + step));
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer != mc.thePlayer) return;
        if (!(e.target instanceof EntityLivingBase)) return;
        long now = System.currentTimeMillis();
        combo++;
        lastHit = now;
        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && mop.hitVec != null) {
            lastReach = mop.hitVec.distanceTo(mc.thePlayer.getPositionEyes(1.0f));
        } else {
            lastReach = mc.thePlayer.getDistanceToEntity(e.target);
        }
        lastReachTime = now;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;

        // open menu requested by /vynx
        if (VynxClient.openMenuNextTick && mc.currentScreen == null && mc.thePlayer != null) {
            VynxClient.openMenuNextTick = false;
            mc.displayGuiScreen(new MenuScreen());
        }

        if (mc.thePlayer == null || mc.theWorld == null) {
            zoomMul = 1f;
            wasZooming = false;
            return;
        }

        // combo resets when you get hit or stop fighting
        int hurt = mc.thePlayer.hurtTime;
        if (hurt > 0 && lastHurt == 0) combo = 0;
        lastHurt = hurt;
        if (combo > 0 && System.currentTimeMillis() - lastHit > 4000L) combo = 0;

        // fullbright
        if (Settings.fullbright) {
            if (savedGamma < 0f) savedGamma = mc.gameSettings.gammaSetting;
            mc.gameSettings.gammaSetting = Settings.fullbrightGamma;
        } else if (savedGamma >= 0f) {
            mc.gameSettings.gammaSetting = savedGamma;
            savedGamma = -1f;
        }

        // toggle sprint
        if (Settings.toggleSprint && mc.currentScreen == null && mc.gameSettings.keyBindForward.isKeyDown()
                && !mc.thePlayer.isSneaking()) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true);
        }

        // zoom
        int zk = VynxClient.keyZoom.getKeyCode();
        boolean want = Settings.zoomEnabled && mc.currentScreen == null && zk > 0 && Keyboard.isKeyDown(zk);
        float target = want ? Settings.zoomFactor : 1f;
        if (Settings.smoothZoom) {
            zoomMul += (target - zoomMul) * Settings.zoomSpeed;
            if (Math.abs(zoomMul - target) < 0.01f) zoomMul = target;
        } else {
            zoomMul = target;
        }
        if (want && !wasZooming) {
            prevSmooth = mc.gameSettings.smoothCamera;
            if (Settings.zoomCinematic) mc.gameSettings.smoothCamera = true;
        } else if (!want && wasZooming) {
            mc.gameSettings.smoothCamera = prevSmooth;
        }
        wasZooming = want;
    }

    @SubscribeEvent
    public void onFov(FOVUpdateEvent e) {
        if (zoomMul > 1.001f) e.newfov = e.newfov / zoomMul;
    }

    /** Entity culling: don't draw non-player mobs that are far away. */
    @SuppressWarnings({"rawtypes"})
    @SubscribeEvent
    public void onRenderLiving(RenderLivingEvent.Pre e) {
        if (!Settings.entityCulling || mc.thePlayer == null) return;
        if (e.entity == mc.thePlayer || e.entity instanceof EntityPlayer) return;
        double max = Settings.entityCullDistance;
        if (e.entity.getDistanceSqToEntity(mc.thePlayer) > max * max) e.setCanceled(true);
    }
}
