package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Throttled Paper async chunk pre-generation for the five finite ore islands. */
public final class WorldPregenManager {
    private static final List<String> WORLD_NAMES = List.of(
            "world_aurium_highlands", "world_frostite_glacier", "world_moonstone_caverns",
            "world_sunstone_barrens", "world_voidite_abyss");
    private final NexoCustomOresX plugin;
    private final WorldRotationManager worlds;
    private final File progressFile;
    private final Deque<String> queue = new ArrayDeque<>();
    private BukkitTask task;
    private String currentWorld;
    private int cursorX;
    private int cursorZ;
    private long completed;
    private long sinceSave;
    private boolean inFlight;
    private volatile CompletableFuture<?> inFlightFuture;
    private int generation;
    private int consecutiveFailures;
    private final Set<String> writableWorlds = new HashSet<>();

    public WorldPregenManager(NexoCustomOresX plugin, WorldRotationManager worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
        this.progressFile = new File(plugin.getDataFolder(), "worldgen-progress.yml");
    }

    public boolean start(String requested) {
        if (isRunning()) return false;
        List<String> names = requested.equalsIgnoreCase("all") ? WORLD_NAMES : List.of(requested);
        for (String name : names) {
            if (WORLD_NAMES.stream().noneMatch(allowed -> allowed.equalsIgnoreCase(name))) return false;
            queue.addLast(WORLD_NAMES.stream().filter(allowed -> allowed.equalsIgnoreCase(name)).findFirst().orElseThrow());
        }
        generation++;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L,
                Math.max(1L, plugin.getWorldgenConfig().getLong("pregen.interval_ticks", 2L)));
        return true;
    }

    private void tick() {
        if (inFlight) return;
        if (currentWorld == null) {
            if (queue.isEmpty()) {
                finishRun();
                return;
            }
            currentWorld = queue.removeFirst();
            loadCursor(currentWorld);
            if (worlds.ensureWorldLoaded(currentWorld) == null) {
                plugin.getLogger().severe("[WorldGen] Could not load whitelisted world " + currentWorld + "; skipping it.");
                currentWorld = null;
                return;
            }
        }

        int min = (int) Math.floor(-WorldRotationManager.MAX_BORDER_SIZE / 2.0 / 16.0);
        int max = (int) Math.floor((WorldRotationManager.MAX_BORDER_SIZE / 2.0 - 1.0) / 16.0);
        if (cursorX > max) {
            finishWorld();
            return;
        }

        World world = Bukkit.getWorld(currentWorld);
        if (world == null) {
            plugin.getLogger().severe("[WorldGen] World unloaded during pre-generation: " + currentWorld);
            currentWorld = null;
            return;
        }
        if (!writableWorlds.contains(currentWorld) && !verifyWorldStorage(world)) {
            cancel();
            return;
        }

        final int requestedX = cursorX;
        final int requestedZ = cursorZ;
        final String requestedWorld = currentWorld;
        final int runId = generation;
        inFlight = true;
        CompletableFuture<org.bukkit.Chunk> request = world.getChunkAtAsync(requestedX, requestedZ, true);
        inFlightFuture = request;
        request.whenComplete((chunk, error) -> {
            if (inFlightFuture == request) inFlightFuture = null;
            if (!plugin.isEnabled()) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (runId != generation) return;
                inFlight = false;
                if (error != null) {
                    Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
                    plugin.getLogger().severe("[WorldGen] Chunk " + requestedX + "," + requestedZ + " failed in " + requestedWorld + ": " + cause.getMessage());
                    if (++consecutiveFailures >= 3) {
                        plugin.getLogger().severe("[WorldGen] Stopping after three consecutive chunk failures; saved cursor will be retried later.");
                        cancel();
                    }
                    return;
                }
                consecutiveFailures = 0;
                completed++;
                sinceSave++;
                if (cursorZ >= max) {
                    cursorZ = min;
                    cursorX++;
                } else {
                    cursorZ++;
                }
                if (sinceSave >= Math.max(16, plugin.getWorldgenConfig().getInt("pregen.progress_save_every_chunks", 256))) {
                    saveCursor(requestedWorld);
                }
            });
        });
    }

    /** Stop before chunk requests if Paper cannot write the same entity-region folder it will use. */
    private boolean verifyWorldStorage(World world) {
        Path entityFolder = world.getWorldFolder().toPath().resolve("entities");
        Path probe = null;
        try {
            Files.createDirectories(entityFolder);
            probe = Files.createTempFile(entityFolder, ".nexocustomoresx-write-check-", ".tmp");
            Files.deleteIfExists(probe);
            writableWorlds.add(world.getName());
            return true;
        } catch (IOException | SecurityException error) {
            if (probe != null) {
                try { Files.deleteIfExists(probe); } catch (IOException ignored) { }
            }
            plugin.getLogger().severe("[WorldGen] Cannot write to " + entityFolder.toAbsolutePath()
                    + ". Pre-generation stopped to prevent repeated chunk I/O errors. Check server-user ownership, directory permissions, and whether another server process holds the world.");
            return false;
        }
    }

    private void finishWorld() {
        String finished = currentWorld;
        World world = Bukkit.getWorld(finished);
        saveCursor(finished);
        if (world != null) {
            if (!worlds.isWorldActive(finished) && world.getPlayers().isEmpty()) {
                Bukkit.unloadWorld(world, true);
            }
        }
        plugin.getLogger().info("[WorldGen] Completed 5000x5000 chunk pre-generation for " + finished + " (" + completed + " chunks total).");
        currentWorld = null;
    }

    private void finishRun() {
        saveCursor(null);
        if (task != null) task.cancel();
        task = null;
        currentWorld = null;
        plugin.getLogger().info("[WorldGen] All queued world pre-generation jobs are complete.");
    }

    private void loadCursor(String world) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(progressFile);
        String base = "worlds." + world + ".";
        int min = (int) Math.floor(-WorldRotationManager.MAX_BORDER_SIZE / 2.0 / 16.0);
        cursorX = yaml.getInt(base + "cursor_x", min);
        cursorZ = yaml.getInt(base + "cursor_z", min);
        completed = yaml.getLong(base + "completed_chunks", 0L);
        int max = (int) Math.floor((WorldRotationManager.MAX_BORDER_SIZE / 2.0 - 1.0) / 16.0);
        if (cursorX < min || cursorX > max + 1) {
            cursorX = min;
            cursorZ = min;
            completed = 0;
        } else if (cursorZ < min || cursorZ > max || (cursorX == max + 1 && cursorZ != min)) {
            cursorZ = min;
        }
        completed = Math.max(0, Math.min(completed, (long) (max - min + 1) * (max - min + 1)));
    }

    private void saveCursor(String world) {
        if (world == null && currentWorld == null) return;
        String key = world == null ? currentWorld : world;
        if (key == null) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(progressFile);
        String base = "worlds." + key + ".";
        yaml.set(base + "cursor_x", cursorX);
        yaml.set(base + "cursor_z", cursorZ);
        yaml.set(base + "completed_chunks", completed);
        try {
            File parent = progressFile.getParentFile();
            if (parent != null) parent.mkdirs();
            yaml.save(progressFile);
            sinceSave = 0;
        } catch (IOException e) {
            plugin.getLogger().severe("[WorldGen] Could not persist pre-generation progress: " + e.getMessage());
        }
    }

    public void cancel() {
        generation++;
        inFlight = false;
        if (task != null) task.cancel();
        task = null;
        queue.clear();
        if (currentWorld != null) saveCursor(currentWorld);
        currentWorld = null;
    }

    /** Stop scheduling chunks and complete only after the current Paper chunk request settles. */
    public CompletableFuture<Void> stopAndWait() {
        CompletableFuture<?> pending = inFlightFuture;
        cancel();
        return pending == null ? CompletableFuture.completedFuture(null)
                : pending.handle((chunk, error) -> null);
    }

    public boolean isRunning() { return task != null; }

    public boolean isGeneratingWorld(String worldName) {
        return (currentWorld != null && currentWorld.equalsIgnoreCase(worldName))
                || queue.stream().anyMatch(name -> name.equalsIgnoreCase(worldName));
    }

    public void clearProgress(String worldName) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(progressFile);
        yaml.set("worlds." + worldName, null);
        try {
            File parent = progressFile.getParentFile();
            if (parent != null) parent.mkdirs();
            yaml.save(progressFile);
        } catch (IOException e) {
            plugin.getLogger().severe("[WorldGen] Could not clear reset-world progress: " + e.getMessage());
        }
    }

    public String getStatus() {
        if (!isRunning()) return "Idle. Use /nexocustom worldgen start <world|all> to begin.";
        long total = (long) ((int) Math.floor(-WorldRotationManager.MAX_BORDER_SIZE / 2.0 / 16.0) * -1
                + (int) Math.floor((WorldRotationManager.MAX_BORDER_SIZE / 2.0 - 1.0) / 16.0) + 1);
        total *= total;
        return "Generating " + (currentWorld == null ? "next world" : currentWorld) + ": " + completed
                + "/" + total + " chunks requested; queued=" + queue.size() + (inFlight ? " (chunk in flight)" : "");
    }

    public void shutdown() {
        if (currentWorld != null) saveCursor(currentWorld);
        if (task != null) task.cancel();
        task = null;
        generation++;
    }
}
