package de.hugoutils;

import de.hugoutils.config.ModConfig;
import de.hugoutils.feature.ChestIndex;
import de.hugoutils.feature.ClickGuard;
import de.hugoutils.feature.CooldownTracker;
import de.hugoutils.feature.DurabilityFeature;
import de.hugoutils.feature.FarmFeature;
import de.hugoutils.feature.ShoppingFeature;
import de.hugoutils.feature.TooltipFeature;
import de.hugoutils.hud.HudRenderer;
import de.hugoutils.hud.HugoPanelScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HugoUtilsClient implements ClientModInitializer {
    public static final String MOD_ID = "hugoutils";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        ModConfig.load();

        TooltipFeature.register();
        ClickGuard.register();
        ChestIndex.register();

        KeyBinding openPanel = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hugoutils.panel", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.hugoutils"));

        HudRenderCallback.EVENT.register((context, tickCounter) ->
                HudRenderer.renderHud(context, tickCounter.getTickDelta(false)));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPanel.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new HugoPanelScreen(null));
                }
            }
            CooldownTracker.tick(client);
            DurabilityFeature.tick(client);
            FarmFeature.tick(client);
            ShoppingFeature.tick(client);
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            CooldownTracker.reset();
            DurabilityFeature.reset();
            FarmFeature.onJoin();
        });
    }
}
