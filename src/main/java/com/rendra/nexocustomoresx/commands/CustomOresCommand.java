package com.rendra.nexocustomoresx.commands;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.managers.WorldRotationManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dedicated player command interface for NexoCustomOresX v1.9.
 * Opens In-Game RPG Profile & Custom GUI Dashboard (No Book UI).
 */
public class CustomOresCommand implements CommandExecutor, TabCompleter {

    private final NexoCustomOresX plugin;

    public CustomOresCommand(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only in-game players can execute /customores navigation commands.", NamedTextColor.RED));
            return true;
        }

        if (!player.hasPermission("nexocustomores.player.use")) {
            player.sendMessage(Component.text("✘ You do not have permission to use /customores.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            plugin.getCustomUIManager().openPlayerDashboard(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "wiki" -> {
                plugin.getCustomUIManager().openOresEncyclopediaGUI(player);
                return true;
            }

            case "worlds" -> {
                plugin.getCustomUIManager().openWorldsGatewayGUI(player);
                return true;
            }

            case "theme" -> {
                if (!player.hasPermission("nexocustomores.player.theme")) {
                    player.sendMessage(Component.text("✘ Required permission: nexocustomores.player.theme", NamedTextColor.RED));
                    return true;
                }
                if (args.length >= 2) {
                    String themeKey = args[1].toUpperCase(Locale.ROOT);
                    plugin.getDesignSystemManager().setPlayerTheme(player, themeKey);
                } else {
                    plugin.getCustomUIManager().openThemeSelectorGUI(player);
                }
                return true;
            }

            case "tp" -> {
                if (!player.hasPermission("nexocustomores.player.teleport")) {
                    player.sendMessage(Component.text("✘ Required permission: nexocustomores.player.teleport", NamedTextColor.RED));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(Component.text("Usage: /customores tp <world>", NamedTextColor.RED));
                    return true;
                }
                WorldRotationManager.CustomWorldInfo knownWorld =
                        plugin.getWorldRotationManager().getWorldInfo(args[1]);
                if (knownWorld == null) {
                    player.sendMessage(Component.text("Unknown world. Choose one of the five official ore worlds.", NamedTextColor.RED));
                    return true;
                }
                String targetWorld = knownWorld.name();
                if (!plugin.getWorldRotationManager().isWorldActive(targetWorld)) {
                    player.sendMessage(Component.text("✘ World '" + targetWorld + "' is currently locked by the 24-hour rotation.", NamedTextColor.RED));
                    return true;
                }
                World w = Bukkit.getWorld(targetWorld);
                if (w == null) {
                    player.sendMessage(Component.text("This world is not loaded yet. Try again shortly; teleporting will not force a heavy world load.", NamedTextColor.YELLOW));
                    return true;
                }
                player.teleport(w.getSpawnLocation());
                player.sendMessage(Component.text("✔ Teleported to " + targetWorld + ". The 5000 × 5000 world border is active.", NamedTextColor.GREEN));
                return true;
            }

            case "help" -> {
                sendPlayerHelp(player);
                return true;
            }

            default -> {
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return true;
            }
        }
    }

    private void sendPlayerHelp(Player p) {
        p.sendMessage(Component.text("━━━━━━━━━━━━ [ CUSTOM ORES PLAYER GUIDE ] ━━━━━━━━━━━━", NamedTextColor.GOLD, TextDecoration.BOLD));
        p.sendMessage(Component.text("/customores - Open your profile dashboard", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores wiki - Open the custom ore field guide", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores worlds - Open the 24-hour world gateway", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores tp <world> - Teleport to an active mining world", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores theme - Open the palette selector", NamedTextColor.AQUA));
        p.sendMessage(Component.text("/polyglot [code] - Set your language (for example, en_us)", NamedTextColor.AQUA));
        p.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player)) return List.of();

        if (args.length == 1) {
            return filterPrefix(List.of("wiki", "worlds", "tp", "theme", "help"), args[0]);
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("tp")) {
                return filterPrefix(plugin.getWorldRotationManager().getActiveWorldNames(), args[1]);
            }
            if (sub.equals("theme")) {
                return filterPrefix(plugin.getDesignSystemManager().getAllThemes().stream().map(com.rendra.nexocustomoresx.managers.DesignSystemManager.ThemeToken::id).toList(), args[1]);
            }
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
