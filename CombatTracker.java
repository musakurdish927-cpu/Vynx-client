package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.Phase;

public class CombatTracker {
   public static int combo = 0;
   public static double reach = 0.0D;
   private long lastHitTime = 0L;
   private int lastHurtTime = 0;

   @SubscribeEvent
   public void onMouse(MouseEvent e) {
      if (e.buttonstate && e.button == 0) {
         Minecraft mc = Minecraft.getMinecraft();
         if (mc.thePlayer != null && mc.currentScreen == null) {
            MovingObjectPosition mop = mc.objectMouseOver;
            if (mop != null && mop.typeOfHit == MovingObjectType.ENTITY) {
               if (mop.entityHit instanceof EntityLivingBase) {
                  EntityLivingBase target = (EntityLivingBase) mop.entityHit;
                  if (target.hurtResistantTime <= 10) {
                     Vec3 eyes = mc.thePlayer.getPositionEyes(1.0F);
                     reach = eyes.distanceTo(mop.hitVec);
                     ++combo;
                     this.lastHitTime = System.currentTimeMillis();
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public void onTick(TickEvent.ClientTickEvent e) {
      if (e.phase == Phase.END) {
         Minecraft mc = Minecraft.getMinecraft();
         if (mc.thePlayer != null) {
            int hurt = mc.thePlayer.hurtTime;
            if (hurt > this.lastHurtTime) {
               combo = 0;
            }
            this.lastHurtTime = hurt;
            if (combo > 0 && VynxClient.comboTimeout > 0
                  && System.currentTimeMillis() - this.lastHitTime > (long) VynxClient.comboTimeout * 1000L) {
               combo = 0;
            }
         }
      }
   }
}

