package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

/**
 * Manages configuration and dynamic settings from ores.yml.
 */
public class OreConfigManager {

    private final NexoCustomOresX plugin;
    private final File oresConfigFile;
    private FileConfiguration oresConfig;
    private volatile Map<String, OreDefinition> oreDefinitions = Map.of();

    public OreConfigManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
        this.oresConfigFile = new File(plugin.getDataFolder(), "ores.yml");
    }

    public void loadOres() {
        loadOresConfig();
    }

    public void loadOresConfig() {
        if (!oresConfigFile.exists()) {
            plugin.saveResource("ores.yml", false);
        }
        oresConfig = YamlConfiguration.loadConfiguration(oresConfigFile);
        Map<String, OreDefinition> loadedDefinitions = new LinkedHashMap<>();

        // Accept both the plugin's legacy {ores: ...} format and the Nexo item
        // format shipped with this project, where item IDs are top-level keys.
        ConfigurationSection section = oresConfig.getConfigurationSection("ores");
        if (section == null) section = oresConfig;
        if (section != null) {
            for (String key : section.getKeys(false)) {
                ConfigurationSection oreSec = section.getConfigurationSection(key);
                if (oreSec == null) continue;

                boolean nexoFormat = oreSec.isConfigurationSection("Mechanics");
                String worldgenPath = nexoFormat ? "Mechanics.worldgen" : "worldgen";
                String miningPath = nexoFormat ? "Mechanics.custom_block" : "mining";

                boolean enabled = oreSec.getBoolean("enabled", true);
                String displayName = oreSec.getString("display_name", oreSec.getString("itemname", key));
                displayName = displayName.replaceAll("<[^>]*>", "").replaceAll("&[0-9a-fk-or]", "");
                String description = oreSec.getString("description", oreSec.getString("Lore.0", ""));

                // Worldgen
                int minY = oreSec.getInt(worldgenPath + (nexoFormat ? ".min_height" : ".min_y"), -64);
                int maxY = oreSec.getInt(worldgenPath + (nexoFormat ? ".max_height" : ".max_y"), 64);
                String bandPath = "ore_bands." + key.toLowerCase(Locale.ROOT);
                minY = plugin.getOreDepthsConfig().getInt(bandPath + ".min_y", minY);
                maxY = plugin.getOreDepthsConfig().getInt(bandPath + ".max_y", maxY);
                int veinSize = oreSec.getInt(worldgenPath + ".vein_size", 4);
                int veinsPerChunk = oreSec.getInt(worldgenPath + ".veins_per_chunk", 4);
                List<String> biomes = oreSec.getStringList(worldgenPath + ".biomes");

                // Mining
                double hardness = oreSec.getDouble(miningPath + ".hardness", 3.0);
                String requiredToolTier = oreSec.getString(
                        nexoFormat ? miningPath + ".minimum_tool_tier" : miningPath + ".required_tool_tier",
                        oreSec.getString(nexoFormat ? miningPath + ".drop.minimal_type" : miningPath + ".drop.minimum_tool_tier", "IRON")
                ).toUpperCase(Locale.ROOT);
                int xpMin = oreSec.getInt("mining.xp_min", 1);
                int xpMax = oreSec.getInt("mining.xp_max", 3);

                Sound soundEffect;
                soundEffect = SoundResolver.resolve(oreSec.getString("mining.sound_effect", "ENTITY_EXPERIENCE_ORB_PICKUP"),
                        Sound.ENTITY_EXPERIENCE_ORB_PICKUP);

                Particle particleEffect;
                try {
                    particleEffect = Particle.valueOf(oreSec.getString("mining.particle_effect", "WAX_ON").toUpperCase(Locale.ROOT));
                } catch (Exception e) {
                    particleEffect = Particle.WAX_ON;
                }

                // MMOItems
                String weaponType = oreSec.getString("mmoitems.weapon_type", "SWORD");
                String weaponId = oreSec.getString("mmoitems.weapon_id", "");
                String weaponTier = oreSec.getString("mmoitems.weapon_tier", "TIER_2");
                String gemType = oreSec.getString("mmoitems.gem_type", "");
                String gemCategory = oreSec.getString("mmoitems.gem_category", "ROUGH");
                String materialDrop = oreSec.getString("mmoitems.material_drop", key.replace("_ore", "_ingot").replace("_deepslate", ""));

                OreDefinition def = new OreDefinition(key, enabled, displayName, description,
                        minY, maxY, veinSize, veinsPerChunk, biomes,
                        hardness, requiredToolTier, xpMin, xpMax, soundEffect, particleEffect,
                        weaponType, weaponId, weaponTier, gemType, gemCategory, materialDrop);

                loadedDefinitions.put(key.toLowerCase(Locale.ROOT), def);
                // Also map variations
                loadedDefinitions.put(key.toLowerCase(Locale.ROOT) + "_ore", def);
                loadedDefinitions.put(key.toLowerCase(Locale.ROOT) + "_deepslate_ore", def);
            }
        }
        oreDefinitions = Collections.unmodifiableMap(loadedDefinitions);
        plugin.getLogger().info("[OreConfigManager] Loaded " + (oreDefinitions.size() / 3) + " custom ore settings from ores.yml.");
    }

    public OreDefinition getOre(String oreId) {
        return getOreDefinition(oreId);
    }

    public OreDefinition getOreDefinition(String oreId) {
        if (oreId == null) return null;
        return oreDefinitions.get(oreId.toLowerCase(Locale.ROOT));
    }

    public Collection<OreDefinition> getAllOreDefinitions() {
        Set<OreDefinition> unique = new LinkedHashSet<>(oreDefinitions.values());
        return unique;
    }

    public Map<String, OreDefinition> getAllDefinitions() {
        return oreDefinitions;
    }

    public record OreDefinition(
            String id, boolean enabled, String displayName, String description,
            int minY, int maxY, int veinSize, int veinsPerChunk, List<String> biomes,
            double hardness, String requiredTier, int minXp, int maxXp,
            Sound soundEffect, Particle particleEffect,
            String mmoItemType, String mmoItemId, String weaponTier,
            String gemType, String gemCategory, String baseDropId
    ) {
        public int xpMin() { return minXp; }
        public int xpMax() { return maxXp; }
        public String requiredToolTier() { return requiredTier; }
    }
}
