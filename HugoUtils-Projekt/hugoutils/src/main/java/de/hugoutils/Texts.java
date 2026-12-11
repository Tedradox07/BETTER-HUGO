package de.hugoutils;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Texts {
    private Texts() {
    }

    public static boolean german() {
        return MinecraftClient.getInstance().getLanguageManager().getLanguage().startsWith("de");
    }

    public static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    /** Item id as used by the mod: vanilla items without the "minecraft:" prefix. */
    public static String shortId(ItemStack stack) {
        Identifier id = Registries.ITEM.getId(stack.getItem());
        return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
    }

    /** Display name for an item id or a "#group". */
    public static String itemName(String id) {
        if (id.startsWith("#")) {
            return tr("hugoutils.group." + id.substring(1));
        }
        Identifier identifier = Identifier.tryParse(id);
        if (identifier == null || !Registries.ITEM.containsId(identifier)) {
            return id;
        }
        ItemStack stack = new ItemStack(Registries.ITEM.get(identifier));
        return stack.isOf(Items.AIR) ? id : stack.getName().getString();
    }
}
