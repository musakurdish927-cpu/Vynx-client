package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class CombatTracker {
    public static int combo = 0;
    public static double reach = 0.0;

    private long lastHitTime = 0L;
    private int lastHurtTime = 0;

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!e.buttonstate || e.button != 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.currentScreen != null) return;

        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop == null || mop.typeOfHit != MovingObjectPosition.MovingObjectType.ENTITY) return;
        if (!(mop.entityHit instanceof EntityLivingBase)) return;

        EntityLivingBase target = (EntityLivingBase) mop.entityHit;
        // Only count hits that can actually land (not inside the target's hit-protection frames)
        if (target.hurtResistantTime > 10) return;

        Vec3 eyes = mc.thePlayer.getPositionEyes(1.0F);
        reach = eyes.distanceTo(mop.hitVec);
        combo++;
        lastHitTime = System.currentTimeMillis();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;

        // You got hit -> combo is broken
        int hurt = mc.thePlayer.hurtTime;
        if (hurt > lastHurtTime) combo = 0;
        lastHurtTime = hurt;

        // Optional reset when you stop hitting
        if (combo > 0 && VynxClient.comboTimeout > 0
                && System.currentTimeMillis() - lastHitTime > VynxClient.comboTimeout * 1000L) {
            combo = 0;
        }
    }
}
