package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Small drawing toolkit used by the menu and HUD. */
public class Ui {
    public static final int[] ACCENTS = {
            0xFF4C8DFF, // Space Blue
            0xFF37D5FF, // Cyan
            0xFFB388FF, // Nebula
            0xFFFFFFFF, // White
            0xFF4CE0A0, // Aurora
            0xFFFF6B9A  // Rose
    };
    public static final String[] ACCENT_NAMES = {"Space Blue", "Cyan", "Nebula", "White", "Aurora", "Rose"};

    /** Global alpha multiplier (used for the menu fade-in). */
    public static float fade = 1f;

    private static Minecraft mc() {
        return Minecraft.getMinecraft();
    }

    public static int accent() {
        return ACCENTS[Math.abs(Settings.accent) % ACCENTS.length];
    }

    public static int alpha(int c, int a) {
        return (c & 0xFFFFFF) | (Math.max(0, Math.min(255, a)) << 24);
    }

    public static int mulAlpha(int c, float m) {
        int a = (int) (((c >>> 24) & 255) * Math.max(0f, Math.min(1f, m)));
        return (c & 0xFFFFFF) | (a << 24);
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c1 >>> 24) & 255) + (((c2 >>> 24) & 255) - ((c1 >>> 24) & 255)) * t);
        int r = (int) (((c1 >> 16) & 255) + (((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t);
        int g = (int) (((c1 >> 8) & 255) + (((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t);
        int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Filled rounded rectangle (r = corner radius). */
    public static void rrect(float x, float y, float w, float h, float r, int color) {
        color = mulAlpha(color, fade);
        float a = ((color >>> 24) & 255) / 255f;
        if (a <= 0f || w <= 0f || h <= 0f) return;
        r = Math.max(0f, Math.min(r, Math.min(w, h) / 2f));
        int seg = r < 0.5f ? 0 : 6;

        // perimeter points, built clockwise then emitted in reverse (counter-clockwise like vanilla quads)
        float[][] corners = {
                {x + w - r, y + r, 270f},
                {x + w - r, y + h - r, 0f},
                {x + r, y + h - r, 90f},
                {x + r, y + r, 180f}
        };
        int n = 4 * (seg + 1);
        float[] px = new float[n];
        float[] py = new float[n];
        int idx = 0;
        for (float[] c : corners) {
            for (int k = 0; k <= seg; k++) {
                double ang = Math.toRadians(c[2] + (seg == 0 ? 0.0 : 90.0 * k / seg));
                px[idx] = (float) (c[0] + Math.cos(ang) * r);
                py[idx] = (float) (c[1] + Math.sin(ang) * r);
                idx++;
            }
        }

        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, a);

        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);
        wr.pos(x + w / 2f, y + h / 2f, 0.0).endVertex();
        for (int i = n - 1; i >= 0; i--) {
            wr.pos(px[i], py[i], 0.0).endVertex();
        }
        wr.pos(px[n - 1], py[n - 1], 0.0).endVertex();
        Tessellator.getInstance().draw();

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public static void circle(float x, float y, float d, int color) {
        rrect(x, y, d, d, d / 2f, color);
    }

    public static void text(String s, float x, float y, int color, boolean shadow) {
        color = mulAlpha(color, fade);
        if (((color >>> 24) & 255) < 8) return; // vanilla font renderer treats tiny alpha as opaque
        mc().fontRendererObj.drawString(s, x, y, color, shadow);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public static void textCentered(String s, float cx, float y, int color, boolean shadow) {
        text(s, cx - width(s) / 2f, y, color, shadow);
    }

    public static int width(String s) {
        return mc().fontRendererObj.getStringWidth(s);
    }

    /** Clip drawing to a rectangle given in scaled GUI coordinates. */
    public static void scissor(int x, int y, int w, int h) {
        ScaledResolution sr = new ScaledResolution(mc());
        int f = sr.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(Math.max(0, x * f), Math.max(0, mc().displayHeight - (y + h) * f), Math.max(0, w * f), Math.max(0, h * f));
    }

    public static void endScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
