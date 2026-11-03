package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import org.bukkit.Material;
import org.bukkit.Bukkit;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Deterministic terrain generator for the five Nexo ore dimensions. */
public final class ThemedChunkGenerator extends ChunkGenerator {
    private final Theme theme;
    private final NexoCustomOresX plugin;
    private final int halfBorder;
    private final int coastWidth;
    private final int seaLevel;

    public ThemedChunkGenerator(String worldName) {
        this(null, worldName, 5000, 280, 63);
    }

    public ThemedChunkGenerator(String worldName, int borderSize, int coastWidth, int seaLevel) {
        this(null, worldName, borderSize, coastWidth, seaLevel);
    }

    public ThemedChunkGenerator(NexoCustomOresX plugin, String worldName, int borderSize, int coastWidth, int seaLevel) {
        this.plugin = plugin;
        String id = worldName.toLowerCase(Locale.ROOT);
        this.theme = id.contains("frostite") ? Theme.FROSTITE
                : id.contains("moonstone") ? Theme.MOONSTONE
                : id.contains("sunstone") ? Theme.SUNSTONE
                : id.contains("voidite") ? Theme.VOIDITE : Theme.AURIUM;
        this.halfBorder = Math.max(1, borderSize / 2);
        this.coastWidth = Math.max(64, Math.min(coastWidth, halfBorder));
        this.seaLevel = Math.max(-32, Math.min(120, seaLevel));
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) {
        return new BiomeProvider() {
            @Override public Biome getBiome(WorldInfo info, int x, int y, int z) { return theme.biome; }
            @Override public List<Biome> getBiomes(WorldInfo info) { return List.of(theme.biome); }
        };
    }

    @Override
    public List<BlockPopulator> getDefaultPopulators(org.bukkit.World world) {
        return plugin == null ? List.of() : List.of(new CustomOrePopulator(plugin));
    }

