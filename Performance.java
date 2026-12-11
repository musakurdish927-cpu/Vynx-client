package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class Performance {
    private static final int MAX_CHUNKS = 6;          // render distance cap in performance mode
    private static final double CULL_DIST_SQ = 40 * 40; // entities farther than 40 blocks aren't drawn

    private static boolean applied = false;
    private static boolean sFancy, sShadows;
    private static int sRender, sParticles, sAO;

    /** Call every tick: applies or restores settings when the toggle changes. */
    public static void update() {
        Minecraft mc = Minecraft.getMinecraft();
        GameSettings gs = mc.gameSettings;

        if (VynxClient.perfMode && !applied) {
            sFancy = gs.fancyGraphics;
            sShadows = gs.entityShadows;
            sRender = gs.renderDistanceChunks;
            sParticles = gs.particleSetting;
            sAO = gs.ambientOcclusion;

            gs.fancyGraphics = false;
            gs.entityShadows = false;
            gs.renderDistanceChunks = Math.min(sRender, MAX_CHUNKS);
            gs.particleSetting = 2;   // minimal particles
            gs.ambientOcclusion = 0;  // smooth lighting off
            applied = true;
            mc.renderGlobal.loadRenderers();
        } else if (!VynxClient.perfMode && applied) {
            gs.fancyGraphics = sFancy;
            gs.entityShadows = sShadows;
            gs.renderDistanceChunks = sRender;
            gs.particleSetting = sParticles;
            gs.ambientOcclusion = sAO;
            applied = false;
            mc.renderGlobal.loadRenderers();
        }
    }

    /** Skip drawing far-away living entities (the player is always drawn). */
    @SubscribeEvent
    public void onLivingRender(RenderLivingEvent.Pre e) {
        if (!VynxClient.entityCulling) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase en = e.entity;
        if (mc.thePlayer == null || en == mc.thePlayer) return;
        if (en.getDistanceSqToEntity(mc.thePlayer) > CULL_DIST_SQ) e.setCanceled(true);
    }
}
