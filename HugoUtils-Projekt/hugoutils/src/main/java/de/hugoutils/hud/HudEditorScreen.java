package de.hugoutils.hud;

import de.hugoutils.config.HudElement;
import de.hugoutils.config.HudStyle;
import de.hugoutils.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Drag HUD windows with the mouse, scale them with the mouse wheel. */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private HudElement dragged;
    private double grabX;
    private double grabY;

    public HudEditorScreen(Screen parent) {
        super(Text.translatable("hugoutils.editor.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.translatable("hugoutils.editor.reset"), button -> {
            for (HudElement element : HudElement.values()) {
                HudStyle style = ModConfig.get().style(element);
                HudStyle def = element.defaultStyle();
                style.x = def.x;
                style.y = def.y;
                style.scale = def.scale;
            }
        }).dimensions(width / 2 - 104, height - 28, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(width / 2 + 4, height - 28, 100, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x70000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("hugoutils.editor.help"),
                width / 2, height - 42, 0xFFFFFFFF);
        for (HudElement element : HudElement.values()) {
            HudRenderer.draw(context, element, HudRenderer.preview(element));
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        HudElement element = elementAt(mouseX, mouseY);
        if (button == 0 && element != null) {
            HudRenderer.Bounds bounds = HudRenderer.bounds(element, HudRenderer.preview(element));
            dragged = element;
            grabX = mouseX - bounds.x();
            grabY = mouseY - bounds.y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragged == null) {
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }
        HudStyle style = ModConfig.get().style(dragged);
        HudRenderer.Bounds bounds = HudRenderer.bounds(dragged, HudRenderer.preview(dragged));
        double x = Math.max(0, Math.min(mouseX - grabX, width - bounds.width()));
        double y = Math.max(0, Math.min(mouseY - grabY, height - bounds.height()));
        style.x = x / width;
        style.y = y / height;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragged = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        HudElement element = elementAt(mouseX, mouseY);
        if (element == null) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        HudStyle style = ModConfig.get().style(element);
        float scale = style.scale + (float) Math.signum(verticalAmount) * 0.1f;
        style.scale = Math.max(0.5f, Math.min(3.0f, Math.round(scale * 10) / 10f));
        return true;
    }

    @Override
    public void close() {
        ModConfig.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
