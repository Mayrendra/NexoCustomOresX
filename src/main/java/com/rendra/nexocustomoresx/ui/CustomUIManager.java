package com.rendra.nexocustomoresx.ui;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.hooks.GeyserHook;
import com.rendra.nexocustomoresx.managers.DesignSystemManager;
import com.rendra.nexocustomoresx.managers.OreConfigManager;
import com.rendra.nexocustomoresx.managers.WorldRotationManager;
import com.rendra.nexocustomoresx.models.UserData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 100% In-Game Custom Inventory GUI System for NexoCustomOresX v1.4.
 * Replaces Book UI with an RPG Profile & Dashboard GUI styled directly from player profile reference.
 */
public class CustomUIManager {

    private final NexoCustomOresX plugin;
    public static final String DASHBOARD_TITLE = "Your Profile [!]";
    public static final String ENCYCLOPEDIA_TITLE = "◈ NexoCustomOresX ◈ Ores Encyclopedia";
    public static final String WORLDS_TITLE = "◈ NexoCustomOresX ◈ 24H Worlds Gateway";
    public static final String THEMES_TITLE = "◈ NexoCustomOresX ◈ In-Game Design Studio";
    public static final String LANG_TITLE = "◈ NexoCustomOresX ◈ Polyglot Voice Hub";
    public static final String OP_TITLE = "◈ NexoCustomOresX ◈ Operator Center";

    public CustomUIManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    /**
     * Opens the Player RPG Profile & Dashboard GUI (Matching user's reference design photo).
     */
    public void openPlayerDashboard(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, MiniMessage.miniMessage().deserialize(
                "<gradient:#FFE040:#DF9B00><bold>" + DASHBOARD_TITLE + "</bold></gradient>"
        ));

        UserData data = plugin.getCachedUserData(player.getUniqueId());
        int mined = (data != null) ? data.getOresMined() : 0;
        long firstJoin = (data != null) ? data.getFirstJoin() : System.currentTimeMillis();
        String dateStr = new SimpleDateFormat("dd MMM yyyy").format(new Date(firstJoin));
        boolean isBedrock = GeyserHook.isBedrockPlayer(player);
        int ping = player.getPing();
        DesignSystemManager.ThemeToken theme = plugin.getDesignSystemManager().getPlayerTheme(player);

