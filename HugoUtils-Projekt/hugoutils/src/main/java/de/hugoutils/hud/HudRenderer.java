package de.hugoutils.hud;

import de.hugoutils.Texts;
import de.hugoutils.config.HudElement;
import de.hugoutils.config.HudStyle;
import de.hugoutils.config.ModConfig;
import de.hugoutils.feature.ClickGuard;
import de.hugoutils.feature.CooldownTracker;
import de.hugoutils.feature.DurabilityFeature;
import de.hugoutils.feature.FarmFeature;
import de.hugoutils.feature.ShoppingFeature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

public final class HudRenderer {
    private static final int PADDING = 4;
    private static final int LINE = 11;
    private static final int BAR = 3;
    private static final int MIN_WIDTH = 100;

    /** Screen area covered by a window, in GUI pixels. */
    public record Bounds(int x, int y, int width, int height) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    private HudRenderer() {
    }

    public static void renderHud(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.currentScreen instanceof HudEditorScreen) {
            return;
        }
        for (HudElement element : HudElement.values()) {
            // The click warning belongs on top of the open container and is drawn there.
            if (element == HudElement.CLICK_WARNING) {
                continue;
            }
            List<HudRow> rows = rows(element, tickDelta);
            if (!rows.isEmpty()) {
                draw(context, element, rows);
            }
        }
    }

    private static List<HudRow> rows(HudElement element, float tickDelta) {
        return switch (element) {
            case COOLDOWNS -> CooldownTracker.cooldownRows(tickDelta);
            case EFFECTS -> CooldownTracker.effectRows();
            case SHOPPING -> ShoppingFeature.rows();
            case FARM -> FarmFeature.rows();
            case DURABILITY -> DurabilityFeature.rows();
            case CLICK_WARNING -> ClickGuard.rows();
        };
    }

    /** Example content for the HUD editor. */
    public static List<HudRow> preview(HudElement element) {
        ModConfig c = ModConfig.get();
        return switch (element) {
            case COOLDOWNS -> List.of(
                    HudRow.bar(Texts.itemName("ender_pearl"), "0.8s", 0.8f, c.pearlColor),
                    HudRow.bar(Texts.itemName("golden_apple"), "3.0s", 0.6f, c.appleColor),
                    HudRow.bar(Texts.itemName("enchanted_golden_apple"), "12s", 0.5f, c.enchantedAppleColor),
                    HudRow.bar(Texts.itemName("shield"), "4.2s", 0.4f, c.shieldColor));
            case EFFECTS -> List.of(
                    HudRow.bar(Texts.tr("effect.minecraft.strength") + " II", "1:12", 0.7f, c.strengthColor),
                    HudRow.bar(Texts.tr("effect.minecraft.speed") + " II", "2:40", 0.5f, c.speedColor),
                    HudRow.bar(Texts.tr("effect.minecraft.fire_resistance"), "7:55", 0.9f, c.fireResistanceColor));
            case SHOPPING -> List.of(
                    HudRow.of(Texts.itemName("iron_ingot"), Texts.tr("hugoutils.shopping.missing", 12)),
                    HudRow.of(Texts.itemName("#logs"), "✔"));
            case FARM -> List.of(
                    HudRow.of(Texts.tr("hugoutils.farm.per_minute"), "42"),
                    HudRow.of(Texts.tr("hugoutils.farm.per_hour"), "2520"));
            case DURABILITY -> List.of(HudRow.colored(
                    "⚠ " + Texts.itemName("diamond_pickaxe") + ": 7", c.durabilityWarningColor));
            case CLICK_WARNING -> List.of(HudRow.of(Texts.tr("hugoutils.click.again"), ""));
        };
    }

    private static int width(List<HudRow> rows, String title) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int width = Math.max(MIN_WIDTH, font.getWidth(title) + 2 * PADDING);
        for (HudRow row : rows) {
            int gap = row.value().isEmpty() ? 0 : 10;
            width = Math.max(width, font.getWidth(row.label()) + font.getWidth(row.value()) + gap + 2 * PADDING);
        }
        return width;
    }

    private static int height(List<HudRow> rows) {
        int height = 2 * PADDING + LINE;
        for (HudRow row : rows) {
            height += LINE + (row.bar() >= 0 ? BAR + 1 : 0);
        }
        return height;
    }

    public static Bounds bounds(HudElement element, List<HudRow> rows) {
        MinecraftClient client = MinecraftClient.getInstance();
        HudStyle style = ModConfig.get().style(element);
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int width = Math.round(width(rows, Texts.tr(element.translationKey())) * style.scale);
        int height = Math.round(height(rows) * style.scale);
        int x = clamp((int) Math.round(style.x * screenWidth), screenWidth - width);
        int y = clamp((int) Math.round(style.y * screenHeight), screenHeight - height);
        return new Bounds(x, y, width, height);
    }

    private static int clamp(int value, int max) {
        return Math.max(0, Math.min(value, Math.max(0, max)));
    }

    public static void draw(DrawContext context, HudElement element, List<HudRow> rows) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        HudStyle style = ModConfig.get().style(element);
        Bounds bounds = bounds(element, rows);
        String title = Texts.tr(element.translationKey());
        int width = width(rows, title);
        int height = height(rows);

        context.getMatrices().push();
        context.getMatrices().translate(bounds.x(), bounds.y(), 0);
        context.getMatrices().scale(style.scale, style.scale, 1);

        context.fill(0, 0, width, height, style.background);
        context.drawBorder(0, 0, width, height, style.border);
        context.drawText(font, title, PADDING, PADDING, style.primary, true);

        int y = PADDING + LINE;
        for (HudRow row : rows) {
            int labelColor = row.labelColor() != 0 ? row.labelColor() : style.text;
            context.drawText(font, row.label(), PADDING, y, labelColor, true);
            if (!row.value().isEmpty()) {
                context.drawText(font, row.value(), width - PADDING - font.getWidth(row.value()), y,
                        style.secondary, true);
            }
            y += LINE;
            if (row.bar() >= 0) {
                int full = width - 2 * PADDING;
                int filled = Math.round(full * Math.min(1f, row.bar()));
                context.fill(PADDING, y - 1, PADDING + full, y - 1 + BAR, (style.secondary & 0x00FFFFFF) | 0x50000000);
                context.fill(PADDING, y - 1, PADDING + filled, y - 1 + BAR, row.barColor());
                y += BAR + 1;
            }
        }
        context.getMatrices().pop();
    }
}
