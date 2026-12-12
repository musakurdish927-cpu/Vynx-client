package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import java.io.File;

/** All saved options for Vynx Client (stored in config/vynxclient.cfg). */
public class Settings {
    public static final String OWNER = "V_vynx_V";
    private static Configuration cfg;

    // ---- HUD ----
    public static boolean hudEnabled = true, showFps = true, showCps = true, showCoords = true, showPing = true;
    public static boolean showCulled = true, showRenderInfo = false, fpsColors = true;
    public static boolean comboCounter = true, reachDisplay = true;
    public static int hudCorner = 0;               // 0 TL, 1 TR, 2 BL, 3 BR
    public static float hudScale = 1.0f, hudOpacity = 0.45f;
    public static int accent = 0;
    public static boolean hudShadow = true, hudAccentBar = true;
    public static int hudRadius = 4, hudTextMode = 0; // 0 white, 1 accent

    // ---- Keystrokes ----
    public static boolean keystrokes = true, ksMouse = true, ksSpace = true, ksCps = true;
    public static int ksSide = 0;                  // 0 left, 1 right
    public static float ksScale = 1.0f;

    // ---- Visual ----
    public static boolean fullbright = false;
    public static float fullbrightGamma = 12f;
    public static boolean zoomEnabled = true, smoothZoom = true, zoomScroll = true, zoomCinematic = true;
    public static float zoomFactor = 4f, zoomSpeed = 0.35f;
    public static boolean toggleSprint = false;
    public static boolean menuStars = true;
    public static int starDensity = 90;

    // ---- Performance ----
    public static int cullMode = 0;                // 0 = Depth, 1 = Smart
    public static boolean smartMobs = true, cullArmorStands = true, cullSigns = true, cullChests = true;
    public static int smartDistance = 32;
    public static boolean chunkCulling = true;
    public static int cullDepth = 32;
    public static boolean entityCulling = true;
    public static int entityCullDistance = 48;

    public static void init(File file) {
        cfg = new Configuration(file);
        sync(true);
        cfg.save();
    }

    public static void save() {
        if (cfg == null) return;
        sync(false);
        cfg.save();
    }

