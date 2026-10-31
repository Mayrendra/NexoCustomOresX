package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Manages the 24-Hour World Rotation System for the 5 Custom Ore Worlds.
 * Exactly 3 worlds are open simultaneously with a strict 5000x5000 World Border.
 * After 24 hours, active worlds close and are replaced by 3 different worlds from the pool.
 */
public class WorldRotationManager {

    private final NexoCustomOresX plugin;
    private final File worldsFile;
    private FileConfiguration worldsConfig;

    public static final long ROTATION_DURATION_MS = 24L * 60L * 60L * 1000L; // 24 Hours
    public static final double MAX_BORDER_SIZE = 5000.0; // 5000x5000 Maximum Boundary

    // The Pool of 5 Thematic Custom Ore Worlds
    private final List<CustomWorldInfo> WORLD_POOL = List.of(
            new CustomWorldInfo("world_aurium_highlands", "Aurium Highlands", "<gradient:#FFE040:#DF9B00>Aurium Highlands</gradient>",
                    "Everywhere, surface down to Y 0. Tier 2 Weapons & all Rough Gems.", "aurium_ore"),
            new CustomWorldInfo("world_sunstone_barrens", "Sunstone Barrens", "<gradient:#FF5500:#FFDD66>Sunstone Barrens</gradient>",
                    "Deserts & Badlands. Tier 3 Weapons & Attack Gems.", "sunstone_ore"),
            new CustomWorldInfo("world_moonstone_caverns", "Moonstone Caverns", "<gradient:#A0F0FF:#FFFFFF>Moonstone Caverns</gradient>",
                    "Deep caves (more at night). Defense Gems & Armor.", "moonstone_ore"),
            new CustomWorldInfo("world_frostite_glacier", "Frostite Glacier", "<gradient:#DFF6FF:#5EC4FF>Frostite Glacier</gradient>",
                    "Tundra & Ice Mountains. Control Gems (Slow, Freeze CC).", "frostite_ore"),
            new CustomWorldInfo("world_voidite_abyss", "Voidite Abyss", "<gradient:#9D4EDD:#E0AAFF>Voidite Abyss</gradient>",
                    "Deepest (below Y -40), rare. Tier 4 Weapons & Radiant Gems.", "voidite_ore")
    );

    private final List<String> activeWorldNames = new ArrayList<>();
    private long rotationStartTime;
    private boolean initialized;

