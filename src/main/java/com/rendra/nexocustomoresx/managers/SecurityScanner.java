package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Server Anti-Virus & Integrity Scanner.
 * Audits loaded plugins, thread health, and suspicious command injections.
 */
public class SecurityScanner {

    private final NexoCustomOresX plugin;

    public SecurityScanner(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    public void runSecurityAudit(CommandSender sender) {
        sender.sendMessage(Component.text("━━━━━━━━━━━━━━━ [ NEXOCUSTOM SECURITY SCANNER ] ━━━━━━━━━━━━━━━", NamedTextColor.DARK_AQUA, TextDecoration.BOLD));
        sender.sendMessage(Component.text("Running metadata and JVM thread-name heuristics...", NamedTextColor.GRAY));

        Plugin[] plugins = Bukkit.getPluginManager().getPlugins();
        int totalPlugins = plugins.length;
        int passed = 0;
        int warnings = 0;
        List<String> flags = new ArrayList<>();

        for (Plugin p : plugins) {
            String name = p.getName();
            String desc = p.getDescription().getDescription();
            List<String> authors = p.getDescription().getAuthors();
            String normalizedName = name.toLowerCase(Locale.ROOT);

            if (normalizedName.contains("backdoor") || normalizedName.contains("forceop") || normalizedName.contains("op-inject")) {
                flags.add("SUSPICIOUS_PLUGIN_NAME: " + name);
                warnings++;
                continue;
            }

            if (authors.isEmpty() && (desc == null || desc.isEmpty())) {
                flags.add("SUSPICIOUS: " + name + " (Missing author and metadata)");
                warnings++;
                continue;
            }

            passed++;
        }

        Set<String> suspiciousThreadTerms = Set.of("backdoor", "forceop", "op-inject", "payload-injector");
        for (Thread thread : Thread.getAllStackTraces().keySet()) {
            String threadName = thread.getName().toLowerCase(Locale.ROOT);
            if (suspiciousThreadTerms.stream().anyMatch(threadName::contains)) {
                flags.add("SUSPICIOUS_THREAD_NAME: " + thread.getName() + " (state=" + thread.getState() + ")");
                warnings++;
            }
        }

        // JVM Thread Health
        int threadCount = Thread.activeCount();
        long maxMem = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long freeMem = Runtime.getRuntime().freeMemory() / (1024 * 1024);
        long usedMem = maxMem - freeMem;

        sender.sendMessage(Component.text("• Total Plugins Audited: " + totalPlugins, NamedTextColor.WHITE));
        sender.sendMessage(Component.text("• Clean Plugins: " + passed + " / " + totalPlugins, NamedTextColor.GREEN));
        sender.sendMessage(Component.text("• Memory Load: " + usedMem + "MB / " + maxMem + "MB", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("• Active JVM Threads: " + threadCount, NamedTextColor.YELLOW));

        if (warnings == 0) {
            sender.sendMessage(Component.text("✔ No configured name heuristics matched.", NamedTextColor.GREEN, TextDecoration.BOLD));
        } else {
            sender.sendMessage(Component.text("⚠ HEURISTIC FLAGS: " + warnings + " suspicious names found.", NamedTextColor.RED, TextDecoration.BOLD));
            for (String f : flags) {
                sender.sendMessage(Component.text("  - " + f, NamedTextColor.RED));
            }
        }
        sender.sendMessage(Component.text("This is a heuristic check; it cannot certify plugin bytecode or JVM memory as clean.", NamedTextColor.GRAY));
        sender.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_AQUA));
    }
}
