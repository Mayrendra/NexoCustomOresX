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
    private final File playerThemesFile;
    private FileConfiguration playerThemesConfig;

    private String serverDefaultTheme = "ROYAL_GOLD";
    private final Map<String, ThemeToken> themeRegistry = new LinkedHashMap<>();
    private final Map<UUID, String> playerThemeSelection = new HashMap<>();

    public DesignSystemManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
        this.designTokensFile = new File(plugin.getDataFolder(), "design_tokens.yml");
        this.playerThemesFile = new File(plugin.getDataFolder(), "player-themes.yml");
    }

    public void loadDesignTokens() {
        if (!designTokensFile.exists()) {
            plugin.saveResource("design_tokens.yml", false);
        }
        tokensConfig = YamlConfiguration.loadConfiguration(designTokensFile);
        themeRegistry.clear();
        playerThemesConfig = YamlConfiguration.loadConfiguration(playerThemesFile);
        playerThemeSelection.clear();
        ConfigurationSection savedPlayers = playerThemesConfig.getConfigurationSection("players");
        if (savedPlayers != null) {
            for (String uuid : savedPlayers.getKeys(false)) {
                String theme = savedPlayers.getString(uuid, "").toUpperCase(Locale.ROOT);
                if (!theme.isBlank()) {
                    try { playerThemeSelection.put(UUID.fromString(uuid), theme); }
                    catch (IllegalArgumentException invalidUuid) {
                        plugin.getLogger().warning("Ignoring invalid UUID in player-themes.yml: " + uuid);
                    }
                }
            }
        }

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
                sound = SoundResolver.resolve(t.getString("sound_scheme", "ENTITY_EXPERIENCE_ORB_PICKUP"),
                        Sound.ENTITY_EXPERIENCE_ORB_PICKUP);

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
        ThemeToken token = themeKey == null ? null : themeRegistry.get(themeKey.toUpperCase(Locale.ROOT));
        if (token == null) {
            player.sendMessage(Component.text("Unknown interface theme.", NamedTextColor.RED));
            return;
        }
        playerThemeSelection.put(player.getUniqueId(), token.id());
        playerThemesConfig.set("players." + player.getUniqueId(), token.id());
        try {
            playerThemesConfig.save(playerThemesFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save theme preference for " + player.getName() + ": " + e.getMessage());
        }

        player.playSound(player.getLocation(), token.soundScheme(), 1.0f, 1.2f);
        player.sendMessage(MiniMessage.miniMessage().deserialize(
                "<gradient:" + token.primaryColor() + ":" + token.secondaryColor() + ">" +
                        "✔ [DESIGN-SYSTEM] Theme switched to: " + token.displayName() + " " + token.tag() + "</gradient>"
        ));
    }

    /**
     * Opens the In-Game Design System Builder UI for players and OPs (Custom GUI).
     */
    public void openInGameThemeChooser(Player player) {
        if (plugin.getCustomUIManager() != null) {
            plugin.getCustomUIManager().openThemeSelectorGUI(player);
        }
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

    public boolean hasTheme(String themeKey) {
        return themeKey != null && themeRegistry.containsKey(themeKey.toUpperCase(Locale.ROOT));
    }

    private ThemeToken getDefaultFallbackTheme() {
        return new ThemeToken("ROYAL_GOLD", "Royal Aurium Gold", "#FFE040", "#DF9B00", "#FFF380", Sound.ENTITY_EXPERIENCE_ORB_PICKUP, "✦ ═══════ ✦", "[GOLD]");
    }

    public record ThemeToken(
            String id, String displayName, String primaryColor, String secondaryColor, String accentColor,
            Sound soundScheme, String borderDecor, String tag
    ) {}
}
