package com.rendra.nexocustomoresx.database;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * High-performance database manager supporting both MySQL and SQLite.
 * Manages userdata and the anti-rollback inventory vault.
 */
public class DatabaseManager {

    private final NexoCustomOresX plugin;
    private final Logger logger;
    private Connection connection;
    private boolean isMySQL = false;

    public DatabaseManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    public synchronized void initialize(FileConfiguration mysqlConfig) {
        String type = mysqlConfig.getString("storage.type", "SQLITE").toUpperCase();

        try {
            if ("MYSQL".equals(type)) {
                String host = mysqlConfig.getString("mysql.host", "localhost");
                int port = mysqlConfig.getInt("mysql.port", 3306);
                String database = mysqlConfig.getString("mysql.database", "minecraft");
                String username = mysqlConfig.getString("mysql.username", "root");
                String password = mysqlConfig.getString("mysql.password", "");
                boolean ssl = mysqlConfig.getBoolean("mysql.ssl", false);

                String url = "jdbc:mysql://" + host + ":" + port + "/" + database
                        + "?useSSL=" + ssl + "&autoReconnect=true&characterEncoding=utf8&connectTimeout=3000&socketTimeout=5000";
                Class.forName("com.mysql.cj.jdbc.Driver");
                this.connection = DriverManager.getConnection(url, username, password);
                this.isMySQL = true;
                logger.info("[Database] Connected successfully to remote MySQL database: " + database);
            } else {
                File dbFile = new File(plugin.getDataFolder(), "userdata/storage.db");
                dbFile.getParentFile().mkdirs();
                String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
                Class.forName("org.sqlite.JDBC");
                this.connection = DriverManager.getConnection(url);
                this.isMySQL = false;
                logger.info("[Database] Connected successfully to local SQLite database: " + dbFile.getName());
            }

            createTables();
        } catch (Exception e) {
            logger.severe("[Database] Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void createTables() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            // UserData table
            String createUserData = isMySQL ?
                    "CREATE TABLE IF NOT EXISTS nexocustomoresx_userdata (" +
                            "uuid VARCHAR(36) PRIMARY KEY, " +
                            "username VARCHAR(32), " +
                            "first_join BIGINT, " +
                            "last_seen BIGINT, " +
                            "language VARCHAR(10), " +
                            "ores_mined INT DEFAULT 0, " +
                            "crops_harvested INT DEFAULT 0, " +
                            "has_guide_book BOOLEAN DEFAULT FALSE" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;" :
                    "CREATE TABLE IF NOT EXISTS nexocustomoresx_userdata (" +
                            "uuid TEXT PRIMARY KEY, " +
                            "username TEXT, " +
                            "first_join INTEGER, " +
                            "last_seen INTEGER, " +
                            "language TEXT, " +
                            "ores_mined INTEGER DEFAULT 0, " +
                            "crops_harvested INTEGER DEFAULT 0, " +
                            "has_guide_book INTEGER DEFAULT 0" +
                            ");";
            statement.execute(createUserData);

            // Rollback-prevention Inventory Vault table
            String createInventoryVault = isMySQL ?
                    "CREATE TABLE IF NOT EXISTS nexocustomoresx_inventory_vault (" +
                            "uuid VARCHAR(36) PRIMARY KEY, " +
                            "username VARCHAR(32), " +
                            "inventory_data LONGTEXT, " +
                            "armor_data LONGTEXT, " +
                            "held_item VARCHAR(64), " +
                            "saved_timestamp BIGINT, " +
                            "world_name VARCHAR(64), " +
                            "coord_x DOUBLE, " +
                            "coord_y DOUBLE, " +
                            "coord_z DOUBLE" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;" :
                    "CREATE TABLE IF NOT EXISTS nexocustomoresx_inventory_vault (" +
                            "uuid TEXT PRIMARY KEY, " +
                            "username TEXT, " +
                            "inventory_data TEXT, " +
                            "armor_data TEXT, " +
                            "held_item TEXT, " +
                            "saved_timestamp INTEGER, " +
                            "world_name TEXT, " +
                            "coord_x REAL, " +
                            "coord_y REAL, " +
                            "coord_z REAL" +
                            ");";
            statement.execute(createInventoryVault);

            logger.info("[Database] Database tables verified & ready.");
        }
    }

    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                // Reconnect
                FileConfiguration mysqlConfig = plugin.getMysqlConfig();
                initialize(mysqlConfig);
            }
        } catch (SQLException e) {
            logger.severe("[Database] Failed to verify connection: " + e.getMessage());
        }
        return connection;
    }

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("[Database] Database connection safely closed.");
            }
        } catch (SQLException ignored) {
        }
    }
}