    public WorldRotationManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
        this.worldsFile = new File(plugin.getDataFolder(), "worlds.yml");
    }

    public void initialize() {
        if (initialized) return;
        initialized = true;
        if (!worldsFile.exists()) {
            plugin.saveResource("worlds.yml", false);
        }
        worldsConfig = YamlConfiguration.loadConfiguration(worldsFile);

        rotationStartTime = worldsConfig.getLong("rotation.start_timestamp", 0);
        List<String> saved = worldsConfig.getStringList("rotation.active_worlds");

        long now = System.currentTimeMillis();
        if (saved.size() != 3 || (now - rotationStartTime) >= ROTATION_DURATION_MS || rotationStartTime == 0) {
            rotateWorlds(false);
        } else {
            activeWorldNames.clear();
            activeWorldNames.addAll(saved);
            applyWorldBordersAndLoad();
        }

        // Periodic check every minute
        new org.bukkit.scheduler.BukkitRunnable() {
            @Override public void run() {
                if ((System.currentTimeMillis() - rotationStartTime) >= ROTATION_DURATION_MS) {
                    rotateWorlds(true);
                }
            }
        }.runTaskTimer(plugin, 1200L, 1200L);
    }

    public synchronized void rotateWorlds(boolean notifyServer) {
        if (!initialized) {
            plugin.getLogger().warning("Ignoring world rotation request while startup is waiting for Nexo items.");
            return;
        }
        long now = System.currentTimeMillis();

        // 1. Evacuate players from expiring worlds to main safe spawn
        Location spawnLoc = getSafeSpawn();
        for (String activeName : activeWorldNames) {
            World w = Bukkit.getWorld(activeName);
            if (w != null) {
                for (Player p : w.getPlayers()) {
                    p.teleport(spawnLoc);
                    p.showTitle(Title.title(
                            Component.text("WORLD ROTATION", NamedTextColor.GOLD, TextDecoration.BOLD),
                            Component.text("The 24h cycle expired! Evacuated safely.", NamedTextColor.GRAY),
                            Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(2000), Duration.ofMillis(400))
                    ));
                }
            }
        }

        // 2. Select next 3 worlds from the 5-world pool
        List<CustomWorldInfo> poolCopy = new ArrayList<>(WORLD_POOL);
        Collections.shuffle(poolCopy);

        activeWorldNames.clear();
        for (int i = 0; i < 3; i++) {
            activeWorldNames.add(poolCopy.get(i).name());
        }

        rotationStartTime = now;

        // 3. Save to worlds.yml
        worldsConfig.set("rotation.start_timestamp", rotationStartTime);
        worldsConfig.set("rotation.active_worlds", activeWorldNames);
        try {
            worldsConfig.save(worldsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("[WorldRotation] Failed to save worlds.yml: " + e.getMessage());
        }

        // 4. Load worlds, inject populator, and set 5000x5000 border
        applyWorldBordersAndLoad();

        // 5. Broadcast to server
        if (notifyServer) {
            Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
            Bukkit.broadcast(Component.text("✦ [NexoCustomOresX] 24-HOUR WORLD ROTATION COMPLETE ✦", NamedTextColor.GOLD, TextDecoration.BOLD));
            Bukkit.broadcast(Component.text("Three new custom worlds are now unlocked for the next 24 Hours:", NamedTextColor.YELLOW));
            for (String worldName : activeWorldNames) {
                CustomWorldInfo info = getWorldInfo(worldName);
                Bukkit.broadcast(Component.text("  • " + (info != null ? info.displayName() : worldName) + " (Max Border: 5000x5000)", NamedTextColor.AQUA));
            }
            Bukkit.broadcast(Component.text("Use /customores worlds to connect and teleport!", NamedTextColor.GREEN));
            Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
        }
    }

    private void applyWorldBordersAndLoad() {
        List<String> worldsToLoad = new ArrayList<>(activeWorldNames);
        new org.bukkit.scheduler.BukkitRunnable() {
            private int index;

            @Override
            public void run() {
                if (index >= worldsToLoad.size()) {
                    cancel();
                    return;
                }
                String name = worldsToLoad.get(index++);
                World world = Bukkit.getWorld(name);
                if (world == null) {
                    plugin.getLogger().info("[WorldRotation] Loading custom world: " + name);
                    world = Bukkit.createWorld(new WorldCreator(name)
                            .keepSpawnLoaded(net.kyori.adventure.util.TriState.FALSE));
                }
                if (world != null) {
                    WorldBorder border = world.getWorldBorder();
                    border.setCenter(0.0, 0.0);
                    border.setSize(MAX_BORDER_SIZE);
                    border.setWarningDistance(25);
                    world.getPopulators().removeIf(p -> p instanceof CustomOrePopulator);
                    world.getPopulators().add(new CustomOrePopulator(plugin));
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    public boolean isWorldActive(String worldName) {
        return activeWorldNames.contains(worldName);
    }

    public List<String> getActiveWorldNames() {
        return Collections.unmodifiableList(activeWorldNames);
    }

    public CustomWorldInfo getWorldInfo(String worldName) {
        for (CustomWorldInfo info : WORLD_POOL) {
            if (info.name().equalsIgnoreCase(worldName)) {
                return info;
            }
        }
        return null;
    }

    public List<CustomWorldInfo> getActiveWorldInfos() {
        List<CustomWorldInfo> list = new ArrayList<>();
        for (String name : activeWorldNames) {
            CustomWorldInfo info = getWorldInfo(name);
            if (info != null) list.add(info);
        }
        return list;
    }

    public long getRemainingMillis() {
        long elapsed = System.currentTimeMillis() - rotationStartTime;
        return Math.max(0, ROTATION_DURATION_MS - elapsed);
    }

    public String getFormattedRemainingTime() {
        long millis = getRemainingMillis();
        long hours = millis / (1000 * 60 * 60);
        long minutes = (millis % (1000 * 60 * 60)) / (1000 * 60);
        return String.format("%02dh %02dm", hours, minutes);
    }

    public Location getSafeSpawn() {
        World defaultWorld = Bukkit.getWorlds().get(0);
        return defaultWorld.getSpawnLocation();
    }

    public void shutdown() {
        for (World world : Bukkit.getWorlds()) {
            world.getPopulators().removeIf(populator -> populator instanceof CustomOrePopulator);
        }
    }

    public record CustomWorldInfo(String name, String displayName, String miniMessageName, String description, String primaryOre) {}
}
