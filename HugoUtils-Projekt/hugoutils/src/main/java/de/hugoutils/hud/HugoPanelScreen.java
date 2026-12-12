package de.hugoutils.hud;

import de.hugoutils.Texts;
import de.hugoutils.config.ColorScheme;
import de.hugoutils.config.ConfigScreen;
import de.hugoutils.config.ModConfig;
import de.hugoutils.feature.ChestIndex;
import de.hugoutils.feature.FarmFeature;
import de.hugoutils.feature.ShoppingFeature;
import de.hugoutils.logic.Format;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The main HugoUtils window: every tool is switched on, off and configured here. */
public class HugoPanelScreen extends Screen {
    private enum Tool {
        UNIT_PRICE("unit_price"), SHULKER("shulker"), CLICK_GUARD("click_guard"),
        DURABILITY("durability"), COOLDOWNS("cooldowns"), SHOPPING("shopping"),
        FARM("farm"), CHEST_INDEX("chest_index");

        final String key;

        Tool(String key) {
            this.key = key;
        }
    }

    private static final int W = 400;
    private static final int H = 292;
    private static final int LIST_W = 116;
    private static final int SWATCH = 16;
    private static final int SWATCH_GAP = 6;

    private static Tool selected = Tool.UNIT_PRICE;

    private final Screen parent;
    private int left;
    private int top;
    private int detailX;
    private int detailW;
    private int detailEnd;
    private EditBox searchField;
    private List<String> searchLines = List.of();
    private Component status = Component.empty();
    private int statusColor = 0xFFFFFFFF;

    public HugoPanelScreen(Screen parent) {
        super(Component.translatable("hugoutils.panel.title"));
        this.parent = parent;
    }

    // ---------------------------------------------------------------- layout

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(4, (height - H) / 2);
        detailX = left + LIST_W + 16;
        detailW = W - LIST_W - 24;

        Tool[] tools = Tool.values();
        for (int i = 0; i < tools.length; i++) {
            Tool tool = tools[i];
            MutableComponent label = Component.literal(enabled(tool) ? "● " : "○ ")
                    .append(Component.translatable("hugoutils.tool." + tool.key));
            if (tool == selected) {
                label = label.withStyle(ChatFormatting.UNDERLINE);
            }
            addRenderableWidget(Button.builder(label, button -> {
                selected = tool;
                searchLines = List.of();
                status = Component.empty();
                rebuildWidgets();
            }).bounds(left + 8, top + 26 + i * 22, LIST_W, 20).build());
        }

        int y = top + 26;
        switch (selected) {
            case UNIT_PRICE -> y = buildSimple(y, "unit_price", () -> ModConfig.get().unitPriceEnabled,
                    v -> ModConfig.get().unitPriceEnabled = v);
            case SHULKER -> y = buildSimple(y, "shulker", () -> ModConfig.get().shulkerEnabled,
                    v -> ModConfig.get().shulkerEnabled = v);
            case CLICK_GUARD -> buildClickGuard(y);
            case DURABILITY -> buildDurability(y);
            case COOLDOWNS -> buildCooldowns(y);
            case SHOPPING -> buildShopping(y);
            case FARM -> buildFarm(y);
            case CHEST_INDEX -> buildChestIndex(y);
        }

        int bottom = top + H - 26;
        int buttonW = (W - 16 - 8) / 3;
        addRenderableWidget(Button.builder(Component.translatable("hugoutils.panel.hud_editor"),
                button -> minecraft.gui.setScreen(new HudEditorScreen(this)))
                .bounds(left + 8, bottom, buttonW, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("hugoutils.panel.colors"),
                button -> minecraft.gui.setScreen(ConfigScreen.create(this)))
                .bounds(left + 8 + buttonW + 4, bottom, buttonW, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(left + 8 + 2 * (buttonW + 4), bottom, buttonW, 20).build());
    }

    private boolean enabled(Tool tool) {
        ModConfig c = ModConfig.get();
        return switch (tool) {
            case UNIT_PRICE -> c.unitPriceEnabled;
            case SHULKER -> c.shulkerEnabled;
            case CLICK_GUARD -> c.clickGuardEnabled;
            case DURABILITY -> c.durabilityEnabled;
            case COOLDOWNS -> c.pearlEnabled || c.appleEnabled || c.enchantedAppleEnabled || c.shieldEnabled
                    || c.strengthEnabled || c.speedEnabled || c.fireResistanceEnabled;
            case SHOPPING -> c.shoppingEnabled;
            case FARM -> c.farmEnabled;
            case CHEST_INDEX -> c.chestIndexEnabled;
        };
    }

    // ---------------------------------------------------------------- tool pages

    private int buildSimple(int y, String id, Supplier<Boolean> get, Consumer<Boolean> set) {
        addToggle(detailX, y, detailW, "hugoutils.option." + id, get, set);
        return y + 22;
    }

