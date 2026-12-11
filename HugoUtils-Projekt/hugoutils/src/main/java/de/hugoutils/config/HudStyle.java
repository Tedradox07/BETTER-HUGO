package de.hugoutils.config;

/** Position (fraction of the screen), scale and ARGB colors of one HUD window. */
public class HudStyle {
    public double x;
    public double y;
    public float scale = 1.0f;
    public int primary = 0xFFFFFFFF;
    public int secondary = 0xFFAAAAAA;
    public int text = 0xFFFFFFFF;
    public int background = 0x90101018;
    public int border = 0xFF3A3A4A;
}