    public static boolean isOwner() {
        try {
            return OWNER.equalsIgnoreCase(Minecraft.getMinecraft().getSession().getUsername());
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean b(String k, boolean v, boolean load) {
        Property p = cfg.get("vynx", k, v);
        if (load) return p.getBoolean(v);
        p.set(v);
        return v;
    }

    private static int i(String k, int v, boolean load) {
        Property p = cfg.get("vynx", k, v);
        if (load) return p.getInt(v);
        p.set(v);
        return v;
    }

    private static float f(String k, float v, boolean load) {
        Property p = cfg.get("vynx", k, (double) v);
        if (load) return (float) p.getDouble((double) v);
        p.set((double) v);
        return v;
    }

    private static void sync(boolean l) {
        hudEnabled = b("hudEnabled", hudEnabled, l);
        showFps = b("showFps", showFps, l);
        showCps = b("showCps", showCps, l);
        showCoords = b("showCoords", showCoords, l);
        showPing = b("showPing", showPing, l);
        showCulled = b("showCulled", showCulled, l);
        showRenderInfo = b("showRenderInfo", showRenderInfo, l);
        fpsColors = b("fpsColors", fpsColors, l);
        comboCounter = b("comboCounter", comboCounter, l);
        reachDisplay = b("reachDisplay", reachDisplay, l);
        hudCorner = i("hudCorner", hudCorner, l);
        hudScale = f("hudScale", hudScale, l);
        hudOpacity = f("hudOpacity", hudOpacity, l);
        accent = i("accent", accent, l);
        hudShadow = b("hudShadow", hudShadow, l);
        hudAccentBar = b("hudAccentBar", hudAccentBar, l);
        hudRadius = i("hudRadius", hudRadius, l);
        hudTextMode = i("hudTextMode", hudTextMode, l);

        keystrokes = b("keystrokes", keystrokes, l);
        ksMouse = b("ksMouse", ksMouse, l);
        ksSpace = b("ksSpace", ksSpace, l);
        ksCps = b("ksCps", ksCps, l);
        ksSide = i("ksSide", ksSide, l);
        ksScale = f("ksScale", ksScale, l);

        fullbright = b("fullbright", fullbright, l);
        fullbrightGamma = f("fullbrightGamma", fullbrightGamma, l);
        zoomEnabled = b("zoomEnabled", zoomEnabled, l);
        smoothZoom = b("smoothZoom", smoothZoom, l);
        zoomScroll = b("zoomScroll", zoomScroll, l);
        zoomCinematic = b("zoomCinematic", zoomCinematic, l);
        zoomFactor = f("zoomFactor", zoomFactor, l);
        zoomSpeed = f("zoomSpeed", zoomSpeed, l);
        toggleSprint = b("toggleSprint", toggleSprint, l);
        menuStars = b("menuStars", menuStars, l);
        starDensity = i("starDensity", starDensity, l);

        cullMode = i("cullMode", cullMode, l);
        smartMobs = b("smartMobs", smartMobs, l);
        cullArmorStands = b("cullArmorStands", cullArmorStands, l);
        cullSigns = b("cullSigns", cullSigns, l);
        cullChests = b("cullChests", cullChests, l);
        smartDistance = i("smartDistance", smartDistance, l);
        chunkCulling = b("chunkCulling", chunkCulling, l);
        cullDepth = i("cullDepth", cullDepth, l);
        entityCulling = b("entityCulling", entityCulling, l);
        entityCullDistance = i("entityCullDistance", entityCullDistance, l);

        if (l) clamp();
    }

    private static float cl(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int ci(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static void clamp() {
        hudCorner = ci(hudCorner, 0, 3);
        hudScale = cl(hudScale, 0.5f, 2f);
        hudOpacity = cl(hudOpacity, 0f, 0.9f);
        accent = ci(accent, 0, Ui.ACCENTS.length - 1);
        hudRadius = ci(hudRadius, 0, 8);
        hudTextMode = ci(hudTextMode, 0, 1);
        ksSide = ci(ksSide, 0, 1);
        ksScale = cl(ksScale, 0.5f, 2f);
        fullbrightGamma = cl(fullbrightGamma, 1f, 15f);
        zoomFactor = cl(zoomFactor, 1.5f, 10f);
        zoomSpeed = cl(zoomSpeed, 0.1f, 1f);
        starDensity = ci(starDensity, 20, 200);
        cullDepth = ci(cullDepth, 16, 64);
        cullMode = ci(cullMode, 0, 1);
        smartDistance = ci(smartDistance, 8, 64);
        entityCullDistance = ci(entityCullDistance, 16, 128);
    }

    public static void resetDefaults() {
        hudEnabled = true; showFps = true; showCps = true; showCoords = true; showPing = true;
        showCulled = true; showRenderInfo = false; fpsColors = true;
        comboCounter = true; reachDisplay = true;
        hudCorner = 0; hudScale = 1f; hudOpacity = 0.45f; accent = 0;
        hudShadow = true; hudAccentBar = true; hudRadius = 4; hudTextMode = 0;
        keystrokes = true; ksMouse = true; ksSpace = true; ksCps = true; ksSide = 0; ksScale = 1f;
        fullbright = false; fullbrightGamma = 12f;
        zoomEnabled = true; smoothZoom = true; zoomScroll = true; zoomCinematic = true;
        zoomFactor = 4f; zoomSpeed = 0.35f; toggleSprint = false;
        menuStars = true; starDensity = 90;
        cullMode = 0; smartMobs = true; cullArmorStands = true; cullSigns = true; cullChests = true; smartDistance = 32;
        chunkCulling = true; cullDepth = 32; entityCulling = true; entityCullDistance = 48;
    }
}
