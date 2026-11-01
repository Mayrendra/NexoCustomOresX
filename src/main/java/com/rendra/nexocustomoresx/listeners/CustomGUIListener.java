package com.rendra.nexocustomoresx.listeners;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.ui.CustomUIManager;
import com.rendra.nexocustomoresx.ui.CustomMenuHolder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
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

        if (!(event.getView().getTopInventory().getHolder() instanceof CustomMenuHolder holder)) return;
        String menuKey = holder.getMenuKey();

        // Prevent taking any items
        event.setCancelled(true);
        if (plugin.getAntiDupeManager().isFrozen(player.getUniqueId())) return;

        ItemStack current = event.getCurrentItem();
        if (current == null || current.getType().isAir()) return;

        // Sound feedback on click
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);

        int slot = event.getRawSlot();

        // 1. DASHBOARD NAVIGATION (Your Profile [!] or NexoCustomOresX Dashboard)
        if (menuKey.equals("dashboard")) {
            if (slot == plugin.getCustomUIManager().getMenuSlot("player-dashboard", "wiki", 20)) {
                // Open Ores Encyclopedia
                plugin.getCustomUIManager().openOresEncyclopediaGUI(player);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("player-dashboard", "worlds", 22)) {
                // Open Worlds Gateway
                plugin.getCustomUIManager().openWorldsGatewayGUI(player);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("player-dashboard", "theme", 24)) {
                // Open Theme Selector
                plugin.getCustomUIManager().openThemeSelectorGUI(player);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("player-dashboard", "language", 29)) {
                // Open Language Selector
                plugin.getCustomUIManager().openLanguageSelectorGUI(player);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("player-dashboard", "operator", 33)
                    && (player.isOp() || player.hasPermission("nexocustomores.admin"))) {
                // Open Operator Center
                plugin.getCustomUIManager().openOperatorControlGUI(player);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("player-dashboard", "close", 49)) {
                // Close
                player.closeInventory();
            }
            return;
        }

        // 2. ORES ENCYCLOPEDIA NAVIGATION
        if (menuKey.equals("encyclopedia")) {
            if (slot == plugin.getCustomUIManager().getMenuSlot("encyclopedia", "back", 45)) {
                plugin.getCustomUIManager().openPlayerDashboard(player);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("encyclopedia", "close", 49)) {
                player.closeInventory();
            }
            return;
        }

        // 3. WORLDS GATEWAY NAVIGATION
        if (menuKey.equals("worlds")) {
            if (slot == plugin.getCustomUIManager().getMenuSlot("worlds", "back", 45)) {
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return;
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("worlds", "close", 49)) {
                player.closeInventory();
                return;
            }

            String targetWorld = null;
            if (slot == plugin.getCustomUIManager().getMenuSlot("worlds", "aurium", 11)) targetWorld = "world_aurium_highlands";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("worlds", "sunstone", 13)) targetWorld = "world_sunstone_barrens";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("worlds", "moonstone", 15)) targetWorld = "world_moonstone_caverns";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("worlds", "frostite", 29)) targetWorld = "world_frostite_glacier";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("worlds", "voidite", 33)) targetWorld = "world_voidite_abyss";

            if (targetWorld != null) {
                if (!plugin.getWorldRotationManager().isWorldActive(targetWorld)) {
                    player.sendMessage(Component.text("✘ World '" + targetWorld + "' is currently locked by the 24-hour rotation.", NamedTextColor.RED));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                    return;
                }
                World w = Bukkit.getWorld(targetWorld);
                if (w == null) {
                    player.sendMessage(Component.text("This world is still loading. Please try again shortly.", NamedTextColor.YELLOW));
                    return;
                }
                if (w != null) {
                    player.closeInventory();
                    player.teleport(w.getSpawnLocation());
                    player.sendMessage(Component.text("✔ Teleported to " + targetWorld + ". The 5000 × 5000 world border is active.", NamedTextColor.GREEN));
                    player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);
                }
            }
            return;
        }

        // 4. THEME SELECTOR NAVIGATION
        if (menuKey.equals("themes")) {
            if (slot == plugin.getCustomUIManager().getMenuSlot("themes", "back", 45)) {
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return;
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("themes", "close", 49)) {
                player.closeInventory();
                return;
            }

            String themeKey = null;
            if (slot == plugin.getCustomUIManager().getMenuSlot("themes", "royal_gold", 11)) themeKey = "ROYAL_GOLD";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("themes", "solar_flame", 13)) themeKey = "SOLAR_FLAME";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("themes", "lunar_cyan", 15)) themeKey = "LUNAR_CYAN";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("themes", "cryo_frost", 29)) themeKey = "CRYO_FROST";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("themes", "abyssal_void", 31)) themeKey = "ABYSSAL_VOID";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("themes", "cyberpunk_neon", 33)) themeKey = "CYBERPUNK_NEON";

            if (themeKey != null) {
                plugin.getDesignSystemManager().setPlayerTheme(player, themeKey);
                // Refresh Theme Selector GUI
                plugin.getCustomUIManager().openThemeSelectorGUI(player);
            }
            return;
        }

        // 4b. LANGUAGE SELECTOR NAVIGATION
        if (menuKey.equals("languages")) {
            if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "back", 45)) {
                plugin.getCustomUIManager().openPlayerDashboard(player);
                return;
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "close", 49)) {
                player.closeInventory();
                return;
            }

            String lang = null;
            if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "en_US", 10)) lang = "en_US";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "id_ID", 11)) lang = "id_ID";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "zh_CN", 12)) lang = "zh_CN";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "es_ES", 13)) lang = "es_ES";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "ru_RU", 14)) lang = "ru_RU";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "ja_JP", 15)) lang = "ja_JP";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "de_DE", 16)) lang = "de_DE";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "fr_FR", 19)) lang = "fr_FR";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "pt_BR", 20)) lang = "pt_BR";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "ko_KR", 21)) lang = "ko_KR";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "vi_VN", 22)) lang = "vi_VN";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "th_TH", 23)) lang = "th_TH";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "ar_SA", 24)) lang = "ar_SA";
            else if (slot == plugin.getCustomUIManager().getMenuSlot("languages", "tr_TR", 25)) lang = "tr_TR";

            if (lang != null) {
                plugin.setPlayerLanguage(player.getUniqueId(), lang);
                player.sendMessage(Component.text("✔ Voice language harmonized to: " + lang + " 🌐", NamedTextColor.GREEN));
                plugin.getCustomUIManager().openLanguageSelectorGUI(player);
            }
            return;
        }

        if (menuKey.equals("rollback-targets")) {
            if (!player.isOp() && !player.hasPermission("nexocustomores.admin")) {
                player.closeInventory();
                player.sendMessage(Component.text("✘ Access denied. Administrator permission is required.", NamedTextColor.RED));
                return;
            }
            if (slot == plugin.getCustomUIManager().getMenuSlot("rollback-targets", "back", 45)) {
                plugin.getCustomUIManager().openOperatorControlGUI(player);
                return;
            }
            if (slot == plugin.getCustomUIManager().getMenuSlot("rollback-targets", "close", 49)) {
                player.closeInventory();
                return;
            }
            java.util.UUID targetId = holder.getTarget(slot);
            if (targetId == null) return;
            Player target = Bukkit.getPlayer(targetId);
            if (target == null) {
                player.sendMessage(Component.text("That player is no longer online.", NamedTextColor.RED));
                plugin.getCustomUIManager().openRollbackTargetGUI(player);
                return;
            }
            player.closeInventory();
            player.sendMessage(Component.text("Restoring the latest inventory snapshot for " + target.getName() + "…", NamedTextColor.YELLOW));
            plugin.getRollbackPreventionManager().restoreFromVaultAsync(target, success -> {
                if (success) {
                    player.sendMessage(Component.text("✔ Inventory snapshot restored for " + target.getName() + ".", NamedTextColor.GREEN));
                    target.sendMessage(Component.text("✔ Your inventory was restored by an administrator.", NamedTextColor.GREEN));
                } else {
                    player.sendMessage(Component.text("✘ No valid vault snapshot is available for " + target.getName() + ".", NamedTextColor.RED));
                }
            });
            return;
        }

        // 5. OPERATOR CONTROL CENTER
        if (menuKey.equals("operator")) {
            if (!player.isOp() && !player.hasPermission("nexocustomores.admin")) {
                player.closeInventory();
                player.sendMessage(Component.text("✘ Access denied. Administrator permission is required.", NamedTextColor.RED));
                return;
            }

            if (slot == plugin.getCustomUIManager().getMenuSlot("operator", "antivirus", 11)) {
                // Antivirus
                player.closeInventory();
                plugin.getSecurityScanner().runSecurityAudit(player);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("operator", "scan", 13)) {
                // Scan
                player.performCommand("nexocustom scan 3");
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("operator", "cycle", 15)) {
                // Cycle
                plugin.getWorldRotationManager().rotateWorlds(true);
                player.sendMessage(Component.text("✔ The 24-hour world rotation has started.", NamedTextColor.GREEN));
                player.closeInventory();
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("operator", "rollback", 29)) {
                plugin.getCustomUIManager().openRollbackTargetGUI(player);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("operator", "ores_reload", 31)) {
                // Ores reload
                plugin.getOreConfigManager().loadOres();
                player.sendMessage(Component.text("✔ ores.yml has been reloaded.", NamedTextColor.GREEN));
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.7f, 1.2f);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("operator", "theme", 33)) {
                String themeId = plugin.getDesignSystemManager().getPlayerTheme(player).id();
                plugin.getDesignSystemManager().setServerDefaultTheme(themeId);
                player.sendMessage(Component.text("✔ Server default palette set to " + themeId + ".", NamedTextColor.GREEN));
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("operator", "reload", 45)) {
                // Reload all
                plugin.reloadAllConfigurations();
                player.sendMessage(Component.text("✔ NexoCustomOresX v1.9 configuration reloaded.", NamedTextColor.GREEN));
                player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.5f);
            } else if (slot == plugin.getCustomUIManager().getMenuSlot("operator", "close", 49)) {
                player.closeInventory();
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof CustomMenuHolder) {
            event.setCancelled(true);
        }
    }
}
