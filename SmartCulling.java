package com.vynx.client;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityEnderChest;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Smart culling (Mode = Smart).
 * Skips drawing mobs, armor stands, signs and chests when a solid block is between you and them,
 * or when armor stands / signs / chests are far away. Visibility is checked with a few rays and the
 * result is cached for a few ticks so it stays cheap.
 */
public class SmartCulling {
    private static final Minecraft mc = Minecraft.getMinecraft();

    /** key -> {tick checked, visible (1/0), tick last used} */
    private static final Map<Object, int[]> cache = new HashMap<Object, int[]>();
    private static int tick;
    private static int hiddenCounter;
    /** Number of things hidden in the last frame (shown on the HUD). */
    public static int lastHidden;
    private static boolean installed;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        tick++;
        if (mc.theWorld == null) {
            cache.clear();
            return;
        }
        if (!installed) install();
        if (tick % 100 == 0) {
            Iterator<Map.Entry<Object, int[]>> it = cache.entrySet().iterator();
            while (it.hasNext()) {
                if (tick - it.next().getValue()[2] > 100) it.remove();
            }
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            lastHidden = hiddenCounter;
            hiddenCounter = 0;
        }
    }

    // ------------------------------------------------------------ entities

    @SuppressWarnings({"rawtypes"})
    @SubscribeEvent
    public void onRenderLiving(RenderLivingEvent.Pre e) {
        if (Settings.cullMode != 1 || mc.thePlayer == null) return;
        EntityLivingBase ent = e.entity;
        if (ent == mc.thePlayer || ent instanceof EntityPlayer) return;

        double d2 = ent.getDistanceSqToEntity(mc.thePlayer);
        boolean small = ent instanceof EntityArmorStand && Settings.cullArmorStands;
        if (small) {
            double max = Settings.smartDistance;
            if (d2 > max * max) {
                e.setCanceled(true);
                hiddenCounter++;
                return;
            }
        }
        boolean check = small || Settings.smartMobs;
        if (!check || d2 < 36.0) return; // always draw things close to you

        if (hidden(ent, ent.posX, ent.posY + ent.height * 0.5, ent.posZ, ent.height, ent.width, null)) {
            e.setCanceled(true);
            hiddenCounter++;
        }
    }

    // ------------------------------------------------------------ chests / signs

    private static void install() {
        installed = true;
        try {
            @SuppressWarnings("rawtypes")
            Map map = TileEntityRendererDispatcher.instance.mapSpecialRenderers;
            wrap(map, TileEntityChest.class, 0);
            wrap(map, TileEntityEnderChest.class, 0);
            wrap(map, TileEntitySign.class, 1);
        } catch (Throwable t) {
            // if anything goes wrong, chests and signs simply render as normal
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void wrap(Map map, Class<?> c, int kind) {
        Object old = map.get(c);
        if (old instanceof TileEntitySpecialRenderer && !(old instanceof CullingRenderer)) {
            CullingRenderer r = new CullingRenderer((TileEntitySpecialRenderer) old, kind);
            r.setRendererDispatcher(TileEntityRendererDispatcher.instance);
            map.put(c, r);
        }
    }

    /** Wraps the normal chest/sign renderer and skips it when the block can't be seen. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static class CullingRenderer extends TileEntitySpecialRenderer {
        private final TileEntitySpecialRenderer inner;
        private final int kind; // 0 = chest, 1 = sign

        CullingRenderer(TileEntitySpecialRenderer inner, int kind) {
            this.inner = inner;
            this.kind = kind;
        }

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks, int destroyStage) {
            if (cullTile(te, x, y, z, kind)) {
                hiddenCounter++;
                return;
            }
            inner.renderTileEntityAt(te, x, y, z, partialTicks, destroyStage);
        }
    }

    private static boolean cullTile(TileEntity te, double x, double y, double z, int kind) {
        if (Settings.cullMode != 1) return false;
        if (kind == 0 ? !Settings.cullChests : !Settings.cullSigns) return false;
        // x, y, z are already relative to the camera
        double d2 = x * x + y * y + z * z;
        double max = Settings.smartDistance;
        if (d2 > max * max) return true;
        if (d2 < 36.0) return false;
        BlockPos p = te.getPos();
        if (p == null) return false;
        return hidden(te, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 0.8, 0.8, p);
    }

    // ------------------------------------------------------------ visibility

    private static boolean hidden(Object key, double cx, double cy, double cz, double h, double w, BlockPos self) {
        int[] e = cache.get(key);
        if (e != null) {
            int age = tick - e[0];
            // re-check hidden things quickly so nothing pops in late
            if (e[1] == 1 ? age < 6 : age < 2) {
                e[2] = tick;
                return e[1] == 0;
            }
        } else {
            e = new int[3];
            cache.put(key, e);
        }
        boolean vis = visible(cx, cy, cz, h, w, self);
        e[0] = tick;
        e[1] = vis ? 1 : 0;
        e[2] = tick;
        return !vis;
    }

    private static boolean visible(double cx, double cy, double cz, double h, double w, BlockPos self) {
        Entity view = mc.getRenderViewEntity();
        if (view == null || mc.theWorld == null) return true;
        Vec3 eye = view.getPositionEyes(1.0f);

        // sideways direction (perpendicular to the line of sight) so we can peek at both edges
        double dx = cz - eye.zCoord;
        double dz = -(cx - eye.xCoord);
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-4) return true;
        double sx = dx / len * w * 0.45;
        double sz = dz / len * w * 0.45;

        if (clear(eye, cx, cy, cz, self)) return true;
        if (clear(eye, cx, cy + h * 0.45, cz, self)) return true;
        if (clear(eye, cx, cy - h * 0.45, cz, self)) return true;
        if (clear(eye, cx + sx, cy, cz + sz, self)) return true;
        return clear(eye, cx - sx, cy, cz - sz, self);
    }

    private static boolean clear(Vec3 eye, double tx, double ty, double tz, BlockPos self) {
        MovingObjectPosition hit = mc.theWorld.rayTraceBlocks(eye, new Vec3(tx, ty, tz), false, true, false);
        if (hit == null) return true;
        BlockPos bp = hit.getBlockPos();
        if (bp == null) return true;
        if (self != null && bp.equals(self)) return true;
        Block b = mc.theWorld.getBlockState(bp).getBlock();
        return !b.isOpaqueCube(); // glass, leaves, etc: assume we can see through
    }
}
