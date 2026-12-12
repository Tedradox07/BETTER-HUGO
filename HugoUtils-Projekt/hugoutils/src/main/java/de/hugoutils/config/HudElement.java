package de.hugoutils.config;

/** Every movable HUD window. Each one has its own position, scale and five colors. */
public enum HudElement {
    COOLDOWNS("cooldowns", 0.01, 0.35, 0xFF55FFFF),
    EFFECTS("effects", 0.01, 0.58, 0xFFFF55FF),
    SHOPPING("shopping", 0.76, 0.20, 0xFFFFAA00),
    FARM("farm", 0.76, 0.03, 0xFF55FF55),
    DURABILITY("durability", 0.38, 0.64, 0xFFFF5555),
    CLICK_WARNING("click_warning", 0.34, 0.12, 0xFFFFFF55);

    public final String key;
    private final double defaultX;
    private final double defaultY;
    private final int defaultPrimary;

    HudElement(String key, double defaultX, double defaultY, int defaultPrimary) {
        this.key = key;
        this.defaultX = defaultX;
        this.defaultY = defaultY;
        this.defaultPrimary = defaultPrimary;
    }

    public String translationKey() {
        return "hugoutils.hud." + key;
    }

    public HudStyle defaultStyle() {
        HudStyle style = new HudStyle();
        style.x = defaultX;
        style.y = defaultY;
        style.primary = defaultPrimary;
        return style;
    }
}
