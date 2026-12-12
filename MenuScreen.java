package com.vynx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** The Vynx Client menu (Right Shift or /vynx). */
public class MenuScreen extends GuiScreen {
    private static final int HEADER = 28;
    private static final int FOOTER = 16;
    private static final int ROW = 0x40182A58;
    private static final int ROW_HOVER = 0x60243C80;
    private static final int TXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8FA3CC;

    private static int lastTab = 0;

    // ------------------------------------------------------------------ rows

    private abstract static class Row {
        float x, y, w;
        int h = 24;
        boolean draggable = false;

        void prepare() {
        }

        abstract void draw(MenuScreen m, int mx, int my);

        void click(int mx, int my) {
        }

        void drag(int mx) {
        }

        void release() {
        }

        boolean hit(int mx, int my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h - 3;
        }
    }

    private static class HeaderRow extends Row {
        final String text;

        HeaderRow(String t) {
            text = t;
            h = 20;
        }

        @Override
        void draw(MenuScreen m, int mx, int my) {
            Ui.text(text.toUpperCase(Locale.ROOT), x + 3, y + 8, Ui.accent(), false);
            Ui.rrect(x + 3 + Ui.width(text) + 8, y + 12, Math.max(0, w - Ui.width(text) - 14), 1, 0, 0x22FFFFFF);
        }
    }

    private static class InfoRow extends Row {
        final String text;
        List<String> lines = new ArrayList<String>();

        InfoRow(String t) {
            text = t;
        }

        @Override
        void prepare() {
            lines = Minecraft.getMinecraft().fontRendererObj.listFormattedStringToWidth(text, Math.max(40, (int) w - 12));
            h = lines.size() * 10 + 8;
        }

        @Override
        void draw(MenuScreen m, int mx, int my) {
            for (int i = 0; i < lines.size(); i++) {
                Ui.text(lines.get(i), x + 6, y + 2 + i * 10, MUTED, false);
            }
        }
    }

    private static class ToggleRow extends Row {
        final String label;
        final BooleanSupplier get;
        final Consumer<Boolean> set;
        float anim = -1f;

        ToggleRow(String l, BooleanSupplier g, Consumer<Boolean> s) {
            label = l;
            get = g;
            set = s;
        }

        @Override
        void draw(MenuScreen m, int mx, int my) {
            boolean on = get.getAsBoolean();
            if (anim < 0f) anim = on ? 1f : 0f;
            anim += ((on ? 1f : 0f) - anim) * 0.3f;
            Ui.rrect(x, y, w, h - 3, 5, m.hover(this, mx, my) ? ROW_HOVER : ROW);
            Ui.text(label, x + 8, y + (h - 3 - 8) / 2f, TXT, false);
            float sw = 26, sh = 12;
            float sx = x + w - sw - 8, sy = y + (h - 3 - sh) / 2f;
            Ui.rrect(sx, sy, sw, sh, 6, Ui.lerp(0xFF2E3A5E, Ui.accent(), anim));
            Ui.rrect(sx + 1.5f + anim * (sw - sh), sy + 1.5f, sh - 3, sh - 3, (sh - 3) / 2f, 0xFFFFFFFF);
        }

        @Override
        void click(int mx, int my) {
            set.accept(!get.getAsBoolean());
        }
    }

    private static class SliderRow extends Row {
        final String label, fmt;
        final DoubleSupplier get;
        final DoubleConsumer set;
        final double min, max, step;
        float tx;
        final float tw = 96;

        SliderRow(String l, double min, double max, double step, String fmt, DoubleSupplier g, DoubleConsumer s) {
            label = l;
            this.min = min;
            this.max = max;
            this.step = step;
            this.fmt = fmt;
            get = g;
            set = s;
            draggable = true;
        }

        @Override
        void draw(MenuScreen m, int mx, int my) {
            Ui.rrect(x, y, w, h - 3, 5, m.hover(this, mx, my) ? ROW_HOVER : ROW);
            Ui.text(label, x + 8, y + (h - 3 - 8) / 2f, TXT, false);
            tx = x + w - tw - 12;
            float cy = y + (h - 3) / 2f;
            double v = get.getAsDouble();
            float t = (float) Math.max(0, Math.min(1, (v - min) / (max - min)));
            Ui.rrect(tx, cy - 2, tw, 4, 2, 0xFF2A3558);
            Ui.rrect(tx, cy - 2, Math.max(4, tw * t), 4, 2, Ui.accent());
            Ui.circle(tx + tw * t - 4, cy - 4, 8, 0xFFFFFFFF);
            String val = String.format(Locale.US, fmt, v);
            Ui.text(val, tx - 8 - Ui.width(val), y + (h - 3 - 8) / 2f, Ui.accent(), false);
        }

