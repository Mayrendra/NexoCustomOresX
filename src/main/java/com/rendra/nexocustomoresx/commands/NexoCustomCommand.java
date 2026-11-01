package com.rendra.nexocustomoresx.commands;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.hooks.NexoHook;
import com.rendra.nexocustomoresx.managers.DesignSystemManager;
import com.rendra.nexocustomoresx.managers.OreConfigManager;
import com.rendra.nexocustomoresx.models.UserData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dedicated Operator & Administrator Command Suite for NexoCustomOresX v1.2 (/nexocustom).
 * Features full cyber-security diagnostics, vault rollback, 24h world rotation,
 * dynamic ore configuration, and in-game design token management with comprehensive tab completion.
 */
public class NexoCustomCommand implements CommandExecutor, TabCompleter {

    private final NexoCustomOresX plugin;

    public NexoCustomCommand(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!hasAdminPermission(sender)) {
            sender.sendMessage(Component.text("✘ Access Denied. Requires 'nexocustomores.admin' permission.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player p) {
                plugin.getCustomUIManager().openOperatorControlGUI(p);
            } else {
                sendAdminHelp(sender);
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "menu", "gui", "dashboard" -> {
                if (sender instanceof Player p) {
                    plugin.getCustomUIManager().openOperatorControlGUI(p);
                } else {
                    sendAdminHelp(sender);
                }
                return true;
            }
            case "inspect" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /nexocustom inspect <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found online.", NamedTextColor.RED));
                    return true;
                }
                UserData data = plugin.getCachedUserData(target.getUniqueId());
                int score = plugin.getAntiDupeManager().getDupeScore(target.getUniqueId());
                boolean frozen = plugin.getAntiDupeManager().isFrozen(target.getUniqueId());

                sender.sendMessage(Component.text("━━━━━━━━━━━━━━━ [ PLAYER SECURITY AUDIT ] ━━━━━━━━━━━━━━━", NamedTextColor.GOLD, TextDecoration.BOLD));
                sender.sendMessage(Component.text("• Target: " + target.getName() + " (" + target.getUniqueId() + ")", NamedTextColor.YELLOW));
                sender.sendMessage(Component.text("• Mined Custom Ores: " + (data != null ? data.getOresMined() : 0), NamedTextColor.WHITE));
                sender.sendMessage(Component.text("• Dupe Violation Score: " + score + " (Threshold: 5)", score > 0 ? NamedTextColor.RED : NamedTextColor.GREEN));
                sender.sendMessage(Component.text("• Security Quarantine Status: " + (frozen ? "§cQUARANTINED" : "§aCLEAN"), NamedTextColor.WHITE));
                sender.sendMessage(Component.text("• Active World: " + target.getWorld().getName() + " [XYZ: " + target.getLocation().getBlockX() + ", " + target.getLocation().getBlockY() + ", " + target.getLocation().getBlockZ() + "]", NamedTextColor.GRAY));
                sender.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
                return true;
            }

            case "rollback", "restore" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /nexocustom rollback <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found online.", NamedTextColor.RED));
                    return true;
                }
                sender.sendMessage(Component.text("Restoring the latest inventory snapshot for " + target.getName() + "…", NamedTextColor.YELLOW));
                plugin.getRollbackPreventionManager().restoreFromVaultAsync(target, success -> {
                    if (success) {
                        sender.sendMessage(Component.text("✔ Restored an inventory snapshot for " + target.getName() + ".", NamedTextColor.GREEN));
                        target.sendMessage(Component.text("✔ Your inventory has been restored by a server administrator.", NamedTextColor.GREEN));
                    } else {
                        sender.sendMessage(Component.text("✘ No valid vault snapshot is available for " + target.getName() + ".", NamedTextColor.RED));
                    }
                });
                return true;
            }

            case "scan" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(Component.text("Only players can execute a spatial chunk scan.", NamedTextColor.RED));
                    return true;
                }
                int radius = 2;
                if (args.length >= 2) {
                    try {
                        radius = Integer.parseInt(args[1]);
                    } catch (NumberFormatException ex) {
                        sender.sendMessage(Component.text("Usage: /nexocustom scan <radius 1-5>", NamedTextColor.RED));
                        return true;
                    }
                }
                if (radius < 1 || radius > 5) {
                    sender.sendMessage(Component.text("Scan radius must be between 1 and 5 chunks.", NamedTextColor.RED));
                    return true;
                }
                p.sendMessage(Component.text("🔍 Scanning already-loaded chunks within " + radius + " chunks. This runs incrementally to avoid server lag.", NamedTextColor.AQUA));
                Chunk center = p.getLocation().getChunk();
                World world = p.getWorld();
                java.util.List<int[]> loadedChunks = new java.util.ArrayList<>();
                for (int cx = center.getX() - radius; cx <= center.getX() + radius; cx++) {
                    for (int cz = center.getZ() - radius; cz <= center.getZ() + radius; cz++) {
                        if (world.isChunkLoaded(cx, cz)) loadedChunks.add(new int[]{cx, cz});
                    }
                }
                final int[] cursor = {0};
                final int[] scanY = {world.getMinHeight()};
                final int[] customBlocksFound = {0};
                final int[] scannedChunks = {0};
                new org.bukkit.scheduler.BukkitRunnable() {
                    @Override public void run() {
                    if (!p.isOnline() || !p.getWorld().equals(world)) {
                        cancel();
                        return;
                    }
                    if (cursor[0] >= loadedChunks.size()) {
                        cancel();
                        p.sendMessage(Component.text("✔ Scan complete: " + customBlocksFound[0] + " custom ore blocks in " + scannedChunks[0] + " already-loaded chunks. This scan does not certify dupe-free status.", NamedTextColor.GREEN));
                        return;
                    }
                    int[] coords = loadedChunks.get(cursor[0]++);
                    if (!world.isChunkLoaded(coords[0], coords[1])) {
                        scanY[0] = world.getMinHeight();
                        return;
                    }
                    Chunk chunk = world.getChunkAt(coords[0], coords[1]);
                    if (scanY[0] == world.getMinHeight()) scannedChunks[0]++;
                    int endY = Math.min(scanY[0] + 16, world.getMaxHeight());
                    for (int y = scanY[0]; y < endY; y++) {
                        for (int x = 0; x < 16; x++) {
                            for (int z = 0; z < 16; z++) {
                                if (NexoHook.isCustomBlock(chunk.getBlock(x, y, z))) customBlocksFound[0]++;
                            }
                        }
                    }
                    if (endY >= world.getMaxHeight()) scanY[0] = world.getMinHeight();
                    else {
                        scanY[0] = endY;
                        cursor[0]--;
                    }
                    }
                }.runTaskTimer(plugin, 1L, 1L);
                return true;
            }

            case "freeze" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /nexocustom freeze <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found online.", NamedTextColor.RED));
                    return true;
                }
                plugin.getAntiDupeManager().freezePlayer(target);
                sender.sendMessage(Component.text("✔ " + target.getName() + " has been placed in security lockdown.", NamedTextColor.GREEN));
                return true;
            }

            case "unfreeze" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /nexocustom unfreeze <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found online.", NamedTextColor.RED));
                    return true;
                }
                plugin.getAntiDupeManager().unfreezePlayer(target.getUniqueId());
                sender.sendMessage(Component.text("✔ " + target.getName() + " has been released from security lockdown.", NamedTextColor.GREEN));
                target.sendMessage(Component.text("✔ Your security quarantine has been lifted.", NamedTextColor.GREEN));
                return true;
            }

            case "quarantine" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /nexocustom quarantine <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found online.", NamedTextColor.RED));
                    return true;
                }
                plugin.getAntiDupeManager().freezePlayer(target);
                Location safeHold = plugin.getWorldRotationManager().getSafeSpawn().clone().add(0, 50, 0);
                target.teleport(safeHold);
                sender.sendMessage(Component.text("✔ Quarantined " + target.getName() + " to secure holding observation.", NamedTextColor.GREEN));
                return true;
            }

            case "antivirus", "security" -> {
                plugin.getSecurityScanner().runSecurityAudit(sender);
                return true;
            }

            case "cycle", "rotate" -> {
                plugin.getWorldRotationManager().rotateWorlds(true);
                sender.sendMessage(Component.text("✔ 24-Hour World Rotation successfully executed!", NamedTextColor.GREEN));
                return true;
            }

            case "worldgen", "pregen" -> {
                if (args.length == 1 || args[1].equalsIgnoreCase("status")) {
                    sender.sendMessage(Component.text(plugin.getWorldPregenManager().getStatus(), NamedTextColor.AQUA));
                    return true;
                }
                if (args[1].equalsIgnoreCase("cancel")) {
                    plugin.getWorldPregenManager().cancel();
                    sender.sendMessage(Component.text("Chunk pre-generation stopped. Saved progress will resume next time.", NamedTextColor.YELLOW));
                    return true;
                }
                if (args[1].equalsIgnoreCase("start") && args.length >= 3) {
                    if (!plugin.getWorldPregenManager().start(args[2])) {
                        sender.sendMessage(Component.text("Use /nexocustom worldgen start <whitelisted-world|all>. A job may already be running.", NamedTextColor.RED));
                        return true;
                    }
                    sender.sendMessage(Component.text("Started throttled pre-generation for " + args[2] + ". The 5000x5000 border covers 314x314 chunks per world; use /nexocustom worldgen status to monitor it.", NamedTextColor.GREEN));
                    return true;
                }
                sender.sendMessage(Component.text("Usage: /nexocustom worldgen <status|start <world|all>|cancel>", NamedTextColor.YELLOW));
                return true;
            }

            case "worlds" -> {
                if (args.length == 1 || args[1].equalsIgnoreCase("status")) {
                    sender.sendMessage(Component.text("World cycle: " + plugin.getWorldRotationManager().getFormattedRemainingTime() + " remaining.", NamedTextColor.GOLD));
                    sender.sendMessage(Component.text("Active (3): " + String.join(", ", plugin.getWorldRotationManager().getActiveWorldNames()), NamedTextColor.AQUA));
                    List<String> reserve = plugin.getWorldRotationManager().getWorldNames().stream()
                            .filter(name -> !plugin.getWorldRotationManager().isWorldActive(name)).toList();
                    sender.sendMessage(Component.text("Reserve (2): " + String.join(", ", reserve), NamedTextColor.GRAY));
                    return true;
                }
                if (args[1].equalsIgnoreCase("cycle")) {
                    plugin.getWorldRotationManager().rotateWorlds(true);
                    sender.sendMessage(Component.text("The next deterministic 3/2 world cycle has started.", NamedTextColor.GREEN));
                    return true;
                }
                boolean resetNeedsConfirmation = plugin.getResetConfig().getBoolean("require_confirmation", true);
                boolean resetConfirmed = args.length >= 4 && args[3].equalsIgnoreCase("confirm");
                if (args[1].equalsIgnoreCase("reset") && args.length >= 3 && (!resetNeedsConfirmation || resetConfirmed)) {
                    String worldName = args[2];
                    if (!worldName.equalsIgnoreCase("all") && plugin.getWorldRotationManager().getWorldInfo(worldName) == null) {
                        sender.sendMessage(Component.text("Unknown world. Choose one of the five listed by /nexocustom worlds status.", NamedTextColor.RED));
                        return true;
                    }
                    sender.sendMessage(Component.text("Reset started for " + worldName + "; players will be moved out first. This removes mined blocks in the selected world(s).", NamedTextColor.YELLOW));
                    java.util.function.Consumer<Boolean> resetResult = success -> {
                        sender.sendMessage(Component.text(
                                success ? "World reset complete; theme terrain and mining veins will regenerate as chunks load." : "At least one reset failed; check the console and world folders before retrying.",
                                success ? NamedTextColor.GREEN : NamedTextColor.RED));
                        if (success && plugin.getWorldgenConfig().getBoolean("pregen.auto_start", false)) {
                            Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.getWorldPregenManager().start("all"), 40L);
                        }
                    };
                    if (worldName.equalsIgnoreCase("all")) plugin.getWorldRotationManager().resetAllWorlds(resetResult);
                    else plugin.getWorldRotationManager().resetWorld(worldName, true, resetResult);
                    return true;
                }
                sender.sendMessage(Component.text("Usage: /nexocustom worlds <status|cycle|reset <world|all>" + (resetNeedsConfirmation ? " confirm>" : ">"), NamedTextColor.YELLOW));
                return true;
            }

            case "border" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /nexocustom border <world> <size> (Max 5000)", NamedTextColor.RED));
                    return true;
                }
                String wName = args[1];
                World w = Bukkit.getWorld(wName);
                if (w == null) {
                    sender.sendMessage(Component.text("World not loaded.", NamedTextColor.RED));
                    return true;
                }
                double size;
                try {
                    size = Double.parseDouble(args[2]);
                } catch (NumberFormatException ex) {
                    sender.sendMessage(Component.text("World border size must be a number from 1 to 5000.", NamedTextColor.RED));
                    return true;
                }
                if (!Double.isFinite(size) || size < 1 || size > 5000) {
                    sender.sendMessage(Component.text("World border size must be between 1 and 5000.", NamedTextColor.RED));
                    return true;
                }
                w.getWorldBorder().setSize(size);
                sender.sendMessage(Component.text("✔ Set WorldBorder for " + wName + " to " + size + "x" + size, NamedTextColor.GREEN));
                return true;
            }

            case "ores" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /nexocustom ores <reload|list|info <ore>>", NamedTextColor.RED));
                    return true;
                }
                String oreSub = args[1].toLowerCase(Locale.ROOT);
                if (oreSub.equals("reload")) {
                    plugin.getOreConfigManager().loadOres();
                    sender.sendMessage(Component.text("✔ ores.yml reloaded successfully! " + plugin.getOreConfigManager().getAllOreDefinitions().size() + " custom ores active.", NamedTextColor.GREEN));
                } else if (oreSub.equals("list")) {
                    sender.sendMessage(Component.text("=== Registered Custom Ores (ores.yml) ===", NamedTextColor.GOLD));
                    for (OreConfigManager.OreDefinition def : plugin.getOreConfigManager().getAllOreDefinitions()) {
                        sender.sendMessage(Component.text("• " + def.id() + " (" + def.displayName() + ") - Y: " + def.minY() + " to " + def.maxY() + ", Tool: " + def.requiredTier(), NamedTextColor.YELLOW));
                    }
                } else if (oreSub.equals("info") && args.length >= 3) {
                    OreConfigManager.OreDefinition def = plugin.getOreConfigManager().getOre(args[2]);
                    if (def != null) {
                        sender.sendMessage(Component.text("--- Ore Info: " + def.displayName() + " ---", NamedTextColor.AQUA));
                        sender.sendMessage(Component.text("ID: " + def.id(), NamedTextColor.WHITE));
                        sender.sendMessage(Component.text("Height Range: Y " + def.minY() + " to " + def.maxY(), NamedTextColor.WHITE));
                        sender.sendMessage(Component.text("Vein Size: " + def.veinSize() + " (Veins/chunk: " + def.veinsPerChunk() + ")", NamedTextColor.WHITE));
                        sender.sendMessage(Component.text("Required Tool Tier: " + def.requiredTier(), NamedTextColor.WHITE));
                        sender.sendMessage(Component.text("Base Drop: " + def.baseDropId() + " (MMOItems: " + def.mmoItemType() + "/" + def.mmoItemId() + ")", NamedTextColor.WHITE));
                        sender.sendMessage(Component.text("XP Drop: " + def.minXp() + " - " + def.maxXp(), NamedTextColor.WHITE));
                    } else {
                        sender.sendMessage(Component.text("Ore '" + args[2] + "' not found in ores.yml.", NamedTextColor.RED));
                    }
                }
                return true;
            }

            case "theme" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /nexocustom theme <list|setserver <theme>|builder>", NamedTextColor.RED));
                    return true;
                }
                String themeSub = args[1].toLowerCase(Locale.ROOT);
                if (themeSub.equals("list")) {
                    sender.sendMessage(Component.text("=== Available Design System Tokens ===", NamedTextColor.GOLD));
                    for (DesignSystemManager.ThemeToken t : plugin.getDesignSystemManager().getAllThemes()) {
                        sender.sendMessage(Component.text("• " + t.id() + " - " + t.displayName() + " [" + t.primaryColor() + "/" + t.secondaryColor() + "]", NamedTextColor.AQUA));
                    }
                } else if (themeSub.equals("setserver") && args.length >= 3) {
                    String targetTheme = args[2].toUpperCase(Locale.ROOT);
                    DesignSystemManager.ThemeToken theme = plugin.getDesignSystemManager().getTheme(targetTheme);
                    if (theme != null) {
                        plugin.getDesignSystemManager().setServerDefaultTheme(targetTheme);
                    } else {
                        sender.sendMessage(Component.text("Unknown theme: " + targetTheme, NamedTextColor.RED));
                        return true;
                    }
                    sender.sendMessage(Component.text("✔ Server default UI design theme set to: " + targetTheme, NamedTextColor.GREEN));
                } else if (themeSub.equals("builder") || themeSub.equals("gui")) {
                    if (sender instanceof Player p) {
                        plugin.getCustomUIManager().openThemeSelectorGUI(p);
                    } else {
                        sender.sendMessage(Component.text("Only players can open the in-game theme builder.", NamedTextColor.RED));
                    }
                }
                return true;
            }

            case "give" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /nexocustom give <player> <ore_id> [amount]", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found online.", NamedTextColor.RED));
                    return true;
                }
                String itemId = args[2].toLowerCase(Locale.ROOT);
                int amount = 1;
                if (args.length >= 4) {
                    try {
                        amount = Integer.parseInt(args[3]);
                    } catch (NumberFormatException ex) {
                        sender.sendMessage(Component.text("Amount must be a number from 1 to 64.", NamedTextColor.RED));
                        return true;
                    }
                }
                if (amount < 1 || amount > 64) {
                    sender.sendMessage(Component.text("Amount must be between 1 and 64.", NamedTextColor.RED));
                    return true;
                }
                ItemStack item = NexoHook.getItem(itemId);
                if (item == null) {
                    sender.sendMessage(Component.text("Item '" + itemId + "' not recognized by Nexo.", NamedTextColor.RED));
                    return true;
                }
                item.setAmount(amount);
                target.getInventory().addItem(item);
                sender.sendMessage(Component.text("✔ Gave " + amount + "x " + itemId + " to " + target.getName(), NamedTextColor.GREEN));
                return true;
            }

            case "reload" -> {
                plugin.reloadAllConfigurations();
                sender.sendMessage(Component.text("✔ NexoCustomOresX v1.9.0 reloaded successfully! (Configs, ores.yml, menus, design tokens, locales)", NamedTextColor.GREEN));
                return true;
            }

            default -> sendAdminHelp(sender);
        }
        return true;
    }

    private boolean hasAdminPermission(CommandSender sender) {
        return sender.isOp() || sender.hasPermission("nexocustomores.admin") || sender.hasPermission("nexocustomoresx.admin");
    }

    private void sendAdminHelp(CommandSender sender) {
        sender.sendMessage(Component.text("━━━━━━━━━━━━ [ NEXOCUSTOM OPERATOR MANUAL ] ━━━━━━━━━━━━", NamedTextColor.GOLD, TextDecoration.BOLD));
        sender.sendMessage(Component.text("/nexocustom inspect <player> - Audit player vault & dupe score", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom rollback <player> - Restore inventory from MySQL vault", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom scan [radius] - Scan chunks for dupe anomalies", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom freeze / unfreeze <player> - Toggle player lockdown", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom quarantine <player> - Isolate player to secure observation", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom antivirus - Run server cybersecurity & vulnerability audit", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom cycle - Force 24h world rotation immediately", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom worlds status|cycle|reset <world|all> confirm - Manage 3 active + 2 reserve worlds", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom worldgen start <world|all>|status|cancel - Throttled 5000x5000 island generation", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom border <world> <size> - Set custom world border (max 5000)", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom ores <reload|list|info <ore>> - Manage custom ores config", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/nexocustom theme <list|setserver|builder> - In-Game Design System Builder", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/nexocustom give <player> <item> [qty] - Give custom ores items", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("/nexocustom reload - Reload all configurations, ores, and translations", NamedTextColor.GREEN));
        sender.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!hasAdminPermission(sender)) return List.of();

        if (args.length == 1) {
            return filterPrefix(List.of(
                    "inspect", "rollback", "scan", "freeze", "unfreeze", "quarantine",
                    "antivirus", "cycle", "worlds", "worldgen", "border", "ores", "theme", "give", "reload"
            ), args[0]);
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            return switch (sub) {
                case "inspect", "rollback", "freeze", "unfreeze", "quarantine", "give" ->
                        filterPrefix(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
                case "border" ->
                        filterPrefix(plugin.getWorldRotationManager().getActiveWorldNames(), args[1]);
                case "ores" ->
                        filterPrefix(List.of("reload", "list", "info"), args[1]);
                case "theme" ->
                        filterPrefix(List.of("list", "setserver", "builder"), args[1]);
                case "worlds" ->
                        filterPrefix(List.of("status", "cycle", "reset"), args[1]);
                case "worldgen", "pregen" ->
                        filterPrefix(List.of("status", "start", "cancel"), args[1]);
                default -> List.of();
            };
        }

        if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("give")) {
                return filterPrefix(List.of(
                        "aurium_ore", "aurium_deepslate_ore", "raw_aurium", "aurium_ingot",
                        "sunstone_ore", "sunstone_deepslate_ore", "sunstone_gem",
                        "moonstone_ore", "moonstone_deepslate_ore", "moonstone_shard",
                        "frostite_ore", "frostite_deepslate_ore", "raw_frostite", "frostite_crystal",
                        "voidite_ore", "voidite_deepslate_ore", "voidite_scrap", "voidite_ingot"
                ), args[2]);
            }
            if (sub.equals("ores") && args[1].equalsIgnoreCase("info")) {
                return filterPrefix(List.of("aurium", "sunstone", "moonstone", "frostite", "voidite"), args[2]);
            }
            if (sub.equals("theme") && args[1].equalsIgnoreCase("setserver")) {
                return filterPrefix(plugin.getDesignSystemManager().getAllThemes().stream().map(DesignSystemManager.ThemeToken::id).toList(), args[2]);
            }
            if (sub.equals("border")) {
                return filterPrefix(List.of("1000", "2000", "3000", "4000", "5000"), args[2]);
            }
            if (sub.equals("worldgen") && args[1].equalsIgnoreCase("start")) {
                List<String> choices = new ArrayList<>(plugin.getWorldRotationManager().getWorldNames());
                choices.add("all");
                return filterPrefix(choices, args[2]);
            }
            if (sub.equals("worlds") && args[1].equalsIgnoreCase("reset")) {
                List<String> choices = new ArrayList<>(plugin.getWorldRotationManager().getWorldNames());
                choices.add("all");
                return filterPrefix(choices, args[2]);
            }
        }

        if (args.length == 4 && args[0].equalsIgnoreCase("worlds") && args[1].equalsIgnoreCase("reset")) {
            return filterPrefix(List.of("confirm"), args[3]);
        }

        return List.of();
    }

    private List<String> filterPrefix(List<String> source, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> res = new ArrayList<>();
        for (String s : source) {
            if (s.toLowerCase(Locale.ROOT).startsWith(lower)) {
                res.add(s);
            }
        }
        return res;
    }
}
