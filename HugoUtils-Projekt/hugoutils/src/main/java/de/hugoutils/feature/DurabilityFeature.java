package de.hugoutils.feature;

import de.hugoutils.Texts;
import de.hugoutils.config.ModConfig;
import de.hugoutils.hud.HudRow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Warns before tools, weapons or armor break. Never swaps or moves anything. */
public final class DurabilityFeature {
    private static final int MAX_ROWS = 6;
    private static final EquipmentSlot[] EQUIPPED = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static List<HudRow> rows = List.of();
    private static Set<String> known = new HashSet<>();
    private static long ticks;
    private static long lastSound = Long.MIN_VALUE / 2;

    private DurabilityFeature() {
    }

    public static void reset() {
        rows = List.of();
        known = new HashSet<>();
    }

    public static List<HudRow> rows() {
        return ModConfig.get().durabilityEnabled ? rows : List.of();
    }

    public static void tick(Minecraft client) {
        ticks++;
        if (ticks % 10 != 0) {
            return;
        }
        ModConfig config = ModConfig.get();
        LocalPlayer player = client.player;
        if (player == null || !config.durabilityEnabled) {
            reset();
            return;
        }

        List<HudRow> found = new ArrayList<>();
        Set<String> current = new HashSet<>();
        boolean equippedLow = false;
        for (EquipmentSlot slot : EQUIPPED) {
            equippedLow |= isLow(player.getItemBySlot(slot), config);
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!isLow(stack, config)) {
                continue;
            }
            String name = stack.getHoverName().getString();
            current.add(Texts.shortId(stack) + "|" + name);
            if (found.size() < MAX_ROWS) {
                int left = stack.getMaxDamage() - stack.getDamageValue();
                found.add(HudRow.colored("⚠ " + name + ": " + left, config.durabilityWarningColor));
            }
        }

        boolean newItem = !known.containsAll(current);
        boolean cooledDown = ticks - lastSound >= config.durabilitySoundCooldown * 20L;
        // Repeats only for items in use; a damaged spare in a bag beeps once.
        if (config.durabilitySound && cooledDown && (newItem || equippedLow)) {
            Sounds.pling(0.6f);
            lastSound = ticks;
            known = current;
        } else if (!config.durabilitySound) {
            known = current;
        } else {
            known.retainAll(current);
        }
        rows = found;
    }

    private static boolean isLow(ItemStack stack, ModConfig config) {
        return !stack.isEmpty() && stack.isDamageableItem()
                && stack.getMaxDamage() - stack.getDamageValue() < config.durabilityThreshold;
    }
}
