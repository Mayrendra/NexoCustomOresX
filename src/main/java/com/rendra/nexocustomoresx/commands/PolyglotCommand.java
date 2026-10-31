package com.rendra.nexocustomoresx.commands;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.managers.TranslationManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

/**
 * Creative language switcher command (/polyglot, /voice, /lingua).
 * Avoids boring /lang and opens the interactive flag-based Voice Hub.
 */
public class PolyglotCommand implements CommandExecutor, TabCompleter {

    private final NexoCustomOresX plugin;

    public PolyglotCommand(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage(Component.text("Console voice is permanently set to en_US.", NamedTextColor.RED));
            return true;
        }

        // If no argument, open the Language Selector GUI
        if (args.length == 0) {
            plugin.getCustomUIManager().openLanguageSelectorGUI(p);
            return true;
        }

        String targetCode = args[0];
        boolean valid = false;
        for (String loc : TranslationManager.SUPPORTED_LOCALES) {
            if (loc.equalsIgnoreCase(targetCode)) {
                targetCode = loc;
                valid = true;
                break;
            }
        }

        if (!valid) {
            p.sendMessage(Component.text("✘ Language code '" + targetCode + "' not recognized.", NamedTextColor.RED));
            p.sendMessage(Component.text("Opening Polyglot Voice Hub for one-click selection...", NamedTextColor.GRAY));
            plugin.getCustomUIManager().openLanguageSelectorGUI(p);
            return true;
        }

        plugin.setPlayerLanguage(p.getUniqueId(), targetCode);
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.4f);
        p.sendMessage(Component.text("✔ Voice language harmonized to: " + targetCode + " 🌐", NamedTextColor.GREEN));
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Arrays.asList(TranslationManager.SUPPORTED_LOCALES);
        }
        return List.of();
    }
}