    private void buildClickGuard(int y) {
        ModConfig c = ModConfig.get();
        y = buildSimple(y, "click_guard", () -> c.clickGuardEnabled, v -> c.clickGuardEnabled = v);
        y += 12;
        EditBox field = new EditBox(font, detailX, y, detailW, 20, Component.empty());
        field.setMaxLength(15);
        field.setValue(String.valueOf(c.clickGuardLimit));
        field.setHint(Component.translatable("hugoutils.panel.limit_hint"));
        field.setResponder(text -> {
            try {
                long value = Long.parseLong(text.trim());
                if (value >= 0) {
                    c.clickGuardLimit = value;
                }
            } catch (NumberFormatException ignored) {
                // keep the last valid value while typing
            }
        });
        addRenderableWidget(field);
    }

    private void buildDurability(int y) {
        ModConfig c = ModConfig.get();
        y = buildSimple(y, "durability", () -> c.durabilityEnabled, v -> c.durabilityEnabled = v);
        addToggle(detailX, y, detailW, "hugoutils.option.durability_sound", () -> c.durabilitySound,
                v -> c.durabilitySound = v);
        y += 22;
        addRenderableWidget(new IntSlider(detailX, y, detailW, "hugoutils.option.durability_threshold", 1, 100,
                () -> c.durabilityThreshold, v -> c.durabilityThreshold = v));
        y += 22;
        addRenderableWidget(new IntSlider(detailX, y, detailW, "hugoutils.option.durability_sound_cooldown", 1, 60,
                () -> c.durabilitySoundCooldown, v -> c.durabilitySoundCooldown = v));
    }

    private void buildCooldowns(int y) {
        ModConfig c = ModConfig.get();
        int half = (detailW - 4) / 2;
        int x2 = detailX + half + 4;
        addToggle(detailX, y, half, "hugoutils.option.pearl", () -> c.pearlEnabled, v -> c.pearlEnabled = v);
        addToggle(x2, y, half, "hugoutils.option.apple", () -> c.appleEnabled, v -> c.appleEnabled = v);
        y += 22;
        addToggle(detailX, y, half, "hugoutils.option.enchanted_apple", () -> c.enchantedAppleEnabled,
                v -> c.enchantedAppleEnabled = v);
        addToggle(x2, y, half, "hugoutils.option.shield", () -> c.shieldEnabled, v -> c.shieldEnabled = v);
        y += 22;
        addToggle(detailX, y, half, "hugoutils.option.strength", () -> c.strengthEnabled, v -> c.strengthEnabled = v);
        addToggle(x2, y, half, "hugoutils.option.speed", () -> c.speedEnabled, v -> c.speedEnabled = v);
        y += 22;
        addToggle(detailX, y, detailW, "hugoutils.option.fire_resistance", () -> c.fireResistanceEnabled,
                v -> c.fireResistanceEnabled = v);
        y += 30;
        addRenderableWidget(new IntSlider(detailX, y, detailW, "hugoutils.option.apple_fallback", 0, 120,
                () -> c.appleFallbackSeconds, v -> c.appleFallbackSeconds = v));
        y += 22;
        addRenderableWidget(new IntSlider(detailX, y, detailW, "hugoutils.option.enchanted_apple_fallback", 0, 120,
                () -> c.enchantedAppleFallbackSeconds, v -> c.enchantedAppleFallbackSeconds = v));
    }

    private void buildShopping(int y) {
        ModConfig c = ModConfig.get();
        y = buildSimple(y, "shopping", () -> c.shoppingEnabled, v -> c.shoppingEnabled = v);
        y += 12;
        EditBox item = new EditBox(font, detailX, y, detailW, 20, Component.empty());
        item.setMaxLength(64);
        item.setValue(c.goalItem);
        item.setHint(Component.translatable("hugoutils.panel.goal_item"));
        addRenderableWidget(item);
        y += 24;
        EditBox amount = new EditBox(font, detailX, y, 70, 20, Component.empty());
        amount.setMaxLength(6);
        amount.setValue(c.goalAmount > 0 ? String.valueOf(c.goalAmount) : "");
        amount.setHint(Component.translatable("hugoutils.panel.goal_amount"));
        addRenderableWidget(amount);
        int rest = detailW - 74;
        addRenderableWidget(Button.builder(Component.translatable("hugoutils.panel.goal_set"), button -> {
            String id = ShoppingFeature.resolve(item.getValue());
            int count;
            try {
                count = Integer.parseInt(amount.getValue().trim());
            } catch (NumberFormatException e) {
                count = 0;
            }
            if (id == null || count < 1 || count > 100_000) {
                status = Component.translatable("hugoutils.panel.goal_unknown");
                statusColor = 0xFFFF5555;
                return;
            }
            ShoppingFeature.setGoal(id, count);
            item.setValue(id);
            status = Component.translatable("hugoutils.goal.set", count, Texts.itemName(id));
            statusColor = 0xFF55FF55;
        }).bounds(detailX + 74, y, rest / 2 - 2, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("hugoutils.panel.goal_clear"), button -> {
            ShoppingFeature.setGoal("", 0);
            item.setValue("");
            amount.setValue("");
            status = Component.translatable("hugoutils.goal.cleared");
            statusColor = 0xFFFFFFFF;
        }).bounds(detailX + 74 + rest / 2, y, rest - rest / 2, 20).build());
    }

