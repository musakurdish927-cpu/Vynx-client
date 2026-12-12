package com.vynx.client;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.culling.ClippingHelperImpl;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Chunk Culling.
 *
 * While you are on the surface, chunks buried far below the lowest visible terrain can never be seen,
 * so we stop the game from drawing them. This is done by swapping the (nearly useless) far plane of the
 * view frustum for a horizontal "floor" plane at Y0 = (lowest ground in view) - depth. Everything that is
 * completely below Y0 is skipped by the vanilla chunk/entity culling. It switches itself off in caves,
 * other dimensions and whenever it is not sure it is safe.
 */
public class ChunkCulling {
    private static final Minecraft mc = Minecraft.getMinecraft();
    public static final int OFF = Integer.MIN_VALUE;

    /** Y level currently being culled below, or OFF. Shown on the HUD. */
    public static int activeY0 = OFF;

    private static final Map<Long, Chunk> seen = new HashMap<Long, Chunk>();
    private static final Map<Long, Integer> ground = new HashMap<Long, Integer>();
    private static World lastWorld;
    private static boolean ready;
    private static int minGround = Integer.MAX_VALUE;
    private static int roll, tickCount, gate;
    private static boolean frameDone;
    private static Field helperField;

    public static void reset() {
        seen.clear();
        ground.clear();
        minGround = Integer.MAX_VALUE;
        ready = false;
        activeY0 = OFF;
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) ^ ((long) cz & 0xFFFFFFFFL);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc.theWorld == null || mc.thePlayer == null) {
            if (lastWorld != null) {
                reset();
                lastWorld = null;
            }
            return;
        }
        if (mc.theWorld != lastWorld) {
            reset();
            lastWorld = mc.theWorld;
        }
        if (!Settings.chunkCulling) {
            activeY0 = OFF;
            return;
        }
        // the chunk survey is cheap-ish but allocates, so only run it twice a second
        if (++gate % 10 != 1) return;
        try {
            scan();
        } catch (Throwable t) {
            ready = false;
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START) frameDone = false;
    }

    /** Keeps track of the lowest "real ground" height among all loaded chunks in render range. */
    private static void scan() {
        World world = mc.theWorld;
        int r = Math.max(2, Math.min(mc.gameSettings.renderDistanceChunks, 16));
        int pcx = MathHelper.floor_double(mc.thePlayer.posX) >> 4;
        int pcz = MathHelper.floor_double(mc.thePlayer.posZ) >> 4;
        int w = r * 2 + 1;
        int budget = 128;
        boolean pending = false;

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int cx = pcx + dx;
                int cz = pcz + dz;
                long k = key(cx, cz);
                Chunk c = world.getChunkFromChunkCoords(cx, cz);
                if (c == null || c.isEmpty()) {
                    if (seen.remove(k) != null) ground.remove(k);
                    continue;
                }
                if (seen.get(k) != c) {
                    if (budget > 0) {
                        budget--;
                        seen.put(k, c);
                        ground.put(k, scanChunk(c));
                    } else {
                        pending = true; // not all chunks measured yet -> stay safe
                    }
                }
            }
        }

        // slowly re-measure chunks so edited terrain is picked up
        for (int i = 0; i < 16; i++) {
            roll = (roll + 1) % (w * w);
            int cx = pcx - r + roll % w;
            int cz = pcz - r + roll / w;
            long k = key(cx, cz);
            Chunk c = seen.get(k);
            if (c != null) ground.put(k, scanChunk(c));
        }

        if (++tickCount % 20 == 0) {
            Iterator<Map.Entry<Long, Chunk>> it = seen.entrySet().iterator();
            while (it.hasNext()) {
                long k = it.next().getKey();
                int cx = (int) (k >> 32);
                int cz = (int) k;
                if (Math.abs(cx - pcx) > r + 1 || Math.abs(cz - pcz) > r + 1) {
                    it.remove();
                    ground.remove(k);
                }
            }
        }

        int min = Integer.MAX_VALUE;
        for (int v : ground.values()) {
            if (v < min) min = v;
        }
        minGround = min;
        ready = !pending && min != Integer.MAX_VALUE;
    }

    /** Lowest ground level of a chunk (sampled every 2nd column). Water and ice are looked through. */
    private static int scanChunk(Chunk c) {
        int min = Integer.MAX_VALUE;
        for (int x = 0; x < 16; x += 2) {
            for (int z = 0; z < 16; z += 2) {
                int h = c.getHeightValue(x, z);
                if (h <= 0) continue;
                int y = h - 1;
                int guard = 64;
                while (y > 0 && guard-- > 0) {
                    Material m = c.getBlock(x, y, z).getMaterial();
                    if (m.isLiquid() || m == Material.ice || m == Material.packedIce) y--;
                    else break;
                }
                if (y < min) min = y;
            }
        }
        return min;
    }

    private static ClippingHelper helper() {
        try {
            if (helperField == null) {
                for (Field f : ClippingHelperImpl.class.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers()) && f.getType() == ClippingHelperImpl.class) {
                        f.setAccessible(true);
                        helperField = f;
                        break;
                    }
                }
            }
            return helperField == null ? null : (ClippingHelper) helperField.get(null);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Runs once per frame right before the terrain is set up (the frustum already exists at this point). */
    @SubscribeEvent
    public void onFog(EntityViewRenderEvent.RenderFogEvent e) {
        if (frameDone || e.fogMode != 0) return;
        frameDone = true;
        activeY0 = OFF;
        try {
            apply(e.renderPartialTicks);
        } catch (Throwable t) {
            activeY0 = OFF;
        }
    }

    private static void apply(double partial) {
        if (!Settings.chunkCulling || !ready || minGround == Integer.MAX_VALUE) return;
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (mc.theWorld.provider.getDimensionId() != 0) return;
        Entity view = mc.getRenderViewEntity();
        if (view == null) return;

        int depth = Settings.cullMode == 1 ? Math.max(16, Settings.cullDepth - 8) : Settings.cullDepth;
        int y0 = minGround - depth;
        if (y0 <= 1) return; // nothing worth culling (flat/low worlds)
        double fy = view.lastTickPosY + (view.posY - view.lastTickPosY) * partial;
        if (fy < y0 + 12) return;

        // only when we are outside / near the surface of our own column (not in caves)
        int bx = MathHelper.floor_double(mc.thePlayer.posX);
        int bz = MathHelper.floor_double(mc.thePlayer.posZ);
        Chunk here = mc.theWorld.getChunkFromChunkCoords(bx >> 4, bz >> 4);
        if (here == null || here.isEmpty()) return;
        int colTop = here.getHeightValue(bx & 15, bz & 15);
        boolean sky = mc.theWorld.canSeeSky(new BlockPos(mc.thePlayer.posX, mc.thePlayer.posY + mc.thePlayer.getEyeHeight(), mc.thePlayer.posZ));
        if (!sky && fy < colTop - 12) return;

        ClippingHelper h = helper();
        if (h == null || h.frustum == null || h.frustum.length < 6) return;

        // the far plane is the one furthest away from the camera
        int far = -1;
        float best = 0f;
        for (int i = 0; i < 6; i++) {
            float[] p = h.frustum[i];
            float len = (float) Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
            if (len < 1e-6f) continue;
            float dist = Math.abs(p[3]) / len;
            if (dist > best) {
                best = dist;
                far = i;
            }
        }
        if (far < 0 || best < 8f) return; // sanity check failed -> don't touch anything

        float[] plane = h.frustum[far];
        plane[0] = 0f;
        plane[1] = 1f;
        plane[2] = 0f;
        plane[3] = (float) (fy - y0); // keeps everything with world Y >= y0
        activeY0 = y0;
    }
}
