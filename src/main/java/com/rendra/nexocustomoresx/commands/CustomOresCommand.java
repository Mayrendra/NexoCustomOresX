package com.rendra.nexocustomoresx.commands;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.managers.DesignSystemManager;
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
 * Dedicated Player Command Interface for NexoCustomOresX v1.2 (/customores, /oremenu, /oreportal).
 * Provides interactive web portal navigation, ore encyclopedia, 24-hour rotating world access,
 * personal mining analytics, and the in-game Design System Builder.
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
            plugin.getWebPortalUIManager().openWebPortal(player, 1);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "portal", "menu", "gui" -> {
                if (!player.hasPermission("nexocustomores.player.menu")) {
                    player.sendMessage(Component.text("✘ Permission required: nexocustomores.player.menu", NamedTextColor.RED));
                    return true;
                }
                plugin.getWebPortalUIManager().openWebPortal(player, 1);
                return true;
            }

            case "wiki", "ores", "encyclopedia" -> {
                plugin.getWebPortalUIManager().openWebPortal(player, 2);
                return true;
            }

            case "worlds", "rotation" -> {
                plugin.getWebPortalUIManager().openWebPortal(player, 3);
                return true;
            }

            case "stats", "analytics" -> {
                if (!player.hasPermission("nexocustomores.player.stats")) {
                    player.sendMessage(Component.text("✘ Permission required: nexocustomores.player.stats", NamedTextColor.RED));
                    return true;
                }
                plugin.getWebPortalUIManager().openWebPortal(player, 4);
                return true;
            }

            case "tp", "travel", "warp" -> {
                if (!player.hasPermission("nexocustomores.player.teleport")) {
                    player.sendMessage(Component.text("✘ Permission required: nexocustomores.player.teleport", NamedTextColor.RED));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(Component.text("Usage: /customores tp <world_name>", NamedTextColor.RED));
                    return true;
                }
                String targetWorld = args[1];
                if (!plugin.getWorldRotationManager().isWorldActive(targetWorld)) {
                    player.sendMessage(Component.text("✘ World '" + targetWorld + "' is currently closed in the 24h rotation cycle!", NamedTextColor.RED));
                    return true;
                }
                World w = Bukkit.getWorld(targetWorld);
                if (w == null) {
                    w = Bukkit.createWorld(new org.bukkit.WorldCreator(targetWorld));
                }
                if (w != null) {
                    player.teleport(w.getSpawnLocation());
                    player.sendMessage(Component.text("✔ Connected to custom world: " + targetWorld + " (World border active: 5000x5000)", NamedTextColor.GREEN));
                }
                return true;
            }

            case "theme", "design", "builder" -> {
                if (!player.hasPermission("nexocustomores.player.theme")) {
                    player.sendMessage(Component.text("✘ Permission required: nexocustomores.player.theme", NamedTextColor.RED));
                    return true;
                }
                if (args.length >= 2) {
                    String themeKey = args[1].toUpperCase(Locale.ROOT);
                    plugin.getDesignSystemManager().setPlayerTheme(player, themeKey);
                } else {
                    plugin.getDesignSystemManager().openInGameThemeChooser(player);
                }
                return true;
            }

            case "help" -> {
                sendPlayerHelp(player);
                return true;
            }

            default -> {
                plugin.getWebPortalUIManager().openWebPortal(player, 1);
                return true;
            }
        }
    }

    private void sendPlayerHelp(Player p) {
        p.sendMessage(Component.text("━━━━━━━━━━━━ [ CUSTOM ORES PLAYER GUIDE ] ━━━━━━━━━━━━", NamedTextColor.GOLD, TextDecoration.BOLD));
        p.sendMessage(Component.text("/customores - Open the Unified Web Portal", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores wiki - View Custom Ores Encyclopedia & Y-Levels", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores worlds - Check 24-Hour Active Mining Worlds", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores tp <world> - Teleport to an active mining world", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores stats - View personal mining statistics & vault status", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores theme - Open the In-Game Design System Studio", NamedTextColor.AQUA));
        p.sendMessage(Component.text("/polyglot [code] - Switch dialogue language (e.g. en_us, id_id, ja_jp)", NamedTextColor.AQUA));
        p.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player player)) return List.of();

        if (args.length == 1) {
            return filterPrefix(List.of("portal", "wiki", "worlds", "tp", "stats", "theme", "help"), args[0]);
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("tp") || sub.equals("travel")) {
                return filterPrefix(plugin.getWorldRotationManager().getActiveWorldNames(), args[1]);
            }
            if (sub.equals("theme") || sub.equals("design")) {
                return filterPrefix(plugin.getDesignSystemManager().getAllThemes().stream().map(DesignSystemManager.ThemeToken::id).toList(), args[1]);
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
