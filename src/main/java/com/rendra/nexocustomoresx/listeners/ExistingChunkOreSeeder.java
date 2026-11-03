package com.rendra.nexocustomoresx.listeners;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.hooks.NexoHook;
import com.rendra.nexocustomoresx.managers.OreConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Adds a bounded, one-time Nexo ore pass to already-generated managed-world chunks. */
public final class ExistingChunkOreSeeder implements Listener {
    private final NexoCustomOresX plugin;
    private final NamespacedKey seededKey;
    private final ConcurrentLinkedQueue<ChunkKey> pending = new ConcurrentLinkedQueue<>();
    private final Set<ChunkKey> queued = ConcurrentHashMap.newKeySet();
    private boolean taskRunning;

    public ExistingChunkOreSeeder(NexoCustomOresX plugin) {
        this.plugin = plugin;
        this.seededKey = new NamespacedKey(plugin, "legacy_chunk_ore_seeded");
    }

    @EventHandler(ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        if (!event.isNewChunk() && plugin.getWorldRotationManager() != null
                && plugin.getWorldRotationManager().getWorldInfo(event.getWorld().getName()) != null) {
            enqueue(event.getChunk());
        }
    }

    private void enqueue(Chunk chunk) {
        if (chunk.getPersistentDataContainer().has(seededKey, PersistentDataType.BYTE)) return;
        ChunkKey key = new ChunkKey(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
        if (queued.add(key)) pending.offer(key);
        if (!taskRunning) {
            taskRunning = true;
            Bukkit.getScheduler().runTaskTimer(plugin, this::processOne, 1L, 1L);
        }
    }

    private void processOne() {
        ChunkKey key = pending.poll();
        if (key == null) {
            taskRunning = false;
            return;
        }
        queued.remove(key);
        World world = Bukkit.getWorld(key.worldId());
        if (world == null || !world.isChunkLoaded(key.x(), key.z()) || !NexoHook.isItemRegistryReady()) return;
        Chunk chunk = world.getChunkAt(key.x(), key.z());
        if (chunk.getPersistentDataContainer().has(seededKey, PersistentDataType.BYTE)) return;
        String worldName = world.getName().toLowerCase(Locale.ROOT);
        String surfaceId = worldName.contains("aurium") || worldName.contains("highlands") ? "aurium_ore"
                : worldName.contains("sunstone") || worldName.contains("barrens") ? "sunstone_ore"
                : worldName.contains("moonstone") || worldName.contains("caverns") ? "moonstone_ore"
                : worldName.contains("frostite") || worldName.contains("glacier") ? "frostite_ore"
                : worldName.contains("voidite") || worldName.contains("abyss") ? "voidite_ore" : null;
        if (surfaceId == null) return;
        OreConfigManager.OreDefinition surface = plugin.getOreConfigManager().getOreDefinition(surfaceId);
        OreConfigManager.OreDefinition deep = plugin.getOreConfigManager().getOreDefinition(surfaceId.replace("_ore", "_deepslate_ore"));
        long seed = world.getSeed() ^ ((long) key.x() * 341873128712L) ^ ((long) key.z() * 132897987541L);
        Random random = new Random(seed);
        seedVeins(chunk, surface, random, 3);
        seedVeins(chunk, deep, random, 3);
        chunk.getPersistentDataContainer().set(seededKey, PersistentDataType.BYTE, (byte) 1);
    }

    private void seedVeins(Chunk chunk, OreConfigManager.OreDefinition ore, Random random, int attempts) {
        if (ore == null || !ore.enabled() || NexoHook.getBlockData(ore.id()) == null) return;
        int minY = Math.max(chunk.getWorld().getMinHeight(), ore.minY());
        int maxY = Math.min(chunk.getWorld().getMaxHeight() - 1, ore.maxY());
        if (maxY < minY) return;
        List<String> biomes = ore.biomes().stream().map(v -> v.toLowerCase(Locale.ROOT)).toList();
        int baseX = chunk.getX() << 4, baseZ = chunk.getZ() << 4;
        int veinSize = Math.max(1, Math.min(ore.veinSize(), 8));
        for (int attempt = 0; attempt < attempts; attempt++) {
            int x = baseX + random.nextInt(16);
            int y = minY + random.nextInt(maxY - minY + 1);
            int z = baseZ + random.nextInt(16);
            for (int i = 0; i < veinSize; i++) {
                int vx = x + random.nextInt(3) - 1;
                int vy = y + random.nextInt(3) - 1;
                int vz = z + random.nextInt(3) - 1;
                if (vx < baseX || vx >= baseX + 16 || vz < baseZ || vz >= baseZ + 16 || vy < minY || vy > maxY) continue;
                Block block = chunk.getWorld().getBlockAt(vx, vy, vz);
                if (!biomes.isEmpty() && !biomes.contains(block.getBiome().getKey().toString().toLowerCase(Locale.ROOT))) continue;
                Material type = block.getType();
                if (!replaceable(type)) continue;
                if (NexoHook.placeCustomBlock(ore.id(), new Location(chunk.getWorld(), vx, vy, vz))) continue;
                // Nexo's BlockData fallback keeps the configured model for APIs without the place helper.
                var data = NexoHook.getBlockData(ore.id());
                if (data != null) block.setBlockData(data, false);
            }
        }
    }

    private boolean replaceable(Material material) {
        return material == Material.STONE || material == Material.DEEPSLATE || material == Material.TUFF
                || material == Material.ANDESITE || material == Material.DIORITE || material == Material.GRANITE
                || material == Material.SANDSTONE || material == Material.TERRACOTTA
                || material == Material.RED_TERRACOTTA || material == Material.ORANGE_TERRACOTTA
                || material == Material.YELLOW_TERRACOTTA || material == Material.BROWN_TERRACOTTA
                || material == Material.WHITE_TERRACOTTA || material == Material.LIGHT_GRAY_TERRACOTTA
                || material == Material.NETHERRACK || material == Material.END_STONE;
    }

    private record ChunkKey(java.util.UUID worldId, int x, int z) {}
}
