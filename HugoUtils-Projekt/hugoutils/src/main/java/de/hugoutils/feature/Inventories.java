package de.hugoutils.feature;

import de.hugoutils.Texts;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

final class Inventories {
    private Inventories() {
    }

    /** Total amount per item over main inventory, armor and offhand. Read only. */
    static Map<String, Integer> counts(LocalPlayer player) {
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                counts.merge(Texts.shortId(stack), stack.getCount(), Integer::sum);
            }
        }
        return counts;
    }
}
