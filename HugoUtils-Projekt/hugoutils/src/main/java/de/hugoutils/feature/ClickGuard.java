package de.hugoutils.feature;

import de.hugoutils.Texts;
import de.hugoutils.config.HudElement;
import de.hugoutils.config.ModConfig;
import de.hugoutils.hud.HudRenderer;
import de.hugoutils.hud.HudRow;
import de.hugoutils.logic.Format;
import de.hugoutils.logic.PriceParser;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.OptionalDouble;

/**
 * Asks for a second click before a click on an expensive item reaches the server.
 * It only ever holds clicks back and never creates one.
 */
public final class ClickGuard {
    private static final long WINDOW_MS = 2000;

    private static String pending;
    private static long pendingSince;
    private static double pendingPrice;

    private ClickGuard() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> pending = null);
    }

    /** Called by the mixin for every slot click; true means the click is not sent. */
    public static boolean shouldBlock(AbstractContainerScreen<?> screen, Slot slot, Enum<?> action) {
        ModConfig config = ModConfig.get();
        if (!config.clickGuardEnabled || slot == null || !slot.hasItem()
                || slot.container instanceof Inventory) {
            return false;
        }
        OptionalDouble price = priceOf(slot.getItem());
        if (price.isEmpty() || price.getAsDouble() <= config.clickGuardLimit) {
            return false;
        }
        // A fast double click makes vanilla add PICKUP_ALL / drag actions; never let those through.
        String name = action == null ? "" : action.name();
        if (name.equals("PICKUP_ALL") || name.equals("QUICK_CRAFT")) {
            return true;
        }
        String key = screen.getMenu().containerId + "|" + slot.index + "|"
                + Texts.shortId(slot.getItem()) + "|" + price.getAsDouble();
        long now = System.currentTimeMillis();
        if (key.equals(pending) && now - pendingSince <= WINDOW_MS) {
            pending = null;
            return false;
        }
        pending = key;
        pendingSince = now;
        pendingPrice = price.getAsDouble();
        Sounds.bass(0.8f);
        return true;
    }

    private static OptionalDouble priceOf(ItemStack stack) {
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) {
            return OptionalDouble.empty();
        }
        List<String> lines = lore.lines().stream().map(Component::getString).toList();
        return PriceParser.findPrice(lines);
    }

    /** Drawn on top of the open container by the mixin. */
    public static void drawWarning(GuiGraphicsExtractor graphics) {
        List<HudRow> rows = rows();
        if (!rows.isEmpty()) {
            graphics.nextStratum();
            HudRenderer.draw(graphics, HudElement.CLICK_WARNING, rows);
        }
    }

    public static List<HudRow> rows() {
        if (pending == null || System.currentTimeMillis() - pendingSince > WINDOW_MS) {
            return List.of();
        }
        float left = 1f - (System.currentTimeMillis() - pendingSince) / (float) WINDOW_MS;
        return List.of(HudRow.bar(Texts.tr("hugoutils.click.again"),
                Format.number(pendingPrice, Texts.german()) + " $", left,
                ModConfig.get().style(HudElement.CLICK_WARNING).primary));
    }
}
