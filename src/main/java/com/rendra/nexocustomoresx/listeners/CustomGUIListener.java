package com.rendra.nexocustomoresx.listeners;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.ui.CustomUIManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

public class CustomGUIListener implements Listener {

    private final NexoCustomOresX plugin;

    public CustomGUIListener(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title());
        if (!title.contains("Your Profile") && !title.contains("◈ NexoCustomOresX ◈")) return;

        // Prevent taking any items
        event.setCancelled(true);

        ItemStack current = event.getCurrentItem();
        if (current == null || current.getType().isAir()) return;

        // Sound feedback on click
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);

        int slot = event.getRawSlot();

        // 1. DASHBOARD NAVIGATION (Your Profile [!] or NexoCustomOresX Dashboard)
        if (title.contains("Your Profile") || title.contains(CustomUIManager.DASHBOARD_TITLE)) {
            if (slot == 20) {
                // Open Ores Encyclopedia
                plugin.getCustomUIManager().openOresEncyclopediaGUI(player);
            } else if (slot == 22) {
                // Open Worlds Gateway
                plugin.getCustomUIManager().openWorldsGatewayGUI(player);
            } else if (slot == 24) {
                // Open Theme Selector
                plugin.getCustomUIManager().openThemeSelectorGUI(player);
            } else if (slot == 29) {
                // Open Language Selector
                plugin.getCustomUIManager().openLanguageSelectorGUI(player);
            } else if (slot == 33 && player.isOp()) {
                // Open Operator Center
                plugin.getCustomUIManager().openOperatorControlGUI(player);
            } else if (slot == 49) {
                // Close
                player.closeInventory();
            }
            return;
        }

        // 2. ORES ENCYCLOPEDIA NAVIGATION
        if (title.contains(CustomUIManager.ENCYCLOPEDIA_TITLE)) {
            if (slot == 45) {
                plugin.getCustomUIManager().openPlayerDashboard(player);
            } else if (slot == 49) {
                player.closeInventory();
            }
            return;
        }

        // 3. WORLDS GATEWAY NAVIGATION
        if (title.contains(CustomUIManager.WORLDS_TITLE)) {
            if (slot == 45) {
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return;
            } else if (slot == 49) {
                player.closeInventory();
                return;
            }

            String targetWorld = null;
            if (slot == 11) targetWorld = "world_aurium_highlands";
            else if (slot == 13) targetWorld = "world_sunstone_barrens";
            else if (slot == 15) targetWorld = "world_moonstone_caverns";
            else if (slot == 29) targetWorld = "world_frostite_glacier";
            else if (slot == 33) targetWorld = "world_voidite_abyss";

            if (targetWorld != null) {
                if (!plugin.getWorldRotationManager().isWorldActive(targetWorld)) {
                    player.sendMessage(Component.text("✘ Dunia '" + targetWorld + "' sedang terkunci dalam siklus rotasi 24 jam!", NamedTextColor.RED));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                    return;
                }
                World w = Bukkit.getWorld(targetWorld);
                if (w == null) {
                    w = Bukkit.createWorld(new org.bukkit.WorldCreator(targetWorld));
                }
                if (w != null) {
                    player.closeInventory();
                    player.teleport(w.getSpawnLocation());
                    player.sendMessage(Component.text("✔ Berhasil terhubung ke custom world: " + targetWorld + " (World border 5000x5000 aktif)", NamedTextColor.GREEN));
                    player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);
                }
            }
            return;
        }

        // 4. THEME SELECTOR NAVIGATION
        if (title.contains(CustomUIManager.THEMES_TITLE)) {
            if (slot == 45) {
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return;
            } else if (slot == 49) {
                player.closeInventory();
                return;
            }

            String themeKey = null;
            if (slot == 11) themeKey = "ROYAL_GOLD";
            else if (slot == 13) themeKey = "SOLAR_FLAME";
            else if (slot == 15) themeKey = "LUNAR_CYAN";
            else if (slot == 29) themeKey = "CRYO_FROST";
            else if (slot == 31) themeKey = "ABYSSAL_VOID";
            else if (slot == 33) themeKey = "CYBERPUNK_NEON";

            if (themeKey != null) {
                plugin.getDesignSystemManager().setPlayerTheme(player, themeKey);
                // Refresh Theme Selector GUI
                plugin.getCustomUIManager().openThemeSelectorGUI(player);
            }
            return;
        }

        // 4b. LANGUAGE SELECTOR NAVIGATION
        if (title.contains(CustomUIManager.LANG_TITLE)) {
            if (slot == 45) {
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return;
            } else if (slot == 49) {
                player.closeInventory();
                return;
            }

            String lang = null;
            if (slot == 10) lang = "en_US";
            else if (slot == 11) lang = "id_ID";
            else if (slot == 12) lang = "zh_CN";
            else if (slot == 13) lang = "es_ES";
            else if (slot == 14) lang = "ru_RU";
            else if (slot == 15) lang = "ja_JP";
            else if (slot == 16) lang = "de_DE";
            else if (slot == 19) lang = "fr_FR";
            else if (slot == 20) lang = "pt_BR";
            else if (slot == 21) lang = "ko_KR";
            else if (slot == 22) lang = "vi_VN";
            else if (slot == 23) lang = "th_TH";
            else if (slot == 24) lang = "ar_SA";
            else if (slot == 25) lang = "tr_TR";

            if (lang != null) {
                plugin.setPlayerLanguage(player.getUniqueId(), lang);
                player.sendMessage(Component.text("✔ Voice language harmonized to: " + lang + " 🌐", NamedTextColor.GREEN));
                plugin.getCustomUIManager().openLanguageSelectorGUI(player);
            }
            return;
        }

        // 5. OPERATOR CONTROL CENTER
        if (title.contains(CustomUIManager.OP_TITLE)) {
            if (!player.isOp() && !player.hasPermission("nexocustomores.admin")) {
                player.closeInventory();
                player.sendMessage(Component.text("✘ Akses ditolak. Memerlukan izin admin.", NamedTextColor.RED));
                return;
            }

            if (slot == 11) {
                // Antivirus
                player.closeInventory();
                plugin.getSecurityScanner().runSecurityAudit(player);
            } else if (slot == 13) {
                // Scan
                player.performCommand("nexocustom scan 3");
            } else if (slot == 15) {
                // Cycle
                plugin.getWorldRotationManager().rotateWorlds(true);
                player.sendMessage(Component.text("✔ Siklus 24h World Rotation berhasil dieksekusi secara instan!", NamedTextColor.GREEN));
                player.closeInventory();
            } else if (slot == 29) {
                // Rollback
                player.sendMessage(Component.text("Gunakan: /nexocustom rollback <player> untuk memulihkan inventori.", NamedTextColor.YELLOW));
                player.closeInventory();
            } else if (slot == 31) {
                // Ores reload
                plugin.getOreConfigManager().loadOres();
                player.sendMessage(Component.text("✔ Konfigurasi master ores.yml berhasil dimuat ulang!", NamedTextColor.GREEN));
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.7f, 1.2f);
            } else if (slot == 33) {
                // Theme
                plugin.getCustomUIManager().openThemeSelectorGUI(player);
            } else if (slot == 45) {
                // Reload all
                plugin.reloadAllConfigurations();
                player.sendMessage(Component.text("✔ NexoCustomOresX v1.3 reloaded successfully!", NamedTextColor.GREEN));
                player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.5f);
            } else if (slot == 49) {
                player.closeInventory();
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title());
        if (title.contains("◈ NexoCustomOresX ◈") || title.contains("Your Profile")) {
            event.setCancelled(true);
        }
    }
}