    private void buildFarm(int y) {
        ModConfig c = ModConfig.get();
        y = buildSimple(y, "farm", () -> c.farmEnabled, v -> c.farmEnabled = v);
        int third = (detailW - 8) / 3;
        addRenderableWidget(Button.builder(Component.translatable("hugoutils.panel.farm_start"),
                button -> FarmFeature.TRACKER.start()).bounds(detailX, y, third, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("hugoutils.panel.farm_stop"),
                button -> FarmFeature.TRACKER.stop()).bounds(detailX + third + 4, y, third, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("hugoutils.panel.farm_reset"),
                button -> FarmFeature.TRACKER.reset()).bounds(detailX + 2 * (third + 4), y, third, 20).build());
    }

    private void buildChestIndex(int y) {
        ModConfig c = ModConfig.get();
        y = buildSimple(y, "chest_index", () -> c.chestIndexEnabled, v -> c.chestIndexEnabled = v);
        y += 12;
        searchField = new EditBox(font, detailX, y, detailW, 20, Component.empty());
        searchField.setMaxLength(64);
        searchField.setHint(Component.translatable("hugoutils.panel.search_hint"));
        searchField.setResponder(this::runSearch);
        addRenderableWidget(searchField);
        addRenderableWidget(Button.builder(Component.translatable("hugoutils.panel.index_clear"), button -> {
            int removed = ChestIndex.clear(minecraft);
            status = Component.translatable("hugoutils.index.cleared", removed);
            statusColor = 0xFFFFFFFF;
            searchLines = List.of();
        }).bounds(detailX, top + H - 26 - 26, detailW, 20).build());
    }

    private void runSearch(String query) {
        if (query.isBlank() || !ModConfig.get().chestIndexEnabled) {
            searchLines = List.of();
            return;
        }
        List<ChestIndex.Hit> hits = ChestIndex.search(minecraft, query);
        List<String> lines = new ArrayList<>();
        if (hits.isEmpty()) {
            lines.add(Component.translatable("hugoutils.panel.search_none").getString());
        }
        for (ChestIndex.Hit hit : hits.subList(0, Math.min(6, hits.size()))) {
            ChestIndex.Entry e = hit.entry();
            lines.add(Component.translatable("hugoutils.search.hit", hit.count(), e.x, e.y, e.z,
                    e.dimension.replace("minecraft:", "")).getString());
        }
        searchLines = lines;
    }

    // ---------------------------------------------------------------- widgets

