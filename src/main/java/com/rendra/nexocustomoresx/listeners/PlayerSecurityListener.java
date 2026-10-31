package com.rendra.nexocustomoresx.listeners;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.hooks.NexoHook;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

public class PlayerSecurityListener implements Listener {

    private final NexoCustomOresX plugin;

    public PlayerSecurityListener(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // 1. Load UserData from database asynchronously
        plugin.loadUserData(player.getUniqueId(), player.getName(), (userData) -> {
            // 2. Deliver custom Nexo Web Terminal to player if never received
            if (!userData.hasGuideBook()) {
                player.getInventory().addItem(plugin.getWebPortalUIManager().createPhysicalWebDevice());
                userData.setHasGuideBook(true);
                plugin.saveUserDataAsync(userData);

                // Auto-open Web Portal on first join
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (player.isOnline()) {
                        plugin.getWebPortalUIManager().openWebPortal(player, 1);
                    }
                }, 20L);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        // Persist inventory state before disconnect
        plugin.getRollbackPreventionManager().saveSnapshotAsync(player, "PLAYER_DISCONNECT");
        plugin.updatePlayerLastSeen(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerMoveWhenFrozen(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (plugin.getAntiDupeManager().isFrozen(player.getUniqueId())) {
            Location from = event.getFrom();
            Location to = event.getTo();
            if (from.getX() != to.getX() || from.getZ() != to.getZ()) {
                event.setTo(from.setDirection(to.getDirection()));
                player.sendMessage(Component.text("✘ You are security frozen pending audit!", NamedTextColor.RED));
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDropWhenFrozen(PlayerDropItemEvent event) {
        if (plugin.getAntiDupeManager().isFrozen(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemHeldChange(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getNewSlot());

        if (item != null && !item.getType().isAir()) {
            String customId = NexoHook.getItemId(item);
            if (customId != null) {
                // Player is holding a custom ore item - save snapshot to prevent rollback
                plugin.getRollbackPreventionManager().saveSnapshotAsync(player, "HELD_CUSTOM_ITEM");
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        ItemStack item = event.getMainHandItem();
        if (item != null && !item.getType().isAir() && NexoHook.getItemId(item) != null) {
            plugin.getRollbackPreventionManager().saveSnapshotAsync(event.getPlayer(), "SWAP_HAND_CUSTOM_ITEM");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        String worldName = player.getWorld().getName();

        // Enforce 24h rotating world lockdown
        if (worldName.startsWith("world_") && !plugin.getWorldRotationManager().isWorldActive(worldName)) {
            Location spawn = plugin.getWorldRotationManager().getSafeSpawn();
            player.teleport(spawn);
            player.sendMessage(Component.text("✘ That custom world is currently closed in rotation! Transported to safe spawn.", NamedTextColor.RED));
        }
    }
}
