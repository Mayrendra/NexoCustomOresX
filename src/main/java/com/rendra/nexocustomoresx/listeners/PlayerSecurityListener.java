package com.rendra.nexocustomoresx.listeners;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;

public class PlayerSecurityListener implements Listener {

    private final NexoCustomOresX plugin;

    public PlayerSecurityListener(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Load UserData from database asynchronously (No auto-open GUI on join)
        plugin.loadUserData(player.getUniqueId(), player.getName(), (userData) -> {
            userData.setLastSeen(System.currentTimeMillis());
            plugin.saveUserDataAsync(userData);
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
            if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) {
                event.setTo(from.setDirection(to.getDirection()));
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommandPreprocessWhenFrozen(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (plugin.getAntiDupeManager().isFrozen(player.getUniqueId())) {
            String msg = event.getMessage().toLowerCase();
            if (!msg.startsWith("/nexocustom") && !msg.startsWith("/customores")) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDropWhenFrozen(PlayerDropItemEvent event) {
        if (plugin.getAntiDupeManager().isFrozen(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteractWhenFrozen(PlayerInteractEvent event) {
        if (plugin.getAntiDupeManager().isFrozen(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }
}
