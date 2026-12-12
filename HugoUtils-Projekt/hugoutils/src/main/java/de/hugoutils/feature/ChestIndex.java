package de.hugoutils.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.hugoutils.HugoUtilsClient;
import de.hugoutils.Texts;
import de.hugoutils.config.ModConfig;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Remembers what the player saw in chests and barrels they opened themselves.
 * Nothing is scanned and nothing is drawn into the world.
 */
public final class ChestIndex {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long OPEN_TIMEOUT_MS = 2000;

    public static final class Stored {
        public String name = "";
        public long count;
    }

    public static final class Entry {
        public String server = "";
        public String dimension = "";
        public int x;
        public int y;
        public int z;
        public Map<String, Stored> items = new LinkedHashMap<>();
    }

    private static final class Data {
        List<Entry> entries = new ArrayList<>();
    }

    private record Click(BlockPos pos, BlockPos otherHalf, String dimension, int rows, long time) {
    }

    private static Data data;
    private static Click lastClick;

    private ChestIndex() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide()) {
                onUseBlock(world.getBlockState(hit.getBlockPos()), hit.getBlockPos(), dimensionOf(world),
                        player.isShiftKeyDown() && !player.getItemInHand(hand).isEmpty());
            }
            return InteractionResult.PASS;
        });
        // A command such as /ah opens a menu that must not be mistaken for the chest.
        ClientSendMessageEvents.COMMAND.register(command -> lastClick = null);
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof ContainerScreen container)) {
                return;
            }
            ChestMenu handler = container.getMenu();
            Click click = lastClick;
            lastClick = null;
            if (click == null || !ModConfig.get().chestIndexEnabled || handler.getRowCount() != click.rows()
                    || System.currentTimeMillis() - click.time() > OPEN_TIMEOUT_MS) {
                return;
            }
            long opened = System.currentTimeMillis();
            // Saved on closing, so the index shows what was left inside.
            ScreenEvents.remove(screen).register(current -> {
                if (System.currentTimeMillis() - opened >= 100) {
                    store(client, click, handler);
                }
            });
        });
    }

    /** "minecraft:overworld" from the level's dimension key. */
    private static String dimensionOf(Level level) {
        String text = level.dimension().toString();
        return text.substring(text.lastIndexOf('/') + 1).replace("]", "").trim();
    }

    private static void onUseBlock(BlockState state, BlockPos pos, String dimension, boolean placing) {
        if (placing) {
            return;
        }
        BlockPos other = null;
        int rows = 3;
        if (state.getBlock() instanceof ChestBlock) {
            if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                other = pos.relative(ChestBlock.getConnectedDirection(state)).immutable();
                rows = 6;
            }
        } else if (!(state.getBlock() instanceof BarrelBlock)) {
            return;
        }
        lastClick = new Click(pos.immutable(), other, dimension, rows, System.currentTimeMillis());
    }

    private static String serverKey(Minecraft client) {
        ServerData server = client.getCurrentServer();
        if (server != null) {
            return server.ip.toLowerCase(Locale.ROOT);
        }
        return client.isSingleplayer() ? "singleplayer" : "unknown";
    }

    private static void store(Minecraft client, Click click, ChestMenu handler) {
        Entry entry = new Entry();
        entry.server = serverKey(client);
        entry.dimension = click.dimension();
        // Both halves of a double chest share one entry.
        BlockPos pos = click.pos();
        if (click.otherHalf() != null && click.otherHalf().asLong() < pos.asLong()) {
            pos = click.otherHalf();
        }
        entry.x = pos.getX();
        entry.y = pos.getY();
        entry.z = pos.getZ();

        for (int i = 0; i < handler.getRowCount() * 9; i++) {
            ItemStack stack = handler.getSlot(i).getItem();
            if (stack.isEmpty()) {
                continue;
            }
            add(entry, stack);
            ItemContainerContents inside = stack.get(DataComponents.CONTAINER);
            if (inside != null) {
                for (ItemStack content : inside.nonEmptyItems()) {
                    add(entry, content);
                }
            }
        }

        Data current = data();
        current.entries.removeIf(old -> sameBlock(old, entry, click.pos())
                || (click.otherHalf() != null && sameBlock(old, entry, click.otherHalf())));
        if (!entry.items.isEmpty()) {
            current.entries.add(entry);
        }
        save();
    }

    private static boolean sameBlock(Entry old, Entry fresh, BlockPos pos) {
        return old.server.equals(fresh.server) && old.dimension.equals(fresh.dimension)
                && old.x == pos.getX() && old.y == pos.getY() && old.z == pos.getZ();
    }

    private static void add(Entry entry, ItemStack stack) {
        Stored stored = entry.items.computeIfAbsent(Texts.shortId(stack), id -> new Stored());
        stored.name = stack.getHoverName().getString();
        stored.count += stack.getCount();
    }

    /** A search hit: where it is and how many matching items were seen there. */
    public record Hit(Entry entry, long count, double distance) {
    }

    /** Matches in chests of the current server, same dimension and nearest first. */
    public static List<Hit> search(Minecraft client, String query) {
        String needle = query.toLowerCase(Locale.ROOT).trim();
        String idNeedle = needle.replace("minecraft:", "").replace(' ', '_');
        String server = serverKey(client);
        String dimension = client.level == null ? "" : dimensionOf(client.level);
        List<Hit> hits = new ArrayList<>();
        for (Entry entry : data().entries) {
            if (!entry.server.equals(server)) {
                continue;
            }
            long count = 0;
            for (Map.Entry<String, Stored> item : entry.items.entrySet()) {
                if (item.getKey().contains(idNeedle)
                        || item.getValue().name.toLowerCase(Locale.ROOT).contains(needle)) {
                    count += item.getValue().count;
                }
            }
            if (count > 0) {
                double distance = Double.MAX_VALUE;
                if (client.player != null && entry.dimension.equals(dimension)) {
                    double dx = entry.x + 0.5 - client.player.getX();
                    double dy = entry.y + 0.5 - client.player.getY();
                    double dz = entry.z + 0.5 - client.player.getZ();
                    distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                }
                hits.add(new Hit(entry, count, distance));
            }
        }
        hits.sort(Comparator.comparingDouble(Hit::distance));
        return hits;
    }

    /** Forgets all chests of the current server. */
    public static int clear(Minecraft client) {
        String server = serverKey(client);
        int before = data().entries.size();
        data().entries.removeIf(entry -> entry.server.equals(server));
        save();
        return before - data().entries.size();
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("hugoutils-chests.json");
    }

    private static Data data() {
        if (data == null) {
            data = new Data();
            if (Files.exists(path())) {
                try {
                    Data loaded = GSON.fromJson(Files.readString(path(), StandardCharsets.UTF_8), Data.class);
                    if (loaded != null && loaded.entries != null) {
                        data = loaded;
                    }
                } catch (IOException | RuntimeException e) {
                    HugoUtilsClient.LOGGER.warn("Could not read chest index", e);
                    try {
                        Files.copy(path(), path().resolveSibling("hugoutils-chests.json.broken"),
                                StandardCopyOption.REPLACE_EXISTING);
                    } catch (IOException copyError) {
                        HugoUtilsClient.LOGGER.warn("Could not back up chest index", copyError);
                    }
                }
            }
        }
        return data;
    }

    private static void save() {
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(data()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            HugoUtilsClient.LOGGER.warn("Could not save chest index", e);
        }
    }
}
