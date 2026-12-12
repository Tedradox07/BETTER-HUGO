package de.hugoutils.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.hugoutils.HugoUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig instance = new ModConfig();

    // Unit price tooltip
    public boolean unitPriceEnabled = true;
    public int unitPriceColor = 0xFF55FF55;

    // Shulker summary
    public boolean shulkerEnabled = true;
    public int shulkerHeaderColor = 0xFFFFAA00;
    public int shulkerTextColor = 0xFFAAAAAA;

    // Click protection
    public boolean clickGuardEnabled = true;
    public long clickGuardLimit = 100_000;

    // Durability warning
    public boolean durabilityEnabled = true;
    public boolean durabilitySound = true;
    public int durabilityThreshold = 10;
    public int durabilitySoundCooldown = 10;
    public int durabilityWarningColor = 0xFFFF3333;

    // Cooldowns and effects
    public boolean pearlEnabled = true;
    public boolean appleEnabled = true;
    public boolean enchantedAppleEnabled = true;
    public boolean shieldEnabled = true;
    public boolean strengthEnabled = true;
    public boolean speedEnabled = true;
    public boolean fireResistanceEnabled = true;
    public int appleFallbackSeconds = 0;
    public int enchantedAppleFallbackSeconds = 0;
    public int pearlColor = 0xFF2EC4A6;
    public int appleColor = 0xFFFFD23F;
    public int enchantedAppleColor = 0xFFD86BFF;
    public int shieldColor = 0xFFB0793A;
    public int strengthColor = 0xFFE0453A;
    public int speedColor = 0xFF5BC8F5;
    public int fireResistanceColor = 0xFFFF9A2E;

    // Shopping list
    public boolean shoppingEnabled = true;
    public String goalItem = "";
    public int goalAmount = 0;

    // Farm meter
    public boolean farmEnabled = true;

    // Chest index
    public boolean chestIndexEnabled = true;
    public int searchColor = 0xFF55FFFF;

    // Index of the last applied color scheme (0 = default)
    public int scheme = 0;

    public Map<String, HudStyle> hud = new LinkedHashMap<>();

    public static ModConfig get() {
        return instance;
    }

    public HudStyle style(HudElement element) {
        return hud.computeIfAbsent(element.key, k -> element.defaultStyle());
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("hugoutils.json");
    }

    public static void load() {
        Path path = path();
        if (Files.exists(path)) {
            try {
                ModConfig loaded = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), ModConfig.class);
                if (loaded != null) {
                    instance = loaded;
                }
            } catch (IOException | RuntimeException e) {
                HugoUtilsClient.LOGGER.warn("Could not read config, using defaults", e);
                try {
                    Files.copy(path, path.resolveSibling("hugoutils.json.broken"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException copyError) {
                    HugoUtilsClient.LOGGER.warn("Could not back up broken config", copyError);
                }
            }
        }
        if (instance.hud == null) {
            instance.hud = new LinkedHashMap<>();
        }
        instance.hud.values().removeIf(style -> style == null);
        for (HudElement element : HudElement.values()) {
            instance.style(element);
        }
        if (instance.goalItem == null) {
            instance.goalItem = "";
        }
    }

    public static void save() {
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException e) {
            HugoUtilsClient.LOGGER.warn("Could not save config", e);
        }
    }
}
