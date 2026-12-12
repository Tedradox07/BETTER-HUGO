package de.hugoutils.config;

import de.hugoutils.hud.HudEditorScreen;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.LongFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.awt.Color;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ConfigScreen {
    private ConfigScreen() {
    }

    public static Screen create(Screen parent) {
        ModConfig c = ModConfig.get();
        ModConfig d = new ModConfig();

        ConfigCategory tooltips = ConfigCategory.createBuilder()
                .name(text("hugoutils.category.tooltips"))
                .option(editorButton())
                .option(bool("unit_price", d.unitPriceEnabled, () -> c.unitPriceEnabled, v -> c.unitPriceEnabled = v))
                .option(color("unit_price_color", d.unitPriceColor, () -> c.unitPriceColor, v -> c.unitPriceColor = v))
                .option(bool("shulker", d.shulkerEnabled, () -> c.shulkerEnabled, v -> c.shulkerEnabled = v))
                .option(color("shulker_header_color", d.shulkerHeaderColor, () -> c.shulkerHeaderColor, v -> c.shulkerHeaderColor = v))
                .option(color("shulker_text_color", d.shulkerTextColor, () -> c.shulkerTextColor, v -> c.shulkerTextColor = v))
                .option(bool("click_guard", d.clickGuardEnabled, () -> c.clickGuardEnabled, v -> c.clickGuardEnabled = v))
                .option(longField("click_guard_limit", d.clickGuardLimit, () -> c.clickGuardLimit, v -> c.clickGuardLimit = v))
                .build();

        ConfigCategory durability = ConfigCategory.createBuilder()
                .name(text("hugoutils.category.durability"))
                .option(bool("durability", d.durabilityEnabled, () -> c.durabilityEnabled, v -> c.durabilityEnabled = v))
                .option(bool("durability_sound", d.durabilitySound, () -> c.durabilitySound, v -> c.durabilitySound = v))
                .option(integer("durability_threshold", 1, 2000, d.durabilityThreshold, () -> c.durabilityThreshold, v -> c.durabilityThreshold = v))
                .option(integer("durability_sound_cooldown", 1, 600, d.durabilitySoundCooldown, () -> c.durabilitySoundCooldown, v -> c.durabilitySoundCooldown = v))
                .option(color("durability_color", d.durabilityWarningColor, () -> c.durabilityWarningColor, v -> c.durabilityWarningColor = v))
                .build();

        ConfigCategory cooldowns = ConfigCategory.createBuilder()
                .name(text("hugoutils.category.cooldowns"))
                .option(bool("pearl", d.pearlEnabled, () -> c.pearlEnabled, v -> c.pearlEnabled = v))
                .option(color("pearl_color", d.pearlColor, () -> c.pearlColor, v -> c.pearlColor = v))
                .option(bool("apple", d.appleEnabled, () -> c.appleEnabled, v -> c.appleEnabled = v))
                .option(color("apple_color", d.appleColor, () -> c.appleColor, v -> c.appleColor = v))
                .option(integer("apple_fallback", 0, 600, d.appleFallbackSeconds, () -> c.appleFallbackSeconds, v -> c.appleFallbackSeconds = v))
                .option(bool("enchanted_apple", d.enchantedAppleEnabled, () -> c.enchantedAppleEnabled, v -> c.enchantedAppleEnabled = v))
                .option(color("enchanted_apple_color", d.enchantedAppleColor, () -> c.enchantedAppleColor, v -> c.enchantedAppleColor = v))
                .option(integer("enchanted_apple_fallback", 0, 600, d.enchantedAppleFallbackSeconds, () -> c.enchantedAppleFallbackSeconds, v -> c.enchantedAppleFallbackSeconds = v))
                .option(bool("shield", d.shieldEnabled, () -> c.shieldEnabled, v -> c.shieldEnabled = v))
                .option(color("shield_color", d.shieldColor, () -> c.shieldColor, v -> c.shieldColor = v))
                .option(bool("strength", d.strengthEnabled, () -> c.strengthEnabled, v -> c.strengthEnabled = v))
                .option(color("strength_color", d.strengthColor, () -> c.strengthColor, v -> c.strengthColor = v))
                .option(bool("speed", d.speedEnabled, () -> c.speedEnabled, v -> c.speedEnabled = v))
                .option(color("speed_color", d.speedColor, () -> c.speedColor, v -> c.speedColor = v))
                .option(bool("fire_resistance", d.fireResistanceEnabled, () -> c.fireResistanceEnabled, v -> c.fireResistanceEnabled = v))
                .option(color("fire_resistance_color", d.fireResistanceColor, () -> c.fireResistanceColor, v -> c.fireResistanceColor = v))
                .build();

        ConfigCategory tools = ConfigCategory.createBuilder()
                .name(text("hugoutils.category.tools"))
                .option(bool("shopping", d.shoppingEnabled, () -> c.shoppingEnabled, v -> c.shoppingEnabled = v))
                .option(bool("farm", d.farmEnabled, () -> c.farmEnabled, v -> c.farmEnabled = v))
                .option(bool("chest_index", d.chestIndexEnabled, () -> c.chestIndexEnabled, v -> c.chestIndexEnabled = v))
                .option(color("search_color", d.searchColor, () -> c.searchColor, v -> c.searchColor = v))
                .build();

        ConfigCategory.Builder hud = ConfigCategory.createBuilder()
                .name(text("hugoutils.category.hud"))
                .option(editorButton());
        for (HudElement element : HudElement.values()) {
            HudStyle s = c.style(element);
            HudStyle def = element.defaultStyle();
            hud.group(OptionGroup.createBuilder()
                    .name(text(element.translationKey()))
                    .collapsed(true)
                    .option(color("primary", def.primary, () -> s.primary, v -> s.primary = v))
                    .option(color("secondary", def.secondary, () -> s.secondary, v -> s.secondary = v))
                    .option(color("text", def.text, () -> s.text, v -> s.text = v))
                    .option(color("background", def.background, () -> s.background, v -> s.background = v))
                    .option(color("border", def.border, () -> s.border, v -> s.border = v))
                    .build());
        }

        return YetAnotherConfigLib.createBuilder()
                .title(text("hugoutils.title"))
                .category(tooltips)
                .category(durability)
                .category(cooldowns)
                .category(tools)
                .category(hud.build())
                .save(ModConfig::save)
                .build()
                .generateScreen(parent);
    }

    private static Component text(String key) {
        return Component.translatable(key);
    }

    private static OptionDescription description(String id) {
        return OptionDescription.of(text("hugoutils.option." + id + ".desc"));
    }

    private static ButtonOption editorButton() {
        return ButtonOption.createBuilder()
                .name(text("hugoutils.option.hud_editor"))
                .description(description("hud_editor"))
                .action((screen, option) -> Minecraft.getInstance().gui.setScreen(new HudEditorScreen(screen)))
                .build();
    }

    private static Option<Boolean> bool(String id, boolean def, Supplier<Boolean> get, Consumer<Boolean> set) {
        return Option.<Boolean>createBuilder()
                .name(text("hugoutils.option." + id))
                .description(description(id))
                .binding(def, get, set)
                .controller(TickBoxControllerBuilder::create)
                .build();
    }

    private static Option<Integer> integer(String id, int min, int max, int def,
                                           Supplier<Integer> get, Consumer<Integer> set) {
        return Option.<Integer>createBuilder()
                .name(text("hugoutils.option." + id))
                .description(description(id))
                .binding(def, get, set)
                .controller(option -> IntegerFieldControllerBuilder.create(option).min(min).max(max))
                .build();
    }

    private static Option<Long> longField(String id, long def, Supplier<Long> get, Consumer<Long> set) {
        return Option.<Long>createBuilder()
                .name(text("hugoutils.option." + id))
                .description(description(id))
                .binding(def, get, set)
                .controller(option -> LongFieldControllerBuilder.create(option).min(0L).max(Long.MAX_VALUE))
                .build();
    }

    /** Hex color picker with alpha channel, stored as ARGB int. */
    private static Option<Color> color(String id, int def, Supplier<Integer> get, Consumer<Integer> set) {
        return Option.<Color>createBuilder()
                .name(text("hugoutils.option." + id))
                .description(description(id))
                .binding(new Color(def, true), () -> new Color(get.get(), true), v -> set.accept(v.getRGB()))
                .controller(option -> ColorControllerBuilder.create(option).allowAlpha(true))
                .build();
    }
}
