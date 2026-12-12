package de.hugoutils;

import com.mojang.blaze3d.platform.InputConstants;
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
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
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

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        KeyMapping openPanel = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.hugoutils.panel", InputConstants.Type.KEYSYM, InputConstants.KEY_K, category));

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                (graphics, deltaTracker) -> HudRenderer.renderHud(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPanel.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new HugoPanelScreen(null));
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