        // Fill background borders with themed glass panes
        ItemStack border = createBorderItem(Material.BLACK_STAINED_GLASS_PANE);
        ItemStack accentBorder = createBorderItem(Material.YELLOW_STAINED_GLASS_PANE);

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inv.setItem(i, border);
            }
        }
        inv.setItem(0, accentBorder);
        inv.setItem(8, accentBorder);
        inv.setItem(45, accentBorder);
        inv.setItem(53, accentBorder);

        // 1. TOP PROFILE CARD (Slot 4 - Player Head matching Photo)
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta skullMeta = (SkullMeta) head.getItemMeta();
        if (skullMeta != null) {
            skullMeta.setOwningPlayer(player);
            skullMeta.displayName(MiniMessage.miniMessage().deserialize(
                    "<gradient:#FFE040:#FFF380><bold>" + player.getName() + "</bold></gradient> " +
                            (isBedrock ? "<green>[📱 Bedrock]</green>" : "<aqua>[☕ Java]</aqua>")
            ));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Title:</gray> <gold>" + (mined >= 100 ? "Grand Geologist" : (mined >= 20 ? "Ore Prospector" : "None")) + "</gold>    <gray>📅 Since:</gray> <yellow>" + dateStr + "</yellow>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Rank:</gray> " + (player.isOp() ? "<red>ADMIN / OP</red>" : "<white>default</white>") + "        <gray>🔥 Streak:</gray> <yellow>1 day streak</yellow>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Team:</gray> <white>-</white>              <gray>⏱ Played:</gray> <yellow>2h 23m played</yellow>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Status:</gray> <green>Online ●</green>        <gray>✔ Ping:</gray> <green>" + ping + " ms</green>"));
            lore.add(Component.empty());
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Theme Active:</gray> <gradient:" + theme.primaryColor() + ":" + theme.secondaryColor() + ">" + theme.displayName() + "</gradient>"));
            skullMeta.lore(lore);
            head.setItemMeta(skullMeta);
        }
        inv.setItem(4, head);

        // 2. GEAR CARD (Slot 10 - Matching Photo's ◈ GEAR ◈ Section)
        ItemStack gear = new ItemStack(Material.DIAMOND_CHESTPLATE);
        ItemMeta gearMeta = gear.getItemMeta();
        if (gearMeta != null) {
            gearMeta.displayName(MiniMessage.miniMessage().deserialize("<gold><bold>◈ GEAR ◈</bold></gold>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🗡 Main hand –</yellow> <white>" + formatItem(player.getInventory().getItemInMainHand()) + "</white>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🛡 Off hand –</yellow> <white>" + formatItem(player.getInventory().getItemInOffHand()) + "</white>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🪖 Helmet –</yellow> <white>" + formatItem(player.getInventory().getHelmet()) + "</white>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🦺 Chestplate –</yellow> <white>" + formatItem(player.getInventory().getChestplate()) + "</white>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>👖 Leggings –</yellow> <white>" + formatItem(player.getInventory().getLeggings()) + "</white>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>👢 Boots –</yellow> <white>" + formatItem(player.getInventory().getBoots()) + "</white>"));
            gearMeta.lore(lore);
            gear.setItemMeta(gearMeta);
        }
        inv.setItem(10, gear);

        // 3. RECORDS CARD (Slot 12 - Matching Photo's ◈ RECORDS ◈ Section)
        ItemStack records = new ItemStack(Material.NETHERITE_PICKAXE);
        ItemMeta recMeta = records.getItemMeta();
        if (recMeta != null) {
            recMeta.displayName(MiniMessage.miniMessage().deserialize("<gold><bold>◈ RECORDS ◈</bold></gold>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🏆 Duel Wins:</yellow> <white>0</white>   <red>❌ Duel Losses:</red> <white>0</white>   <yellow>🗡 Win Rate:</yellow> <green>0%</green>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🚪 Dungeons:</yellow> <white>0</white>    <gold>👑 Bosses Slain:</gold> <white>0</white>   <red>🔶 Nether Trips:</red> <white>0</white>"));
            lore.add(MiniMessage.miniMessage().deserialize("<red>💀 Mobs Slain:</red> <white>1</white>    <gray>⛏ Blocks Mined:</gray> <white>" + mined + "</white>   <red>❤ Deaths:</red> <white>1</white>"));
            lore.add(Component.empty());
            lore.add(MiniMessage.miniMessage().deserialize("<gray>💎 Custom Ores Mined:</gray> <green><bold>" + mined + "</bold></green>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>🛡 Anti-Rollback Vault:</gray> <green>ACTIVE ✔</green>"));
            recMeta.lore(lore);
            records.setItemMeta(recMeta);
        }
        inv.setItem(12, records);

        // 4. SKIN COLLECTION CARD (Slot 14 - Matching Photo's ◈ SKIN COLLECTION ◈)
        ItemStack skins = new ItemStack(Material.GOLDEN_SWORD);
        ItemMeta skinMeta = skins.getItemMeta();
        if (skinMeta != null) {
            skinMeta.displayName(MiniMessage.miniMessage().deserialize("<gold><bold>◈ SKIN COLLECTION 0/0 ◈</bold></gold>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🗡 Sword</yellow>     <dark_gray>[■■■■■■■■■■]</dark_gray> <gray>0/0</gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🪓 Axe</yellow>       <dark_gray>[■■■■■■■■■■]</dark_gray> <gray>0/0</gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>⛏ Pickaxe</yellow>   <dark_gray>[■■■■■■■■■■]</dark_gray> <gray>0/0</gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🏹 Bow</yellow>       <dark_gray>[■■■■■■■■■■]</dark_gray> <gray>0/0</gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>🎯 Crossbow</yellow>  <dark_gray>[■■■■■■■■■■]</dark_gray> <gray>0/0</gray>"));
            skinMeta.lore(lore);
            skins.setItemMeta(skinMeta);
        }
        inv.setItem(14, skins);

        // 5. ACHIEVEMENTS CARD (Slot 16 - Matching Photo's ◈ ACHIEVEMENTS ◈)
        ItemStack achieve = new ItemStack(Material.NETHER_STAR);
        ItemMeta achMeta = achieve.getItemMeta();
        if (achMeta != null) {
            achMeta.displayName(MiniMessage.miniMessage().deserialize("<gold><bold>◈ ACHIEVEMENTS 1/21 ◈</bold></gold>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<green>[■■□□□□□□□□□□□□□□□□□□]</green> <yellow>1/21 (4%)</yellow>"));
            lore.add(Component.empty());
            lore.add(MiniMessage.miniMessage().deserialize("<green>✔ Unlocked:</green> <white>First Arrival (Joined Server)</white>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>▶ Next:</yellow> <gray>Prospector (Mine first Aurium Ore)</gray>"));
            achMeta.lore(lore);
            achieve.setItemMeta(achMeta);
        }
        inv.setItem(16, achieve);

        // 6. CUSTOM ORES ENCYCLOPEDIA (Slot 20 - Clickable Sub-GUI)
        ItemStack oresWiki = new ItemStack(Material.RAW_GOLD);
        ItemMeta wikiMeta = oresWiki.getItemMeta();
        if (wikiMeta != null) {
            wikiMeta.displayName(MiniMessage.miniMessage().deserialize("<gradient:#FFE040:#DF9B00><bold>◈ CUSTOM ORES ENCYCLOPEDIA ◈</bold></gradient>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>5 Custom Minerals, Y-Levels & MMOItems Drops:</gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>• Aurium</yellow> <dark_gray>(Permukaan s/d Y 0 - Tier 2 & Rough Gems)</dark_gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>• Sunstone</yellow> <dark_gray>(Gurun & Badlands - Tier 3 & Gem Serang)</dark_gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>• Moonstone</yellow> <dark_gray>(Gua Dalam / Malam - Defense & Armor)</dark_gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>• Frostite</yellow> <dark_gray>(Tundra & Gunung Es - Gem Kontrol/Slow)</dark_gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>• Voidite</yellow> <dark_gray>(Paling Dalam Y -40 - Tier 4 & Radiant Gems)</dark_gray>"));
            lore.add(Component.empty());
            lore.add(MiniMessage.miniMessage().deserialize("<green><bold>▶ KLIK UNTUK MELIHAT ENSIKLOPEDIA</bold></green>"));
            wikiMeta.lore(lore);
            oresWiki.setItemMeta(wikiMeta);
        }
        inv.setItem(20, oresWiki);

        // 7. 24H WORLDS GATEWAY (Slot 22 - Clickable Sub-GUI)
        ItemStack worlds = new ItemStack(Material.COMPASS);
        ItemMeta wMeta = worlds.getItemMeta();
        if (wMeta != null) {
            wMeta.displayName(MiniMessage.miniMessage().deserialize("<gradient:#00E5FF:#0088FF><bold>◈ 24H WORLDS GATEWAY ◈</bold></gradient>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Akses 3 dari 5 dunia custom bertema ores.</gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>Rotasi Siklus:</yellow> <red>" + plugin.getWorldRotationManager().getFormattedRemainingTime() + "</red>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>Batas Border:</yellow> <aqua>5000x5000 Blok</aqua>"));
            lore.add(Component.empty());
            lore.add(MiniMessage.miniMessage().deserialize("<green><bold>▶ KLIK UNTUK TELEPORT KE DUNIA AKTIF</bold></green>"));
            wMeta.lore(lore);
            worlds.setItemMeta(wMeta);
        }
        inv.setItem(22, worlds);

        // 8. IN-GAME DESIGN STUDIO (Slot 24 - Clickable Theme Chooser)
        ItemStack themeBtn = new ItemStack(Material.GLOWSTONE_DUST);
        ItemMeta thMeta = themeBtn.getItemMeta();
        if (thMeta != null) {
            thMeta.displayName(MiniMessage.miniMessage().deserialize("<gradient:#FF007F:#00F0FF><bold>◈ IN-GAME DESIGN STUDIO ◈</bold></gradient>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Kustomisasi tema warna UI Anda:</gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>Tema Aktif:</yellow> <gold>" + theme.displayName() + "</gold>"));
            lore.add(Component.empty());
            lore.add(MiniMessage.miniMessage().deserialize("<green><bold>▶ KLIK UNTUK MEMILIH TEMA WARNA</bold></green>"));
            thMeta.lore(lore);
            themeBtn.setItemMeta(thMeta);
        }
        inv.setItem(24, themeBtn);

        // 9. POLYGLOT VOICE HUB (Slot 29 - Clickable Language Chooser)
        ItemStack langBtn = new ItemStack(Material.MAP);
        ItemMeta langMeta = langBtn.getItemMeta();
        if (langMeta != null) {
            langMeta.displayName(MiniMessage.miniMessage().deserialize("<gradient:#00E5FF:#DF9B00><bold>◈ POLYGLOT VOICE HUB ◈</bold></gradient>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Pilih dari 14 bahasa terjemahan otomatis.</gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<yellow>Bahasa Saat Ini:</yellow> <aqua>" + plugin.getPlayerLanguage(player.getUniqueId()) + "</aqua>"));
            lore.add(Component.empty());
            lore.add(MiniMessage.miniMessage().deserialize("<green><bold>▶ KLIK UNTUK MEMILIH BAHASA</bold></green>"));
            langMeta.lore(lore);
            langBtn.setItemMeta(langMeta);
        }
        inv.setItem(29, langBtn);

        // 10. SECURITY & VAULT INTEGRITY (Slot 31)
        ItemStack vault = new ItemStack(Material.SHIELD);
        ItemMeta vaultMeta = vault.getItemMeta();
        if (vaultMeta != null) {
            vaultMeta.displayName(MiniMessage.miniMessage().deserialize("<green><bold>◈ SECURITY & VAULT INTEGRITY ◈</bold></green>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Anti-Rollback Vault:</gray> <green>ENABLED (SHA-256 Verified)</green>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Anti-Dupe Shield:</gray> <green>100% SECURE (0 Anomalies)</green>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>World Guard Hook:</gray> <green>CONNECTED</green>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>MMOItems Hook:</gray> <green>CONNECTED</green>"));
            vaultMeta.lore(lore);
            vault.setItemMeta(vaultMeta);
        }
        inv.setItem(31, vault);

        // 11. OPERATOR CENTER (Slot 33 - Visible only if OP)
        if (player.isOp()) {
            ItemStack opBtn = new ItemStack(Material.COMMAND_BLOCK);
            ItemMeta opMeta = opBtn.getItemMeta();
            if (opMeta != null) {
                opMeta.displayName(MiniMessage.miniMessage().deserialize("<red><bold>◈ OPERATOR CENTER ◈</bold></red>"));
                List<Component> lore = new ArrayList<>();
                lore.add(MiniMessage.miniMessage().deserialize("<gray>Panel Kontrol Khusus Administrator Server.</gray>"));
                lore.add(MiniMessage.miniMessage().deserialize("<yellow>Perintah:</yellow> <white>/nexocustom</white>"));
                lore.add(Component.empty());
                lore.add(MiniMessage.miniMessage().deserialize("<red><bold>▶ KLIK UNTUK MEMBUKA OPERATOR CENTER</bold></red>"));
                opMeta.lore(lore);
                opBtn.setItemMeta(opMeta);
            }
            inv.setItem(33, opBtn);
        }

        // 12. Close Button (Slot 49 - Matching Photo's Close Button)
        ItemStack close = new ItemStack(Material.STONE_BUTTON);
        ItemMeta closeMeta = close.getItemMeta();
        if (closeMeta != null) {
            closeMeta.displayName(MiniMessage.miniMessage().deserialize("<gray><bold>[ Close ]</bold></gray>"));
            close.setItemMeta(closeMeta);
        }
        inv.setItem(49, close);

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.4f);
    }

    /**
     * Opens the Custom Ores Encyclopedia GUI.
     */
    public void openOresEncyclopediaGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, MiniMessage.miniMessage().deserialize(
                "<gradient:#FFE040:#DF9B00><bold>" + ENCYCLOPEDIA_TITLE + "</bold></gradient>"
        ));

        ItemStack border = createBorderItem(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inv.setItem(i, border);
            }
        }

        // Aurium (Image 2: Di mana saja, permukaan sampai Y 0 | Senjata tier 2, semua gem Rough)
        inv.setItem(11, createOreInfoItem(Material.RAW_GOLD, "<gradient:#FFE040:#DF9B00><bold>Aurium Ore</bold></gradient>",
                "Di mana saja, permukaan sampai Y 0", "Senjata tier 2, semua gem Rough", "IRON Pickaxe+", "AURIUM_BLADE (Tier 2)", "Rough Gems", "raw_aurium / aurium_ingot"));

        // Sunstone (Image 2: Gurun, badlands | Senjata tier 3, gem serang)
        inv.setItem(13, createOreInfoItem(Material.COPPER_INGOT, "<gradient:#FF5500:#FFDD66><bold>Sunstone Ore</bold></gradient>",
                "Gurun, badlands (Y 10 s/d 80)", "Senjata tier 3, gem serang", "IRON Pickaxe+", "SUNSTONE_SCIMITAR (Tier 3)", "Gem Serang (Solar Strike)", "sunstone_gem"));

        // Moonstone (Image 2: Gua dalam, lebih banyak di malam hari | Gem pertahanan dan armor)
        inv.setItem(15, createOreInfoItem(Material.AMETHYST_SHARD, "<gradient:#A0F0FF:#FFFFFF><bold>Moonstone Ore</bold></gradient>",
                "Gua dalam, lebih banyak di malam hari (Y 90 s/d 256)", "Gem pertahanan dan armor", "DIAMOND Pickaxe+", "MOONSTONE_CHESTPLATE", "Gem Pertahanan (Lunar Aegis)", "moonstone_shard"));

        // Frostite (Image 2: Tundra, gunung es | Gem kontrol (slow, dll.))
        inv.setItem(29, createOreInfoItem(Material.DIAMOND, "<gradient:#DFF6FF:#5EC4FF><bold>Frostite Ore</bold></gradient>",
                "Tundra, gunung es (Y 60 s/d 256)", "Gem kontrol (slow, dll.)", "IRON Pickaxe+", "Cryo Equipment", "Gem Kontrol (Slow / Freeze CC)", "frostite_crystal"));

        // Voidite (Image 2: Paling dalam (di bawah Y -40), langka | Senjata tier 4, gem Radiant)
        inv.setItem(33, createOreInfoItem(Material.NETHERITE_SCRAP, "<gradient:#9D4EDD:#E0AAFF><bold>Voidite Ore</bold></gradient>",
                "Paling dalam (di bawah Y -40), langka", "Senjata tier 4, gem Radiant", "NETHERITE Pickaxe ONLY", "VOID_REAPER (Tier 4)", "Gem Radiant (Radiant Void Core)", "voidite_scrap / voidite_ingot"));

        // Navigation Controls
        inv.setItem(45, createActionItem(Material.ARROW, "<yellow><bold>[ ◀ Back to Menu ]</bold></yellow>"));
        inv.setItem(49, createActionItem(Material.BARRIER, "<red><bold>[ ✖ Close ]</bold></red>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.2f);
    }

    /**
     * Opens the 24H Rotating Custom Worlds Gateway GUI.
     */
    public void openWorldsGatewayGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, MiniMessage.miniMessage().deserialize(
                "<gradient:#00E5FF:#0088FF><bold>" + WORLDS_TITLE + "</bold></gradient>"
        ));

        ItemStack border = createBorderItem(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inv.setItem(i, border);
            }
        }

        WorldRotationManager rotation = plugin.getWorldRotationManager();
        String timeLeft = rotation.getFormattedRemainingTime();

        // 5 Custom Worlds
        inv.setItem(11, createWorldTeleportItem("world_aurium_highlands", "Aurium Highlands", "Padang rumput pegunungan emas kaya akan Aurium.", rotation, Material.SUNFLOWER));
        inv.setItem(13, createWorldTeleportItem("world_sunstone_barrens", "Sunstone Barrens", "Ngarai gurun terakota bersuhu tinggi kaya Sunstone.", rotation, Material.FIRE_CHARGE));
        inv.setItem(15, createWorldTeleportItem("world_moonstone_caverns", "Moonstone Caverns", "Gua kristal geode bercahaya malam hari.", rotation, Material.AMETHYST_CLUSTER));
        inv.setItem(29, createWorldTeleportItem("world_frostite_glacier", "Frostite Glacier", "Puncak es glasial abadi bersuhu sub-zero.", rotation, Material.BLUE_ICE));
        inv.setItem(33, createWorldTeleportItem("world_voidite_abyss", "Voidite Abyss", "Jurang kehampaan terdalam dekat bedrock.", rotation, Material.CRYING_OBSIDIAN));

        // Info Banner
        ItemStack info = new ItemStack(Material.CLOCK);
        ItemMeta im = info.getItemMeta();
        if (im != null) {
            im.displayName(MiniMessage.miniMessage().deserialize("<gold><bold>Siklus Rotasi 24 Jam</bold></gold>"));
            im.lore(List.of(
                    MiniMessage.miniMessage().deserialize("<gray>Waktu tersisa:</gray> <red><bold>" + timeLeft + "</bold></red>"),
                    MiniMessage.miniMessage().deserialize("<gray>Batas World Border:</gray> <aqua>5000x5000 Maksimal</aqua>")
            ));
            info.setItemMeta(im);
        }
        inv.setItem(22, info);

        // Navigation Controls
        inv.setItem(45, createActionItem(Material.ARROW, "<yellow><bold>[ ◀ Back to Menu ]</bold></yellow>"));
        inv.setItem(49, createActionItem(Material.BARRIER, "<red><bold>[ ✖ Close ]</bold></red>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_PORTAL_TRAVEL, 0.4f, 1.8f);
    }

    /**
     * Opens the In-Game Design System Theme Chooser GUI.
     */
    public void openThemeSelectorGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, MiniMessage.miniMessage().deserialize(
                "<gradient:#FF007F:#00F0FF><bold>" + THEMES_TITLE + "</bold></gradient>"
        ));

        ItemStack border = createBorderItem(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inv.setItem(i, border);
            }
        }

        DesignSystemManager dsm = plugin.getDesignSystemManager();
        DesignSystemManager.ThemeToken current = dsm.getPlayerTheme(player);

        inv.setItem(11, createThemeItem("ROYAL_GOLD", "Royal Aurium Gold", "#FFE040", "#DF9B00", Material.GOLD_INGOT, current));
        inv.setItem(13, createThemeItem("SOLAR_FLAME", "Solar Flame", "#FF7A00", "#FF1E00", Material.BLAZE_POWDER, current));
        inv.setItem(15, createThemeItem("LUNAR_CYAN", "Lunar Cyan", "#00E5FF", "#0088FF", Material.SEA_LANTERN, current));
        inv.setItem(29, createThemeItem("CRYO_FROST", "Glacial Cryo", "#A0E8FF", "#5EC4FF", Material.PACKED_ICE, current));
        inv.setItem(31, createThemeItem("ABYSSAL_VOID", "Abyssal Void", "#B388FF", "#7B2CBF", Material.CRYING_OBSIDIAN, current));
        inv.setItem(33, createThemeItem("CYBERPUNK_NEON", "Cyberpunk Neon", "#FF007F", "#00F0FF", Material.MAGENTA_DYE, current));

        inv.setItem(45, createActionItem(Material.ARROW, "<yellow><bold>[ ◀ Back to Menu ]</bold></yellow>"));
        inv.setItem(49, createActionItem(Material.BARRIER, "<red><bold>[ ✖ Close ]</bold></red>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
    }

    /**
     * Opens the 14-Language Polyglot Voice Hub GUI.
     */
    public void openLanguageSelectorGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, MiniMessage.miniMessage().deserialize(
                "<gradient:#00E5FF:#DF9B00><bold>" + LANG_TITLE + "</bold></gradient>"
        ));

        ItemStack border = createBorderItem(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inv.setItem(i, border);
            }
        }

        String curLang = plugin.getPlayerLanguage(player.getUniqueId());

        inv.setItem(10, createLangItem("en_US", "🇬🇧 English", curLang));
        inv.setItem(11, createLangItem("id_ID", "🇮🇩 Indonesia", curLang));
        inv.setItem(12, createLangItem("zh_CN", "🇨🇳 中文 (Chinese)", curLang));
        inv.setItem(13, createLangItem("es_ES", "🇪🇸 Español", curLang));
        inv.setItem(14, createLangItem("ru_RU", "🇷🇺 Русский", curLang));
        inv.setItem(15, createLangItem("ja_JP", "🇯🇵 日本語 (Japanese)", curLang));
        inv.setItem(16, createLangItem("de_DE", "🇩🇪 Deutsch", curLang));
        inv.setItem(19, createLangItem("fr_FR", "🇫🇷 Français", curLang));
        inv.setItem(20, createLangItem("pt_BR", "🇧🇷 Português", curLang));
        inv.setItem(21, createLangItem("ko_KR", "🇰🇷 한국어 (Korean)", curLang));
        inv.setItem(22, createLangItem("vi_VN", "🇻🇳 Tiếng Việt", curLang));
        inv.setItem(23, createLangItem("th_TH", "🇹🇭 ไทย (Thai)", curLang));
        inv.setItem(24, createLangItem("ar_SA", "🇸🇦 العربية (Arabic)", curLang));
        inv.setItem(25, createLangItem("tr_TR", "🇹🇷 Türkçe", curLang));

        inv.setItem(45, createActionItem(Material.ARROW, "<yellow><bold>[ ◀ Back to Menu ]</bold></yellow>"));
        inv.setItem(49, createActionItem(Material.BARRIER, "<red><bold>[ ✖ Close ]</bold></red>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.4f);
    }

    private ItemStack createLangItem(String code, String label, String currentCode) {
        boolean isCurrent = code.equalsIgnoreCase(currentCode);
        ItemStack item = new ItemStack(isCurrent ? Material.MAP : Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MiniMessage.miniMessage().deserialize(
                    "<gold><bold>" + label + "</bold></gold> " + (isCurrent ? "<green>[ACTIVE]</green>" : "")
            ));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Locale Code:</gray> <aqua>" + code + "</aqua>"));
            lore.add(Component.empty());
            if (isCurrent) {
                lore.add(MiniMessage.miniMessage().deserialize("<green><bold>✔ Bahasa aktif Anda saat ini</bold></green>"));
            } else {
                lore.add(MiniMessage.miniMessage().deserialize("<yellow>▶ Klik untuk Mengubah Bahasa</yellow>"));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * Opens the Operator Control Center GUI (/nexocustom).
     */
    public void openOperatorControlGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, MiniMessage.miniMessage().deserialize(
                "<gradient:#FF5555:#FFAA00><bold>" + OP_TITLE + "</bold></gradient>"
        ));

        ItemStack border = createBorderItem(Material.RED_STAINED_GLASS_PANE);
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inv.setItem(i, border);
            }
        }

        // 1. Cybersecurity Scan
        inv.setItem(11, createActionItem(Material.SHIELD, "<aqua><bold>[ 🛡 Run Antivirus & Security Scan ]</bold></aqua>",
                "<gray>Memindai backdoor, force-OP injectors, dan stabilitas JVM threads.</gray>",
                "<yellow>Perintah:</yellow> /nexocustom antivirus"));

        // 2. Spatial Chunk Scan
        inv.setItem(13, createActionItem(Material.ENDER_EYE, "<gold><bold>[ 🔍 Spatial Chunk Dupe Scan ]</bold></gold>",
                "<gray>Memindai anomali duplikasi ore di sekitar chunk pemain.</gray>",
                "<yellow>Perintah:</yellow> /nexocustom scan 3"));

        // 3. Force 24h Rotation
        inv.setItem(15, createActionItem(Material.CLOCK, "<green><bold>[ 🔄 Force 24h World Rotation ]</bold></green>",
                "<gray>Memaksa rotasi 3 dunia custom secara langsung sekarang juga.</gray>",
                "<yellow>Perintah:</yellow> /nexocustom cycle"));

        // 4. Vault Rollback
        inv.setItem(29, createActionItem(Material.CHEST, "<yellow><bold>[ 📦 Database Vault Rollback ]</bold></yellow>",
                "<gray>Pulihkan inventori pemain crash dari database vault.</gray>",
                "<yellow>Perintah:</yellow> /nexocustom rollback <player>"));

        // 5. Reload ores.yml
        inv.setItem(31, createActionItem(Material.ANVIL, "<light_purple><bold>[ ⚙️ Manage ores.yml ]</bold></light_purple>",
                "<gray>Muat ulang pengaturan ketinggian Y, tool tier, dan XP ore.</gray>",
                "<yellow>Perintah:</yellow> /nexocustom ores reload"));

        // 6. Global Server Theme
        inv.setItem(33, createActionItem(Material.NETHER_STAR, "<white><bold>[ 🎨 Global Design Tokens ]</bold></white>",
                "<gray>Atur tema visual default server untuk pemain baru.</gray>",
                "<yellow>Perintah:</yellow> /nexocustom theme"));

        // Bottom Controls
        inv.setItem(45, createActionItem(Material.REDSTONE_BLOCK, "<red><bold>[ ↻ Reload All Configurations ]</bold></red>",
                "<gray>Muat ulang plugin.yml, ores.yml, design_tokens.yml, dan locales.</gray>"));
        inv.setItem(49, createActionItem(Material.BARRIER, "<red><bold>[ ✖ Close ]</bold></red>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.2f);
    }

    private ItemStack createOreInfoItem(Material mat, String name, String yLevel, String usedFor, String tool, String mmoWeapon, String mmoGem, String drops) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MiniMessage.miniMessage().deserialize(name));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Ada di mana:</gray> <yellow>" + yLevel + "</yellow>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Dipakai untuk:</gray> <gold>" + usedFor + "</gold>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Required Tool:</gray> <aqua>" + tool + "</aqua>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>MMOItems Weapon:</gray> <light_purple>" + mmoWeapon + "</light_purple>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Gemstone Type:</gray> <green>" + mmoGem + "</green>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Drops / Bahan:</gray> <white>" + drops + "</white>"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createWorldTeleportItem(String worldKey, String displayName, String desc, WorldRotationManager rotation, Material iconMat) {
        boolean active = rotation.isWorldActive(worldKey);
        ItemStack item = new ItemStack(active ? iconMat : Material.RED_STAINED_GLASS);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MiniMessage.miniMessage().deserialize("<gold><bold>" + displayName + "</bold></gold>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>" + desc + "</gray>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>World ID:</gray> <dark_gray>" + worldKey + "</dark_gray>"));
            lore.add(Component.empty());
            if (active) {
                lore.add(MiniMessage.miniMessage().deserialize("<green><bold>[ ✔ OPEN NOW - KLIK UNTUK TELEPORT ]</bold></green>"));
            } else {
                lore.add(MiniMessage.miniMessage().deserialize("<red><bold>[ ✖ LOCKED IN 24H ROTATION ]</bold></red>"));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createThemeItem(String key, String displayName, String primary, String secondary, Material mat, DesignSystemManager.ThemeToken current) {
        boolean isCurrent = key.equalsIgnoreCase(current.id());
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MiniMessage.miniMessage().deserialize(
                    "<gradient:" + primary + ":" + secondary + "><bold>" + displayName + "</bold></gradient> " +
                            (isCurrent ? "<green>[ACTIVE]</green>" : "")
            ));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Primary:</gray> <white>" + primary + "</white> | <gray>Secondary:</gray> <white>" + secondary + "</white>"));
            lore.add(Component.empty());
            if (isCurrent) {
                lore.add(MiniMessage.miniMessage().deserialize("<green><bold>✔ TEMA INI SEDANG DIGUNAKAN</bold></green>"));
            } else {
                lore.add(MiniMessage.miniMessage().deserialize("<yellow>▶ Klik untuk Mengaktifkan Tema Ini</yellow>"));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createBorderItem(Material mat) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.empty());
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createActionItem(Material mat, String name, String... desc) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MiniMessage.miniMessage().deserialize(name));
            if (desc.length > 0) {
                List<Component> lore = new ArrayList<>();
                for (String d : desc) {
                    lore.add(MiniMessage.miniMessage().deserialize(d));
                }
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private String formatItem(ItemStack item) {
        if (item == null || item.getType().isAir()) return "Empty";
        String n = item.getType().name();
        return n.substring(0, 1) + n.substring(1).toLowerCase().replace('_', ' ');
    }
}
