package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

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

        // 1. Aurium Generation (Aurium Highlands & Overworld)
        if (worldName.contains("aurium") || worldName.contains("highlands")) {
            generateVeins(random, chunkX, chunkZ, limitedRegion, -16, 48, 6, 8, Material.NOTE_BLOCK);
        }

        // 2. Sunstone Generation (Sunstone Barrens & Desert)
        if (worldName.contains("sunstone") || worldName.contains("barrens")) {
            generateVeins(random, chunkX, chunkZ, limitedRegion, 10, 80, 5, 6, Material.NOTE_BLOCK);
        }

        // 3. Moonstone Generation (Moonstone Caverns & Deep Peaks)
        if (worldName.contains("moonstone") || worldName.contains("caverns")) {
            generateVeins(random, chunkX, chunkZ, limitedRegion, 90, 256, 4, 4, Material.NOTE_BLOCK);
        }

        // 4. Frostite Generation (Frostite Glacier & Snowy Peaks)
        if (worldName.contains("frostite") || worldName.contains("glacier")) {
            generateVeins(random, chunkX, chunkZ, limitedRegion, 60, 256, 5, 5, Material.NOTE_BLOCK);
        }

        // 5. Voidite Generation (Voidite Abyss & Deep Bedrock)
        if (worldName.contains("voidite") || worldName.contains("abyss")) {
            generateVeins(random, chunkX, chunkZ, limitedRegion, -64, -40, 3, 2, Material.NOTE_BLOCK);
        }
    }

    private void generateVeins(Random random, int chunkX, int chunkZ, LimitedRegion region,
                               int minY, int maxY, int veinSize, int veinsPerChunk, Material target) {
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;

        for (int i = 0; i < veinsPerChunk; i++) {
            int x = startX + random.nextInt(16);
            int y = minY + random.nextInt(Math.max(1, maxY - minY));
            int z = startZ + random.nextInt(16);

            for (int v = 0; v < veinSize; v++) {
                int vx = x + random.nextInt(3) - 1;
                int vy = y + random.nextInt(3) - 1;
                int vz = z + random.nextInt(3) - 1;

                if (region.isInRegion(vx, vy, vz)) {
                    Material current = region.getType(vx, vy, vz);
                    if (isReplaceable(current)) {
                        region.setType(vx, vy, vz, target);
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
