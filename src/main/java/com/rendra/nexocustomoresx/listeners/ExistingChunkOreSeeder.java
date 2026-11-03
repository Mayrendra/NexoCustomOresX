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
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Rate-limited migration of old managed chunks: remove vanilla ores and seed Nexo ores. */
public final class ExistingChunkOreSeeder implements Listener {
    private final NexoCustomOresX plugin;
    private final NamespacedKey seededKey;
    private final ConcurrentLinkedQueue<ChunkKey> pending = new ConcurrentLinkedQueue<>();
    private final Set<ChunkKey> queued = ConcurrentHashMap.newKeySet();
    // Accessed only by the server thread.
    private final Map<ChunkKey, Integer> scanY = new java.util.HashMap<>();
    private boolean taskRunning;

    public ExistingChunkOreSeeder(NexoCustomOresX plugin) {
        this.plugin = plugin;
        this.seededKey = new NamespacedKey(plugin, "legacy_chunk_ore_seeded_v2");
    }

    @EventHandler(ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        if (!event.isNewChunk() && NexoHook.isItemRegistryReady()
                && plugin.isManagedOreWorld(event.getWorld().getName())) enqueue(event.getChunk());
    }

    /** Queue already-loaded legacy chunks after Nexo reports its block registry ready. */
    public void enqueueLoadedManagedChunks() {
        if (!NexoHook.isItemRegistryReady()) return;
        for (World world : Bukkit.getWorlds()) {
            if (!plugin.isManagedOreWorld(world.getName())) continue;
            for (Chunk chunk : world.getLoadedChunks()) enqueue(chunk);
        }
    }

