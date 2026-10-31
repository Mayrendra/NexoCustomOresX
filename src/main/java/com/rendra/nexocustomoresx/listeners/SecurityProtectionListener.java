package com.rendra.nexocustomoresx.listeners;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.hooks.NexoHook;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * High-Security Listener patching piston dupes, placed-ore re-mine exploits,
 * and world border clipping boundaries.
 */
public class SecurityProtectionListener implements Listener {

    private final NexoCustomOresX plugin;
    // Cache of player-placed blocks to prevent infinite place-and-mine drop exploits
    private static final Set<Location> playerPlacedOres = ConcurrentHashMap.newKeySet();

    public SecurityProtectionListener(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    public static boolean isPlayerPlaced(Location loc) {
        return playerPlacedOres.contains(loc);
    }

    public static void removePlayerPlaced(Location loc) {
        playerPlacedOres.remove(loc);
    }

    public static void clearTrackedPlacements() {
        playerPlacedOres.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOrePlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        ItemStack held = event.getItemInHand();
        String customId = NexoHook.getItemId(held);

        if (customId != null && customId.contains("ore")) {
            // Track player-placed ore location so mining it later does not award infinite bonus gems
            playerPlacedOres.add(block.getLocation());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        for (Block b : event.getBlocks()) {
            if (isProtectedCustomOre(b)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        for (Block b : event.getBlocks()) {
            if (isProtectedCustomOre(b)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBorderEscape(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        String worldName = player.getWorld().getName();

        if (worldName.startsWith("world_")) {
            Location to = event.getTo();
            if (to == null) return;

            // Strict 5000x5000 clamp (coordinate limit: -2500 to 2500)
            if (Math.abs(to.getX()) > 2500.0 || Math.abs(to.getZ()) > 2500.0) {
                event.setCancelled(true);
                Location clamped = to.clone();
                clamped.setX(Math.max(-2495.0, Math.min(2495.0, clamped.getX())));
                clamped.setZ(Math.max(-2495.0, Math.min(2495.0, clamped.getZ())));
                player.teleport(clamped);
                player.sendMessage(Component.text("⚠ [WORLD BORDER] 5000x5000 maximum boundary reached!", NamedTextColor.RED));
            }
        }
    }

    private boolean isProtectedCustomOre(Block b) {
        if (NexoHook.isCustomBlock(b)) return true;
        String name = b.getType().name();
        return name.contains("ORE") || b.getType() == Material.NOTE_BLOCK;
    }
}