        private void setFromMouse(int mx) {
            double t = Math.max(0, Math.min(1, (mx - tx) / tw));
            double v = min + t * (max - min);
            v = Math.round(v / step) * step;
            v = Math.max(min, Math.min(max, v));
            set.accept(v);
        }

        @Override
        void click(int mx, int my) {
            setFromMouse(mx);
        }

        @Override
        void drag(int mx) {
            setFromMouse(mx);
        }
    }

    private static class CycleRow extends Row {
        final String label;
        final String[] options;
        final IntSupplier get;
        final IntConsumer set;

        CycleRow(String l, String[] o, IntSupplier g, IntConsumer s) {
            label = l;
            options = o;
            get = g;
            set = s;
        }

        @Override
        void draw(MenuScreen m, int mx, int my) {
            Ui.rrect(x, y, w, h - 3, 5, m.hover(this, mx, my) ? ROW_HOVER : ROW);
            Ui.text(label, x + 8, y + (h - 3 - 8) / 2f, TXT, false);
            String val = options[Math.abs(get.getAsInt()) % options.length];
            float bw = Ui.width(val) + 14;
            Ui.rrect(x + w - bw - 6, y + 3, bw, h - 9, 4, Ui.alpha(Ui.accent(), 70));
            Ui.textCentered(val, x + w - bw / 2f - 6, y + (h - 3 - 8) / 2f, TXT, false);
        }

        @Override
        void click(int mx, int my) {
            set.accept((get.getAsInt() + 1) % options.length);
        }
    }

    private static class ButtonRow extends Row {
        final String label;
        final Runnable action;

        ButtonRow(String l, Runnable a) {
            label = l;
            action = a;
        }

        @Override
        void draw(MenuScreen m, int mx, int my) {
            boolean hov = m.hover(this, mx, my);
            Ui.rrect(x, y, w, h - 3, 5, Ui.alpha(Ui.accent(), hov ? 120 : 80));
            Ui.textCentered(label, x + w / 2f, y + (h - 3 - 8) / 2f, TXT, false);
        }

        @Override
        void click(int mx, int my) {
            action.run();
        }
    }

    // ------------------------------------------------------------------ state

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<String> tabNames = new ArrayList<String>();
    private final List<List<Row>> tabs = new ArrayList<List<Row>>();
    private int tab;
    private float scroll, targetScroll;
    private long openTime;
    private int px, py, pw, ph, sidebarW, cx, cy, cw, ch;
    private Row dragging;
    private boolean dragScroll;
    private int lastDragY;
    private final float[] starX = new float[220], starY = new float[220], starP = new float[220];

    public MenuScreen() {
        build();
        tab = Math.min(lastTab, tabs.size() - 1);
    }

    private Minecraft m() {
        return mc;
    }

    private boolean hover(Row r, int mx, int my) {
        return dragging == null && inContent(mx, my) && r.hit(mx, my);
    }

    private boolean inContent(int mx, int my) {
        return mx >= cx && mx <= cx + cw && my >= cy && my <= cy + ch;
    }

    // ------------------------------------------------------------------ building tabs

    private ToggleRow toggle(String l, BooleanSupplier g, Consumer<Boolean> s) {
        return new ToggleRow(l, g, s);
    }

