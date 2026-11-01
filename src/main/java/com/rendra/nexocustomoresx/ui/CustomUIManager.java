package com.rendra.nexocustomoresx.ui;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.hooks.GeyserHook;
import com.rendra.nexocustomoresx.hooks.MMOItemsHook;
import com.rendra.nexocustomoresx.hooks.NexoHook;
import com.rendra.nexocustomoresx.managers.DesignSystemManager;
import com.rendra.nexocustomoresx.managers.OreConfigManager;
import com.rendra.nexocustomoresx.managers.WorldRotationManager;
import com.rendra.nexocustomoresx.models.UserData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Comparator;
import java.util.UUID;

/**
 * In-game GUI system with configurable menus and Nexo item icons for NexoCustomOresX v2.0.
 * Replaces Book UI with an RPG Profile & Dashboard GUI styled directly from player profile reference.
 */
public class CustomUIManager {

    private final NexoCustomOresX plugin;
    private FileConfiguration guiConfig;
    private FileConfiguration menusConfig;
    public static final String DASHBOARD_TITLE = "Ore Profile";
    public static final String ENCYCLOPEDIA_TITLE = "Ore Field Guide";
    public static final String WORLDS_TITLE = "World Gateway";
    public static final String THEMES_TITLE = "Palette Studio";
    public static final String LANG_TITLE = "Languages";
    public static final String OP_TITLE = "Operator Center";

