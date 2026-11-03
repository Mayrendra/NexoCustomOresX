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
 * Dedicated player command interface for NexoCustomOresX v2.1.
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
            sender.sendMessage(plugin.getTranslationManager().parse(plugin.getConfiguredMessage("only_players", "<red>This command can only be used in-game.")));
            return true;
        }

        if (!player.hasPermission("nexocustomores.player.use")) {
            player.sendMessage(plugin.getTranslationManager().parse(plugin.getConfiguredMessage("no_permission", "<red>You do not have permission to use this command.")));
            return true;
        }

        if (args.length == 0) {
            sendPlayerHelp(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "profile" -> {
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return true;
            }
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
                    player.sendMessage(plugin.getTranslationManager().parse(plugin.getConfiguredMessage("no_theme_permission", "<red>You do not have permission to change your theme.")));
                    return true;
                }
                if (args.length >= 2) {
                    String themeKey = args[1].toUpperCase(Locale.ROOT);
                    if (!plugin.getDesignSystemManager().hasTheme(themeKey)) {
                        player.sendMessage(Component.text("Unknown theme. Open /customores theme to see the available palettes.", NamedTextColor.RED));
                        return true;
                    }
                    plugin.getDesignSystemManager().setPlayerTheme(player, themeKey);
                    plugin.getCustomUIManager().openPlayerDashboard(player);
                } else {
                    plugin.getCustomUIManager().openThemeSelectorGUI(player);
                }
                return true;
            }

            case "tp" -> {
                if (!player.hasPermission("nexocustomores.player.teleport")) {
                    player.sendMessage(plugin.getTranslationManager().parse(plugin.getConfiguredMessage("no_teleport_permission", "<red>You do not have permission to enter mining worlds.")));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(Component.text("Usage: /customores tp <world>", NamedTextColor.RED));
                    return true;
                }
                WorldRotationManager.CustomWorldInfo knownWorld =
                        plugin.getWorldRotationManager().getWorldInfo(args[1]);
                if (knownWorld == null) {
                    player.sendMessage(plugin.getTranslationManager().parse(plugin.getConfiguredMessage("unknown_world", "<red>Unknown world. Use one of the five official ore worlds.")));
                    return true;
                }
                String targetWorld = knownWorld.name();
                if (!plugin.getWorldRotationManager().isWorldActive(targetWorld)) {
                    player.sendMessage(plugin.getTranslationManager().parse(plugin.getConfiguredMessage("world_locked", "<red>This world is currently closed for the 24-hour rotation.")));
                    return true;
                }
                World w = Bukkit.getWorld(targetWorld);
                if (w == null) {
                    player.sendMessage(plugin.getTranslationManager().parse(plugin.getConfiguredMessage("world_not_loaded", "<yellow>This world is not ready yet. Please try again shortly.")));
                    return true;
                }
                player.teleport(w.getSpawnLocation());
                player.sendMessage(plugin.getTranslationManager().parse(plugin.getConfiguredMessage("teleported", "<green>Teleported to <aqua>{world}</aqua>. The 5000 x 5000 world border is active.").replace("{world}", targetWorld)));
                return true;
            }

            case "help" -> {
                sendPlayerHelp(player);
                return true;
            }

            default -> {
                sendPlayerHelp(player);
                return true;
            }
        }
    }

    private void sendPlayerHelp(Player player) {
        for (String line : plugin.getConfiguredCommands("player_help", List.of("<yellow>/customores</yellow> <gray>- Open your profile dashboard</gray>"))) {
            player.sendMessage(plugin.getTranslationManager().parse(line));
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player)) return List.of();

        if (args.length == 1) {
            return filterPrefix(List.of("profile", "wiki", "worlds", "tp", "theme", "help"), args[0]);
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
