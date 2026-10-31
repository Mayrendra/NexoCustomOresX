package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Advanced Anti-Dupe, Anti-Glitch & Exploit Prevention Engine.
 * Safeguards custom ores against fast-break packet spam, piston dupes, and unauthorized tool exploits.
 */
public class AntiDupeManager {

    private final NexoCustomOresX plugin;

    // Track last break times to prevent fast packet-duping
    private final Map<UUID, Long> lastBreakTime = new ConcurrentHashMap<>();
    // Dupe violation scores
    private final Map<UUID, Integer> dupeScores = new ConcurrentHashMap<>();
    // Frozen suspect players
    private final Set<UUID> frozenPlayers = ConcurrentHashMap.newKeySet();

    private static final long MIN_BREAK_DELAY_MS = 140L; // Human / Vanilla packet threshold

    public AntiDupeManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    /**
     * Validates whether a player is legitimately breaking a custom ore.
     * @return true if legitimate, false if suspicious / dupe attempt
     */
    public boolean validateBreakLegitimacy(Player player, Block block, String oreId) {
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();

        // 1. Check if player is frozen
        if (frozenPlayers.contains(uuid)) {
            player.sendMessage(Component.text("✘ You are security frozen by an administrator pending audit!", NamedTextColor.RED));
            return false;
        }

        // 2. Fast-Break / Packet Dupe Detection
        Long last = lastBreakTime.get(uuid);
        if (last != null && (now - last) < MIN_BREAK_DELAY_MS) {
            recordDupeAttempt(player, "FAST_BREAK_PACKET_SPAM (" + (now - last) + "ms)");
            return false;
        }
        lastBreakTime.put(uuid, now);

        // 3. Tool Tier Validation
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!isToolTierLegitimate(tool, oreId)) {
            player.sendMessage(Component.text("✘ Your tool tier is too weak to mine this custom ore without shattering it!", NamedTextColor.RED));
            return false;
        }

        return true;
    }

    private boolean isToolTierLegitimate(ItemStack tool, String oreId) {
        if (tool == null || tool.getType().isAir()) return false;
        Material type = tool.getType();
        String name = type.name();

        if (!name.endsWith("_PICKAXE")) {
            return false;
        }

        if (oreId.startsWith("voidite")) {
            // Strictly requires Netherite
            return name.startsWith("NETHERITE_");
        } else if (oreId.startsWith("moonstone")) {
            // Strictly requires Diamond or Netherite
            return name.startsWith("DIAMOND_") || name.startsWith("NETHERITE_");
        } else {
            // Aurium, Sunstone, Frostite requires Iron, Diamond, or Netherite
            return name.startsWith("IRON_") || name.startsWith("DIAMOND_") || name.startsWith("NETHERITE_");
        }
    }

    public void recordDupeAttempt(Player player, String reason) {
        UUID uuid = player.getUniqueId();
        int score = dupeScores.merge(uuid, 1, Integer::sum);

        plugin.getLogger().warning("[ANTI-DUPE ALERT] Player " + player.getName() + " triggered exploit check: " + reason + " (Score: " + score + ")");

        // Alert online OPs
        Component alert = Component.text("⚠ [SHIELD ALERT] " + player.getName() + " suspected dupe: " + reason + " (Score: " + score + ")",
                NamedTextColor.RED, TextDecoration.BOLD);
        for (Player op : Bukkit.getOnlinePlayers()) {
            if (op.isOp() || op.hasPermission("nexocustomoresx.admin")) {
                op.sendMessage(alert);
            }
        }

        // Auto-freeze if score reaches threshold
        if (score >= 5 && !frozenPlayers.contains(uuid)) {
            freezePlayer(player);
            Bukkit.broadcast(Component.text("🛡 [SHIELD] " + player.getName() + " has been auto-quarantined for suspicious packet duping.", NamedTextColor.DARK_RED));
        }
    }

    public void freezePlayer(Player player) {
        frozenPlayers.add(player.getUniqueId());
        player.sendTitle("§4§lSECURITY LOCKDOWN", "§cYou are quarantined for exploit audit.", 10, 100, 20);
    }

    public boolean unfreezePlayer(UUID uuid) {
        dupeScores.remove(uuid);
        return frozenPlayers.remove(uuid);
    }

    public boolean isFrozen(UUID uuid) {
        return frozenPlayers.contains(uuid);
    }

    public int getDupeScore(UUID uuid) {
        return dupeScores.getOrDefault(uuid, 0);
    }
}
