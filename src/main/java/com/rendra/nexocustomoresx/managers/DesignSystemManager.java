package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * In-Game Design System Builder Engine.
 * Allows Players & Operators to customize, preview, and build their in-game UI theme design tokens.
 * 100% Native Minecraft Book / Chat UI (NOT HTML).
 */
public class DesignSystemManager {

    private final NexoCustomOresX plugin;
    private final File designTokensFile;
    private FileConfiguration tokensConfig;

    private String serverDefaultTheme = "ROYAL_GOLD";
    private final Map<String, ThemeToken> themeRegistry = new LinkedHashMap<>();
    private final Map<UUID, String> playerThemeSelection = new HashMap<>();

    public DesignSystemManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
        this.designTokensFile = new File(plugin.getDataFolder(), "design_tokens.yml");
    }

    public void loadDesignTokens() {
        if (!designTokensFile.exists()) {
            plugin.saveResource("design_tokens.yml", false);
        }
        tokensConfig = YamlConfiguration.loadConfiguration(designTokensFile);
        themeRegistry.clear();

        serverDefaultTheme = tokensConfig.getString("server_default_theme", "ROYAL_GOLD").toUpperCase();
        ConfigurationSection themesSec = tokensConfig.getConfigurationSection("themes");

        if (themesSec != null) {
            for (String key : themesSec.getKeys(false)) {
                ConfigurationSection t = themesSec.getConfigurationSection(key);
                if (t == null) continue;

                String name = t.getString("display_name", key);
                String primary = t.getString("primary_color", "#FFE040");
                String secondary = t.getString("secondary_color", "#DF9B00");
                String accent = t.getString("accent_color", "#FFF380");
                String border = t.getString("border_decor", "✦ ═════════════════════════ ✦");
                String tag = t.getString("tag", "[THEME]");

                Sound sound;
                try {
                    sound = Sound.valueOf(t.getString("sound_scheme", "ENTITY_EXPERIENCE_ORB_PICKUP"));
                } catch (Exception e) {
                    sound = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
                }

                ThemeToken token = new ThemeToken(key.toUpperCase(), name, primary, secondary, accent, sound, border, tag);
                themeRegistry.put(key.toUpperCase(), token);
            }
        }
        plugin.getLogger().info("[DesignSystemManager] Loaded " + themeRegistry.size() + " in-game design system themes.");
    }

    public ThemeToken getTheme(String themeKey) {
        if (themeKey == null) return themeRegistry.getOrDefault(serverDefaultTheme, getDefaultFallbackTheme());
        return themeRegistry.getOrDefault(themeKey.toUpperCase(), themeRegistry.getOrDefault(serverDefaultTheme, getDefaultFallbackTheme()));
    }

    public ThemeToken getPlayerTheme(Player player) {
        if (player == null) return getTheme(serverDefaultTheme);
        String selected = playerThemeSelection.get(player.getUniqueId());
        return getTheme(selected);
    }

    public void setPlayerTheme(Player player, String themeKey) {
        ThemeToken token = getTheme(themeKey);
        playerThemeSelection.put(player.getUniqueId(), token.id());

        player.playSound(player.getLocation(), token.soundScheme(), 1.0f, 1.2f);
        player.sendMessage(MiniMessage.miniMessage().deserialize(
                "<gradient:" + token.primaryColor() + ":" + token.secondaryColor() + ">" +
                        "✔ [DESIGN-SYSTEM] Theme switched to: " + token.displayName() + " " + token.tag() + "</gradient>"
        ));
    }

    /**
     * Opens the In-Game Design System Builder UI for players and OPs (Native Book UI, NOT HTML).
     */
    public void openInGameThemeChooser(Player player) {
        ThemeToken activeToken = getPlayerTheme(player);

        Component title = Component.text("Theme Builder UI", NamedTextColor.GOLD);
        Component author = Component.text("By Rendra", NamedTextColor.YELLOW);

        // Page 1: Overview & Active Design System Token
        Component page1 = Component.text()
                .append(Component.text("🎨 DESIGN SYSTEM BUILDER\n", NamedTextColor.DARK_AQUA, TextDecoration.BOLD))
                .append(Component.text("In-Game UI Theme Engine\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("━━━━━━━━━━━━━━━━━━━\n\n", NamedTextColor.GRAY))
                .append(Component.text("Active UI Theme:\n", NamedTextColor.BLACK, TextDecoration.BOLD))
                .append(Component.text(activeToken.displayName() + "\n", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
                .append(Component.text("• Primary: " + activeToken.primaryColor() + "\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("• Secondary: " + activeToken.secondaryColor() + "\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("• Accent: " + activeToken.accentColor() + "\n\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("Select a palette on page 2 to personalize your in-game Web Portal, titles, and dialogue boxes.\n\n", NamedTextColor.BLACK))
                .append(Component.text("[ ▶ Browse Themes ]\n", NamedTextColor.BLUE, TextDecoration.BOLD, TextDecoration.UNDERLINED)
                        .clickEvent(ClickEvent.changePage(2)))
                .build();

        // Page 2: Theme Selectors
        var p2Builder = Component.text()
                .append(Component.text("AVAILABLE PALETTES\n", NamedTextColor.DARK_AQUA, TextDecoration.BOLD))
                .append(Component.text("Click any theme to apply:\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("━━━━━━━━━━━━━━━━━━━\n\n", NamedTextColor.GRAY));

        for (ThemeToken t : themeRegistry.values()) {
            boolean isCurrent = t.id().equalsIgnoreCase(activeToken.id());
            p2Builder.append(Component.text((isCurrent ? "✔ " : "• ") + t.displayName() + " " + t.tag() + "\n",
                            isCurrent ? NamedTextColor.DARK_GREEN : NamedTextColor.BLUE, isCurrent ? TextDecoration.BOLD : TextDecoration.UNDERLINED)
                    .hoverEvent(HoverEvent.showText(Component.text("Click to apply " + t.displayName(), NamedTextColor.AQUA)))
                    .clickEvent(ClickEvent.runCommand("/customores theme " + t.id())));
        }

        Component page2 = p2Builder.build();

        Book themeBook = Book.book(title, author, List.of(page1, page2));
        player.openBook(themeBook);
    }

    public void registerNewTheme(String id, String name, String primary, String accent) {
        String key = id.toUpperCase();
        ThemeToken token = new ThemeToken(key, name, primary, accent, "#FFFFFF", Sound.ENTITY_EXPERIENCE_ORB_PICKUP, "✦ ═══════ ✦", "[" + key + "]");
        themeRegistry.put(key, token);

        tokensConfig.set("themes." + key + ".display_name", name);
        tokensConfig.set("themes." + key + ".primary_color", primary);
        tokensConfig.set("themes." + key + ".secondary_color", accent);
        tokensConfig.set("themes." + key + ".accent_color", "#FFFFFF");
        tokensConfig.set("themes." + key + ".border_decor", "✦ ═════════════════════════ ✦");
        tokensConfig.set("themes." + key + ".tag", "[" + key + "]");

        try {
            tokensConfig.save(designTokensFile);
        } catch (IOException e) {
            plugin.getLogger().severe("[DesignSystem] Error saving theme: " + e.getMessage());
        }
    }

    public void setServerDefaultTheme(String themeKey) {
        this.serverDefaultTheme = themeKey.toUpperCase();
        tokensConfig.set("server_default_theme", serverDefaultTheme);
        try {
            tokensConfig.save(designTokensFile);
        } catch (IOException ignored) {}
    }

    public Collection<ThemeToken> getAllThemes() {
        return themeRegistry.values();
    }

    private ThemeToken getDefaultFallbackTheme() {
        return new ThemeToken("ROYAL_GOLD", "Royal Aurium Gold", "#FFE040", "#DF9B00", "#FFF380", Sound.ENTITY_EXPERIENCE_ORB_PICKUP, "✦ ═══════ ✦", "[GOLD]");
    }

    public record ThemeToken(
            String id, String displayName, String primaryColor, String secondaryColor, String accentColor,
            Sound soundScheme, String borderDecor, String tag
    ) {}
}
