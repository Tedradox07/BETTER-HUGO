package de.hugoutils;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class Texts {
    private Texts() {
    }

    public static boolean german() {
        return Minecraft.getInstance().getLanguageManager().getSelected().startsWith("de");
    }

    public static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    /** Item id as used by the mod: vanilla items without the "minecraft:" prefix. */
    public static String shortId(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
    }

    /** Display name for an item id or a "#group". */
    public static String itemName(String id) {
        if (id.startsWith("#")) {
            return tr("hugoutils.group." + id.substring(1));
        }
        Identifier identifier = Identifier.tryParse(id);
        if (identifier == null || !BuiltInRegistries.ITEM.containsKey(identifier)) {
            return id;
        }
        return new ItemStack(BuiltInRegistries.ITEM.getValue(identifier)).getHoverName().getString();
    }
}
