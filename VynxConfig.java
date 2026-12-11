package com.vynx.client;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

public class VynxConfig {
    private static Configuration cfg;

    public static void init(File file) {
        cfg = new Configuration(file);
        load();
    }

    private static boolean b(String key, boolean def) {
        return cfg.get("modules", key, def).getBoolean();
    }

    private static void setB(String key, boolean def, boolean value) {
        cfg.get("modules", key, def).set(value);
    }

    public static void load() {
        if (cfg == null) return;
        cfg.load();
        VynxClient.showFps = b("showFps", true);
        VynxClient.showCps = b("showCps", true);
        VynxClient.showCoords = b("showCoords", true);
        VynxClient.showKeys = b("showKeys", true);
        VynxClient.showCombo = b("showCombo", true);
        VynxClient.showReach = b("showReach", true);
        VynxClient.fullbright = b("fullbright", false);
        VynxClient.zoomEnabled = b("zoomEnabled", true);
        VynxClient.perfMode = b("perfMode", false);
        VynxClient.entityCulling = b("entityCulling", false);

        VynxClient.showTagline = cfg.get("owner", "showTagline", true).getBoolean();
        VynxClient.tagline = cfg.get("owner", "tagline", VynxClient.DEFAULT_TAGLINE).getString();
        int color = cfg.get("owner", "hudColor", 0).getInt();
        VynxClient.hudColorIndex = (color < 0 || color >= VynxClient.HUD_COLORS.length) ? 0 : color;
        VynxClient.comboTimeout = Math.max(0, cfg.get("owner", "comboTimeoutSeconds", 5).getInt());

        if (cfg.hasChanged()) cfg.save();
    }

    public static void save() {
        if (cfg == null) return;
        setB("showFps", true, VynxClient.showFps);
        setB("showCps", true, VynxClient.showCps);
        setB("showCoords", true, VynxClient.showCoords);
        setB("showKeys", true, VynxClient.showKeys);
        setB("showCombo", true, VynxClient.showCombo);
        setB("showReach", true, VynxClient.showReach);
        setB("fullbright", false, VynxClient.fullbright);
        setB("zoomEnabled", true, VynxClient.zoomEnabled);
        setB("perfMode", false, VynxClient.perfMode);
        setB("entityCulling", false, VynxClient.entityCulling);

        cfg.get("owner", "showTagline", true).set(VynxClient.showTagline);
        cfg.get("owner", "tagline", VynxClient.DEFAULT_TAGLINE).set(VynxClient.tagline);
        cfg.get("owner", "hudColor", 0).set(VynxClient.hudColorIndex);
        cfg.get("owner", "comboTimeoutSeconds", 5).set(VynxClient.comboTimeout);
        cfg.save();
    }
}