    private void build() {
        // ---- HUD ----
        List<Row> hud = new ArrayList<Row>();
        hud.add(new HeaderRow("Overlay"));
        hud.add(toggle("HUD", () -> Settings.hudEnabled, v -> Settings.hudEnabled = v));
        hud.add(toggle("FPS", () -> Settings.showFps, v -> Settings.showFps = v));
        hud.add(toggle("CPS", () -> Settings.showCps, v -> Settings.showCps = v));
        hud.add(toggle("Coordinates", () -> Settings.showCoords, v -> Settings.showCoords = v));
        hud.add(toggle("Ping", () -> Settings.showPing, v -> Settings.showPing = v));
        hud.add(toggle("Culling status", () -> Settings.showCulled, v -> Settings.showCulled = v));
        hud.add(new CycleRow("Position", new String[]{"Top Left", "Top Right", "Bottom Left", "Bottom Right"},
                () -> Settings.hudCorner, v -> Settings.hudCorner = v));
        hud.add(new SliderRow("Scale", 0.6, 1.6, 0.05, "%.2f", () -> Settings.hudScale, v -> Settings.hudScale = (float) v));
        hud.add(new SliderRow("Background", 0.0, 0.8, 0.05, "%.2f", () -> Settings.hudOpacity, v -> Settings.hudOpacity = (float) v));
        hud.add(new HeaderRow("Combat"));
        hud.add(toggle("Combo counter", () -> Settings.comboCounter, v -> Settings.comboCounter = v));
        hud.add(toggle("Reach display", () -> Settings.reachDisplay, v -> Settings.reachDisplay = v));
        hud.add(new HeaderRow("Look"));
        hud.add(new CycleRow("Accent color", Ui.ACCENT_NAMES, () -> Settings.accent, v -> Settings.accent = v));
        addTab("HUD", hud);

        // ---- Keystrokes ----
        List<Row> keys = new ArrayList<Row>();
        keys.add(new HeaderRow("Keystrokes"));
        keys.add(toggle("Keystrokes", () -> Settings.keystrokes, v -> Settings.keystrokes = v));
        keys.add(toggle("Mouse buttons", () -> Settings.ksMouse, v -> Settings.ksMouse = v));
        keys.add(toggle("CPS on mouse keys", () -> Settings.ksCps, v -> Settings.ksCps = v));
        keys.add(toggle("Space bar", () -> Settings.ksSpace, v -> Settings.ksSpace = v));
        keys.add(new CycleRow("Side", new String[]{"Left", "Right"}, () -> Settings.ksSide, v -> Settings.ksSide = v));
        keys.add(new SliderRow("Scale", 0.6, 1.6, 0.05, "%.2f", () -> Settings.ksScale, v -> Settings.ksScale = (float) v));
        addTab("Keys", keys);

        // ---- Visual ----
        List<Row> vis = new ArrayList<Row>();
        vis.add(new HeaderRow("Lighting"));
        vis.add(toggle("Fullbright", () -> Settings.fullbright, v -> Settings.fullbright = v));
        vis.add(new HeaderRow("Zoom"));
        vis.add(toggle("Zoom", () -> Settings.zoomEnabled, v -> Settings.zoomEnabled = v));
        vis.add(new SliderRow("Zoom amount", 1.5, 10, 0.5, "%.1fx", () -> Settings.zoomFactor, v -> Settings.zoomFactor = (float) v));
        vis.add(toggle("Smooth zoom", () -> Settings.smoothZoom, v -> Settings.smoothZoom = v));
        vis.add(toggle("Scroll to zoom", () -> Settings.zoomScroll, v -> Settings.zoomScroll = v));
        vis.add(toggle("Cinematic camera", () -> Settings.zoomCinematic, v -> Settings.zoomCinematic = v));
        vis.add(new HeaderRow("Movement"));
        vis.add(toggle("Toggle sprint", () -> Settings.toggleSprint, v -> Settings.toggleSprint = v));
        vis.add(new HeaderRow("Menu"));
        vis.add(toggle("Starfield", () -> Settings.menuStars, v -> Settings.menuStars = v));
        vis.add(new InfoRow("Zoom: hold C   Fullbright: B   Menu: Right Shift or type /vynx"));
        addTab("Visual", vis);

        // ---- Performance ----
        List<Row> perf = new ArrayList<Row>();
        perf.add(new HeaderRow("Culling type"));
        perf.add(new CycleRow("Mode", new String[]{"Depth", "Smart"}, () -> Settings.cullMode, v -> {
            Settings.cullMode = v;
            ChunkCulling.reset();
            if (mc.renderGlobal != null) mc.renderGlobal.setDisplayListEntitiesDirty();
        }));
        perf.add(new InfoRow("Depth: skips chunks buried far underground and far-away mobs. Smart: the same (slightly tighter), plus hides mobs, armor stands, signs and chests you can't see."));
        perf.add(new HeaderRow("Chunk Culling"));
        perf.add(toggle("Chunk Culling", () -> Settings.chunkCulling, v -> {
            Settings.chunkCulling = v;
            ChunkCulling.reset();
            if (mc.renderGlobal != null) mc.renderGlobal.setDisplayListEntitiesDirty();
        }));
        perf.add(new SliderRow("Cull depth", 16, 64, 4, "%.0f", () -> Settings.cullDepth, v -> Settings.cullDepth = (int) v));
        perf.add(new InfoRow("Lower depth = faster, higher = safer."));
        perf.add(new HeaderRow("Smart culling"));
        perf.add(toggle("Mobs behind walls", () -> Settings.smartMobs, v -> Settings.smartMobs = v));
        perf.add(toggle("Armor stands", () -> Settings.cullArmorStands, v -> Settings.cullArmorStands = v));
        perf.add(toggle("Signs", () -> Settings.cullSigns, v -> Settings.cullSigns = v));
        perf.add(toggle("Chests", () -> Settings.cullChests, v -> Settings.cullChests = v));
        perf.add(new SliderRow("Hide beyond", 8, 64, 4, "%.0f", () -> Settings.smartDistance, v -> Settings.smartDistance = (int) v));
        perf.add(new InfoRow("Smart options only work when Mode is Smart. Armor stands, signs and chests are also hidden past the distance above."));
        perf.add(new HeaderRow("Entities"));
        perf.add(toggle("Entity culling", () -> Settings.entityCulling, v -> Settings.entityCulling = v));
        perf.add(new SliderRow("Max distance", 16, 128, 8, "%.0f", () -> Settings.entityCullDistance, v -> Settings.entityCullDistance = (int) v));
        perf.add(new HeaderRow("Presets"));
        perf.add(new ButtonRow("Low-end preset", () -> preset(0)));
        perf.add(new ButtonRow("Balanced preset", () -> preset(1)));
        perf.add(new ButtonRow("Quality preset", () -> preset(2)));
        perf.add(new InfoRow("Want even more FPS? Add OptiFine alongside Vynx Client."));
        addTab("Perf", perf);

        // ---- Owner ----
        if (Settings.isOwner()) {
            List<Row> own = new ArrayList<Row>();
            own.add(new HeaderRow("Owner panel"));
            own.add(new InfoRow("Signed in as " + Settings.OWNER + " - owner tools unlocked."));
            own.add(new HeaderRow("HUD style"));
            own.add(toggle("Text shadow", () -> Settings.hudShadow, v -> Settings.hudShadow = v));
            own.add(toggle("Accent bar", () -> Settings.hudAccentBar, v -> Settings.hudAccentBar = v));
            own.add(toggle("Color-coded FPS", () -> Settings.fpsColors, v -> Settings.fpsColors = v));
            own.add(new CycleRow("Text color", new String[]{"White", "Accent"}, () -> Settings.hudTextMode, v -> Settings.hudTextMode = v));
            own.add(new SliderRow("Corner radius", 0, 8, 1, "%.0f", () -> Settings.hudRadius, v -> Settings.hudRadius = (int) v));
            own.add(toggle("Chunk render info", () -> Settings.showRenderInfo, v -> Settings.showRenderInfo = v));
            own.add(new HeaderRow("Tuning"));
            own.add(new SliderRow("Zoom smoothing", 0.1, 1.0, 0.05, "%.2f", () -> Settings.zoomSpeed, v -> Settings.zoomSpeed = (float) v));
            own.add(new SliderRow("Fullbright level", 1, 15, 1, "%.0f", () -> Settings.fullbrightGamma, v -> Settings.fullbrightGamma = (float) v));
            own.add(new SliderRow("Star density", 20, 200, 10, "%.0f", () -> Settings.starDensity, v -> Settings.starDensity = (int) v));
            own.add(new SliderRow("Max FPS", 30, 260, 10, "%.0f", () -> mc.gameSettings.limitFramerate,
                    v -> mc.gameSettings.setOptionFloatValue(GameSettings.Options.FRAMERATE_LIMIT, (float) v)));
            own.add(new HeaderRow("Tools"));
            own.add(new ButtonRow("Reload renderers", () -> {
                if (mc.renderGlobal != null) mc.renderGlobal.loadRenderers();
            }));
            own.add(new ButtonRow("Reset all Vynx settings", () -> {
                Settings.resetDefaults();
                ChunkCulling.reset();
                Settings.save();
            }));
            addTab("Owner", own);
        }
    }

