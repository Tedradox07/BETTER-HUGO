package de.hugoutils.feature;

import de.hugoutils.Texts;
import de.hugoutils.config.HudElement;
import de.hugoutils.config.ModConfig;
import de.hugoutils.hud.HudRenderer;
import de.hugoutils.hud.HudRow;
import de.hugoutils.logic.Format;
import de.hugoutils.logic.PriceParser;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Util;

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
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof HandledScreen<?>) {
                pending = null;
                ScreenEvents.afterRender(screen).register((current, context, mouseX, mouseY, delta) -> {
                    List<HudRow> rows = rows();
                    if (!rows.isEmpty()) {
                        context.getMatrices().push();
                        context.getMatrices().translate(0, 0, 500);
                        HudRenderer.draw(context, HudElement.CLICK_WARNING, rows);
                        context.getMatrices().pop();
                    }
                });
            }
        });
    }

    /** Called by the mixin for every slot click; true means the click is not sent. */
    public static boolean shouldBlock(HandledScreen<?> screen, Slot slot, int button, SlotActionType action) {
        ModConfig config = ModConfig.get();
        if (!config.clickGuardEnabled || slot == null || !slot.hasStack()
                || slot.inventory instanceof PlayerInventory) {
            return false;
        }
        OptionalDouble price = priceOf(slot.getStack());
        if (price.isEmpty() || price.getAsDouble() <= config.clickGuardLimit) {
            return false;
        }
        // A fast double click makes vanilla add PICKUP_ALL / drag actions; never let those through.
        if (action == SlotActionType.PICKUP_ALL || action == SlotActionType.QUICK_CRAFT) {
            return true;
        }
        String key = screen.getScreenHandler().syncId + "|" + slot.id + "|"
                + Texts.shortId(slot.getStack()) + "|" + price.getAsDouble();
        long now = Util.getMeasuringTimeMs();
        if (key.equals(pending) && now - pendingSince <= WINDOW_MS) {
            pending = null;
            return false;
        }
        pending = key;
        pendingSince = now;
        pendingPrice = price.getAsDouble();
        MinecraftClient.getInstance().getSoundManager().play(
                PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.8f, 1.0f));
        return true;
    }

    private static OptionalDouble priceOf(ItemStack stack) {
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) {
            return OptionalDouble.empty();
        }
        return PriceParser.findPrice(lore.lines().stream().map(line -> line.getString()).toList());
    }

    public static List<HudRow> rows() {
        if (pending == null || Util.getMeasuringTimeMs() - pendingSince > WINDOW_MS) {
            return List.of();
        }
        float left = 1f - (Util.getMeasuringTimeMs() - pendingSince) / (float) WINDOW_MS;
        return List.of(HudRow.bar(Texts.tr("hugoutils.click.again"),
                Format.number(pendingPrice, Texts.german()) + " $", left,
                ModConfig.get().style(HudElement.CLICK_WARNING).primary));
    }
}
