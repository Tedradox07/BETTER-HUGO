package de.hugoutils.feature;

import de.hugoutils.Texts;
import de.hugoutils.config.ModConfig;
import de.hugoutils.hud.HudRow;
import de.hugoutils.logic.Format;
import de.hugoutils.logic.RateTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Items per minute and hour. Time with an open inventory or container is not measured. */
public final class FarmFeature {
    public static final RateTracker TRACKER = new RateTracker();
    private static int grace;
    private static ClientPlayerEntity lastPlayer;

    private FarmFeature() {
    }

    public static void onJoin() {
        grace = 40;
    }

    public static void tick(MinecraftClient client) {
        if (!TRACKER.isRunning() || client.isPaused()) {
            return;
        }
        ClientPlayerEntity player = client.player;
        if (player == null || !ModConfig.get().farmEnabled) {
            TRACKER.tick(Map.of(), false);
            return;
        }
        if (player != lastPlayer) {
            lastPlayer = player;
            grace = Math.max(grace, 40);
        }
        if (client.currentScreen instanceof HandledScreen<?>) {
            // Items moved out of a chest are not farmed; wait a moment after closing too.
            grace = Math.max(grace, 10);
        }
        boolean countable = grace == 0;
        if (grace > 0) {
            grace--;
        }
        TRACKER.tick(Inventories.counts(player), countable);
    }

    public static List<HudRow> rows() {
        if (!ModConfig.get().farmEnabled || (!TRACKER.isRunning() && TRACKER.seconds() == 0)) {
            return List.of();
        }
        boolean german = Texts.german();
        List<HudRow> rows = new ArrayList<>();
        rows.add(HudRow.of(Texts.tr("hugoutils.farm.items"), Format.number(TRACKER.items(), german)));
        rows.add(HudRow.of(Texts.tr("hugoutils.farm.per_minute"),
                Format.number(Math.round(TRACKER.perMinute() * 10) / 10.0, german)));
        rows.add(HudRow.of(Texts.tr("hugoutils.farm.per_hour"),
                Format.number(Math.round(TRACKER.perHour()), german)));
        rows.add(HudRow.of(Texts.tr("hugoutils.farm.time"), Format.time(TRACKER.seconds())));
        if (!TRACKER.isRunning()) {
            rows.add(HudRow.of(Texts.tr("hugoutils.farm.stopped"), ""));
        }
        return rows;
    }
}
