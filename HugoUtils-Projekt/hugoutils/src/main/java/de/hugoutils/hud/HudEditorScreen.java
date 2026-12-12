package de.hugoutils.hud;

import de.hugoutils.config.HudElement;
import de.hugoutils.config.HudStyle;
import de.hugoutils.config.ModConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag HUD windows with the mouse, scale them with the mouse wheel. */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private HudElement dragged;
    private double grabX;
    private double grabY;

    public HudEditorScreen(Screen parent) {
        super(Component.translatable("hugoutils.editor.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("hugoutils.editor.reset"), button -> {
            for (HudElement element : HudElement.values()) {
                HudStyle style = ModConfig.get().style(element);
                HudStyle def = element.defaultStyle();
                style.x = def.x;
                style.y = def.y;
                style.scale = def.scale;
            }
        }).bounds(width / 2 - 104, height - 28, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 + 4, height - 28, 100, 20).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, width, height, 0x70000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.centeredText(font, Component.translatable("hugoutils.editor.help"),
                width / 2, height - 42, 0xFFFFFFFF);
        for (HudElement element : HudElement.values()) {
            HudRenderer.draw(graphics, element, HudRenderer.preview(element));
        }
    }

    private HudElement elementAt(double mouseX, double mouseY) {
        HudElement[] elements = HudElement.values();
        for (int i = elements.length - 1; i >= 0; i--) {
            if (HudRenderer.bounds(elements[i], HudRenderer.preview(elements[i])).contains(mouseX, mouseY)) {
                return elements[i];
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        HudElement element = elementAt(event.x(), event.y());
        if (event.button() == 0 && element != null) {
            HudRenderer.Bounds bounds = HudRenderer.bounds(element, HudRenderer.preview(element));
            dragged = element;
            grabX = event.x() - bounds.x();
            grabY = event.y() - bounds.y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragged == null) {
            return super.mouseDragged(event, dx, dy);
        }
        HudStyle style = ModConfig.get().style(dragged);
        HudRenderer.Bounds bounds = HudRenderer.bounds(dragged, HudRenderer.preview(dragged));
        double x = Math.max(0, Math.min(event.x() - grabX, width - bounds.width()));
        double y = Math.max(0, Math.min(event.y() - grabY, height - bounds.height()));
        style.x = x / width;
        style.y = y / height;
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragged = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        HudElement element = elementAt(x, y);
        if (element == null) {
            return super.mouseScrolled(x, y, scrollX, scrollY);
        }
        HudStyle style = ModConfig.get().style(element);
        float scale = style.scale + (float) Math.signum(scrollY) * 0.1f;
        style.scale = Math.max(0.5f, Math.min(3.0f, Math.round(scale * 10) / 10f));
        return true;
    }

    @Override
    public void onClose() {
        ModConfig.save();
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
