package de.hugoutils.hud;

/**
 * One line of a HUD window.
 *
 * @param labelColor ARGB, 0 = the window's text color
 * @param bar        fill level 0..1, negative = no bar
 * @param barColor   ARGB color of the bar
 */
public record HudRow(String label, String value, int labelColor, float bar, int barColor) {
    public static HudRow of(String label, String value) {
        return new HudRow(label, value, 0, -1, 0);
    }

    public static HudRow bar(String label, String value, float fill, int barColor) {
        return new HudRow(label, value, 0, fill, barColor);
    }

    public static HudRow colored(String label, int color) {
        return new HudRow(label, "", color, -1, 0);
    }
}
