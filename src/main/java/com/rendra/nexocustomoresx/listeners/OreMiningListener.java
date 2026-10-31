package com.rendra.nexocustomoresx.listeners;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.hooks.GeyserHook;
import com.rendra.nexocustomoresx.hooks.MMOItemsHook;
import com.rendra.nexocustomoresx.hooks.NexoHook;
import com.rendra.nexocustomoresx.hooks.WorldGuardHook;
import com.rendra.nexocustomoresx.managers.OreConfigManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Random;
import java.util.Set;

/**
 * Handles custom ore mining, enforcing Anti-Dupe checks, WorldGuard compliance,
 * active custom world validation, MMOItems drops, and anti-rollback persistence.
 */
public class OreMiningListener implements Listener {

    private final NexoCustomOresX plugin;
    private final Random random = new Random();

    private static final Set<String> CUSTOM_ORES = Set.of(
            "aurium_ore", "aurium_deepslate_ore",
            "sunstone_ore", "sunstone_deepslate_ore",
            "moonstone_ore", "moonstone_deepslate_ore",
            "frostite_ore", "frostite_deepslate_ore",
            "voidite_ore", "voidite_deepslate_ore"
    );

    public OreMiningListener(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();

        // 1. Detect if this is a custom Nexo ore
        String customId = NexoHook.getCustomBlockId(block);
        if (customId == null || !CUSTOM_ORES.contains(customId)) {
            return;
        }

        Location loc = block.getLocation();
        String worldName = loc.getWorld().getName();

        // 2. Enforce Anti-Dupe & Exploit Validation (Fast break, packet dupe, tool tier)
        if (!plugin.getAntiDupeManager().validateBreakLegitimacy(player, block, customId)) {
            event.setCancelled(true);
            return;
        }

        // 3. Enforce active world verification (if world is in rotation pool)
        if (worldName.startsWith("world_") && !plugin.getWorldRotationManager().isWorldActive(worldName)) {
            event.setCancelled(true);
            player.sendMessage(Component.text("✘ This custom world is currently locked in rotation!", NamedTextColor.RED));
            return;
        }

        // 4. Enforce WorldGuard region security
        if (!WorldGuardHook.canMineCustomOre(player, loc)) {
            event.setCancelled(true);
            player.playSound(loc, Sound.BLOCK_CHEST_LOCKED, 1.0f, 0.8f);

            if (GeyserHook.isBedrockPlayer(player)) {
                GeyserHook.sendBedrockAlert(player, "§c§l[WorldGuard] Protected Territory!");
            } else {
                player.sendMessage(Component.text("✘ [WorldGuard] You do not have permission to mine custom ores in this region!",
                        NamedTextColor.RED, TextDecoration.BOLD));
            }
            return;
        }

        // 5. Check if ore was player-placed (prevent infinite re-mine dupe exploit)
        boolean playerPlaced = SecurityProtectionListener.isPlayerPlaced(loc);
        if (playerPlaced) {
            SecurityProtectionListener.removePlayerPlaced(loc);
            // Placed ores drop basic block without MMOItems bonus drops or extra XP
            return;
        }

        // 6. Apply XP and MMOItems integration drops from ores.yml
        OreConfigManager.OreDefinition oreDef = plugin.getOreConfigManager().getOreDefinition(customId);
        if (oreDef != null && oreDef.enabled()) {
            int xp = oreDef.xpMin() + random.nextInt(Math.max(1, oreDef.xpMax() - oreDef.xpMin() + 1));
            event.setExpToDrop(xp);
        }

        if (MMOItemsHook.isAvailable()) {
            ItemStack mmoDrop = MMOItemsHook.getOreDrop(customId);
            if (mmoDrop != null) {
                loc.getWorld().dropItemNaturally(loc.clone().add(0.5, 0.5, 0.5), mmoDrop);
            }
        }

        // 7. Visual & Audio feedback
        triggerOreEffects(customId, loc, oreDef);

        // 8. Update player statistics
        plugin.incrementPlayerOresMined(player.getUniqueId());

        // 9. ANTI-ROLLBACK TRIGGER: Persist snapshot to database vault
        plugin.getRollbackPreventionManager().saveSnapshotAsync(player, "CUSTOM_ORE_MINED");
    }

    private void triggerOreEffects(String oreId, Location loc, OreConfigManager.OreDefinition def) {
        Location center = loc.clone().add(0.5, 0.5, 0.5);

        if (def != null) {
            loc.getWorld().playSound(loc, def.soundEffect(), 0.9f, 1.2f);
            loc.getWorld().spawnParticle(def.particleEffect(), center, 16, 0.35, 0.35, 0.35, 0.05);
            return;
        }

        // Default fallbacks
        if (oreId.startsWith("aurium")) {
            loc.getWorld().playSound(loc, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
            loc.getWorld().spawnParticle(Particle.WAX_ON, center, 14, 0.3, 0.3, 0.3, 0.05);
        } else if (oreId.startsWith("sunstone")) {
            loc.getWorld().playSound(loc, Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 1.4f);
            loc.getWorld().spawnParticle(Particle.FLAME, center, 16, 0.3, 0.3, 0.3, 0.04);
        } else if (oreId.startsWith("moonstone")) {
            loc.getWorld().playSound(loc, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.5f);
            loc.getWorld().spawnParticle(Particle.END_ROD, center, 18, 0.3, 0.3, 0.3, 0.04);
        } else if (oreId.startsWith("frostite")) {
            loc.getWorld().playSound(loc, Sound.BLOCK_GLASS_BREAK, 0.9f, 1.6f);
            loc.getWorld().spawnParticle(Particle.SNOWFLAKE, center, 20, 0.4, 0.4, 0.4, 0.05);
        } else if (oreId.startsWith("voidite")) {
            loc.getWorld().playSound(loc, Sound.ENTITY_ENDER_EYE_DEATH, 1.0f, 0.7f);
            loc.getWorld().spawnParticle(Particle.PORTAL, center, 40, 0.4, 0.4, 0.4, 0.8);
        }
    }
}
