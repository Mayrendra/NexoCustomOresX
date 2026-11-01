package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.concurrent.ConcurrentHashMap;

/**
 * High-Security Database Vault preventing rollbacks.
 * Hashes, serializes, and vaults player inventories on custom ore mining and server shutdown.
 */
public class RollbackPreventionManager {

    private final NexoCustomOresX plugin;
    private final Map<UUID, Long> lastSaveTimestamp = new ConcurrentHashMap<>();

    public RollbackPreventionManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    /**
     * Asynchronously serializes and saves the player's full inventory to prevent rollback.
     */
    public void saveSnapshotAsync(Player player, String triggerReason) {
        if (player == null) return;
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> saveSnapshotAsync(player, triggerReason));
            return;
        }
        if (!player.isOnline()) return;

        // If plugin is disabling or shutdown, execute synchronously
        if (!plugin.isEnabled() || "SERVER_SHUTDOWN".equals(triggerReason)) {
            saveSnapshotSync(player, triggerReason);
            return;
        }

        // Rate-limit consecutive saves to 2 seconds per player unless force
        long now = System.currentTimeMillis();
        Long last = lastSaveTimestamp.get(player.getUniqueId());
        if (last != null && (now - last) < 2000) {
            return;
        }
        lastSaveTimestamp.put(player.getUniqueId(), now);

        Snapshot snapshot = captureSnapshot(player, triggerReason, now);
        if (snapshot == null) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> storeSnapshot(snapshot));
    }

    /**
     * Synchronously serializes and saves the player's full inventory to prevent rollback.
     * Safe to call during onDisable() when schedulers are rejected.
     */
    public void saveSnapshotSync(Player player, String triggerReason) {
        if (player == null || !Bukkit.isPrimaryThread()) return;
        Snapshot snapshot = captureSnapshot(player, triggerReason, System.currentTimeMillis());
        if (snapshot != null) storeSnapshot(snapshot);
    }

    private Snapshot captureSnapshot(Player player, String triggerReason, long savedAt) {
        try {
            ItemStack[] contents = player.getInventory().getContents().clone();
            ItemStack[] armor = player.getInventory().getArmorContents().clone();
            ItemStack mainHand = player.getInventory().getItemInMainHand();
            String heldName = mainHand.getType().isAir() ? "AIR" : mainHand.getType().name();
            String worldName = player.getWorld().getName();
            double x = player.getLocation().getX();
            double y = player.getLocation().getY();
            double z = player.getLocation().getZ();
            return new Snapshot(player.getUniqueId(), player.getName(), savedAt, heldName, worldName, x, y, z,
                    itemStackArrayToBase64(contents), itemStackArrayToBase64(armor), triggerReason);
        } catch (Exception e) {
            plugin.getLogger().warning("[RollbackPrevention] Failed to capture snapshot for " + player.getName() + ": " + e.getMessage());
            return null;
        }
    }

    private void storeSnapshot(Snapshot snapshot) {
        try {
            Connection conn = plugin.getDatabaseManager().getConnection();
            if (conn == null || conn.isClosed()) return;

            String query = "REPLACE INTO nexocustomoresx_inventory_vault " +
                    "(uuid, username, inventory_data, armor_data, held_item, saved_timestamp, world_name, coord_x, coord_y, coord_z) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setString(1, snapshot.uuid().toString());
                ps.setString(2, snapshot.name());
                ps.setString(3, snapshot.inventoryData());
                ps.setString(4, snapshot.armorData());
                ps.setString(5, snapshot.heldItem());
                ps.setLong(6, snapshot.savedAt());
                ps.setString(7, snapshot.worldName());
                ps.setDouble(8, snapshot.x());
                ps.setDouble(9, snapshot.y());
                ps.setDouble(10, snapshot.z());
                ps.executeUpdate();
            }
        } catch (Exception e) {
            plugin.getLogger().warning("[RollbackPrevention] Failed to persist snapshot for " + snapshot.name() + ": " + e.getMessage());
        }
    }

    private record Snapshot(UUID uuid, String name, long savedAt, String heldItem, String worldName,
                            double x, double y, double z, String inventoryData, String armorData, String triggerReason) { }

    /**
     * Restores a player's inventory from the vault (for OP / crash recovery).
     */
    public boolean restoreFromVault(Player player) {
        if (player == null) return false;
        try {
            Connection conn = plugin.getDatabaseManager().getConnection();
            String query = "SELECT inventory_data, armor_data FROM nexocustomoresx_inventory_vault WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setString(1, player.getUniqueId().toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String invBase64 = rs.getString("inventory_data");
                        String armorBase64 = rs.getString("armor_data");

                        ItemStack[] contents = itemStackArrayFromBase64(invBase64);
                        ItemStack[] armor = itemStackArrayFromBase64(armorBase64);
                        // Do not apply a malformed or truncated vault record as an empty inventory.
                        if (contents == null || armor == null) return false;
                        player.getInventory().setContents(contents);
                        player.getInventory().setArmorContents(armor);
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            plugin.getLogger().severe("[RollbackPrevention] Restore error for " + player.getName() + ": " + e.getMessage());
        }
        return false;
    }

    /** Read and decode a vault snapshot asynchronously; apply inventory changes on the server thread. */
    public void restoreFromVaultAsync(Player player, Consumer<Boolean> completion) {
        if (player == null) {
            completion.accept(false);
            return;
        }
        UUID playerId = player.getUniqueId();
        String playerName = player.getName();
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            ItemStack[] contents = null;
            ItemStack[] armor = null;
            try {
                Connection conn = plugin.getDatabaseManager().getConnection();
                if (conn != null) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT inventory_data, armor_data FROM nexocustomoresx_inventory_vault WHERE uuid = ?")) {
                        ps.setString(1, playerId.toString());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                contents = itemStackArrayFromBase64(rs.getString("inventory_data"));
                                armor = itemStackArrayFromBase64(rs.getString("armor_data"));
                            }
                        }
                    }
                }
            } catch (Exception e) {
                plugin.getLogger().severe("[RollbackPrevention] Restore error for " + playerName + ": " + e.getMessage());
            }
            ItemStack[] restoredContents = contents;
            ItemStack[] restoredArmor = armor;
            if (!plugin.isEnabled()) return;
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                boolean success = restoredContents != null && restoredArmor != null && player.isOnline()
                        && player.getUniqueId().equals(playerId);
                if (success) {
                    player.getInventory().setContents(restoredContents);
                    player.getInventory().setArmorContents(restoredArmor);
                }
                completion.accept(success);
            });
        });
    }

    public static String itemStackArrayToBase64(ItemStack[] items) throws IllegalStateException {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream(outputStream);
            dataOutput.writeInt(items.length);
            for (ItemStack item : items) {
                dataOutput.writeObject(item);
            }
            dataOutput.close();
            return Base64Coder.encodeLines(outputStream.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("Unable to save item stacks.", e);
        }
    }

    public static ItemStack[] itemStackArrayFromBase64(String data) {
        if (data == null || data.isEmpty() || data.length() > 1_000_000) return null;
        try {
            ByteArrayInputStream inputStream = new ByteArrayInputStream(Base64Coder.decodeLines(data));
            BukkitObjectInputStream dataInput = new BukkitObjectInputStream(inputStream);
            int size = dataInput.readInt();
            if (size < 0 || size > 128) {
                dataInput.close();
                return null;
            }
            ItemStack[] items = new ItemStack[size];
            for (int i = 0; i < items.length; i++) {
                items[i] = (ItemStack) dataInput.readObject();
            }
            dataInput.close();
            return items;
        } catch (Exception e) {
            return null;
        }
    }
}