    private void addTab(String name, List<Row> rows) {
        tabNames.add(name);
        tabs.add(rows);
    }

    private void preset(int level) {
        GameSettings gs = mc.gameSettings;
        float rd;
        if (level == 0) {
            gs.fancyGraphics = false;
            gs.particleSetting = 2;
            gs.entityShadows = false;
            gs.ambientOcclusion = 0;
            rd = 6f;
        } else if (level == 1) {
            gs.fancyGraphics = false;
            gs.particleSetting = 1;
            gs.entityShadows = false;
            gs.ambientOcclusion = 1;
            rd = 10f;
        } else {
            gs.fancyGraphics = true;
            gs.particleSetting = 0;
            gs.entityShadows = true;
            gs.ambientOcclusion = 2;
            rd = 12f;
        }
        gs.setOptionFloatValue(GameSettings.Options.RENDER_DISTANCE, rd);
        gs.saveOptions();
        if (mc.renderGlobal != null) mc.renderGlobal.loadRenderers();
    }

    // ------------------------------------------------------------------ gui

    @Override
    public void initGui() {
        openTime = System.currentTimeMillis();
        Random rnd = new Random(1337L);
        for (int i = 0; i < starX.length; i++) {
            starX[i] = rnd.nextFloat() * width;
            starY[i] = rnd.nextFloat() * height;
            starP[i] = rnd.nextFloat() * 6.28f;
        }
    }

