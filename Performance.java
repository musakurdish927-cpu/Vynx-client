package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class Performance {
   private static final int MAX_CHUNKS = 6;
   private static final double LIVING_CULL_DIST_SQ = 1296.0D; // 36 blocks
   private static final double ITEM_CULL_DIST_SQ = 400.0D;    // 20 blocks
   private static final double BEHIND_CULL_DIST_SQ = 64.0D;   // 8 blocks

   private static boolean perfApplied = false;
   private static boolean chunkApplied = false;

   private static boolean sFancy;
   private static boolean sShadows;
   private static int sRender;
   private static int sParticles;
   private static int sAO;
   private static int sClouds;
   private static int sMipmap;
   private static boolean sVbo;

   public static void update() {
      Minecraft mc = Minecraft.getMinecraft();
      GameSettings gs = mc.gameSettings;

      // 1. Perf Mode (Graphics, Shadows, Particles, Smooth Lighting)
      if (VynxClient.perfMode && !perfApplied) {
         sFancy = gs.fancyGraphics;
         sShadows = gs.entityShadows;
         sParticles = gs.particleSetting;
         sAO = gs.ambientOcclusion;

         gs.fancyGraphics = false;
         gs.entityShadows = false;
         gs.particleSetting = 2; // Minimal particles
         gs.ambientOcclusion = 0; // Smooth lighting OFF
         perfApplied = true;
         if (mc.renderGlobal != null) {
            mc.renderGlobal.loadRenderers();
         }
      } else if (!VynxClient.perfMode && perfApplied) {
         gs.fancyGraphics = sFancy;
         gs.entityShadows = sShadows;
         gs.particleSetting = sParticles;
         gs.ambientOcclusion = sAO;
         perfApplied = false;
         if (mc.renderGlobal != null) {
            mc.renderGlobal.loadRenderers();
         }
      }

      // 2. Chunk Culling & Mobile GL4ES Chunk Pipeline Optimization
      if (VynxClient.chunkCulling && !chunkApplied) {
         sRender = gs.renderDistanceChunks;
         sClouds = gs.clouds;
         sMipmap = gs.mipmapLevels;
         sVbo = gs.useVbo;

         gs.renderDistanceChunks = Math.min(sRender, MAX_CHUNKS);
         gs.clouds = 0;       // Clouds OFF
         gs.mipmapLevels = 0; // Faster texture sampling on mobile GPUs
         gs.useVbo = true;    // Vertex Buffer Objects boost GL4ES FPS
         chunkApplied = true;
         if (mc.renderGlobal != null) {
            mc.renderGlobal.loadRenderers();
         }
      } else if (!VynxClient.chunkCulling && chunkApplied) {
         gs.renderDistanceChunks = sRender;
         gs.clouds = sClouds;
         gs.mipmapLevels = sMipmap;
         gs.useVbo = sVbo;
         chunkApplied = false;
         if (mc.renderGlobal != null) {
            mc.renderGlobal.loadRenderers();
         }
      }
   }

   // Aggressive Entity & Backface Frustum Culling
   @SubscribeEvent
   public void onLivingRender(RenderLivingEvent.Pre e) {
      if (!VynxClient.entityCulling) {
         return;
      }
      Minecraft mc = Minecraft.getMinecraft();
      EntityPlayer player = mc.thePlayer;
      EntityLivingBase entity = e.entity;

      if (player == null || entity == null || entity == player) {
         return;
      }

      double distSq = entity.getDistanceSqToEntity(player);

      // Distance culling (36 blocks)
      if (distSq > LIVING_CULL_DIST_SQ) {
         e.setCanceled(true);
         return;
      }

      // Cull armor stands & non-players even closer (20 blocks)
      if (entity instanceof EntityArmorStand && distSq > ITEM_CULL_DIST_SQ) {
         e.setCanceled(true);
         return;
      }

      // Backface / behind-camera culling (skip rendering entities behind the player beyond 8 blocks)
      if (distSq > BEHIND_CULL_DIST_SQ && !isRoughlyInFront(player, entity)) {
         e.setCanceled(true);
      }
   }

   // Cull distant dropped items & item frames every frame
   @SubscribeEvent
   public void onPreRenderOverlay(RenderGameOverlayEvent.Pre e) {
      if (!VynxClient.entityCulling || e.type != RenderGameOverlayEvent.ElementType.ALL) {
         return;
      }
      Minecraft mc = Minecraft.getMinecraft();
      if (mc.theWorld == null || mc.thePlayer == null) {
         return;
      }

      for (Entity entity : mc.theWorld.loadedEntityList) {
         if (entity instanceof EntityItem || entity instanceof EntityItemFrame) {
            double distSq = entity.getDistanceSqToEntity(mc.thePlayer);
            entity.ignoreFrustumCheck = false;
            if (distSq > ITEM_CULL_DIST_SQ) {
               entity.renderDistanceWeight = 0.0D;
            } else {
               entity.renderDistanceWeight = 1.0D;
            }
         }
      }
   }

   // Clean up unused memory on world/lobby switch to stop mobile stutter spikes
   @SubscribeEvent
   public void onWorldUnload(WorldEvent.Unload e) {
      if (VynxClient.chunkCulling || VynxClient.perfMode) {
         System.gc();
      }
   }

   private static boolean isRoughlyInFront(EntityPlayer player, Entity target) {
      Vec3 look = player.getLookVec();
      double dx = target.posX - player.posX;
      double dz = target.posZ - player.posZ;
      double dot = look.xCoord * dx + look.zCoord * dz;
      // Allow wide peripheral margin so entities at screen edges never pop out
      return dot > -2.5D;
   }
}

