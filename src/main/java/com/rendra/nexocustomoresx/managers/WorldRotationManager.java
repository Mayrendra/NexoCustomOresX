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
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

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
    private int nextCycleIndex;
    private boolean initialized;
    private final Set<String> resetsInProgress = ConcurrentHashMap.newKeySet();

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
        nextCycleIndex = Math.floorMod(worldsConfig.getInt("rotation.next_cycle_index", 0), WORLD_POOL.size());
        List<String> saved = worldsConfig.getStringList("rotation.active_worlds");
        List<String> validated = new ArrayList<>();
        for (String name : saved) {
            CustomWorldInfo known = getWorldInfo(name);
            if (known != null && !validated.contains(known.name())) validated.add(known.name());
        }

        activeWorldNames.clear();
        activeWorldNames.addAll(validated);
        long now = System.currentTimeMillis();
        if (validated.size() != 3 || rotationStartTime == 0) {
            if (validated.size() != 3) {
                validated.clear();
                validated.addAll(WORLD_POOL.subList(0, 3).stream().map(CustomWorldInfo::name).toList());
            }
            activeWorldNames.clear();
            activeWorldNames.addAll(validated);
            rotationStartTime = now;
            worldsConfig.set("rotation.start_timestamp", rotationStartTime);
            worldsConfig.set("rotation.active_worlds", activeWorldNames);
            try { worldsConfig.save(worldsFile); }
            catch (IOException e) { plugin.getLogger().severe("[WorldRotation] Failed to save initial worlds.yml state: " + e.getMessage()); }
            applyWorldBordersAndLoad();
        } else if ((now - rotationStartTime) >= ROTATION_DURATION_MS) {
            rotateWorlds(false);
        } else {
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

    public void reloadConfiguration() {
        if (worldsFile.exists()) {
            worldsConfig = YamlConfiguration.loadConfiguration(worldsFile);
            nextCycleIndex = Math.floorMod(worldsConfig.getInt("rotation.next_cycle_index", nextCycleIndex), WORLD_POOL.size());
        }
    }

    public synchronized void rotateWorlds(boolean notifyServer) {
        if (!initialized) {
            plugin.getLogger().warning("Ignoring world rotation request while startup is waiting for Nexo items.");
            return;
        }
        long now = System.currentTimeMillis();

        // 1. Retain one active world and bring the two reserves into the active rotation.
        List<String> previous = new ArrayList<>(activeWorldNames);
        List<String> orderedCurrent = WORLD_POOL.stream().map(CustomWorldInfo::name)
                .filter(previous::contains).toList();
        List<String> reserves = WORLD_POOL.stream().map(CustomWorldInfo::name)
                .filter(name -> !previous.contains(name)).toList();
        activeWorldNames.clear();
        if (orderedCurrent.size() == 3 && reserves.size() == 2) {
            String retained = orderedCurrent.get(Math.floorMod(nextCycleIndex, orderedCurrent.size()));
            activeWorldNames.addAll(reserves);
            activeWorldNames.add(retained);
            activeWorldNames.sort((left, right) -> Integer.compare(indexOfWorld(left), indexOfWorld(right)));
            nextCycleIndex = (nextCycleIndex + 1) % 3;
        } else {
            activeWorldNames.addAll(WORLD_POOL.subList(0, 3).stream().map(CustomWorldInfo::name).toList());
            nextCycleIndex = 0;
        }

        // Only evacuate players from the two worlds that are actually closing.
        Location spawnLoc = getSafeSpawn();
        for (String expiring : previous) {
            if (activeWorldNames.contains(expiring)) continue;
            World world = Bukkit.getWorld(expiring);
            if (world == null) continue;
            for (Player player : new ArrayList<>(world.getPlayers())) {
                player.teleport(spawnLoc);
                player.showTitle(Title.title(
                        Component.text("WORLD ROTATION", NamedTextColor.GOLD, TextDecoration.BOLD),
                        Component.text("This island is rotating out; you were moved safely.", NamedTextColor.GRAY),
                        Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(2000), Duration.ofMillis(400))
                ));
            }
        }

        rotationStartTime = now;

        // 3. Save to worlds.yml
        worldsConfig.set("rotation.start_timestamp", rotationStartTime);
        worldsConfig.set("rotation.active_worlds", activeWorldNames);
        worldsConfig.set("rotation.next_cycle_index", nextCycleIndex);
        try {
            worldsConfig.save(worldsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("[WorldRotation] Failed to save worlds.yml: " + e.getMessage());
        }

        if (plugin.getResetConfig().getBoolean("on_rotation", true)) {
            List<String> closingWorlds = previous.stream().filter(name -> !activeWorldNames.contains(name)).toList();
            WorldPregenManager pregen = plugin.getWorldPregenManager();
            boolean resumePregen = pregen != null && pregen.isRunning();
            if (resumePregen) pregen.cancel();
            if (closingWorlds.isEmpty()) {
                restartPregenIfNeeded(resumePregen);
            } else {
                AtomicInteger remainingResets = new AtomicInteger(closingWorlds.size());
                closingWorlds.forEach(name -> resetWorld(name, false, success -> {
                    if (!success) plugin.getLogger().severe("[WorldReset] Could not reset " + name + "; it will retain its previous terrain until a later reset.");
                    if (remainingResets.decrementAndGet() == 0) restartPregenIfNeeded(resumePregen);
                }));
            }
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
                ensureWorldLoaded(name);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    /** Load a strictly whitelisted world, applying its theme generator, spawn, border and ore populator. */
    public World ensureWorldLoaded(String name) {
        CustomWorldInfo known = getWorldInfo(name);
        if (known == null) return null;
        World world = Bukkit.getWorld(known.name());
        if (world == null) {
            plugin.getLogger().info("[WorldRotation] Loading custom world: " + known.name());
            int coast = plugin.getWorldgenConfig().getInt("island.coast_width", 280);
            int sea = plugin.getWorldgenConfig().getInt("island.sea_level", 63);
            WorldCreator creator = new WorldCreator(known.name())
                    .seed(seedForWorld(known.name()))
                    .generator(new ThemedChunkGenerator(plugin, known.name(), (int) MAX_BORDER_SIZE, coast, sea));
            world = Bukkit.createWorld(creator);
        }
        if (world == null) return null;
        world.getWorldBorder().setCenter(0.0, 0.0);
        world.getWorldBorder().setSize(MAX_BORDER_SIZE);
        world.getWorldBorder().setWarningDistance(25);
        world.getPopulators().removeIf(populator -> populator instanceof CustomOrePopulator);
        world.getPopulators().add(new CustomOrePopulator(plugin));
        int spawnX = worldsConfig.getInt("worlds_pool." + known.name() + ".spawn_x", 0);
        int spawnZ = worldsConfig.getInt("worlds_pool." + known.name() + ".spawn_z", 0);
        int defaultY = world.getHighestBlockYAt(spawnX, spawnZ, org.bukkit.HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
        int configuredSpawnY = worldsConfig.getInt("worlds_pool." + known.name() + ".spawn_y", defaultY);
        // A stale/invalid configured Y (older defaults included -1) must never place
        // players underground or into the void. Managed-world spawns are surface-safe.
        int spawnY = configuredSpawnY < defaultY ? defaultY : configuredSpawnY;
        if (spawnY != configuredSpawnY) {
            worldsConfig.set("worlds_pool." + known.name() + ".spawn_y", spawnY);
            try { worldsConfig.save(worldsFile); }
            catch (IOException e) { plugin.getLogger().warning("[WorldRotation] Could not persist corrected safe spawn height for " + known.name() + ": " + e.getMessage()); }
        }
        float spawnYaw = (float) worldsConfig.getDouble("worlds_pool." + known.name() + ".spawn_yaw", 0.0);
        float spawnPitch = (float) worldsConfig.getDouble("worlds_pool." + known.name() + ".spawn_pitch", 0.0);
        world.setSpawnLocation(new Location(world, spawnX, spawnY, spawnZ, spawnYaw, spawnPitch));
        return world;
    }

    /** Persist a safe spawn selected by an operator inside one of the five managed worlds. */
    public boolean setManagedSpawn(Location location) {
        if (location == null || location.getWorld() == null || worldsConfig == null) return false;
        CustomWorldInfo known = getWorldInfo(location.getWorld().getName());
        if (known == null) return false;
        int x = location.getBlockX();
        int z = location.getBlockZ();
        int y = location.getWorld().getHighestBlockYAt(x, z, org.bukkit.HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
        String path = "worlds_pool." + known.name() + ".";
        worldsConfig.set(path + "spawn_x", x);
        worldsConfig.set(path + "spawn_y", y);
        worldsConfig.set(path + "spawn_z", z);
        worldsConfig.set(path + "spawn_yaw", location.getYaw());
        worldsConfig.set(path + "spawn_pitch", location.getPitch());
        try {
            worldsConfig.save(worldsFile);
            location.getWorld().setSpawnLocation(new Location(location.getWorld(), x, y, z, location.getYaw(), location.getPitch()));
            return true;
        } catch (IOException ex) {
            plugin.getLogger().severe("[WorldRotation] Could not save spawn for " + known.name() + ": " + ex.getMessage());
            return false;
        }
    }

    /** Reset one known ore world only after saving/unloading it; disk work runs off the server thread. */
    public void resetWorld(String worldName, boolean reopenIfActive, Consumer<Boolean> completion) {
        CustomWorldInfo known = getWorldInfo(worldName);
        if (known == null || !resetsInProgress.add(known.name())) {
            completion.accept(false);
            return;
        }
        WorldPregenManager pregen = plugin.getWorldPregenManager();
        if (pregen != null && pregen.isGeneratingWorld(known.name())) {
            plugin.getLogger().info("[WorldReset] Waiting for the in-flight chunk request before resetting " + known.name() + ".");
            pregen.stopAndWait().whenComplete((unused, error) -> {
                if (!plugin.isEnabled()) {
                    resetsInProgress.remove(known.name());
                    return;
                }
                Bukkit.getScheduler().runTask(plugin, () -> resetWorldAfterPregen(known, reopenIfActive, completion));
            });
            return;
        }
        resetWorldAfterPregen(known, reopenIfActive, completion);
    }

    private void resetWorldAfterPregen(CustomWorldInfo known, boolean reopenIfActive, Consumer<Boolean> completion) {
        if (plugin.getWorldPregenManager() != null) plugin.getWorldPregenManager().clearProgress(known.name());
        World world = Bukkit.getWorld(known.name());
        Path worldFolder = world == null ? resolveWorldFolder(known.name()) : world.getWorldFolder().toPath();
        if (world != null) {
            Location safe = getSafeSpawn();
            for (Player player : new ArrayList<>(world.getPlayers())) player.teleport(safe);
            if (!world.getPlayers().isEmpty() || !Bukkit.unloadWorld(world, true)) {
                resetsInProgress.remove(known.name());
                completion.accept(false);
                return;
            }
        }

        Path container = Bukkit.getWorldContainer().toPath().toAbsolutePath().normalize();
        Path target = worldFolder.toAbsolutePath().normalize();
        if (!isAllowedWorldFolder(target, container, known.name()) || Files.isSymbolicLink(target)) {
            plugin.getLogger().severe("[WorldReset] Refusing to reset " + known.name() + ": its resolved world folder is outside the expected server world paths.");
            resetsInProgress.remove(known.name());
            completion.accept(false);
            return;
        }
        boolean keepBackup = plugin.getResetConfig().getBoolean("keep_one_backup", false);
        Path backupRoot = container.resolve(".nexocustomoresx-reset-backups");
        Path backup = backupRoot.resolve(known.name() + "-" + Instant.now().toEpochMilli());
        Path retired = container.resolve(".nexocustomoresx-resetting-" + known.name() + "-" + Instant.now().toEpochMilli());
        Runnable resetOnDisk = () -> CompletableFuture.runAsync(() -> {
            try {
                if (!Files.exists(target)) return;
                if (keepBackup) {
                    Files.createDirectories(backupRoot);
                    Files.move(target, backup);
                } else {
                    Files.move(target, retired);
                    try (var paths = Files.walk(retired)) {
                        paths.sorted(Collections.reverseOrder()).forEach(path -> {
                            try { Files.deleteIfExists(path); }
                            catch (IOException e) { throw new java.io.UncheckedIOException(e); }
                        });
                    }
                }
                if (keepBackup) {
                    try (var backups = Files.list(backupRoot)) {
                        backups.filter(path -> path.getFileName().toString().startsWith(known.name() + "-"))
                                .filter(path -> !path.equals(backup))
                                .forEach(path -> {
                                    try (var children = Files.walk(path)) {
                                        children.sorted(Collections.reverseOrder()).forEach(child -> {
                                            try { Files.deleteIfExists(child); }
                                            catch (IOException e) { throw new java.io.UncheckedIOException(e); }
                                        });
                                    } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
                                });
                    }
                }
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }).whenComplete((unused, error) -> {
            if (!plugin.isEnabled()) {
                resetsInProgress.remove(known.name());
                return;
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
            resetsInProgress.remove(known.name());
            if (error != null) {
                plugin.getLogger().severe("[WorldReset] Failed resetting " + known.name() + ": " + error.getMessage());
                completion.accept(false);
                return;
            }
            plugin.getLogger().info("[WorldReset] Reset complete for " + known.name() + (keepBackup ? " (one backup retained)." : "."));
            if (reopenIfActive && isWorldActive(known.name())) ensureWorldLoaded(known.name());
            completion.accept(true);
            });
        });
        // Paper persists chunks asynchronously. Give its region-file queue time to
        // drain after unload before moving/deleting this world's directory.
        Bukkit.getScheduler().runTaskLater(plugin, resetOnDisk, 100L);
    }

    /**
     * Paper stores Bukkit-created secondary worlds under the primary world's
     * dimensions/minecraft directory. Older servers use a direct child of the
     * world container. Resolve the actual existing location before reset.
     */
    private Path resolveWorldFolder(String worldName) {
        Path container = Bukkit.getWorldContainer().toPath().toAbsolutePath().normalize();
        Path legacy = container.resolve(worldName).normalize();
        Path primary = Bukkit.getWorlds().stream().findFirst()
                .map(w -> w.getWorldFolder().toPath().toAbsolutePath().normalize()).orElse(container.resolve("world"));
        Path dimension = primary.resolve("dimensions").resolve("minecraft").resolve(worldName).normalize();
        if (Files.exists(dimension)) return dimension;
        if (Files.exists(legacy)) return legacy;
        return dimension;
    }

    private boolean isAllowedWorldFolder(Path target, Path container, String worldName) {
        if (!target.getFileName().toString().equals(worldName)) return false;
        if (target.getParent().equals(container)) return true;
        Path primary = Bukkit.getWorlds().stream().findFirst()
                .map(w -> w.getWorldFolder().toPath().toAbsolutePath().normalize()).orElse(container.resolve("world"));
        return target.getParent().equals(primary.resolve("dimensions").resolve("minecraft"));
    }

    /** Reset all five worlds one at a time to limit simultaneous disk I/O. */
    public void resetAllWorlds(Consumer<Boolean> completion) {
        resetNextWorld(0, true, completion);
    }

    private void resetNextWorld(int index, boolean allSucceeded, Consumer<Boolean> completion) {
        if (index >= WORLD_POOL.size()) {
            applyWorldBordersAndLoad();
            completion.accept(allSucceeded);
            return;
        }
        String name = WORLD_POOL.get(index).name();
        resetWorld(name, false, success -> resetNextWorld(index + 1, allSucceeded && success, completion));
    }

    public boolean isResetInProgress(String worldName) { return resetsInProgress.contains(worldName); }

    public List<String> getWorldNames() { return WORLD_POOL.stream().map(CustomWorldInfo::name).toList(); }

    private int indexOfWorld(String name) {
        for (int i = 0; i < WORLD_POOL.size(); i++) if (WORLD_POOL.get(i).name().equals(name)) return i;
        return Integer.MAX_VALUE;
    }

    private long seedForWorld(String name) {
        long hash = 0xcbf29ce484222325L;
        for (byte value : name.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            hash = (hash ^ (value & 0xffL)) * 0x100000001b3L;
        }
        return hash;
    }

    private void restartPregenIfNeeded(boolean wasRunning) {
        if (wasRunning && plugin.isEnabled() && plugin.getWorldgenConfig().getBoolean("pregen.auto_start", false)) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.getWorldPregenManager().start("all"), 20L);
        }
    }

    public boolean isWorldActive(String worldName) {
        CustomWorldInfo known = getWorldInfo(worldName);
        return known != null && activeWorldNames.contains(known.name());
    }

    public List<String> getActiveWorldNames() {
        return activeWorldNames.stream()
                .filter(name -> getWorldInfo(name) != null)
                .toList();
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

