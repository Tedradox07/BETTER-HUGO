package de.hugoutils.feature;

import de.hugoutils.Texts;
import de.hugoutils.config.ModConfig;
import de.hugoutils.hud.HudRow;
import de.hugoutils.logic.Format;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Item cooldowns (as set by the game or the server) and potion effect timers.
 * The game only exposes the remaining fraction of a cooldown, so the full length is estimated
 * from how fast that fraction falls.
 */
public final class CooldownTracker {
    private record Sample(long startTick, float startProgress) {
    }

    private static final Map<Item, Sample> SAMPLES = new HashMap<>();
    private static final Map<String, Integer> EFFECT_MAX = new HashMap<>();
    private static final Item[] TRACKED = {Items.ENDER_PEARL, Items.GOLDEN_APPLE,
            Items.ENCHANTED_GOLDEN_APPLE, Items.SHIELD};

    private static long ticks;
    private static Item eating;
    private static int eatingLeft;
    private static int appleTicks;
    private static int enchantedAppleTicks;

    private CooldownTracker() {
    }

    public static void reset() {
        SAMPLES.clear();
        EFFECT_MAX.clear();
        eating = null;
        appleTicks = 0;
        enchantedAppleTicks = 0;
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.isPaused()) {
            return;
        }
        ticks++;
        for (Item item : TRACKED) {
            float progress = player.getCooldowns().getCooldownPercent(new ItemStack(item), 0f);
            if (progress <= 0) {
                SAMPLES.remove(item);
            } else {
                SAMPLES.putIfAbsent(item, new Sample(ticks, progress));
            }
        }
        if (appleTicks > 0) {
            appleTicks--;
        }
        if (enchantedAppleTicks > 0) {
            enchantedAppleTicks--;
        }
        ItemStack active = player.getUseItem();
        if (player.isUsingItem() && (active.is(Items.GOLDEN_APPLE) || active.is(Items.ENCHANTED_GOLDEN_APPLE))) {
            eating = active.getItem();
            eatingLeft = player.getUseItemRemainingTicks();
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
        LocalPlayer player = Minecraft.getInstance().player;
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

    private static void addCooldown(List<HudRow> rows, LocalPlayer player, Item item, String id,
                                    int color, float tickDelta, int localLeft, int localTotal) {
        float progress = player.getCooldowns().getCooldownPercent(new ItemStack(item), tickDelta);
        if (progress > 0) {
            String value = Math.round(progress * 100) + "%";
            Sample sample = SAMPLES.get(item);
            if (sample != null) {
                long elapsed = ticks - sample.startTick();
                float fallen = sample.startProgress() - progress;
                if (elapsed >= 3 && fallen > 0.001f) {
                    value = Format.time(elapsed * (double) progress / fallen / 20.0);
                }
            }
            rows.add(HudRow.bar(Texts.itemName(id), value, progress, color));
        } else if (localLeft > 0 && localTotal > 0) {
            rows.add(HudRow.bar(Texts.itemName(id), Format.time(localLeft / 20.0),
                    localLeft / (float) localTotal, color));
        }
    }

    public static List<HudRow> effectRows() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return List.of();
        }
        ModConfig c = ModConfig.get();
        List<HudRow> rows = new ArrayList<>();
        addEffect(rows, player, "strength", c.strengthEnabled, c.strengthColor);
        addEffect(rows, player, "speed", c.speedEnabled, c.speedColor);
        addEffect(rows, player, "fire_resistance", c.fireResistanceEnabled, c.fireResistanceColor);
        return rows;
    }

    private static void addEffect(List<HudRow> rows, LocalPlayer player, String id, boolean enabled, int color) {
        Identifier wanted = Identifier.withDefaultNamespace(id);
        MobEffectInstance instance = null;
        for (MobEffectInstance candidate : player.getActiveEffects()) {
            if (candidate.getEffect().is(wanted)) {
                instance = candidate;
                break;
            }
        }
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
        if (instance.isInfiniteDuration()) {
            rows.add(HudRow.bar(name, "∞", 1f, color));
            return;
        }
        int left = instance.getDuration();
        int max = Math.max(left, EFFECT_MAX.getOrDefault(id, 0));
        EFFECT_MAX.put(id, max);
        rows.add(HudRow.bar(name, Format.time(left / 20.0), max == 0 ? 0 : left / (float) max, color));
    }
}