    private void addToggle(int x, int y, int w, String key, Supplier<Boolean> get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(toggleLabel(key, get.get()), button -> {
            boolean now = !get.get();
            set.accept(now);
            button.setMessage(toggleLabel(key, now));
            // The tool list shows the on/off dot, so rebuild it.
            rebuildWidgets();
        }).bounds(x, y, w, 20).build());
    }

    private static Component toggleLabel(String key, boolean on) {
        return Component.translatable(key).append(": ").append(
                Component.translatable(on ? "hugoutils.on" : "hugoutils.off")
                        .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private static final class IntSlider extends AbstractSliderButton {
        private final String key;
        private final int min;
        private final int max;
        private final Consumer<Integer> set;

        IntSlider(int x, int y, int w, String key, int min, int max,
                  Supplier<Integer> get, Consumer<Integer> set) {
            super(x, y, w, 20, Component.empty(), (Math.max(min, Math.min(max, get.get())) - min) / (double) (max - min));
            this.key = key;
            this.min = min;
            this.max = max;
            this.set = set;
            updateMessage();
        }

        private int current() {
            return min + (int) Math.round(this.value * (max - min));
        }

        @Override
        protected void updateMessage() {
            if (key == null) {
                return;
            }
            setMessage(Component.translatable(key).append(": " + current()));
        }

        @Override
        protected void applyValue() {
            set.accept(current());
        }
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        int scheme = ModConfig.get().scheme;
        graphics.fill(0, 0, width, height, 0x80000000);
        graphics.fill(left, top, left + W, top + H, ColorScheme.background(scheme) | 0xE0000000);
        graphics.outline(left, top, W, H, ColorScheme.border(scheme));
        graphics.text(font, Component.translatable("hugoutils.panel.title"), left + 8, top + 8,
                ColorScheme.primary(scheme), true);
        graphics.fill(left + LIST_W + 12, top + 24, left + LIST_W + 13, top + H - 76, ColorScheme.border(scheme));

        int rowY = swatchY();
        graphics.fill(left + 8, rowY - 14, left + W - 8, rowY - 13, ColorScheme.border(scheme));
        for (int i = 0; i < ColorScheme.COUNT; i++) {
            int x = swatchX(i);
            graphics.fill(x - 1, rowY - 1, x + SWATCH + 1, rowY + SWATCH + 1,
                    i == scheme ? 0xFFFFFFFF : ColorScheme.border(i));
            graphics.fill(x, rowY, x + SWATCH, rowY + SWATCH, ColorScheme.background(i) | 0xFF000000);
            graphics.fill(x + 3, rowY + 3, x + SWATCH - 3, rowY + SWATCH - 3, ColorScheme.primary(i));
        }
    }

    private int swatchY() {
        return top + H - 26 - 22;
    }

    private int swatchX(int i) {
        return left + 8 + i * (SWATCH + SWATCH_GAP);
    }

    private int swatchAt(double mouseX, double mouseY) {
        int y = swatchY();
        if (mouseY < y || mouseY > y + SWATCH) {
            return -1;
        }
        for (int i = 0; i < ColorScheme.COUNT; i++) {
            if (mouseX >= swatchX(i) && mouseX <= swatchX(i) + SWATCH) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        int scheme = ModConfig.get().scheme;
        int textColor = ColorScheme.text(scheme);

        int hover = swatchAt(mouseX, mouseY);
        int shown = hover >= 0 ? hover : scheme;
        graphics.text(font,
                Component.translatable("hugoutils.panel.scheme", Component.translatable(ColorScheme.translationKey(shown))),
                left + 8, swatchY() - 11, textColor, true);

        int y = top + 26 + 22 * (selected == Tool.COOLDOWNS ? 7 : 3) + 8;
        switch (selected) {
            case UNIT_PRICE -> drawInfo(graphics, "hugoutils.info.unit_price", detailX, top + 54, textColor);
            case SHULKER -> drawInfo(graphics, "hugoutils.info.shulker", detailX, top + 54, textColor);
            case CLICK_GUARD -> drawInfo(graphics, "hugoutils.info.click_guard", detailX, top + 26 + 22 + 30, textColor);
            case DURABILITY -> drawInfo(graphics, "hugoutils.info.durability", detailX, top + 26 + 66 + 4, textColor);
            case COOLDOWNS -> drawInfo(graphics, "hugoutils.info.cooldowns", detailX, top + 26 + 22 * 6 + 8, textColor);
            case SHOPPING -> drawInfo(graphics, "hugoutils.info.shopping", detailX, top + 26 + 22 + 12 + 24 + 46, textColor);
            case FARM -> drawFarm(graphics, detailX, top + 26 + 22 + 28, textColor);
            case CHEST_INDEX -> {
                int lineY = top + 26 + 22 + 12 + 26;
                for (String line : searchLines) {
                    graphics.text(font, line, detailX, lineY, textColor, true);
                    lineY += 11;
                }
                drawInfo(graphics, "hugoutils.info.chest_index", detailX, top + H - 26 - 26 - 34, textColor);
            }
        }
        if (!status.getString().isEmpty()) {
            graphics.text(font, status, detailX, top + H - 26 - 22 - 40, statusColor, true);
        }
    }

    private void drawInfo(GuiGraphicsExtractor graphics, String key, int x, int y, int color) {
        for (var line : font.split(Component.translatable(key), detailW)) {
            graphics.text(font, line, x, y, (color & 0x00FFFFFF) | 0xB0000000, false);
            y += 10;
        }
    }

    private void drawFarm(GuiGraphicsExtractor graphics, int x, int y, int color) {
        boolean german = Texts.german();
        var t = FarmFeature.TRACKER;
        String[] lines = {
                Texts.tr("hugoutils.farm.items") + ": " + Format.number(t.items(), german),
                Texts.tr("hugoutils.farm.per_minute") + ": " + Format.number(Math.round(t.perMinute() * 10) / 10.0, german),
                Texts.tr("hugoutils.farm.per_hour") + ": " + Format.number(Math.round(t.perHour()), german),
                Texts.tr("hugoutils.farm.time") + ": " + Format.time(t.seconds())
                        + (t.isRunning() ? "" : "  (" + Texts.tr("hugoutils.farm.stopped") + ")")};
        for (String line : lines) {
            graphics.text(font, line, x, y, color, true);
            y += 12;
        }
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        int index = event.button() == 0 ? swatchAt(event.x(), event.y()) : -1;
        if (index >= 0) {
            ColorScheme.apply(index);
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        ModConfig.save();
        minecraft.gui.setScreen(parent);
    }
}
