package com.rendra.nexocustomoresx;

import com.rendra.nexocustomoresx.commands.CustomOresCommand;
import com.rendra.nexocustomoresx.commands.NexoCustomCommand;
import com.rendra.nexocustomoresx.commands.PolyglotCommand;
import com.rendra.nexocustomoresx.database.DatabaseManager;
import com.rendra.nexocustomoresx.hooks.GeyserHook;
import com.rendra.nexocustomoresx.hooks.MMOItemsHook;
import com.rendra.nexocustomoresx.hooks.NexoHook;
import com.rendra.nexocustomoresx.hooks.WorldGuardHook;
import com.rendra.nexocustomoresx.listeners.CustomGUIListener;
import com.rendra.nexocustomoresx.listeners.OreMiningListener;
import com.rendra.nexocustomoresx.listeners.ExistingChunkOreSeeder;
import com.rendra.nexocustomoresx.listeners.PlayerSecurityListener;
import com.rendra.nexocustomoresx.listeners.SecurityProtectionListener;
import com.rendra.nexocustomoresx.listeners.ManagedWorldRulesListener;
import com.rendra.nexocustomoresx.managers.*;
import com.rendra.nexocustomoresx.models.UserData;
import com.rendra.nexocustomoresx.ui.CustomUIManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.generator.ChunkGenerator;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class NexoCustomOresX extends JavaPlugin {

    private static NexoCustomOresX instance;

    private DatabaseManager databaseManager;
    private TranslationManager translationManager;
    private RollbackPreventionManager rollbackPreventionManager;
    private WorldRotationManager worldRotationManager;
    private WorldPregenManager worldPregenManager;
    private CustomUIManager customUIManager;
    private AntiDupeManager antiDupeManager;
    private SecurityScanner securityScanner;
    private OreConfigManager oreConfigManager;
    private ExistingChunkOreSeeder existingChunkOreSeeder;
    private DesignSystemManager designSystemManager;

    private FileConfiguration mysqlConfig;
    private FileConfiguration securityConfig;
    private FileConfiguration worldgenConfig;
    private FileConfiguration mobsConfig;
    private FileConfiguration oreDepthsConfig;
    private FileConfiguration resetConfig;
    private FileConfiguration messagesConfig;
    private FileConfiguration commandsConfig;
    private final Map<UUID, String> pendingLanguages = new ConcurrentHashMap<>();
    private final Map<UUID, UserData> userDataCache = new ConcurrentHashMap<>();

    /** Multiverse-Core can request this generator with generator=NexoCustomOresX. */
    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        if (worldName == null) return null;
        String normalized = worldName.toLowerCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("world_aurium_highlands", "world_frostite_glacier", "world_moonstone_caverns",
                "world_sunstone_barrens", "world_voidite_abyss").contains(normalized)) return null;
        return new ThemedChunkGenerator(this, normalized, 5000, 280, 63);
    }

    @Override
    public void onLoad() {
        instance = this;
        // WorldGuard custom flags MUST be registered during onLoad
        WorldGuardHook.registerFlags(getLogger());
    }

    @Override
    public void onEnable() {
        printStartupBanner();

        // 1. Save and load configuration files
        migrateLegacyWorldgenDefaults();
        updateBundledYaml("config.yml");
        updateBundledYaml("mysql.yml");
        updateBundledYaml("worlds.yml");
        updateBundledYaml("worldgen.yml");
        updateBundledYaml("mobs.yml");
        updateBundledYaml("ore-depths.yml");
        updateBundledYaml("reset.yml");
        updateBundledYaml("security.yml");
        updateBundledYaml("ores.yml");
        updateBundledYaml("design_tokens.yml");
        updateBundledYaml("guis.yml");
        updateBundledYaml("menus.yml");
        updateBundledYaml("messages.yml");
        updateBundledYaml("commands.yml");
        updateBundledYaml("player-themes.yml");
        messagesConfig = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "messages.yml"));
        commandsConfig = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "commands.yml"));
        reloadConfig();
        loadCustomConfigs();

        // 2. Initialize Managers & Security Suite
        this.databaseManager = new DatabaseManager(this);
        getServer().getScheduler().runTaskAsynchronously(this, () -> databaseManager.initialize(mysqlConfig));

        this.translationManager = new TranslationManager(this);
        this.translationManager.loadTranslations();

        this.oreConfigManager = new OreConfigManager(this);
        this.oreConfigManager.loadOres();

        this.designSystemManager = new DesignSystemManager(this);
        this.designSystemManager.loadDesignTokens();

        this.rollbackPreventionManager = new RollbackPreventionManager(this);
        this.antiDupeManager = new AntiDupeManager(this);
        this.securityScanner = new SecurityScanner(this);

        this.customUIManager = new CustomUIManager(this);

        // 3. Initialize Hooks
        NexoHook.initialize(getLogger());
        MMOItemsHook.initialize(getLogger());
        GeyserHook.initialize();

        this.worldRotationManager = new WorldRotationManager(this);
        this.worldPregenManager = new WorldPregenManager(this, worldRotationManager);
        initializeWorldsWhenNexoIsReady();

        // 4. Register Event Listeners
        this.existingChunkOreSeeder = new ExistingChunkOreSeeder(this);
        getServer().getPluginManager().registerEvents(existingChunkOreSeeder, this);
        getServer().getPluginManager().registerEvents(new ManagedWorldRulesListener(this), this);
        getServer().getPluginManager().registerEvents(new OreMiningListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerSecurityListener(this), this);
        getServer().getPluginManager().registerEvents(new SecurityProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new CustomGUIListener(this), this);

        // 5. Register Commands
        PluginCommand opCmd = getCommand("nexocustom");
        if (opCmd != null) {
            NexoCustomCommand executor = new NexoCustomCommand(this);
            opCmd.setExecutor(executor);
            opCmd.setTabCompleter(executor);
        } else {
            getLogger().severe("Command 'nexocustom' is missing from plugin.yml; operator command suite cannot be registered.");
        }

        PluginCommand playerCmd = getCommand("customores");
        if (playerCmd != null) {
            CustomOresCommand executor = new CustomOresCommand(this);
            playerCmd.setExecutor(executor);
            playerCmd.setTabCompleter(executor);
        } else {
            getLogger().severe("Command 'customores' is missing from plugin.yml; player commands cannot be registered.");
        }

        PluginCommand polyglotCmd = getCommand("polyglot");
        if (polyglotCmd != null) {
            PolyglotCommand executor = new PolyglotCommand(this);
            polyglotCmd.setExecutor(executor);
            polyglotCmd.setTabCompleter(executor);
        } else {
            getLogger().severe("Command 'polyglot' is missing from plugin.yml; language command cannot be registered.");
        }

        // 6. Periodic Anti-Rollback Snapshot Task (Runs every 30 seconds for active custom ore holders)
        new org.bukkit.scheduler.BukkitRunnable() {
            @Override public void run() {
            for (Player player : Bukkit.getOnlinePlayers()) {
                ItemStack mainHand = player.getInventory().getItemInMainHand();
                if (!mainHand.getType().isAir() && NexoHook.getItemId(mainHand) != null) {
                    rollbackPreventionManager.saveSnapshotAsync(player, "PERIODIC_SYNC");
                }
            }
            }
        }.runTaskTimer(this, 600L, 600L);

        getLogger().info("NexoCustomOresX v2.1.2 initialized. Five managed ore worlds are ready for themed Nexo ores and custom mobs.");
    }

    private void initializeWorldsWhenNexoIsReady() {
        if (!NexoHook.isAvailable()) {
            getLogger().warning("Nexo is not installed/enabled. Custom ore world generation will be unavailable; opening worlds without placeholder ore blocks.");
            worldRotationManager.initialize();
            startConfiguredPregen();
            return;
        }
        new org.bukkit.scheduler.BukkitRunnable() {
            private int attempts;

            @Override
            public void run() {
                attempts++;
                if (NexoHook.isItemRegistryReady()) {
                    cancel();
                    worldRotationManager.initialize();
                    existingChunkOreSeeder.enqueueLoadedManagedChunks();
                    startConfiguredPregen();
                    getLogger().info("Nexo item registry is ready; starting custom ore worlds.");
                } else if (attempts >= 60) {
                    cancel();
                    getLogger().severe("Nexo custom item registry did not become ready within 60 seconds. Starting without ore generation to avoid placing plain Note Blocks.");
                    worldRotationManager.initialize();
                    existingChunkOreSeeder.enqueueLoadedManagedChunks();
                    startConfiguredPregen();
                }
            }
        }.runTaskTimer(this, 20L, 20L);
    }

    private void startConfiguredPregen() {
        if (worldgenConfig.getBoolean("pregen.auto_start", false)) {
            if (!NexoHook.isItemRegistryReady()) {
                getLogger().warning("[WorldGen] Automatic pre-generation is waiting for Nexo's custom item registry; it was not started.");
                return;
            }
            getLogger().warning("[WorldGen] Automatic pre-generation is enabled. This will generate 98,596 chunks per world and can run for many hours; throttle is controlled by worldgen.yml.");
            if (!worldPregenManager.start("all")) {
                getLogger().severe("[WorldGen] Could not start configured pre-generation.");
            }
        }
    }

    @Override
    public void onDisable() {
        getLogger().info("Shutting down NexoCustomOresX v2.1.2. Persisting online player snapshots...");

        // Synchronously save player snapshots on disable (Prevents IllegalPluginAccessException)
        if (rollbackPreventionManager != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                rollbackPreventionManager.saveSnapshotSync(player, "SERVER_SHUTDOWN");
            }
        }

        if (worldPregenManager != null) worldPregenManager.shutdown();
        if (worldRotationManager != null) worldRotationManager.shutdown();
        SecurityProtectionListener.clearTrackedPlacements();

        if (databaseManager != null) {
            databaseManager.close();
        }
    }

    private void printStartupBanner() {
        var console = getServer().getConsoleSender();
        MiniMessage mm = MiniMessage.miniMessage();
        console.sendMessage(mm.deserialize("<gradient:#39D8C8:#BCEB73:#FFB547><bold>███╗   ██╗███████╗██╗  ██╗ ██████╗</bold></gradient>"));
        console.sendMessage(mm.deserialize("<gradient:#39D8C8:#BCEB73:#FFB547><bold>████╗  ██║██╔════╝╚██╗██╔╝██╔═══██╗</bold></gradient>"));
        console.sendMessage(mm.deserialize("<gradient:#39D8C8:#BCEB73:#FFB547><bold>██╔██╗ ██║█████╗   ╚███╔╝ ██║   ██║</bold></gradient>"));
        console.sendMessage(mm.deserialize("<gradient:#39D8C8:#BCEB73:#FFB547><bold>██║╚██╗██║██╔══╝   ██╔██╗ ██║   ██║</bold></gradient>"));
        console.sendMessage(mm.deserialize("<gradient:#39D8C8:#BCEB73:#FFB547><bold>██║ ╚████║███████╗██╔╝ ██╗╚██████╔╝</bold></gradient>"));
        console.sendMessage(mm.deserialize("<gradient:#39D8C8:#BCEB73:#FFB547><bold>╚═╝  ╚═══╝╚══════╝╚═╝  ╚═╝ ╚═════╝  X</bold></gradient>"));
        console.sendMessage(mm.deserialize("<aqua><bold>NexoCustomOresX</bold> <gray>•</gray> <yellow>v2.1.2</yellow> <dark_gray>|</dark_gray> Author: <gold>By Rendra</gold></aqua>"));
        console.sendMessage(mm.deserialize("<green>Paper</green> <gray>•</gray> <aqua>Nexo</aqua> <gray>•</gray> <light_purple>MMOItems</light_purple> <gray>•</gray> <red>MythicMobs / MythicDungeons</red> <gray>•</gray> <gold>ModelEngine</gold>"));
        console.sendMessage(mm.deserialize("<dark_aqua>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</dark_aqua>"));
    }

    /** Move the v1.9 shipped full-border auto-generation default to opt-in once. */
    private void migrateLegacyWorldgenDefaults() {
        File file = new File(getDataFolder(), "worldgen.yml");
        if (!file.isFile()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        if (config.getInt("settings_version", 0) >= 2) return;
        config.set("pregen.auto_start", false);
        config.set("pregen.interval_ticks", Math.max(20, config.getLong("pregen.interval_ticks", 20L)));
        config.set("settings_version", 2);
        try {
            config.save(file);
            getLogger().info("Migrated worldgen.yml to opt-in, throttled pre-generation to avoid a large startup workload.");
        } catch (java.io.IOException e) {
            getLogger().warning("Could not migrate worldgen.yml; review pregen.auto_start manually: " + e.getMessage());
        }
    }

    public void updateBundledYaml(String resourcePath) {
        File file = new File(getDataFolder(), resourcePath);
        try (InputStream stream = getResource(resourcePath)) {
            if (stream == null) {
                getLogger().warning("Bundled default is missing: " + resourcePath);
                return;
            }
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));
            YamlConfiguration existing = file.exists()
                    ? YamlConfiguration.loadConfiguration(file)
                    : new YamlConfiguration();
            mergeMissingDefaults(defaults, existing);
            if ("guis.yml".equals(resourcePath)) {
                migrateLegacyGuiTitles(defaults, existing);
            }
            existing.save(file);
        } catch (Exception e) {
            getLogger().severe("Failed to merge defaults into " + resourcePath + ": " + e.getMessage());
        }
    }

    /** Update only the shipped v1.8 long titles; preserve titles customized by server owners. */
    private void migrateLegacyGuiTitles(FileConfiguration defaults, FileConfiguration existing) {
        Map<String, String> legacy = Map.of(
                "titles.dashboard", "<gradient:#50E6D2:#93F4D0><bold>Your Profile [!]</bold></gradient>",
                "titles.encyclopedia", "<gradient:#42D9CB:#E2C078><bold>Ore Field Guide</bold></gradient>",
                "titles.worlds", "<gradient:#33D9D1:#6DB8E5><bold>Ore World Gateway</bold></gradient>",
                "titles.themes", "<gradient:#57D8C9:#D9B46A><bold>Palette Studio</bold></gradient>",
                "titles.language", "<gradient:#48CFC6:#A5E0D6><bold>Language Selector</bold></gradient>",
                "titles.operator", "<gradient:#4DCFC7:#D9A05D><bold>Ore Operator Center</bold></gradient>");
        legacy.forEach((path, oldTitle) -> {
            if (oldTitle.equals(existing.getString(path))) existing.set(path, defaults.getString(path));
        });
        Map<String, String> v19Titles = Map.of(
                "titles.dashboard", "<gradient:#50E6D2:#93F4D0><bold>Ore Profile</bold></gradient>",
                "titles.encyclopedia", "<gradient:#42D9CB:#E2C078><bold>Ore Field Guide</bold></gradient>",
                "titles.worlds", "<gradient:#33D9D1:#6DB8E5><bold>World Gateway</bold></gradient>",
                "titles.themes", "<gradient:#57D8C9:#D9B46A><bold>Palette Studio</bold></gradient>",
                "titles.language", "<gradient:#48CFC6:#A5E0D6><bold>Languages</bold></gradient>",
                "titles.operator", "<gradient:#4DCFC7:#D9A05D><bold>Operator Center</bold></gradient>");
        v19Titles.forEach((path, shippedTitle) -> {
            if (shippedTitle.equals(existing.getString(path))) existing.set(path, defaults.getString(path));
        });
    }

    private void mergeMissingDefaults(org.bukkit.configuration.ConfigurationSection defaults,
                                      org.bukkit.configuration.ConfigurationSection existing) {
        for (String key : defaults.getKeys(false)) {
            org.bukkit.configuration.ConfigurationSection defaultChild = defaults.getConfigurationSection(key);
            if (defaultChild != null) {
                org.bukkit.configuration.ConfigurationSection existingChild = existing.getConfigurationSection(key);
                if (existingChild == null) {
                    existing.set(key, null);
                    existingChild = existing.createSection(key);
                }
                mergeMissingDefaults(defaultChild, existingChild);
            } else if (!existing.contains(key)) {
                existing.set(key, defaults.get(key));
            }
        }
    }

    public void loadCustomConfigs() {
        File mySqlFile = new File(getDataFolder(), "mysql.yml");
        this.mysqlConfig = YamlConfiguration.loadConfiguration(mySqlFile);

        File secFile = new File(getDataFolder(), "security.yml");
        this.securityConfig = YamlConfiguration.loadConfiguration(secFile);
        this.worldgenConfig = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "worldgen.yml"));
        this.mobsConfig = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "mobs.yml"));
        this.oreDepthsConfig = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "ore-depths.yml"));
        this.resetConfig = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "reset.yml"));
    }

    public void reloadAllConfigurations() {
        for (String path : new String[]{"config.yml", "mysql.yml", "worlds.yml", "worldgen.yml", "mobs.yml", "ore-depths.yml", "reset.yml", "security.yml", "ores.yml",
                "design_tokens.yml", "guis.yml", "menus.yml", "messages.yml", "commands.yml", "player-themes.yml"}) {
            updateBundledYaml(path);
        }
        reloadConfig();
        loadCustomConfigs();
        messagesConfig = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "messages.yml"));
        commandsConfig = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "commands.yml"));
        if (worldRotationManager != null) worldRotationManager.reloadConfiguration();
        if (oreConfigManager != null) {
            oreConfigManager.loadOres();
        }
        if (designSystemManager != null) {
            designSystemManager.loadDesignTokens();
        }
        if (customUIManager != null) {
            customUIManager.reloadUiConfigurations();
        }
        if (translationManager != null) {
            translationManager.loadTranslations();
        }
    }

    public void loadUserData(UUID uuid, String username, Consumer<UserData> callback) {
        UserData cached = userDataCache.get(uuid);
        if (cached != null) {
            callback.accept(cached);
            return;
        }

        getServer().getScheduler().runTaskAsynchronously(this, () -> {
            try {
                Connection conn = databaseManager.getConnection();
                String query = "SELECT * FROM nexocustomoresx_userdata WHERE uuid = ?";
                try (PreparedStatement ps = conn.prepareStatement(query)) {
                    ps.setString(1, uuid.toString());
                    try (ResultSet rs = ps.executeQuery()) {
                        long now = System.currentTimeMillis();
                        UserData data;
                        if (rs.next()) {
                            data = new UserData(
                                    uuid,
                                    rs.getString("username"),
                                    rs.getLong("first_join"),
                                    now,
                                    rs.getString("language"),
                                    rs.getInt("ores_mined"),
                                    0,
                                    rs.getBoolean("has_guide_book")
                            );
                        } else {
                            data = new UserData(uuid, username, now, now, "en_us", 0, 0, false);
                            insertNewUserData(data);
                        }
                        getServer().getScheduler().runTask(this, () -> {
                            String pendingLanguage = pendingLanguages.remove(uuid);
                            if (pendingLanguage != null) data.setLanguage(pendingLanguage);
                            userDataCache.put(uuid, data);
                            if (pendingLanguage != null) saveUserDataAsync(data);
                            callback.accept(data);
                        });
                    }
                }
            } catch (Exception e) {
                getLogger().severe("[UserData] Error loading userdata for " + username + ": " + e.getMessage());
            }
        });
    }

    private void insertNewUserData(UserData data) {
        try {
            Connection conn = databaseManager.getConnection();
            String insert = "INSERT INTO nexocustomoresx_userdata (uuid, username, first_join, last_seen, language, ores_mined, crops_harvested, has_guide_book) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insert)) {
                ps.setString(1, data.getUuid().toString());
                ps.setString(2, data.getUsername());
                ps.setLong(3, data.getFirstJoin());
                ps.setLong(4, data.getLastSeen());
                ps.setString(5, data.getLanguage());
                ps.setInt(6, data.getOresMined());
                ps.setInt(7, 0);
                ps.setBoolean(8, data.hasGuideBook());
                ps.executeUpdate();
            }
        } catch (Exception ignored) {}
    }

    public void saveUserDataAsync(UserData data) {
        getServer().getScheduler().runTaskAsynchronously(this, () -> {
            try {
                Connection conn = databaseManager.getConnection();
                String update = "UPDATE nexocustomoresx_userdata SET username = ?, last_seen = ?, language = ?, ores_mined = ?, has_guide_book = ? WHERE uuid = ?";
                try (PreparedStatement ps = conn.prepareStatement(update)) {
                    ps.setString(1, data.getUsername());
                    ps.setLong(2, data.getLastSeen());
                    ps.setString(3, data.getLanguage());
                    ps.setInt(4, data.getOresMined());
                    ps.setBoolean(5, data.hasGuideBook());
                    ps.setString(6, data.getUuid().toString());
                    ps.executeUpdate();
                }
            } catch (Exception ignored) {}
        });
    }

    public void incrementPlayerOresMined(UUID uuid) {
        UserData data = userDataCache.get(uuid);
        if (data != null) {
            data.incrementOresMined();
            saveUserDataAsync(data);
        }
    }

    public void updatePlayerLastSeen(UUID uuid) {
        UserData data = userDataCache.get(uuid);
        if (data != null) {
            data.setLastSeen(System.currentTimeMillis());
            saveUserDataAsync(data);
        }
    }

    public String getPlayerLanguage(UUID uuid) {
        UserData data = userDataCache.get(uuid);
        if (data != null) return data.getLanguage();
        return pendingLanguages.getOrDefault(uuid, "en_us");
    }

    public void setPlayerLanguage(UUID uuid, String lang) {
        if (uuid == null || lang == null) return;
        String normalized = lang.toLowerCase(java.util.Locale.ROOT);
        boolean supported = java.util.Arrays.stream(TranslationManager.SUPPORTED_LOCALES)
                .anyMatch(locale -> locale.equalsIgnoreCase(normalized));
        if (!supported) return;
        pendingLanguages.put(uuid, normalized);
        UserData data = userDataCache.get(uuid);
        if (data != null) {
            data.setLanguage(normalized);
            pendingLanguages.remove(uuid, normalized);
            saveUserDataAsync(data);
        }
    }

    public String getConfiguredMessage(String key, String fallback) {
        return messagesConfig == null ? fallback : messagesConfig.getString(key, fallback);
    }

    public java.util.List<String> getConfiguredCommands(String key, java.util.List<String> fallback) {
        if (commandsConfig == null || !commandsConfig.isList(key)) return fallback;
        java.util.List<String> configured = commandsConfig.getStringList(key);
        return configured.isEmpty() ? fallback : configured;
    }

    public UserData getCachedUserData(UUID uuid) { return userDataCache.get(uuid); }
    public static NexoCustomOresX getInstance() { return instance; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public TranslationManager getTranslationManager() { return translationManager; }
    public RollbackPreventionManager getRollbackPreventionManager() { return rollbackPreventionManager; }
    public WorldRotationManager getWorldRotationManager() { return worldRotationManager; }
    public WorldPregenManager getWorldPregenManager() { return worldPregenManager; }
    public CustomUIManager getCustomUIManager() { return customUIManager; }
    public AntiDupeManager getAntiDupeManager() { return antiDupeManager; }
    public SecurityScanner getSecurityScanner() { return securityScanner; }
    public OreConfigManager getOreConfigManager() { return oreConfigManager; }
    public DesignSystemManager getDesignSystemManager() { return designSystemManager; }
    public FileConfiguration getMysqlConfig() { return mysqlConfig; }
    public FileConfiguration getSecurityConfig() { return securityConfig; }
    public FileConfiguration getWorldgenConfig() { return worldgenConfig; }
    public FileConfiguration getMobsConfig() { return mobsConfig; }
    public FileConfiguration getOreDepthsConfig() { return oreDepthsConfig; }
    public FileConfiguration getResetConfig() { return resetConfig; }

    public boolean isManagedOreWorld(String name) {
        return name != null && java.util.Set.of("world_aurium_highlands", "world_frostite_glacier",
                "world_moonstone_caverns", "world_sunstone_barrens", "world_voidite_abyss")
                .contains(name.toLowerCase(java.util.Locale.ROOT));
    }
}
