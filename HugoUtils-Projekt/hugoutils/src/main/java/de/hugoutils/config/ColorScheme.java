package de.hugoutils.config;

/** Twelve ready-made color schemes. Applying one overwrites all HUD and tooltip colors. */
public final class ColorScheme {
    public static final int COUNT = 12;

    private record Scheme(int primary, int secondary, int text, int bg, int border,
                          int a0, int a1, int a2, int a3) {
    }

    // Index 0 is "Standard" and restores the built-in defaults.
    private static final Scheme[] SCHEMES = {
            null,
            new Scheme(0xFF7AA2F7, 0xFF9AA5CE, 0xFFC0CAF5, 0xD0141620, 0xFF3B4261, 0xFF7DCFFF, 0xFFE0AF68, 0xFFBB9AF7, 0xFF9ECE6A),
            new Scheme(0xFF4DD0E1, 0xFF80DEEA, 0xFFE0F7FA, 0xC0062A3A, 0xFF0E5A7A, 0xFF26C6DA, 0xFFFFD54F, 0xFF7E57C2, 0xFF4DB6AC),
            new Scheme(0xFF8BC34A, 0xFFA5D6A7, 0xFFE8F5E9, 0xC0102416, 0xFF2E5B33, 0xFF66BB6A, 0xFFFFCA28, 0xFFAB47BC, 0xFF8D6E63),
            new Scheme(0xFFFF8A50, 0xFFFFB74D, 0xFFFFF3E0, 0xC02A1424, 0xFF7A3B3B, 0xFFFF7043, 0xFFFFCA28, 0xFFEC407A, 0xFFBA68C8),
            new Scheme(0xFFFF5722, 0xFFFF8A65, 0xFFFBE9E7, 0xD01A0A08, 0xFF8E2A12, 0xFFFF3D00, 0xFFFFAB00, 0xFFD500F9, 0xFF8D6E63),
            new Scheme(0xFFB388FF, 0xFFD1C4E9, 0xFFF3E5F5, 0xC01E1230, 0xFF5E35B1, 0xFFB388FF, 0xFFFFD740, 0xFFFF80AB, 0xFF80D8FF),
            new Scheme(0xFFF48FB1, 0xFFF8BBD0, 0xFFFFF0F5, 0xB02A1822, 0xFF8E4A62, 0xFFF06292, 0xFFFFE082, 0xFFCE93D8, 0xFFA5D6A7),
            new Scheme(0xFFFFFFFF, 0xFFBDBDBD, 0xFFEEEEEE, 0xB0000000, 0xFF666666, 0xFFFFFFFF, 0xFFD0D0D0, 0xFFA0A0A0, 0xFF707070),
            new Scheme(0xFFFFFF00, 0xFF00FFFF, 0xFFFFFFFF, 0xFF000000, 0xFFFFFFFF, 0xFF00FF00, 0xFFFFFF00, 0xFFFF00FF, 0xFF00FFFF),
            new Scheme(0xFF39FF14, 0xFFFF10F0, 0xFFFFFFFF, 0xD00A0A14, 0xFF39FF14, 0xFF00F0FF, 0xFFFFF000, 0xFFFF10F0, 0xFFFF6A00),
            new Scheme(0xFFB3E5FC, 0xFF81D4FA, 0xFFFFFFFF, 0xA0102A3C, 0xFF90CAF9, 0xFF80DEEA, 0xFFFFF59D, 0xFFB39DDB, 0xFFE1F5FE),
    };

    private ColorScheme() {
    }

    public static String translationKey(int index) {
        return "hugoutils.scheme." + index;
    }

    /** Main accent color, used for swatches and the panel itself. */
    public static int primary(int index) {
        return index == 0 ? 0xFF55FFFF : SCHEMES[index].primary;
    }

    public static int background(int index) {
        return index == 0 ? 0xD0101018 : SCHEMES[index].bg;
    }

    public static int border(int index) {
        return index == 0 ? 0xFF3A3A4A : SCHEMES[index].border;
    }

    public static int text(int index) {
        return index == 0 ? 0xFFFFFFFF : SCHEMES[index].text;
    }

    public static void apply(int index) {
        ModConfig c = ModConfig.get();
        ModConfig d = new ModConfig();
        c.scheme = index;

        if (index == 0) {
            for (HudElement element : HudElement.values()) {
                HudStyle style = c.style(element);
                HudStyle def = element.defaultStyle();
                style.primary = def.primary;
                style.secondary = def.secondary;
                style.text = def.text;
                style.background = def.background;
                style.border = def.border;
            }
            c.unitPriceColor = d.unitPriceColor;
            c.shulkerHeaderColor = d.shulkerHeaderColor;
            c.shulkerTextColor = d.shulkerTextColor;
            c.durabilityWarningColor = d.durabilityWarningColor;
            c.pearlColor = d.pearlColor;
            c.appleColor = d.appleColor;
            c.enchantedAppleColor = d.enchantedAppleColor;
            c.shieldColor = d.shieldColor;
            c.strengthColor = d.strengthColor;
            c.speedColor = d.speedColor;
            c.fireResistanceColor = d.fireResistanceColor;
            c.searchColor = d.searchColor;
            ModConfig.save();
            return;
        }

        Scheme s = SCHEMES[index];
        for (HudElement element : HudElement.values()) {
            HudStyle style = c.style(element);
            style.primary = s.primary;
            style.secondary = s.secondary;
            style.text = s.text;
            style.background = s.bg;
            style.border = s.border;
        }
        c.unitPriceColor = s.a3;
        c.shulkerHeaderColor = s.primary;
        c.shulkerTextColor = s.secondary;
        c.durabilityWarningColor = 0xFFFF5555;
        c.pearlColor = s.a0;
        c.appleColor = s.a1;
        c.enchantedAppleColor = s.a2;
        c.shieldColor = s.a3;
        c.strengthColor = s.a2;
        c.speedColor = s.a0;
        c.fireResistanceColor = s.a1;
        c.searchColor = s.a0;
        ModConfig.save();
    }
}
