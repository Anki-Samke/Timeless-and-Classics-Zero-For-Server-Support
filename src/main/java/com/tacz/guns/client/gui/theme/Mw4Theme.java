package com.tacz.guns.client.gui.theme;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Locale;

/**
 * COB-NEXT / MW4 visual language for TACZ GUIs.
 * Classic Modern Warfare: near-black hard-edged panels, olive-lime accent,
 * off-white stencil-like type, 1px rules and side-bar navigation.
 * Pure rendering helpers - no game state, no behaviour changes.
 */
public final class Mw4Theme {
    private Mw4Theme() {
    }

    public static final int BG = 0xE30B0D0C;
    public static final int PANEL = 0xF1121615;
    public static final int PANEL_RAISED = 0xF11D2321;
    public static final int PANEL_SOFT = 0xA8121615;
    public static final int ACCENT = 0xFFC9D64A;
    public static final int ACCENT_DIM = 0xFF828E33;
    public static final int ACCENT_FADE = 0x30C9D64A;
    public static final int TEXT = 0xFFE9EDE2;
    public static final int TEXT_DIM = 0xFF9AA396;
    public static final int TEXT_FAINT = 0xFF626B60;
    public static final int LINE = 0xFF394138;
    public static final int LINE_LIGHT = 0xFF6E7867;
    public static final int TRACK = 0xFF242A25;
    public static final int POSITIVE = 0xFF9FCB4A;
    public static final int NEGATIVE = 0xFFD9534F;
    public static final int WARN = 0xFFE0553B;
    public static final int BAR_BASE = 0xFFD7DECB;

    public static void rect(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        g.fill(x, y, x + w, y + h, color);
    }

    public static void hLine(GuiGraphics g, int x, int y, int w, int color) {
        rect(g, x, y, w, 1, color);
    }

    public static void vLine(GuiGraphics g, int x, int y, int h, int color) {
        rect(g, x, y, 1, h, color);
    }

    /** Hard-edged panel with a 1px frame and a short olive header tick. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        rect(g, x, y, w, h, PANEL);
        hLine(g, x, y, w, LINE);
        hLine(g, x, y + h - 1, w, LINE);
        vLine(g, x, y, h, LINE);
        vLine(g, x + w - 1, y, h, LINE);
        hLine(g, x + 1, y + 1, Math.min(26, w - 2), ACCENT);
    }

    /** Top title bar: olive tab, uppercase title, thin rule, right aligned meta. */
    public static void titleBar(GuiGraphics g, Font font, int x, int y, int w, String title, String sub) {
        rect(g, x, y, w, 24, BG);
        hLine(g, x, y + 23, w, LINE);
        rect(g, x, y, 4, 24, ACCENT);
        g.drawString(font, title, x + 12, y + 4, TEXT, false);
        if (sub != null && !sub.isEmpty()) {
            g.drawString(font, sub, x + w - font.width(sub) - 10, y + 8, TEXT_DIM, false);
        }
        int used = font.width(title) + 24 + (sub == null ? 0 : font.width(sub) + 24);
        hLine(g, x + font.width(title) + 22, y + 11, Math.max(0, w - used), LINE);
    }

    public static void sectionLabel(GuiGraphics g, Font font, int x, int y, String text) {
        g.drawString(font, text, x, y, ACCENT, false);
    }

    /** Bottom status strip with key hints. */
    public static void statusBar(GuiGraphics g, Font font, int x, int y, int w, String left, String right) {
        rect(g, x, y, w, 20, BG);
        hLine(g, x, y, w, ACCENT_DIM);
        g.drawString(font, left, x + 10, y + 6, TEXT_DIM, false);
        if (right != null && !right.isEmpty()) {
            g.drawString(font, right, x + w - font.width(right) - 10, y + 6, TEXT_DIM, false);
        }
    }

    /** MW4 attachment slot: dark well, hard 1px frame, olive when active. */
    public static void slotFrame(GuiGraphics g, int x, int y, int size, boolean active, boolean enabled) {
        rect(g, x, y, size, size, enabled ? 0xF01A1F1D : 0xF0101211);
        int frame = active ? ACCENT : (enabled ? LINE_LIGHT : LINE);
        hLine(g, x, y, size, frame);
        hLine(g, x, y + size - 1, size, frame);
        vLine(g, x, y, size, frame);
        vLine(g, x + size - 1, y, size, frame);
        if (active) {
            rect(g, x - 2, y + 2, 2, size - 4, ACCENT);
        }
    }

    /** Horizontal stat bar with label, track, fill and value. */
    public static void statBar(GuiGraphics g, Font font, int x, int y, int w, String label,
                               double percent, int color, String value) {
        g.drawString(font, label, x, y, TEXT_DIM, false);
        int barX = x + 84;
        int barW = Math.max(1, w - 84 - 40);
        int barY = y + 2;
        rect(g, barX, barY, barW, 4, TRACK);
        int fill = (int) Math.round(barW * Math.max(0, Math.min(1, percent)));
        rect(g, barX, barY, fill, 4, color);
        if (value != null && !value.isEmpty()) {
            g.drawString(font, value, barX + barW + 6, y, TEXT, false);
        }
    }

    /** Full-screen frame used by the container/progress screens. */
    public static void screenFrame(GuiGraphics g, Font font, int width, int height, String title) {
        titleBar(g, font, 0, 0, width, title, "TACZ // COB-NEXT");
        statusBar(g, font, 0, height - 20, width, "ESC  CLOSE", "MW4 UI PACK");
        vLine(g, 0, 24, Math.max(0, height - 44), ACCENT_DIM);
        vLine(g, width - 1, 24, Math.max(0, height - 44), LINE);
    }

    public static String upper(String s) {
        return s == null ? "" : s.toUpperCase(Locale.ROOT);
    }
}
