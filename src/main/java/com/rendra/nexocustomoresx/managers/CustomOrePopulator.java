package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.hooks.NexoHook;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.World;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Native BlockPopulator that automatically seeds custom ores into world chunks upon generation.
 * Guarantees that when the custom worlds load, custom ores generate naturally without manual intervention.
 */
public class CustomOrePopulator extends BlockPopulator {

    private final NexoCustomOresX plugin;

    public CustomOrePopulator(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, LimitedRegion limitedRegion) {
        String worldName = worldInfo.getName().toLowerCase();
        String oreId = switch (worldName) {
            case String n when n.contains("aurium") || n.contains("highlands") -> "aurium_ore";
            case String n when n.contains("sunstone") || n.contains("barrens") -> "sunstone_ore";
            case String n when n.contains("moonstone") || n.contains("caverns") -> "moonstone_ore";
            case String n when n.contains("frostite") || n.contains("glacier") -> "frostite_ore";
            case String n when n.contains("voidite") || n.contains("abyss") -> "voidite_ore";
            default -> null;
        };
        if (oreId == null) return;

        OreConfigManager.OreDefinition ore = plugin.getOreConfigManager().getOreDefinition(oreId);
        if (ore == null || !ore.enabled()) {
            plugin.getLogger().warning("No enabled world generation settings found for " + oreId + " (world " + worldName + ").");
            return;
        }

        int minY = Math.max(worldInfo.getMinHeight(), ore.minY());
        int maxY = Math.min(worldInfo.getMaxHeight() - 1, ore.maxY());
        if (maxY < minY) return;
        BlockData oreBlockData = NexoHook.getBlockData(ore.id());
        if (oreBlockData == null) return;
        Set<String> allowedBiomes = ore.biomes().stream()
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        generateVeins(random, chunkX, chunkZ, limitedRegion, minY, maxY,
                ore.veinSize(), ore.veinsPerChunk(), oreBlockData, allowedBiomes);
    }

    private void generateVeins(Random random, int chunkX, int chunkZ, LimitedRegion region,
                               int minY, int maxY, int veinSize, int veinsPerChunk, BlockData oreBlockData,
                               Set<String> allowedBiomes) {
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;

        for (int i = 0; i < veinsPerChunk; i++) {
            int x = startX + random.nextInt(16);
            int y = minY + random.nextInt(Math.max(1, maxY - minY + 1));
            int z = startZ + random.nextInt(16);

            for (int v = 0; v < veinSize; v++) {
                int vx = x + random.nextInt(3) - 1;
                int vy = y + random.nextInt(3) - 1;
                int vz = z + random.nextInt(3) - 1;

                if (region.isInRegion(vx, vy, vz)) {
                    if (!allowedBiomes.isEmpty()
                            && !allowedBiomes.contains(region.getBiome(vx, vy, vz).getKey().toString().toLowerCase(Locale.ROOT))) {
                        continue;
                    }
                    Material current = region.getType(vx, vy, vz);
                    if (isReplaceable(current)) {
                        region.setBlockData(vx, vy, vz, oreBlockData);
                    }
                }
            }
        }
    }

    private boolean isReplaceable(Material mat) {
        return mat == Material.STONE || mat == Material.DEEPSLATE || mat == Material.TUFF
                || mat == Material.ANDESITE || mat == Material.DIORITE || mat == Material.GRANITE
                || mat == Material.SANDSTONE || mat == Material.NETHERRACK || mat == Material.END_STONE;
    }
}
