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
import com.rendra.nexocustomoresx.listeners.PlayerSecurityListener;
import com.rendra.nexocustomoresx.listeners.SecurityProtectionListener;
import com.rendra.nexocustomoresx.managers.*;
import com.rendra.nexocustomoresx.models.UserData;
import com.rendra.nexocustomoresx.ui.CustomUIManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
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
    private CustomUIManager customUIManager;
    private AntiDupeManager antiDupeManager;
    private SecurityScanner securityScanner;
    private OreConfigManager oreConfigManager;
    private DesignSystemManager designSystemManager;

    private FileConfiguration mysqlConfig;
    private FileConfiguration securityConfig;
    private final Map<UUID, UserData> userDataCache = new ConcurrentHashMap<>();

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
        saveDefaultConfig();
        saveResourceIfNotExists("mysql.yml");
        saveResourceIfNotExists("worlds.yml");
        saveResourceIfNotExists("security.yml");
        saveResourceIfNotExists("ores.yml");
        saveResourceIfNotExists("design_tokens.yml");
        saveResourceIfNotExists("guis.yml");
        saveResourceIfNotExists("menus.yml");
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
        initializeWorldsWhenNexoIsReady();

        // 4. Register Event Listeners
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
        }

        PluginCommand playerCmd = getCommand("customores");
        if (playerCmd != null) {
            CustomOresCommand executor = new CustomOresCommand(this);
            playerCmd.setExecutor(executor);
            playerCmd.setTabCompleter(executor);
        }

        PluginCommand polyglotCmd = getCommand("polyglot");
        if (polyglotCmd != null) {
            PolyglotCommand executor = new PolyglotCommand(this);
            polyglotCmd.setExecutor(executor);
            polyglotCmd.setTabCompleter(executor);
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

        getLogger().info("✔ NexoCustomOresX v1.7.0 initialized. World startup is deferred while Nexo registers custom items.");
    }

    private void initializeWorldsWhenNexoIsReady() {
        if (!NexoHook.isAvailable()) {
            getLogger().warning("Nexo is not installed/enabled. Custom ore world generation will be unavailable; opening worlds without placeholder ore blocks.");
            worldRotationManager.initialize();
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
                    getLogger().info("Nexo item registry is ready; starting custom ore worlds.");
                } else if (attempts >= 60) {
                    cancel();
                    getLogger().severe("Nexo custom item registry did not become ready within 60 seconds. Starting without ore generation to avoid placing plain Note Blocks.");
                    worldRotationManager.initialize();
                }
            }
        }.runTaskTimer(this, 20L, 20L);
    }

    @Override
    public void onDisable() {
        getLogger().info("Shutting down NexoCustomOresX v1.7.0. Persisting online player snapshots...");

        // Synchronously save player snapshots on disable (Prevents IllegalPluginAccessException)
        if (rollbackPreventionManager != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                rollbackPreventionManager.saveSnapshotSync(player, "SERVER_SHUTDOWN");
            }
        }

        if (worldRotationManager != null) worldRotationManager.shutdown();
        SecurityProtectionListener.clearTrackedPlacements();

        if (databaseManager != null) {
            databaseManager.close();
        }
    }

    private void printStartupBanner() {
        String banner = """
                
                 _   _                 ____          _                     ___               __  __
                | \\ | | _____  ___   _/ ___|   _ ___| |_ ___  _ __ ___    / _ \\ _ __ ___  ___ \\ \\/ /
                |  \\| |/ _ \\ \\/ / | | | |  | | | / __| __/ _ \\| '_ ` _ \\  | | | | '__/ _ \\/ __| \\  /\s
                | |\\  |  __/>  <| |_| | |__| |_| \\__ \\ || (_) | | | | | | | |_| | | |  __/\\__ \\ /  \\\s
                |_| \\_|\\___/_/\\_\\\\__,_|\\____\\__,_|___/\\__\\___/|_| |_| |_|  \\___/|_|  \\___||___//_/\\_\\
                =====================================================================================
                  NexoCustomOresX  v1.7.0
                  Author: By Rendra
                  High-Performance Nexo, MMOItems & WorldGuard Engine
                  Bedrock Geyser & Multi-Version (Java 25/26) Support
                  Status: In-Game Custom GUI & Cyber Security Shield ACTIVE
                =====================================================================================
                """;
        getLogger().info("\n" + banner);
    }

    private void saveResourceIfNotExists(String resourcePath) {
        File file = new File(getDataFolder(), resourcePath);
        if (!file.exists()) {
            saveResource(resourcePath, false);
        }
    }

    public void loadCustomConfigs() {
        File mySqlFile = new File(getDataFolder(), "mysql.yml");
        this.mysqlConfig = YamlConfiguration.loadConfiguration(mySqlFile);

        File secFile = new File(getDataFolder(), "security.yml");
        this.securityConfig = YamlConfiguration.loadConfiguration(secFile);
    }

    public void reloadAllConfigurations() {
        reloadConfig();
        loadCustomConfigs();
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
                        userDataCache.put(uuid, data);
                        getServer().getScheduler().runTask(this, () -> callback.accept(data));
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
        return (data != null) ? data.getLanguage() : "en_us";
    }

    public void setPlayerLanguage(UUID uuid, String lang) {
        UserData data = userDataCache.get(uuid);
        if (data != null) {
            data.setLanguage(lang);
            saveUserDataAsync(data);
        }
    }

    public UserData getCachedUserData(UUID uuid) { return userDataCache.get(uuid); }
    public static NexoCustomOresX getInstance() { return instance; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public TranslationManager getTranslationManager() { return translationManager; }
    public RollbackPreventionManager getRollbackPreventionManager() { return rollbackPreventionManager; }
    public WorldRotationManager getWorldRotationManager() { return worldRotationManager; }
    public CustomUIManager getCustomUIManager() { return customUIManager; }
    public AntiDupeManager getAntiDupeManager() { return antiDupeManager; }
    public SecurityScanner getSecurityScanner() { return securityScanner; }
    public OreConfigManager getOreConfigManager() { return oreConfigManager; }
    public DesignSystemManager getDesignSystemManager() { return designSystemManager; }
    public FileConfiguration getMysqlConfig() { return mysqlConfig; }
    public FileConfiguration getSecurityConfig() { return securityConfig; }
}
