package de.hugoutils.feature;

import de.hugoutils.Texts;
import de.hugoutils.config.ModConfig;
import de.hugoutils.hud.HudRow;
import de.hugoutils.logic.Format;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Item cooldowns (as set by the game or the server) and potion effect timers. */
public final class CooldownTracker {
    /** Full length of each running cooldown in ticks, reported by the mixin. */
    private static final Map<Identifier, Integer> DURATIONS = new ConcurrentHashMap<>();
    private static final Map<String, Integer> EFFECT_MAX = new HashMap<>();

    private static Item eating;
    private static int eatingLeft;
    private static int appleTicks;
    private static int enchantedAppleTicks;

    private CooldownTracker() {
    }

    public static void onCooldownSet(ItemCooldownManager manager, Identifier group, int duration) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null && player.getItemCooldownManager() == manager) {
            DURATIONS.put(group, duration);
        }
    }

    public static void reset() {
        EFFECT_MAX.clear();
        eating = null;
        appleTicks = 0;
        enchantedAppleTicks = 0;
    }

    /** Runs the optional local apple timers for servers that do not send a cooldown. */
    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.isPaused()) {
            return;
        }
        if (appleTicks > 0) {
            appleTicks--;
        }
        if (enchantedAppleTicks > 0) {
            enchantedAppleTicks--;
        }
        ItemStack active = player.getActiveItem();
        if (player.isUsingItem() && (active.isOf(Items.GOLDEN_APPLE) || active.isOf(Items.ENCHANTED_GOLDEN_APPLE))) {
            eating = active.getItem();
            eatingLeft = player.getItemUseTimeLeft();
        } else if (eating != null) {
            if (eatingLeft <= 2) {
                ModConfig config = ModConfig.get();
                if (eating == Items.GOLDEN_APPLE) {
                    appleTicks = config.appleFallbackSeconds * 20;
                } else {
                    enchantedAppleTicks = config.enchantedAppleFallbackSeconds * 20;
                }
            }
            eating = null;
        }
    }

    public static List<HudRow> cooldownRows(float tickDelta) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return List.of();
        }
        ModConfig c = ModConfig.get();
        List<HudRow> rows = new ArrayList<>();
        if (c.pearlEnabled) {
            addCooldown(rows, player, Items.ENDER_PEARL, "ender_pearl", c.pearlColor, tickDelta, 0, 0);
        }
        if (c.appleEnabled) {
            addCooldown(rows, player, Items.GOLDEN_APPLE, "golden_apple", c.appleColor, tickDelta,
                    appleTicks, c.appleFallbackSeconds * 20);
        }
        if (c.enchantedAppleEnabled) {
            addCooldown(rows, player, Items.ENCHANTED_GOLDEN_APPLE, "enchanted_golden_apple",
                    c.enchantedAppleColor, tickDelta, enchantedAppleTicks, c.enchantedAppleFallbackSeconds * 20);
        }
        if (c.shieldEnabled) {
            addCooldown(rows, player, Items.SHIELD, "shield", c.shieldColor, tickDelta, 0, 0);
        }
        return rows;
    }

    private static void addCooldown(List<HudRow> rows, ClientPlayerEntity player, Item item, String id,
                                    int color, float tickDelta, int localLeft, int localTotal) {
        ItemStack stack = new ItemStack(item);
        ItemCooldownManager manager = player.getItemCooldownManager();
        float progress = manager.getCooldownProgress(stack, tickDelta);
        if (progress > 0) {
            Integer duration = DURATIONS.get(manager.getGroup(stack));
            String value = duration != null
                    ? Format.time(progress * duration / 20.0)
                    : Math.round(progress * 100) + "%";
            rows.add(HudRow.bar(Texts.itemName(id), value, progress, color));
        } else if (localLeft > 0 && localTotal > 0) {
            rows.add(HudRow.bar(Texts.itemName(id), Format.time(localLeft / 20.0),
                    localLeft / (float) localTotal, color));
        }
    }

    public static List<HudRow> effectRows() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return List.of();
        }
        ModConfig c = ModConfig.get();
        List<HudRow> rows = new ArrayList<>();
        addEffect(rows, player, StatusEffects.STRENGTH, "strength", c.strengthEnabled, c.strengthColor);
        addEffect(rows, player, StatusEffects.SPEED, "speed", c.speedEnabled, c.speedColor);
        addEffect(rows, player, StatusEffects.FIRE_RESISTANCE, "fire_resistance",
                c.fireResistanceEnabled, c.fireResistanceColor);
        return rows;
    }

    private static void addEffect(List<HudRow> rows, ClientPlayerEntity player,
                                  RegistryEntry<StatusEffect> effect, String id, boolean enabled, int color) {
        StatusEffectInstance instance = player.getStatusEffect(effect);
        if (instance == null) {
            EFFECT_MAX.remove(id);
            return;
        }
        if (!enabled) {
            return;
        }
        String name = Texts.tr("effect.minecraft." + id);
        if (instance.getAmplifier() > 0) {
            name += " " + (instance.getAmplifier() + 1);
        }
        if (instance.isInfinite()) {
            rows.add(HudRow.bar(name, "∞", 1f, color));
            return;
        }
        int left = instance.getDuration();
        int max = Math.max(left, EFFECT_MAX.getOrDefault(id, 0));
        EFFECT_MAX.put(id, max);
        rows.add(HudRow.bar(name, Format.time(left / 20.0), max == 0 ? 0 : left / (float) max, color));
    }
}
