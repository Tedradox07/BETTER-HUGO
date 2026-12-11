package de.hugoutils.feature;

import de.hugoutils.Texts;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

final class Inventories {
    private Inventories() {
    }

    /** Total amount per item over main inventory, armor and offhand. Read only. */
    static Map<String, Integer> counts(ClientPlayerEntity player) {
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                counts.merge(Texts.shortId(stack), stack.getCount(), Integer::sum);
            }
        }
        return counts;
    }
}
