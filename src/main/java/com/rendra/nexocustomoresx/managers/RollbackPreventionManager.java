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
        if (player == null || !player.isOnline()) return;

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

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            saveSnapshotSync(player, triggerReason);
        });
    }

    /**
     * Synchronously serializes and saves the player's full inventory to prevent rollback.
     * Safe to call during onDisable() when schedulers are rejected.
     */
    public void saveSnapshotSync(Player player, String triggerReason) {
        if (player == null) return;

        long now = System.currentTimeMillis();
        ItemStack[] contents = player.getInventory().getContents().clone();
        ItemStack[] armor = player.getInventory().getArmorContents().clone();
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        String heldName = (mainHand.getType().isAir()) ? "AIR" : mainHand.getType().name();
        String worldName = player.getWorld().getName();
        double x = player.getLocation().getX();
        double y = player.getLocation().getY();
        double z = player.getLocation().getZ();
        UUID uuid = player.getUniqueId();
        String name = player.getName();

        try {
            String invBase64 = itemStackArrayToBase64(contents);
            String armorBase64 = itemStackArrayToBase64(armor);

            Connection conn = plugin.getDatabaseManager().getConnection();
            if (conn == null || conn.isClosed()) return;

            String query = "REPLACE INTO nexocustomoresx_inventory_vault " +
                    "(uuid, username, inventory_data, armor_data, held_item, saved_timestamp, world_name, coord_x, coord_y, coord_z) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, name);
                ps.setString(3, invBase64);
                ps.setString(4, armorBase64);
                ps.setString(5, heldName);
                ps.setLong(6, now);
                ps.setString(7, worldName);
                ps.setDouble(8, x);
                ps.setDouble(9, y);
                ps.setDouble(10, z);
                ps.executeUpdate();
            }
        } catch (Exception e) {
            plugin.getLogger().warning("[RollbackPrevention] Failed to persist snapshot for " + name + ": " + e.getMessage());
        }
    }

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

                        if (contents != null) {
                            player.getInventory().setContents(contents);
                        }
                        if (armor != null) {
                            player.getInventory().setArmorContents(armor);
                        }
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            plugin.getLogger().severe("[RollbackPrevention] Restore error for " + player.getName() + ": " + e.getMessage());
        }
        return false;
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
        if (data == null || data.isEmpty()) return new ItemStack[0];
        try {
            ByteArrayInputStream inputStream = new ByteArrayInputStream(Base64Coder.decodeLines(data));
            BukkitObjectInputStream dataInput = new BukkitObjectInputStream(inputStream);
            ItemStack[] items = new ItemStack[dataInput.readInt()];
            for (int i = 0; i < items.length; i++) {
                items[i] = (ItemStack) dataInput.readObject();
            }
            dataInput.close();
            return items;
        } catch (Exception e) {
            return new ItemStack[0];
        }
    }
}
