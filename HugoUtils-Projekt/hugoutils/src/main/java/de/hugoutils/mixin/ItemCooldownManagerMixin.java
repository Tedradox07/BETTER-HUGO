package de.hugoutils.mixin;

import de.hugoutils.feature.CooldownTracker;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers how long a cooldown is; the game itself only exposes the remaining fraction. */
@Mixin(ItemCooldownManager.class)
public class ItemCooldownManagerMixin {
    @Inject(method = "set(Lnet/minecraft/util/Identifier;I)V", at = @At("HEAD"))
    private void hugoutils$rememberDuration(Identifier groupId, int duration, CallbackInfo ci) {
        CooldownTracker.onCooldownSet((ItemCooldownManager) (Object) this, groupId, duration);
    }
}