    /** Never award a vanilla ore from a managed world, even before its lazy chunk pass finishes. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void preventVanillaOreDrops(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!plugin.isManagedOreWorld(block.getWorld().getName()) || !isVanillaOre(block.getType())) return;
        String surfaceId = worldOreId(block.getWorld().getName());
        if (surfaceId == null) return;

        Material original = block.getType();
        boolean deepHost = original.name().startsWith("DEEPSLATE_");
        Material host = original == Material.NETHER_GOLD_ORE || original == Material.NETHER_QUARTZ_ORE
                ? Material.NETHERRACK : deepHost ? Material.DEEPSLATE : Material.STONE;
        OreConfigManager.OreDefinition selected = plugin.getOreConfigManager().getOreDefinition(
                deepHost ? surfaceId.replace("_ore", "_deepslate_ore") : surfaceId);

        event.setCancelled(true);
        block.setType(host, false);
        if (selected == null || !selected.enabled() || block.getY() < selected.minY() || block.getY() > selected.maxY()) return;
        var blockData = NexoHook.getBlockData(selected.id());
        if (blockData == null) return;
        if (!NexoHook.placeCustomBlock(selected.id(), block.getLocation())) block.setBlockData(blockData, false);
    }

    private void enqueue(Chunk chunk) {
        if (chunk.getPersistentDataContainer().has(seededKey, PersistentDataType.BYTE)) return;
        ChunkKey key = new ChunkKey(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
        if (queued.add(key)) pending.offer(key);
        if (!taskRunning) {
            taskRunning = true;
            Bukkit.getScheduler().runTaskTimer(plugin, this::processSlice, 1L, 2L);
        }
    }

    private void processSlice() {
        ChunkKey key = pending.poll();
        if (key == null) { taskRunning = false; return; }
        World world = Bukkit.getWorld(key.worldId());
        if (world == null || !world.isChunkLoaded(key.x(), key.z())) {
            queued.remove(key);
            scanY.remove(key);
            return;
        }
        if (!NexoHook.isItemRegistryReady()) {
            pending.offer(key);
            return;
        }
        Chunk chunk = world.getChunkAt(key.x(), key.z());
        if (chunk.getPersistentDataContainer().has(seededKey, PersistentDataType.BYTE)) {
            queued.remove(key); scanY.remove(key); return;
        }

        int minY = Math.max(world.getMinHeight(), plugin.getOreDepthsConfig().getInt("cleanup.min_y", world.getMinHeight()));
        int maxY = Math.min(world.getMaxHeight() - 1, plugin.getOreDepthsConfig().getInt("cleanup.max_y", world.getMaxHeight() - 1));
        int slice = Math.max(4, Math.min(32, plugin.getOreDepthsConfig().getInt("cleanup.vertical_slice", 16)));
        int startY = scanY.getOrDefault(key, minY);
        int endY = Math.min(maxY + 1, startY + slice);
        if (startY <= maxY) {
            cleanVanillaOres(chunk, startY, endY);
            if (endY <= maxY) {
                scanY.put(key, endY);
                pending.offer(key);
                return;
            }
        }
        scanY.remove(key);
        seedThemedOre(chunk);
        chunk.getPersistentDataContainer().set(seededKey, PersistentDataType.BYTE, (byte) 1);
        queued.remove(key);
    }

    private void cleanVanillaOres(Chunk chunk, int fromY, int toY) {
        String surfaceId = worldOreId(chunk.getWorld().getName());
        if (surfaceId == null) return;
        OreConfigManager.OreDefinition surface = plugin.getOreConfigManager().getOreDefinition(surfaceId);
        String deepId = surfaceId.replace("_ore", "_deepslate_ore");
        OreConfigManager.OreDefinition deep = plugin.getOreConfigManager().getOreDefinition(deepId);
        int baseX = chunk.getX() << 4, baseZ = chunk.getZ() << 4;
        for (int y = fromY; y < toY; y++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            Block block = chunk.getWorld().getBlockAt(baseX + x, y, baseZ + z);
            Material type = block.getType();
            if (!isVanillaOre(type)) continue;
            boolean deepHost = type.name().startsWith("DEEPSLATE_");
            Material host = type == Material.NETHER_GOLD_ORE || type == Material.NETHER_QUARTZ_ORE
                    ? Material.NETHERRACK : deepHost ? Material.DEEPSLATE : Material.STONE;
            block.setType(host, false);
            OreConfigManager.OreDefinition selected = deepHost ? deep : surface;
            if (selected == null || !selected.enabled() || y < selected.minY() || y > selected.maxY()) continue;
            if (NexoHook.getBlockData(selected.id()) != null) {
                NexoHook.placeCustomBlock(selected.id(), new Location(chunk.getWorld(), block.getX(), y, block.getZ()));
            }
        }
    }

    private void seedThemedOre(Chunk chunk) {
        String surfaceId = worldOreId(chunk.getWorld().getName());
        if (surfaceId == null) return;
        long seed = chunk.getWorld().getSeed() ^ ((long) chunk.getX() * 341873128712L) ^ ((long) chunk.getZ() * 132897987541L);
        Random random = new Random(seed);
        seedVeins(chunk, plugin.getOreConfigManager().getOreDefinition(surfaceId), random, 3);
        seedVeins(chunk, plugin.getOreConfigManager().getOreDefinition(surfaceId.replace("_ore", "_deepslate_ore")), random, 3);
    }

    private void seedVeins(Chunk chunk, OreConfigManager.OreDefinition ore, Random random, int attempts) {
        if (ore == null || !ore.enabled() || NexoHook.getBlockData(ore.id()) == null) return;
        int minY = Math.max(chunk.getWorld().getMinHeight(), ore.minY());
        int maxY = Math.min(chunk.getWorld().getMaxHeight() - 1, ore.maxY());
        if (maxY < minY) return;
        int baseX = chunk.getX() << 4, baseZ = chunk.getZ() << 4;
        int veinSize = Math.max(1, Math.min(ore.veinSize(), 8));
        for (int attempt = 0; attempt < attempts; attempt++) {
            int x = baseX + random.nextInt(16), y = minY + random.nextInt(maxY - minY + 1), z = baseZ + random.nextInt(16);
            for (int i = 0; i < veinSize; i++) {
                int vx = x + random.nextInt(3) - 1, vy = y + random.nextInt(3) - 1, vz = z + random.nextInt(3) - 1;
                if (vx < baseX || vx >= baseX + 16 || vz < baseZ || vz >= baseZ + 16 || vy < minY || vy > maxY) continue;
                Block block = chunk.getWorld().getBlockAt(vx, vy, vz);
                if (replaceable(block.getType())) NexoHook.placeCustomBlock(ore.id(), block.getLocation());
            }
        }
    }

    private String worldOreId(String name) {
        String world = name.toLowerCase(Locale.ROOT);
        return world.contains("aurium") ? "aurium_ore" : world.contains("sunstone") ? "sunstone_ore"
                : world.contains("moonstone") ? "moonstone_ore" : world.contains("frostite") ? "frostite_ore"
                : world.contains("voidite") ? "voidite_ore" : null;
    }

    private boolean isVanillaOre(Material material) {
        return material.name().endsWith("_ORE") && material != Material.NETHER_GOLD_ORE && material != Material.NETHER_QUARTZ_ORE
                || material == Material.NETHER_GOLD_ORE || material == Material.NETHER_QUARTZ_ORE;
    }

    private boolean replaceable(Material material) {
        return material == Material.STONE || material == Material.DEEPSLATE || material == Material.TUFF
                || material == Material.ANDESITE || material == Material.DIORITE || material == Material.GRANITE
                || material == Material.SANDSTONE || material == Material.TERRACOTTA || material == Material.RED_TERRACOTTA
                || material == Material.ORANGE_TERRACOTTA || material == Material.YELLOW_TERRACOTTA
                || material == Material.BROWN_TERRACOTTA || material == Material.WHITE_TERRACOTTA
                || material == Material.LIGHT_GRAY_TERRACOTTA || material == Material.NETHERRACK || material == Material.END_STONE;
    }

    private record ChunkKey(java.util.UUID worldId, int x, int z) {}
}
