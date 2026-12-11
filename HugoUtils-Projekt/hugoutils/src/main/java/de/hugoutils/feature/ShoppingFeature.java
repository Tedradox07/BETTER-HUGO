package de.hugoutils.feature;

import de.hugoutils.Texts;
import de.hugoutils.config.HudElement;
import de.hugoutils.config.ModConfig;
import de.hugoutils.hud.HudRow;
import de.hugoutils.logic.ShoppingCalculator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** HUD list of the raw materials still missing for the current crafting goal. */
public final class ShoppingFeature {
    private static final int MAX_ROWS = 10;
    private static List<HudRow> rows = List.of();
    private static int ticks;

    private ShoppingFeature() {
    }

    /** Turns "hopper", "minecraft:hopper" or a display name into an item id; null if unknown. */
    public static String resolve(String input) {
        String text = input.trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) {
            return null;
        }
        Identifier id = Identifier.tryParse(text.replace(' ', '_'));
        if (id != null && Registries.ITEM.containsId(id)) {
            return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
        }
        String partial = null;
        for (Identifier candidate : Registries.ITEM.getIds()) {
            String name = new ItemStack(Registries.ITEM.get(candidate)).getName().getString().toLowerCase(Locale.ROOT);
            String shortId = candidate.getNamespace().equals("minecraft") ? candidate.getPath() : candidate.toString();
            if (name.equals(text)) {
                return shortId;
            }
            if (partial == null && name.contains(text)) {
                partial = shortId;
            }
        }
        return partial;
    }

    public static void setGoal(String item, int amount) {
        ModConfig.get().goalItem = item;
        ModConfig.get().goalAmount = amount;
        ModConfig.save();
        rows = List.of();
        update(MinecraftClient.getInstance());
    }

    public static List<HudRow> rows() {
        return ModConfig.get().shoppingEnabled ? rows : List.of();
    }

    public static void tick(MinecraftClient client) {
        if (++ticks % 10 == 0) {
            update(client);
        }
    }

    private static void update(MinecraftClient client) {
        ModConfig config = ModConfig.get();
        if (client.player == null || !config.shoppingEnabled || config.goalItem.isEmpty() || config.goalAmount <= 0) {
            rows = List.of();
            return;
        }
        List<ShoppingCalculator.Need> needs = ShoppingCalculator.plan(
                config.goalItem, config.goalAmount, Inventories.counts(client.player));

        List<HudRow> result = new ArrayList<>();
        result.add(HudRow.of(config.goalAmount + "x " + Texts.itemName(config.goalItem), ""));
        if (ShoppingCalculator.isComplete(needs)) {
            result.add(HudRow.of(Texts.tr("hugoutils.shopping.done"), "✔"));
        } else {
            int primary = config.style(HudElement.SHOPPING).primary;
            for (ShoppingCalculator.Need need : needs) {
                if (result.size() > MAX_ROWS) {
                    result.add(HudRow.of("…", ""));
                    break;
                }
                String value = need.missing() == 0 ? "✔"
                        : Texts.tr("hugoutils.shopping.missing", need.missing());
                float fill = need.required() == 0 ? 1f : 1f - need.missing() / (float) need.required();
                result.add(HudRow.bar(Texts.itemName(need.id()), value, fill, primary));
            }
        }
        rows = result;
    }
}
