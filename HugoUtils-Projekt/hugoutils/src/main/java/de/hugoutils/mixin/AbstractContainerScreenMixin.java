package de.hugoutils.mixin;

import de.hugoutils.feature.ClickGuard;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** require = 0: if a target moves in a future version, only the click protection is lost, the game still starts. */
@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {
    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void hugoutils$guardClick(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
        if (ClickGuard.shouldBlock((AbstractContainerScreen<?>) (Object) this, slot, input)) {
            ci.cancel();
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void hugoutils$drawWarning(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        ClickGuard.drawWarning(graphics);
    }
}