    @Override
    public void generateNoise(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        int min = data.getMinHeight();
        int max = data.getMaxHeight();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int wx = chunkX * 16 + x;
                int wz = chunkZ * 16 + z;
                int surface = Math.max(min + 2, Math.min(max - 8, terrainHeight(wx, wz)));
                for (int y = min; y <= surface; y++) {
                    if (y <= min + 1) {
                        data.setBlock(x, y, z, Material.BEDROCK);
                        continue;
                    }
                    if (isCave(wx, y, wz, surface)) continue;
                    data.setBlock(x, y, z, materialAt(wx, y, wz, surface, min));
                }
                int distanceToEdge = halfBorder - Math.max(Math.abs(wx), Math.abs(wz));
                if (surface < seaLevel && distanceToEdge <= coastWidth) {
                    for (int y = surface + 1; y <= seaLevel; y++) {
                        if (y < max) data.setBlock(x, y, z, Material.WATER);
                    }
                }
                decorateColumn(data, x, z, wx, wz, surface, max);
            }
        }
    }

    // Vanilla noise was previously left enabled. Paper supplied a vanilla terrain
    // column before this method, and this generator did not clear blocks above its
    // own height; that produced the visible square terrain seams and stray terrain.
    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateBedrock() { return false; }
    @Override public boolean shouldGenerateCaves() { return false; }
    // BlockPopulator execution is part of the decoration stage. Disabling this
    // also silently disabled CustomOrePopulator, leaving every world ore-free.
    @Override public boolean shouldGenerateDecorations() { return true; }
    @Override public boolean shouldGenerateStructures() { return false; }
    // Let MythicMobs/other plugins spawn their configured entities, but keep Paper
    // from adding vanilla mobs during fresh chunk generation in the mining worlds.
    @Override public boolean shouldGenerateMobs() {
        return plugin == null || plugin.getMobsConfig().getBoolean("allow_vanilla_chunk_generation", false);
    }
    @Override public boolean isParallelCapable() { return true; }

    @Override
    public int getBaseHeight(WorldInfo info, Random random, int x, int z, org.bukkit.HeightMap heightMap) {
        return terrainHeight(x, z) + 1;
    }

    @Override
    public org.bukkit.Location getFixedSpawnLocation(org.bukkit.World world, Random random) {
        return new org.bukkit.Location(world, 0.5, terrainHeight(0, 0) + 2, 0.5);
    }

    private int terrainHeight(int x, int z) {
        // Use broad, overlapping noise bands instead of a squared ridge signal.
        // The old ridge term added regular concentric-looking terraces to long slopes.
        double broad = noise2(x, z, 0.0018, 91) * theme.broadAmplitude;
        double detail = noise2(x, z, 0.0055, 173) * theme.detailAmplitude;
        double micro = noise2(x, z, 0.014, 619) * 2.0;
        double ridge = noise2(x, z, 0.0032, 421) * theme.ridgeAmplitude;
        double naturalHeight = theme.baseHeight + broad + detail + micro + ridge;
        double edgeDistance = halfBorder - Math.max(Math.abs(x), Math.abs(z));
        double coastal = smoothStep(Math.max(0.0, Math.min(1.0, edgeDistance / (double) coastWidth)));
        double oceanFloor = seaLevel - 24.0;
        double h = oceanFloor + (naturalHeight - oceanFloor) * coastal;
        if (theme == Theme.VOIDITE) {
            double ravine = Math.abs(Math.sin((x + noise2(x, z, 0.003, 77) * 28) * 0.035));
            if (ravine < 0.055) h -= (0.055 - ravine) * 520;
        }
        return (int) Math.max(-42, Math.min(210, h));
    }

    private boolean isCave(int x, int y, int z, int surface) {
        if (y < -48 || y > surface - 5) return false;
        if (theme == Theme.MOONSTONE) {
            double cavern = noise3(x, y, z, 0.035, 933);
            double chamber = noise3(x, y, z, 0.012, 227);
            return cavern > 0.49 || (y < 45 && chamber > 0.22);
        }
        if (theme == Theme.VOIDITE) {
            double fissure = noise3(x, y, z, 0.025, 887);
            return y < 58 && fissure > 0.72;
        }
        return y < surface - 10 && noise3(x, y, z, 0.045, 612) > 0.79;
    }

    private Material materialAt(int x, int y, int z, int surface, int min) {
        int depth = surface - y;
        return switch (theme) {
            case AURIUM -> {
                if (depth == 0) yield surface > 145 ? Material.STONE : Material.GRASS_BLOCK;
                if (depth < 4) yield surface > 145 ? Material.STONE : Material.DIRT;
                yield y < 0 ? Material.DEEPSLATE : Material.STONE;
            }
            case FROSTITE -> {
                if (depth == 0) yield surface > 132 ? Material.SNOW_BLOCK : Material.PACKED_ICE;
                if (depth < 5) yield Material.PACKED_ICE;
                yield y < 0 ? Material.DEEPSLATE : Material.STONE;
            }
            case MOONSTONE -> {
                if (depth == 0) yield Material.CALCITE;
                if (depth < 4) yield Material.TUFF;
                yield y < 0 ? Material.DEEPSLATE : Material.STONE;
            }
            case SUNSTONE -> {
                if (depth == 0) yield Material.RED_SAND;
                if (depth < 4) yield Material.ORANGE_TERRACOTTA;
                yield stripe(y, x, z) ? Material.RED_TERRACOTTA : Material.TERRACOTTA;
            }
            case VOIDITE -> {
                if (depth == 0) yield Material.BLACKSTONE;
                if (depth < 5) yield Material.BASALT;
                if (y < 30 && ((x * 31 + z * 17 + y * 13) & 15) == 0) yield Material.LAVA;
                yield y < 0 ? Material.DEEPSLATE : Material.BLACKSTONE;
            }
        };
    }

    private boolean stripe(int y, int x, int z) {
        return Math.floorMod(y + (int) (noise2(x, z, 0.03, 55) * 12), 17) < 4;
    }

    private void decorateColumn(ChunkData data, int x, int z, int wx, int wz, int surface, int max) {
        long hash = hash(wx, 0, wz, 0x6A09E667L);
        if (theme == Theme.AURIUM && surface < 145 && Math.floorMod(hash, 733) == 0) {
            tree(data, x, z, surface + 1, max, Material.SPRUCE_LOG, Material.SPRUCE_LEAVES, 5);
        } else if (theme == Theme.FROSTITE && Math.floorMod(hash, 557) == 0) {
            tree(data, x, z, surface + 1, max, Material.SPRUCE_LOG, Material.SPRUCE_LEAVES, 6);
        } else if (theme == Theme.SUNSTONE && Math.floorMod(hash, 101) == 0 && surface + 4 < max) {
            data.setBlock(x, surface + 1, z, Material.DEAD_BUSH);
        } else if (theme == Theme.MOONSTONE && Math.floorMod(hash, 131) == 0 && surface + 3 < max) {
            data.setBlock(x, surface + 1, z, Material.AMETHYST_BLOCK);
            data.setBlock(x, surface + 2, z, Material.AMETHYST_BLOCK);
            data.setBlock(x, surface + 3, z, Material.AMETHYST_CLUSTER);
        } else if (theme == Theme.VOIDITE && Math.floorMod(hash, 79) == 0 && surface + 5 < max) {
            for (int h = 1; h <= 4; h++) data.setBlock(x, surface + h, z, Material.BASALT);
        }
    }

    private void tree(ChunkData data, int x, int z, int y, int max, Material log, Material leaves, int height) {
        if (y + height + 2 >= max) return;
        for (int h = 0; h < height; h++) data.setBlock(x, y + h, z, log);
        for (int dy = height - 2; dy <= height + 1; dy++) {
            int radius = dy == height + 1 ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if ((dx != 0 || dz != 0 || dy == height + 1) && x + dx >= 0 && x + dx < 16 && z + dz >= 0 && z + dz < 16) {
                    BlockData leafData = Bukkit.createBlockData(leaves);
                    if (leafData instanceof Leaves leaf) leaf.setPersistent(true);
                    data.setBlock(x + dx, y + dy, z + dz, leafData);
                }
            }
        }
    }

    private double noise2(int x, int z, double scale, int salt) {
        double px = x * scale, pz = z * scale;
        int ix = (int) Math.floor(px), iz = (int) Math.floor(pz);
        double fx = fade(px - ix), fz = fade(pz - iz);
        double a = lerp(value(ix, 0, iz, salt), value(ix + 1, 0, iz, salt), fx);
        double b = lerp(value(ix, 0, iz + 1, salt), value(ix + 1, 0, iz + 1, salt), fx);
        return lerp(a, b, fz);
    }

    private double noise3(int x, int y, int z, double scale, int salt) {
        double px=x*scale, py=y*scale, pz=z*scale;
        int ix=(int)Math.floor(px), iy=(int)Math.floor(py), iz=(int)Math.floor(pz);
        double fx=fade(px-ix), fy=fade(py-iy), fz=fade(pz-iz);
        double[][] a=new double[2][2];
        for(int dx=0;dx<2;dx++) for(int dz=0;dz<2;dz++)
            a[dx][dz]=lerp(value(ix+dx,iy,iz+dz,salt),value(ix+dx,iy+1,iz+dz,salt),fy);
        return lerp(lerp(a[0][0],a[1][0],fx),lerp(a[0][1],a[1][1],fx),fz);
    }

    private double value(int x, int y, int z, int salt) { return (hash(x,y,z,salt) >>> 11) * 0x1.0p-52 - 1.0; }
    private long hash(long x,long y,long z,long salt) {
        long h=salt ^ (x*0x9E3779B97F4A7C15L) ^ (y*0xC2B2AE3D27D4EB4FL) ^ (z*0x165667B19E3779F9L);
        h=(h^(h>>>30))*0xBF58476D1CE4E5B9L; h=(h^(h>>>27))*0x94D049BB133111EBL; return h^(h>>>31);
    }
    private double fade(double t) { return t*t*t*(t*(t*6-15)+10); }
    private double lerp(double a,double b,double t) { return a+(b-a)*t; }
    private double smoothStep(double t) { return t * t * (3.0 - 2.0 * t); }

    private enum Theme {
        AURIUM(Biome.WINDSWEPT_HILLS, 118, 18, 9, 9),
        FROSTITE(Biome.FROZEN_PEAKS, 112, 24, 9, 12),
        MOONSTONE(Biome.DRIPSTONE_CAVES, 96, 16, 8, 8),
        SUNSTONE(Biome.BADLANDS, 91, 13, 7, 6),
        VOIDITE(Biome.DEEP_DARK, 83, 19, 8, 10);
        final Biome biome; final int baseHeight; final int broadAmplitude, detailAmplitude, ridgeAmplitude;
        Theme(Biome biome,int baseHeight,int broadAmplitude,int detailAmplitude,int ridgeAmplitude) {
            this.biome=biome;this.baseHeight=baseHeight;this.broadAmplitude=broadAmplitude;this.detailAmplitude=detailAmplitude;this.ridgeAmplitude=ridgeAmplitude;
        }
    }
}