    public CustomUIManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
        reloadUiConfigurations();
    }

    public void reloadUiConfigurations() {
        File guiFile = new File(plugin.getDataFolder(), "guis.yml");
        File menusFile = new File(plugin.getDataFolder(), "menus.yml");
        if (!guiFile.exists()) plugin.saveResource("guis.yml", false);
        if (!menusFile.exists()) plugin.saveResource("menus.yml", false);
        guiConfig = YamlConfiguration.loadConfiguration(guiFile);
        menusConfig = YamlConfiguration.loadConfiguration(menusFile);
    }

    public int getMenuSlot(String menu, String key, int fallback) {
        int slot = menusConfig.getInt(menu + ".slots." + key, fallback);
        if (slot < 0 || slot >= 54) {
            plugin.getLogger().warning("Invalid menu slot " + menu + ".slots." + key + "; using " + fallback + ".");
            return fallback;
        }
        return slot;
    }

    private Component menuTitle(Player player, String key, String fallback) {
        DesignSystemManager.ThemeToken theme = plugin.getDesignSystemManager().getPlayerTheme(player);
        String title = guiConfig.getString("titles." + key, fallback);
        String localized = plugin.getTranslationManager().getRaw(plugin.getTranslationManager().getPlayerLocale(player), "gui.title." + key);
        if (!localized.equals("gui.title." + key)) {
            String colorStart = "<gradient:{primary}:{secondary}><bold>";
            String colorEnd = "</bold></gradient>";
            title = colorStart + localized + colorEnd;
        }
        title = title.replace("{primary}", theme.primaryColor()).replace("{secondary}", theme.secondaryColor());
        return MiniMessage.miniMessage().deserialize(title);
    }

    private Inventory createMenu(Player player, String key, String titleKey, String fallbackTitle) {
        CustomMenuHolder holder = new CustomMenuHolder(key);
        Inventory inventory = Bukkit.createInventory(holder, 54, menuTitle(player, titleKey, fallbackTitle));
        holder.bind(inventory);
        return inventory;
    }

    private ItemStack configuredItem(String key, Material fallback, String name, String... lore) {
        String nexoId = guiConfig.getString("icons." + key + ".nexo_item", "");
        ItemStack item = nexoId.isBlank() ? null : NexoHook.getItem(nexoId);
        if (item == null || item.getType().isAir()) {
            String fallbackName = guiConfig.getString("icons." + key + ".fallback", fallback.name());
            Material configured = Material.matchMaterial(fallbackName);
            item = new ItemStack(configured == null ? fallback : configured);
        } else {
            item = item.clone();
        }
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MiniMessage.miniMessage().deserialize(name));
            if (lore.length > 0) {
                List<Component> lines = new ArrayList<>();
                for (String line : lore) lines.add(MiniMessage.miniMessage().deserialize(line));
                meta.lore(lines);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * Opens the Player RPG Profile & Dashboard GUI (Matching user's reference design photo).
     */
    public void openPlayerDashboard(Player player) {
        Inventory inv = createMenu(player, "dashboard", "dashboard", "<gradient:#50E6D2:#93F4D0><bold>" + DASHBOARD_TITLE + "</bold></gradient>");

        UserData data = plugin.getCachedUserData(player.getUniqueId());
        int mined = (data != null) ? data.getOresMined() : 0;
        long firstJoin = (data != null) ? data.getFirstJoin() : System.currentTimeMillis();
        String dateStr = data != null && firstJoin > 0 ? new SimpleDateFormat("dd MMM yyyy").format(new Date(firstJoin)) : "Loading";
        boolean isBedrock = GeyserHook.isBedrockPlayer(player);
        int ping = player.getPing();
        long playMinutes = Math.max(0L, player.getStatistic(Statistic.PLAY_ONE_MINUTE) / 20L / 60L);
        String playTime = (playMinutes / 60) + "h " + (playMinutes % 60) + "m";
        DesignSystemManager.ThemeToken theme = plugin.getDesignSystemManager().getPlayerTheme(player);

        fillPixelCanvas(inv);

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
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Rank:</gray> " + ((player.isOp() || player.hasPermission("nexocustomores.admin")) ? "<red>OPERATOR</red>" : "<white>Player</white>") + "        <gray>World:</gray> <yellow>" + player.getWorld().getName() + "</yellow>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>⏱ Played:</gray> <yellow>" + playTime + "</yellow>"));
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
            lore.add(MiniMessage.miniMessage().deserialize("<gray>💎 Custom Ores Mined:</gray> <green><bold>" + mined + "</bold></green>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Current World:</gray> <aqua>" + player.getWorld().getName() + "</aqua>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Other gameplay counters:</gray> <dark_gray>not tracked by this plugin</dark_gray>"));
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
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Cosmetic collection tracking is not enabled.</gray>"));
            skinMeta.lore(lore);
            skins.setItemMeta(skinMeta);
        }
        inv.setItem(14, skins);

        // 5. ACHIEVEMENTS CARD (Slot 16 - Matching Photo's ◈ ACHIEVEMENTS ◈)
        ItemStack achieve = new ItemStack(Material.NETHER_STAR);
        ItemMeta achMeta = achieve.getItemMeta();
        if (achMeta != null) {
            int milestones = (mined >= 100 ? 3 : mined >= 20 ? 2 : mined >= 1 ? 1 : 0);
            achMeta.displayName(MiniMessage.miniMessage().deserialize("<gold><bold>◈ MINING MILESTONES " + milestones + "/3 ◈</bold></gold>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize((mined >= 1 ? "<green>✔" : "<dark_gray>○") + " First Find: mine one custom ore"));
            lore.add(MiniMessage.miniMessage().deserialize((mined >= 20 ? "<green>✔" : "<dark_gray>○") + " Prospector: mine 20 custom ores"));
            lore.add(MiniMessage.miniMessage().deserialize((mined >= 100 ? "<green>✔" : "<dark_gray>○") + " Geologist: mine 100 custom ores"));
            achMeta.lore(lore);
            achieve.setItemMeta(achMeta);
        }
        inv.setItem(16, achieve);

        // Navigation cards use Nexo textures, with vanilla fallbacks for servers without Nexo.
        inv.setItem(getMenuSlot("player-dashboard", "wiki", 20), configuredItem("wiki", Material.BOOK,
                "<#67DCCB><bold>FIELD GUIDE</bold></#67DCCB>", "<gray>Ore index, uses, and mining levels", "<yellow>Click to browse</yellow>"));
        inv.setItem(getMenuSlot("player-dashboard", "worlds", 22), configuredItem("worlds", Material.COMPASS,
                "<#68D9DF><bold>WORLD GATE</bold></#68D9DF>", "<gray>Five themed ore worlds</gray>", "<yellow>Cycle: " + plugin.getWorldRotationManager().getFormattedRemainingTime() + "</yellow>"));
        inv.setItem(getMenuSlot("player-dashboard", "theme", 24), configuredItem("theme", Material.PRISMARINE_CRYSTALS,
                "<#D9AF68><bold>PALETTE STUDIO</bold></#D9AF68>", "<gray>Current: " + theme.displayName(), "<yellow>Choose an interface palette</yellow>"));
        inv.setItem(getMenuSlot("player-dashboard", "language", 29), configuredItem("language", Material.WRITABLE_BOOK,
                "<#8DE2D5><bold>POLYGLOT</bold></#8DE2D5>", "<gray>Language: " + plugin.getPlayerLanguage(player.getUniqueId()), "<yellow>Choose from 14 languages</yellow>"));

        // 10. SECURITY & VAULT INTEGRITY (Slot 31)
        ItemStack vault = new ItemStack(Material.SHIELD);
        ItemMeta vaultMeta = vault.getItemMeta();
        if (vaultMeta != null) {
            vaultMeta.displayName(MiniMessage.miniMessage().deserialize("<green><bold>◈ SECURITY & VAULT INTEGRITY ◈</bold></green>"));
            List<Component> lore = new ArrayList<>();
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Inventory Vault:</gray> <aqua>Snapshot system enabled</aqua>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>Ore checks:</gray> <aqua>Mining validation active</aqua>"));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>WorldGuard:</gray> " + (com.rendra.nexocustomoresx.hooks.WorldGuardHook.isAvailable() ? "<green>connected</green>" : "<dark_gray>not installed</dark_gray>")));
            lore.add(MiniMessage.miniMessage().deserialize("<gray>MMOItems:</gray> " + (MMOItemsHook.isAvailable() ? "<green>connected</green>" : "<dark_gray>not installed</dark_gray>")));
            vaultMeta.lore(lore);
            vault.setItemMeta(vaultMeta);
        }
        inv.setItem(31, vault);

        // 11. OPERATOR CENTER (Slot 33 - Visible only if OP)
        if (player.isOp() || player.hasPermission("nexocustomores.admin")) {
            inv.setItem(getMenuSlot("player-dashboard", "operator", 33), configuredItem("operator", Material.CONDUIT,
                    "<#E7B769><bold>OPERATOR CONSOLE</bold></#E7B769>", "<gray>Authorized administration tools</gray>", "<yellow>/nexocustom menu</yellow>"));
        }

        // 12. Close Button (Slot 49 - Matching Photo's Close Button)
        inv.setItem(getMenuSlot("player-dashboard", "close", 49), configuredItem("close", Material.BARRIER,
                "<#E77F70><bold>CLOSE</bold></#E77F70>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.4f);
    }

    /**
     * Opens the Custom Ores Encyclopedia GUI.
     */
    public void openOresEncyclopediaGUI(Player player) {
        Inventory inv = createMenu(player, "encyclopedia", "encyclopedia", "<gradient:#42D9CB:#E2C078><bold>" + ENCYCLOPEDIA_TITLE + "</bold></gradient>");

        fillPixelCanvas(inv);

        // Aurium (Image 2: Di mana saja, permukaan sampai Y 0 | Senjata tier 2, semua gem Rough)
        inv.setItem(11, createOreInfoItem("aurium", Material.RAW_GOLD, "<gradient:#FFE040:#DF9B00><bold>Aurium Ore</bold></gradient>",
                "Di mana saja, permukaan sampai Y 0", "Senjata tier 2, semua gem Rough", "IRON Pickaxe+", "AURIUM_BLADE (Tier 2)", "Rough Gems", "raw_aurium / aurium_ingot"));

        // Sunstone (Image 2: Gurun, badlands | Senjata tier 3, gem serang)
        inv.setItem(13, createOreInfoItem("sunstone", Material.COPPER_INGOT, "<gradient:#FF5500:#FFDD66><bold>Sunstone Ore</bold></gradient>",
                "Gurun, badlands (Y 10 s/d 80)", "Senjata tier 3, gem serang", "IRON Pickaxe+", "SUNSTONE_SCIMITAR (Tier 3)", "Gem Serang (Solar Strike)", "sunstone_gem"));

        // Moonstone (Image 2: Gua dalam, lebih banyak di malam hari | Gem pertahanan dan armor)
        inv.setItem(15, createOreInfoItem("moonstone", Material.AMETHYST_SHARD, "<gradient:#A0F0FF:#FFFFFF><bold>Moonstone Ore</bold></gradient>",
                "Gua dalam, lebih banyak di malam hari (Y 90 s/d 256)", "Gem pertahanan dan armor", "DIAMOND Pickaxe+", "MOONSTONE_CHESTPLATE", "Gem Pertahanan (Lunar Aegis)", "moonstone_shard"));

        // Frostite (Image 2: Tundra, gunung es | Gem kontrol (slow, dll.))
        inv.setItem(29, createOreInfoItem("frostite", Material.DIAMOND, "<gradient:#DFF6FF:#5EC4FF><bold>Frostite Ore</bold></gradient>",
                "Tundra, gunung es (Y 60 s/d 256)", "Gem kontrol (slow, dll.)", "IRON Pickaxe+", "Cryo Equipment", "Gem Kontrol (Slow / Freeze CC)", "frostite_crystal"));

        // Voidite (Image 2: Paling dalam (di bawah Y -40), langka | Senjata tier 4, gem Radiant)
        inv.setItem(33, createOreInfoItem("voidite", Material.NETHERITE_SCRAP, "<gradient:#9D4EDD:#E0AAFF><bold>Voidite Ore</bold></gradient>",
                "Paling dalam (di bawah Y -40), langka", "Senjata tier 4, gem Radiant", "NETHERITE Pickaxe ONLY", "VOID_REAPER (Tier 4)", "Gem Radiant (Radiant Void Core)", "voidite_scrap / voidite_ingot"));

        // Navigation Controls
        inv.setItem(getMenuSlot("encyclopedia", "back", 45), configuredItem("back", Material.ARROW, "<#71DACE><bold>BACK TO PROFILE</bold></#71DACE>"));
        inv.setItem(getMenuSlot("encyclopedia", "close", 49), configuredItem("close", Material.BARRIER, "<#E77F70><bold>CLOSE</bold></#E77F70>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.2f);
    }

    /**
     * Opens the 24H Rotating Custom Worlds Gateway GUI.
     */
    public void openWorldsGatewayGUI(Player player) {
        Inventory inv = createMenu(player, "worlds", "worlds", "<gradient:#33D9D1:#6DB8E5><bold>" + WORLDS_TITLE + "</bold></gradient>");

        fillPixelCanvas(inv);

        WorldRotationManager rotation = plugin.getWorldRotationManager();
        String timeLeft = rotation.getFormattedRemainingTime();

        // Three worlds are active at once; the other two remain visible as locked reserves.
        inv.setItem(getMenuSlot("worlds", "aurium", 11), createWorldTeleportItem("aurium", "world_aurium_highlands", "Aurium Highlands", "Copper-green peaks rich in Aurium.", rotation, Material.SUNFLOWER));
        inv.setItem(getMenuSlot("worlds", "sunstone", 13), createWorldTeleportItem("sunstone", "world_sunstone_barrens", "Sunstone Barrens", "Warm canyons threaded with Sunstone.", rotation, Material.FIRE_CHARGE));
        inv.setItem(getMenuSlot("worlds", "moonstone", 15), createWorldTeleportItem("moonstone", "world_moonstone_caverns", "Moonstone Caverns", "Quiet geodes and deep crystal caves.", rotation, Material.AMETHYST_CLUSTER));
        inv.setItem(getMenuSlot("worlds", "frostite", 29), createWorldTeleportItem("frostite", "world_frostite_glacier", "Frostite Glacier", "Blue ice ridges with Frostite seams.", rotation, Material.BLUE_ICE));
        inv.setItem(getMenuSlot("worlds", "voidite", 33), createWorldTeleportItem("voidite", "world_voidite_abyss", "Voidite Abyss", "A dark rift below the ancient stone.", rotation, Material.CRYING_OBSIDIAN));

        // Info Banner
        ItemStack info = new ItemStack(Material.CLOCK);
        ItemMeta im = info.getItemMeta();
        if (im != null) {
            im.displayName(MiniMessage.miniMessage().deserialize("<gold><bold>" + tr(player, "gui.rotation", "24-Hour World Rotation") + "</bold></gold>"));
            im.lore(List.of(
                    MiniMessage.miniMessage().deserialize("<gray>" + tr(player, "gui.time_remaining", "Time remaining") + ":</gray> <red><bold>" + timeLeft + "</bold></red>"),
                    MiniMessage.miniMessage().deserialize("<gray>" + tr(player, "gui.world_border", "World border") + ":</gray> <aqua>5000 x 5000</aqua>")
            ));
            info.setItemMeta(im);
        }
        inv.setItem(22, info);

        // Navigation Controls
        inv.setItem(getMenuSlot("worlds", "back", 45), configuredItem("back", Material.ARROW, "<#71DACE><bold>BACK TO PROFILE</bold></#71DACE>"));
        inv.setItem(getMenuSlot("worlds", "close", 49), configuredItem("close", Material.BARRIER, "<#E77F70><bold>CLOSE</bold></#E77F70>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_PORTAL_TRAVEL, 0.4f, 1.8f);
    }

    /**
     * Opens the In-Game Design System Theme Chooser GUI.
     */
    public void openThemeSelectorGUI(Player player) {
        Inventory inv = createMenu(player, "themes", "themes", "<gradient:#57D8C9:#D9B46A><bold>" + THEMES_TITLE + "</bold></gradient>");

        fillPixelCanvas(inv);

        DesignSystemManager dsm = plugin.getDesignSystemManager();
        DesignSystemManager.ThemeToken current = dsm.getPlayerTheme(player);

        inv.setItem(getMenuSlot("themes", "royal_gold", 11), createThemeItem("ROYAL_GOLD", "Royal Aurium Gold", "#FFE040", "#DF9B00", Material.GOLD_INGOT, current));
        inv.setItem(getMenuSlot("themes", "solar_flame", 13), createThemeItem("SOLAR_FLAME", "Solar Flame", "#FF7A00", "#FF1E00", Material.BLAZE_POWDER, current));
        inv.setItem(getMenuSlot("themes", "lunar_cyan", 15), createThemeItem("LUNAR_CYAN", "Lunar Cyan", "#00E5FF", "#0088FF", Material.SEA_LANTERN, current));
        inv.setItem(getMenuSlot("themes", "cryo_frost", 29), createThemeItem("CRYO_FROST", "Glacial Cryo", "#A0E8FF", "#5EC4FF", Material.PACKED_ICE, current));
        inv.setItem(getMenuSlot("themes", "abyssal_void", 31), createThemeItem("ABYSSAL_VOID", "Abyssal Void", "#B388FF", "#7B2CBF", Material.CRYING_OBSIDIAN, current));
        inv.setItem(getMenuSlot("themes", "cyberpunk_neon", 33), createThemeItem("CYBERPUNK_NEON", "Cyberpunk Neon", "#FF007F", "#00F0FF", Material.MAGENTA_DYE, current));

        inv.setItem(getMenuSlot("themes", "back", 45), configuredItem("back", Material.ARROW, "<#71DACE><bold>BACK TO PROFILE</bold></#71DACE>"));
        inv.setItem(getMenuSlot("themes", "close", 49), configuredItem("close", Material.BARRIER, "<#E77F70><bold>CLOSE</bold></#E77F70>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
    }

    /**
     * Opens the 14-Language Polyglot Voice Hub GUI.
     */
    public void openLanguageSelectorGUI(Player player) {
        Inventory inv = createMenu(player, "languages", "language", "<gradient:#48CFC6:#A5E0D6><bold>" + LANG_TITLE + "</bold></gradient>");

        fillPixelCanvas(inv);

        String curLang = plugin.getPlayerLanguage(player.getUniqueId());

        inv.setItem(getMenuSlot("languages", "en_US", 10), createLangItem("en_US", "🇬🇧 English", curLang));
        inv.setItem(getMenuSlot("languages", "id_ID", 11), createLangItem("id_ID", "🇮🇩 Indonesian", curLang));
        inv.setItem(getMenuSlot("languages", "zh_CN", 12), createLangItem("zh_CN", "🇨🇳 Chinese", curLang));
        inv.setItem(getMenuSlot("languages", "es_ES", 13), createLangItem("es_ES", "🇪🇸 Spanish", curLang));
        inv.setItem(getMenuSlot("languages", "ru_RU", 14), createLangItem("ru_RU", "🇷🇺 Russian", curLang));
        inv.setItem(getMenuSlot("languages", "ja_JP", 15), createLangItem("ja_JP", "🇯🇵 Japanese", curLang));
        inv.setItem(getMenuSlot("languages", "de_DE", 16), createLangItem("de_DE", "🇩🇪 German", curLang));
        inv.setItem(getMenuSlot("languages", "fr_FR", 19), createLangItem("fr_FR", "🇫🇷 French", curLang));
        inv.setItem(getMenuSlot("languages", "pt_BR", 20), createLangItem("pt_BR", "🇧🇷 Portuguese", curLang));
        inv.setItem(getMenuSlot("languages", "ko_KR", 21), createLangItem("ko_KR", "🇰🇷 Korean", curLang));
        inv.setItem(getMenuSlot("languages", "vi_VN", 22), createLangItem("vi_VN", "🇻🇳 Vietnamese", curLang));
        inv.setItem(getMenuSlot("languages", "th_TH", 23), createLangItem("th_TH", "🇹🇭 Thai", curLang));
        inv.setItem(getMenuSlot("languages", "ar_SA", 24), createLangItem("ar_SA", "🇸🇦 Arabic", curLang));
        inv.setItem(getMenuSlot("languages", "tr_TR", 25), createLangItem("tr_TR", "🇹🇷 Turkish", curLang));

        inv.setItem(getMenuSlot("languages", "back", 45), configuredItem("back", Material.ARROW, "<#71DACE><bold>BACK TO PROFILE</bold></#71DACE>"));
        inv.setItem(getMenuSlot("languages", "close", 49), configuredItem("close", Material.BARRIER, "<#E77F70><bold>CLOSE</bold></#E77F70>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.4f);
    }

    private ItemStack createLangItem(String code, String label, String currentCode) {
        boolean isCurrent = code.equalsIgnoreCase(currentCode);
        ItemStack item = configuredItem("language", isCurrent ? Material.MAP : Material.PAPER,
                "<gold><bold>" + label + "</bold></gold> " + (isCurrent ? "<green>[ACTIVE]</green>" : ""),
                "<gray>Locale Code:</gray> <aqua>" + code + "</aqua>",
                isCurrent ? "<green>Current language</green>" : "<yellow>Click to switch language</yellow>");
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * Opens the Operator Control Center GUI (/nexocustom).
     */
    public void openOperatorControlGUI(Player player) {
        Inventory inv = createMenu(player, "operator", "operator", "<gradient:#4DCFC7:#D9A05D><bold>" + OP_TITLE + "</bold></gradient>");

        fillPixelCanvas(inv);

        // 1. Cybersecurity Scan
        inv.setItem(getMenuSlot("operator", "antivirus", 11), configuredItem("antivirus", Material.SHIELD, "<#62D5CB><bold>INTEGRITY AUDIT</bold></#62D5CB>",
                "<gray>Audit plugin files, suspicious threads, and JVM health.</gray>",
                "<yellow>Command:</yellow> /nexocustom antivirus"));

        // 2. Spatial Chunk Scan
        inv.setItem(getMenuSlot("operator", "scan", 13), configuredItem("scan", Material.ENDER_EYE, "<#6BCED8><bold>CHUNK SCAN</bold></#6BCED8>",
                "<gray>Scan nearby loaded chunks for duplicate custom ores.</gray>",
                "<yellow>Command:</yellow> /nexocustom scan 3"));

        // 3. Force 24h Rotation
        inv.setItem(getMenuSlot("operator", "cycle", 15), configuredItem("cycle", Material.CLOCK, "<#9ADBB8><bold>ROTATE WORLD GATE</bold></#9ADBB8>",
                "<gray>Start the 24-hour world rotation immediately.</gray>",
                "<yellow>Command:</yellow> /nexocustom cycle"));

        // 4. Vault Rollback
        inv.setItem(getMenuSlot("operator", "rollback", 29), configuredItem("rollback", Material.CHEST, "<#DEB267><bold>PLAYER VAULT</bold></#DEB267>",
                "<gray>Choose an online player to restore a saved inventory.</gray>",
                "<yellow>Click to choose a player</yellow>"));

        // 5. Reload ores.yml
        inv.setItem(getMenuSlot("operator", "ores_reload", 31), configuredItem("reload", Material.ANVIL, "<#C6A7D9><bold>RELOAD ORE DATA</bold></#C6A7D9>",
                "<gray>Reload ore heights, tool tiers, and drop settings.</gray>",
                "<yellow>Command:</yellow> /nexocustom ores reload"));

        // 6. Global Server Theme
        inv.setItem(getMenuSlot("operator", "theme", 33), configuredItem("theme", Material.NETHER_STAR, "<#D7BB7B><bold>SERVER PALETTE</bold></#D7BB7B>",
                "<gray>Set your current palette as the server default.</gray>",
                "<yellow>Click to apply your active palette</yellow>"));

        // Bottom Controls
        inv.setItem(getMenuSlot("operator", "reload", 45), configuredItem("reload", Material.REDSTONE_BLOCK, "<#E0A261><bold>RELOAD PLUGIN CONFIG</bold></#E0A261>",
                "<gray>Reload plugin configuration, ore data, themes, and translations.</gray>"));
        inv.setItem(getMenuSlot("operator", "close", 49), configuredItem("close", Material.BARRIER, "<#E77F70><bold>CLOSE</bold></#E77F70>"));

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.2f);
    }

    public void openRollbackTargetGUI(Player admin) {
        Inventory inv = createMenu(admin, "rollback-targets", "rollback_targets",
                "<gradient:#4DCFC7:#D9A05D><bold>Inventory Recovery</bold></gradient>");
        fillPixelCanvas(inv);
        CustomMenuHolder holder = (CustomMenuHolder) inv.getHolder();
        List<? extends Player> online = Bukkit.getOnlinePlayers().stream()
                .filter(target -> !target.getUniqueId().equals(admin.getUniqueId()))
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
        int count = Math.min(online.size(), slots.length);
        for (int i = 0; i < count; i++) {
            Player target = online.get(i);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(target);
                meta.displayName(MiniMessage.miniMessage().deserialize("<gold><bold>" + target.getName() + "</bold></gold>"));
                meta.lore(List.of(MiniMessage.miniMessage().deserialize("<gray>Click to restore the latest vault snapshot.</gray>")));
                head.setItemMeta(meta);
            }
            inv.setItem(slots[i], head);
            holder.bindTarget(slots[i], target.getUniqueId());
        }
        if (online.isEmpty()) {
            inv.setItem(22, configuredItem("rollback", Material.CHEST, "<gold><bold>No players online</bold></gold>",
                    "<gray>Use the command when a player is online.</gray>"));
        } else if (online.size() > slots.length) {
            inv.setItem(4, configuredItem("profile", Material.PLAYER_HEAD, "<aqua><bold>Online players</bold></aqua>",
                    "<gray>Showing the first " + slots.length + " players.</gray>",
                    "<gray>Use /nexocustom rollback <player> for others.</gray>"));
        }
        inv.setItem(getMenuSlot("rollback-targets", "back", 45), configuredItem("back", Material.ARROW, "<#71DACE><bold>BACK</bold></#71DACE>"));
        inv.setItem(getMenuSlot("rollback-targets", "close", 49), configuredItem("close", Material.BARRIER, "<#E77F70><bold>CLOSE</bold></#E77F70>"));
        admin.openInventory(inv);
    }

    private ItemStack createOreInfoItem(String iconKey, Material mat, String name, String yLevel, String usedFor, String tool, String mmoWeapon, String mmoGem, String drops) {
        ItemStack item = configuredItem(iconKey, mat, name,
                "<gray>Found at:</gray> <yellow>" + yLevel + "</yellow>",
                "<gray>Used for:</gray> <gold>" + usedFor + "</gold>",
                "<gray>Required Tool:</gray> <aqua>" + tool + "</aqua>",
                "<gray>MMOItems Weapon:</gray> <light_purple>" + mmoWeapon + "</light_purple>",
                "<gray>Gemstone Type:</gray> <green>" + mmoGem + "</green>",
                "<gray>Drops / Materials:</gray> <white>" + drops + "</white>");
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createWorldTeleportItem(String iconKey, String worldKey, String displayName, String desc, WorldRotationManager rotation, Material iconMat) {
        boolean active = rotation.isWorldActive(worldKey);
        ItemStack item = active ? configuredItem(iconKey, iconMat, "<gold><bold>" + displayName + "</bold></gold>", "<gray>" + desc + "</gray>") : new ItemStack(Material.RED_STAINED_GLASS);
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
        ItemStack item = configuredItem("theme", mat,
                "<gradient:" + primary + ":" + secondary + "><bold>" + displayName + "</bold></gradient> " + (isCurrent ? "<green>[ACTIVE]</green>" : ""),
                "<gray>Primary:</gray> <white>" + primary + "</white> | <gray>Secondary:</gray> <white>" + secondary + "</white>",
                isCurrent ? "<green>Current palette</green>" : "<yellow>Click to apply this palette</yellow>");
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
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

    private void fillPixelCanvas(Inventory inventory) {
        String[] tiles = {"tl", "top", "tr", "left", "center", "right", "bl", "bottom", "br"};
        java.util.Map<String, ItemStack> tileItems = new java.util.HashMap<>();
        for (int slot = 0; slot < 54; slot++) {
            int row = slot / 9;
            int col = slot % 9;
            int vertical = row == 0 ? 0 : row == 5 ? 2 : 1;
            int horizontal = col == 0 ? 0 : col == 8 ? 2 : 1;
            String tile = tiles[vertical * 3 + horizontal];
            ItemStack panel = tileItems.computeIfAbsent(tile, ignored -> {
                ItemStack item = configuredItem("panel_" + tile, Material.CYAN_STAINED_GLASS_PANE, " ");
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    meta.displayName(Component.text(" "));
                    meta.lore(List.of());
                    item.setItemMeta(meta);
                }
                return item;
            });
            inventory.setItem(slot, panel.clone());
        }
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
    private String tr(Player player, String key, String fallback) {
        String value = plugin.getTranslationManager().getRaw(plugin.getTranslationManager().getPlayerLocale(player), key);
        return value.equals(key) ? fallback : value;
    }

}

