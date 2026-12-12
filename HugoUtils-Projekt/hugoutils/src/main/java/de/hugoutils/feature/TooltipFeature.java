package de.hugoutils.feature;

import de.hugoutils.Texts;
import de.hugoutils.config.ModConfig;
import de.hugoutils.logic.Format;
import de.hugoutils.logic.PriceParser;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** Unit price line and shulker box summary. */
public final class TooltipFeature {
    private static final int MAX_SHULKER_LINES = 15;

    private TooltipFeature() {
    }

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            ModConfig config = ModConfig.get();
            if (config.unitPriceEnabled) {
                addUnitPrice(stack, lines, config);
            }
            if (config.shulkerEnabled && isShulkerBox(stack)) {
                addShulkerSummary(stack, lines, config);
            }
        });
    }

    private static void addUnitPrice(ItemStack stack, List<Component> lines, ModConfig config) {
        if (stack.isEmpty()) {
            return;
        }
        List<String> plain = new ArrayList<>();
        // The first line is the item name and never a price line.
        for (int i = 1; i < lines.size(); i++) {
            plain.add(lines.get(i).getString());
        }
        OptionalDouble price = PriceParser.findPrice(plain);
        if (price.isPresent()) {
            String value = Format.number(price.getAsDouble() / stack.getCount(), Texts.german());
            lines.add(colored(Texts.tr("hugoutils.tooltip.unit_price", value), config.unitPriceColor));
        }
    }

    private static boolean isShulkerBox(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ShulkerBoxBlock;
    }

    private static void addShulkerSummary(ItemStack stack, List<Component> lines, ModConfig config) {
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container == null) {
            return;
        }
        Map<String, Long> totals = new LinkedHashMap<>();
        for (ItemStack content : container.nonEmptyItems()) {
            totals.merge(content.getHoverName().getString(), (long) content.getCount(), Long::sum);
        }
        if (totals.isEmpty()) {
            return;
        }
        lines.add(colored(Texts.tr("hugoutils.tooltip.shulker"), config.shulkerHeaderColor));
        List<Map.Entry<String, Long>> sorted = new ArrayList<>(totals.entrySet());
        sorted.sort(Map.Entry.<String, Long>comparingByValue().reversed());
        for (int i = 0; i < Math.min(sorted.size(), MAX_SHULKER_LINES); i++) {
            String amount = Format.number(sorted.get(i).getValue(), Texts.german());
            lines.add(colored(amount + "x " + sorted.get(i).getKey(), config.shulkerTextColor));
        }
        if (sorted.size() > MAX_SHULKER_LINES) {
            lines.add(colored(Texts.tr("hugoutils.tooltip.more", sorted.size() - MAX_SHULKER_LINES),
                    config.shulkerTextColor));
        }
    }

    private static Component colored(String text, int argb) {
        return Component.literal(text).withStyle(style -> style.withColor(argb & 0x00FFFFFF).withItalic(false));
    }
}
