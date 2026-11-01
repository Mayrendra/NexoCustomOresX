package com.rendra.nexocustomoresx.managers;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Multi-language Translation Manager supporting 14 languages across the globe.
 */
public class TranslationManager {

    private final NexoCustomOresX plugin;
    private final Map<String, FileConfiguration> localeConfigs = new HashMap<>();
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public static final String[] SUPPORTED_LOCALES = {
            "en_US", "id_ID", "zh_CN", "es_ES", "ru_RU",
            "ja_JP", "de_DE", "fr_FR", "pt_BR", "ko_KR",
            "vi_VN", "th_TH", "ar_SA", "tr_TR"
    };

    public TranslationManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    public void loadTranslations() {
        localeConfigs.clear();
        File localesFolder = new File(plugin.getDataFolder(), "locales");
        if (!localesFolder.exists()) {
            localesFolder.mkdirs();
        }

        for (String locale : SUPPORTED_LOCALES) {
            String fileName = locale + ".yml";
            File file = new File(localesFolder, fileName);
            plugin.updateBundledYaml("locales/" + fileName);
            FileConfiguration config = YamlConfiguration.loadConfiguration(file);

            // Defaults from internal jar
            InputStream defStream = plugin.getResource("locales/" + fileName);
            if (defStream != null) {
                config.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(defStream, StandardCharsets.UTF_8)));
                config.options().copyDefaults(true);
                try {
                    config.save(file);
                } catch (java.io.IOException e) {
                    plugin.getLogger().warning("Could not update locale defaults for " + fileName + ": " + e.getMessage());
                }
            }

            localeConfigs.put(locale.toLowerCase(), config);
        }
        plugin.getLogger().info("[TranslationManager] Loaded " + localeConfigs.size() + " worldwide language localizations.");
    }

    public String getRaw(String locale, String key) {
        String loc = (locale == null) ? "en_us" : locale.toLowerCase();
        FileConfiguration config = localeConfigs.get(loc);
        if (config == null || !config.contains(key)) {
            config = localeConfigs.get("en_us");
        }
        if (config == null || !config.contains(key)) {
            return key;
        }
        return config.getString(key, key);
    }

    public Component getComponent(Player player, String key) {
        String locale = getPlayerLocale(player);
        String raw = getRaw(locale, key);
        return parse(raw);
    }

    public String getPlayerLocale(Player player) {
        if (player == null) return "en_us";
        // Check custom player preference first
        String pref = plugin.getPlayerLanguage(player.getUniqueId());
        if (pref != null && !pref.isEmpty()) {
            return pref.toLowerCase();
        }
        // Detect client locale
        try {
            return player.locale().toString().toLowerCase();
        } catch (Exception e) {
            return "en_us";
        }
    }

    public Component parse(String text) {
        if (text == null) return Component.empty();
        if (text.contains("<") && text.contains(">")) {
            return miniMessage.deserialize(text);
        }
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }
}