    private void layout(float offY) {
        pw = Math.min(width - 12, 440);
        ph = Math.min(height - 12, 260);
        px = (width - pw) / 2;
        py = (height - ph) / 2 + (int) offY;
        sidebarW = pw < 330 ? 68 : 86;
        cx = px + sidebarW + 4;
        cy = py + HEADER + 6;
        cw = pw - sidebarW - 12;
        ch = ph - HEADER - FOOTER - 10;
    }

    private int tabY(int i) {
        return py + HEADER + 8 + i * 24;
    }

    private void drawStars(long now) {
        int n = Math.min(starX.length, Settings.starDensity);
        for (int i = 0; i < n; i++) {
            float tw = 0.35f + 0.65f * Math.abs((float) Math.sin(now / 700.0 + starP[i]));
            int a = (int) (200 * tw * Ui.fade);
            if (a < 8) continue;
            int c = (a << 24) | 0xCFE0FF;
            int x = (int) starX[i], y = (int) starY[i];
            int s = (i % 7 == 0) ? 2 : 1;
            Gui.drawRect(x, y, x + s, y + s, c);
        }
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        long now = System.currentTimeMillis();
        float a = Math.min(1f, (now - openTime) / 280f);
        float ease = 1f - (1f - a) * (1f - a) * (1f - a);
        Ui.fade = ease;
        layout((1f - ease) * 16f);

        drawGradientRect(0, 0, width, height, Ui.mulAlpha(0xFF040716, ease), Ui.mulAlpha(0xFF0C1840, ease));
        if (Settings.menuStars) drawStars(now);

        // panel
        Ui.rrect(px - 3, py - 3, pw + 6, ph + 6, 11, 0x33000000);
        Ui.rrect(px - 1, py - 1, pw + 2, ph + 2, 9, Ui.alpha(Ui.accent(), 0x66));
        Ui.rrect(px, py, pw, ph, 8, 0xF00A1126);

        // header
        Ui.text("VYNX", px + 12, py + 9, 0xFFFFFFFF, true);
        int tw = Ui.width("VYNX") + 4;
        Ui.text("CLIENT", px + 12 + tw, py + 9, Ui.accent(), true);
        int vx = px + 12 + tw + Ui.width("CLIENT") + 8;
        Ui.rrect(vx, py + 7, Ui.width("v" + VynxClient.VERSION) + 10, 13, 6, Ui.alpha(Ui.accent(), 70));
        Ui.text("v" + VynxClient.VERSION, vx + 5, py + 10, TXT, false);
        boolean closeHover = mx >= px + pw - 22 && mx <= px + pw - 6 && my >= py + 6 && my <= py + 22;
        Ui.circle(px + pw - 22, py + 6, 16, closeHover ? 0xAAFF5566 : 0x33FFFFFF);
        Ui.textCentered("x", px + pw - 14, py + 10, TXT, false);
        Ui.rrect(px + 10, py + HEADER, pw - 20, 1, 0, 0x22FFFFFF);

        // sidebar
        for (int i = 0; i < tabNames.size(); i++) {
            int ty = tabY(i);
            boolean active = i == tab;
            boolean hov = mx >= px + 6 && mx <= px + sidebarW - 2 && my >= ty && my <= ty + 20;
            if (active) {
                Ui.rrect(px + 6, ty, sidebarW - 8, 20, 5, Ui.alpha(Ui.accent(), 80));
                Ui.rrect(px + 6, ty + 4, 2, 12, 1, Ui.accent());
            } else if (hov) {
                Ui.rrect(px + 6, ty, sidebarW - 8, 20, 5, 0x22FFFFFF);
            }
            Ui.text(tabNames.get(i), px + 14, ty + 6, active ? TXT : MUTED, false);
        }

        // content
        List<Row> rows = tabs.get(tab);
        float total = 0;
        for (Row r : rows) {
            r.w = cw - 8;
            r.prepare();
            total += r.h;
        }
        float maxScroll = Math.max(0, total - ch);
        targetScroll = Math.max(0, Math.min(maxScroll, targetScroll));
        scroll += (targetScroll - scroll) * 0.35f;

        Ui.scissor(cx, cy, cw, ch);
        float yy = cy - scroll;
        for (Row r : rows) {
            r.x = cx;
            r.y = yy;
            if (yy + r.h >= cy && yy <= cy + ch) r.draw(this, mx, my);
            yy += r.h;
        }
        Ui.endScissor();

        if (maxScroll > 0) {
            float th = Math.max(16, ch * (ch / total));
            float ty = cy + (ch - th) * (scroll / maxScroll);
            Ui.rrect(cx + cw - 3, cy, 3, ch, 1, 0x22FFFFFF);
            Ui.rrect(cx + cw - 3, ty, 3, th, 1, Ui.alpha(Ui.accent(), 180));
        }

        // footer
        Ui.rrect(px + 10, py + ph - FOOTER - 1, pw - 20, 1, 0, 0x22FFFFFF);
        Ui.text(VynxClient.CREDIT, px + 12, py + ph - FOOTER + 4, Ui.accent(), false);
        String tip = "Add OptiFine for extra performance";
        String shown = mc.fontRendererObj.trimStringToWidth(tip, pw - Ui.width(VynxClient.CREDIT) - 36);
        Ui.text(shown, px + pw - 12 - Ui.width(shown), py + ph - FOOTER + 4, MUTED, false);

        Ui.fade = 1f;
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @Override
    protected void mouseClicked(int mx, int my, int btn) throws IOException {
        if (btn != 0) return;
        // close button
        if (mx >= px + pw - 22 && mx <= px + pw - 6 && my >= py + 6 && my <= py + 22) {
            mc.displayGuiScreen(null);
            return;
        }
        // tabs
        for (int i = 0; i < tabNames.size(); i++) {
            int ty = tabY(i);
            if (mx >= px + 6 && mx <= px + sidebarW - 2 && my >= ty && my <= ty + 20) {
                tab = i;
                lastTab = i;
                scroll = 0;
                targetScroll = 0;
                return;
            }
        }
        // rows
        if (inContent(mx, my)) {
            for (Row r : tabs.get(tab)) {
                if (r.hit(mx, my)) {
                    r.click(mx, my);
                    if (r.draggable) dragging = r;
                    return;
                }
            }
            dragScroll = true;
            lastDragY = my;
        }
    }

    @Override
    protected void mouseClickMove(int mx, int my, int btn, long time) {
        if (dragging != null) {
            dragging.drag(mx);
        } else if (dragScroll) {
            targetScroll -= (my - lastDragY);
            scroll = targetScroll;
            lastDragY = my;
        }
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        if (dragging != null) {
            dragging.release();
            dragging = null;
        }
        dragScroll = false;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) targetScroll -= Integer.signum(d) * 30;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == VynxClient.keyMenu.getKeyCode()) {
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(c, key);
    }

    @Override
    public void onGuiClosed() {
        Settings.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
