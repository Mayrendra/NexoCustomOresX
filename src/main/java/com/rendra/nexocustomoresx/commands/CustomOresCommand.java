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
 * Dedicated player command interface for NexoCustomOresX v1.8.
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
            player.sendMessage(Component.text("✘ Anda tidak memiliki izin untuk menggunakan /customores.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            plugin.getCustomUIManager().openPlayerDashboard(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "portal", "menu", "gui", "dashboard" -> {
                if (!player.hasPermission("nexocustomores.player.menu")) {
                    player.sendMessage(Component.text("✘ Izin diperlukan: nexocustomores.player.menu", NamedTextColor.RED));
                    return true;
                }
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return true;
            }

            case "wiki", "ores", "encyclopedia" -> {
                plugin.getCustomUIManager().openOresEncyclopediaGUI(player);
                return true;
            }

            case "worlds", "rotation" -> {
                plugin.getCustomUIManager().openWorldsGatewayGUI(player);
                return true;
            }

            case "stats", "analytics", "records" -> {
                if (!player.hasPermission("nexocustomores.player.stats")) {
                    player.sendMessage(Component.text("✘ Izin diperlukan: nexocustomores.player.stats", NamedTextColor.RED));
                    return true;
                }
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return true;
            }

            case "theme", "design", "builder" -> {
                if (!player.hasPermission("nexocustomores.player.theme")) {
                    player.sendMessage(Component.text("✘ Izin diperlukan: nexocustomores.player.theme", NamedTextColor.RED));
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

            case "tp", "travel", "warp" -> {
                if (!player.hasPermission("nexocustomores.player.teleport")) {
                    player.sendMessage(Component.text("✘ Izin diperlukan: nexocustomores.player.teleport", NamedTextColor.RED));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(Component.text("Penggunaan: /customores tp <nama_world>", NamedTextColor.RED));
                    return true;
                }
                WorldRotationManager.CustomWorldInfo knownWorld =
                        plugin.getWorldRotationManager().getWorldInfo(args[1]);
                if (knownWorld == null) {
                    player.sendMessage(Component.text("World tidak dikenal. Pilih salah satu dari lima dunia ore resmi.", NamedTextColor.RED));
                    return true;
                }
                String targetWorld = knownWorld.name();
                if (!plugin.getWorldRotationManager().isWorldActive(targetWorld)) {
                    player.sendMessage(Component.text("✘ Dunia '" + targetWorld + "' sedang terkunci dalam rotasi 24 jam!", NamedTextColor.RED));
                    return true;
                }
                World w = Bukkit.getWorld(targetWorld);
                if (w == null) {
                    player.sendMessage(Component.text("Dunia sedang disiapkan. Coba lagi sebentar lagi agar teleport tidak memicu world load berat.", NamedTextColor.YELLOW));
                    return true;
                }
                player.teleport(w.getSpawnLocation());
                player.sendMessage(Component.text("✔ Terhubung ke custom world: " + targetWorld + " (World border 5000x5000 aktif)", NamedTextColor.GREEN));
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
        p.sendMessage(Component.text("/customores - Buka Custom Profile & GUI Dashboard", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores wiki - Lihat Ensiklopedia Custom Ores & Ketinggian Y", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores worlds - Buka GUI Rotasi 3 Dunia Custom 24 Jam", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores tp <world> - Teleportasi ke dunia penambangan aktif", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores stats - Buka rekaman penambangan & status vault", NamedTextColor.YELLOW));
        p.sendMessage(Component.text("/customores theme - Buka In-Game Design System Studio", NamedTextColor.AQUA));
        p.sendMessage(Component.text("/polyglot [code] - Ganti bahasa (e.g. en_us, id_id, ja_jp)", NamedTextColor.AQUA));
        p.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player)) return List.of();

        if (args.length == 1) {
            return filterPrefix(List.of("portal", "wiki", "worlds", "tp", "stats", "theme", "help"), args[0]);
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("tp") || sub.equals("travel")) {
                return filterPrefix(plugin.getWorldRotationManager().getActiveWorldNames(), args[1]);
            }
            if (sub.equals("theme") || sub.equals("design")) {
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
