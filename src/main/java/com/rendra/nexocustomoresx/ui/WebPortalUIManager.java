package com.rendra.nexocustomoresx.ui;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import com.rendra.nexocustomoresx.managers.DesignSystemManager;
import com.rendra.nexocustomoresx.managers.WorldRotationManager;
import com.rendra.nexocustomoresx.models.UserData;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import java.util.List;

/**
 * Modern In-Game Website-Style Unified Web Portal.
 * Formatted like a responsive website dashboard directly inside Minecraft.
 * Dynamically rendered with In-Game Design System Tokens.
 */
public class WebPortalUIManager {

    private final NexoCustomOresX plugin;

    public WebPortalUIManager(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    /**
     * Opens the Unified Website-like In-Game Portal.
     */
    public void openWebPortal(Player player, int startingPage) {
        WorldRotationManager rotation = plugin.getWorldRotationManager();
        UserData data = plugin.getCachedUserData(player.getUniqueId());
        DesignSystemManager.ThemeToken theme = plugin.getDesignSystemManager().getPlayerTheme(player);

        String timeLeft = rotation.getFormattedRemainingTime();
        int mined = (data != null) ? data.getOresMined() : 0;
        int dupeScore = plugin.getAntiDupeManager().getDupeScore(player.getUniqueId());

        Component title = Component.text("Nexo Web Portal", NamedTextColor.DARK_AQUA);
        Component author = Component.text("By Rendra", NamedTextColor.YELLOW);

        // ================= PAGE 1: WEB DASHBOARD / HOME =================
        Component page1 = Component.text()
                .append(Component.text("🌐 NEXO WEB-PORTAL\n", NamedTextColor.DARK_AQUA, TextDecoration.BOLD))
                .append(Component.text("nexo://portal/home\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("Theme: " + theme.displayName() + "\n", NamedTextColor.DARK_PURPLE))
                .append(Component.text("━━━━━━━━━━━━━━━━━━━\n", NamedTextColor.GRAY))
                .append(Component.text("Author: By Rendra\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("Version: v1.2.0\n\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("✦ 24H WORLD ROTATION:\n", NamedTextColor.BLACK, TextDecoration.BOLD))
                .append(Component.text("• Cycle Left: ", NamedTextColor.BLACK))
                .append(Component.text(timeLeft + "\n", NamedTextColor.DARK_RED, TextDecoration.BOLD))
                .append(Component.text("• Active Worlds: 3 / 5\n", NamedTextColor.DARK_GREEN))
                .append(Component.text("• World Border: 5000x5000\n\n", NamedTextColor.DARK_BLUE))
                .append(Component.text("[ ⛏ Ores Encyclopedia ]\n", NamedTextColor.BLUE, TextDecoration.BOLD, TextDecoration.UNDERLINED)
                        .hoverEvent(HoverEvent.showText(Component.text("Click to view ore tiers and gem specs", NamedTextColor.GRAY)))
                        .clickEvent(ClickEvent.changePage(2)))
                .append(Component.text("[ 🚀 Custom Worlds Gateway ]\n", NamedTextColor.DARK_GREEN, TextDecoration.BOLD, TextDecoration.UNDERLINED)
                        .hoverEvent(HoverEvent.showText(Component.text("Click to teleport to active worlds", NamedTextColor.GRAY)))
                        .clickEvent(ClickEvent.changePage(3)))
                .append(Component.text("[ 📊 Player Analytics ]\n", NamedTextColor.GOLD, TextDecoration.BOLD, TextDecoration.UNDERLINED)
                        .hoverEvent(HoverEvent.showText(Component.text("Click to inspect your statistics & vault", NamedTextColor.GRAY)))
                        .clickEvent(ClickEvent.changePage(4)))
                .append(Component.text("[ 🎨 UI Theme Builder ]\n", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD, TextDecoration.UNDERLINED)
                        .hoverEvent(HoverEvent.showText(Component.text("Click to customize in-game UI design tokens", NamedTextColor.GRAY)))
                        .clickEvent(ClickEvent.runCommand("/customores theme")))
                .append(Component.text("[ 🗣 Polyglot Voice Hub ]\n", NamedTextColor.DARK_AQUA, TextDecoration.BOLD, TextDecoration.UNDERLINED)
                        .hoverEvent(HoverEvent.showText(Component.text("Click to select your language", NamedTextColor.GRAY)))
                        .clickEvent(ClickEvent.changePage(5)))
                .build();

        // ================= PAGE 2: ORES ENCYCLOPEDIA =================
        Component page2 = Component.text()
                .append(Component.text("⛏ ORES ENCYCLOPEDIA\n", NamedTextColor.DARK_BLUE, TextDecoration.BOLD))
                .append(Component.text("nexo://portal/wiki\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("━━━━━━━━━━━━━━━━━━━\n\n", NamedTextColor.GRAY))
                .append(Component.text("• Aurium:\n", NamedTextColor.GOLD, TextDecoration.BOLD))
                .append(Component.text("Surface to Y 0. Tier 2 Weapons & all Rough Gems.\n\n", NamedTextColor.BLACK))
                .append(Component.text("• Sunstone:\n", NamedTextColor.RED, TextDecoration.BOLD))
                .append(Component.text("Deserts & Badlands. Tier 3 Weapons & Attack Gems.\n\n", NamedTextColor.BLACK))
                .append(Component.text("• Moonstone:\n", NamedTextColor.AQUA, TextDecoration.BOLD))
                .append(Component.text("Deep caves (Night). Armor & Defense Gems.\n\n", NamedTextColor.BLACK))
                .append(Component.text("• Frostite:\n", NamedTextColor.DARK_AQUA, TextDecoration.BOLD))
                .append(Component.text("Tundra & Ice Peaks. Glacial Control (Slow/Freeze).\n\n", NamedTextColor.BLACK))
                .append(Component.text("• Voidite:\n", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD))
                .append(Component.text("Below Y -40. Ultra rare! Tier 4 Weapons & Radiant Gems.", NamedTextColor.BLACK))
                .build();

        // ================= PAGE 3: 24H WORLDS GATEWAY =================
        List<WorldRotationManager.CustomWorldInfo> active = rotation.getActiveWorldInfos();
        var p3Builder = Component.text()
                .append(Component.text("🚀 CUSTOM WORLDS GATEWAY\n", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
                .append(Component.text("nexo://portal/worlds\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("Border: 5000x5000 | " + timeLeft + "\n", NamedTextColor.DARK_RED))
                .append(Component.text("━━━━━━━━━━━━━━━━━━━\n\n", NamedTextColor.GRAY));

        int rIndex = 1;
        for (WorldRotationManager.CustomWorldInfo info : active) {
            p3Builder.append(Component.text("WORLD " + rIndex + ": " + info.displayName() + "\n", NamedTextColor.BLACK, TextDecoration.BOLD))
                    .append(Component.text("• " + info.description() + "\n", NamedTextColor.DARK_GRAY))
                    .append(Component.text("[ 🚀 CONNECT & TELEPORT ]\n\n", NamedTextColor.DARK_GREEN, TextDecoration.BOLD, TextDecoration.UNDERLINED)
                            .hoverEvent(HoverEvent.showText(Component.text("Click to teleport to " + info.displayName(), NamedTextColor.GREEN)))
                            .clickEvent(ClickEvent.runCommand("/customores tp " + info.name())));
            rIndex++;
        }
        Component page3 = p3Builder.build();

        // ================= PAGE 4: PLAYER ANALYTICS =================
        Component page4 = Component.text()
                .append(Component.text("📊 PLAYER ANALYTICS\n", NamedTextColor.GOLD, TextDecoration.BOLD))
                .append(Component.text("nexo://portal/analytics\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("━━━━━━━━━━━━━━━━━━━\n\n", NamedTextColor.GRAY))
                .append(Component.text("User: " + player.getName() + "\n\n", NamedTextColor.BLACK, TextDecoration.BOLD))
                .append(Component.text("• Total Ores Mined: ", NamedTextColor.BLACK))
                .append(Component.text(mined + "\n", NamedTextColor.DARK_BLUE, TextDecoration.BOLD))
                .append(Component.text("• Vault Rollback Shield: ", NamedTextColor.BLACK))
                .append(Component.text("ACTIVE 🛡\n", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
                .append(Component.text("• Anti-Dupe Integrity: ", NamedTextColor.BLACK))
                .append(Component.text((dupeScore == 0 ? "100% CLEAN ✔\n" : "FLAGGED (" + dupeScore + ") ⚠\n"),
                        dupeScore == 0 ? NamedTextColor.DARK_GREEN : NamedTextColor.RED, TextDecoration.BOLD))
                .append(Component.text("• Current Language: ", NamedTextColor.BLACK))
                .append(Component.text(plugin.getTranslationManager().getPlayerLocale(player) + "\n\n", NamedTextColor.DARK_AQUA))
                .append(Component.text("Snapshots are securely hashed in the database on every custom ore action.", NamedTextColor.DARK_GRAY))
                .build();

        // ================= PAGE 5: POLYGLOT VOICE HUB =================
        Component page5 = Component.text()
                .append(Component.text("🗣 POLYGLOT VOICE\n", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD))
                .append(Component.text("nexo://portal/languages\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("Select your language voice:\n", NamedTextColor.BLACK))
                .append(Component.text("━━━━━━━━━━━━━━━━━━━\n", NamedTextColor.GRAY))
                .append(createLangButton("🇬🇧 English", "en_US"))
                .append(createLangButton("🇮🇩 Indonesia", "id_ID"))
                .append(createLangButton("🇨🇳 中文", "zh_CN"))
                .append(createLangButton("🇪🇸 Español", "es_ES"))
                .append(createLangButton("🇷🇺 Русский", "ru_RU"))
                .append(createLangButton("🇯🇵 日本語", "ja_JP"))
                .append(createLangButton("🇩🇪 Deutsch", "de_DE"))
                .append(createLangButton("🇫🇷 Français", "fr_FR"))
                .append(createLangButton("🇧🇷 Português", "pt_BR"))
                .append(createLangButton("🇰🇷 한국어", "ko_KR"))
                .append(createLangButton("🇻🇳 Tiếng Việt", "vi_VN"))
                .append(createLangButton("🇹🇭 ไทย", "th_TH"))
                .append(createLangButton("🇸🇦 العربية", "ar_SA"))
                .append(createLangButton("🇹🇷 Türkçe", "tr_TR"))
                .build();

        Book webBook = Book.book(title, author, List.of(page1, page2, page3, page4, page5));
        player.openBook(webBook);
    }

    private Component createLangButton(String label, String code) {
        return Component.text("• " + label + "\n", NamedTextColor.BLUE, TextDecoration.UNDERLINED)
                .hoverEvent(HoverEvent.showText(Component.text("Click to switch to " + label, NamedTextColor.AQUA)))
                .clickEvent(ClickEvent.runCommand("/polyglot " + code));
    }

    public ItemStack createPhysicalWebDevice() {
        ItemStack item = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) item.getItemMeta();
        if (meta != null) {
            meta.title(Component.text("🌐 Nexo Web Terminal", NamedTextColor.DARK_AQUA, TextDecoration.BOLD));
            meta.author(Component.text("By Rendra", NamedTextColor.YELLOW));
            meta.lore(List.of(
                    Component.text("Interactive In-Game Web Portal", NamedTextColor.GRAY),
                    Component.text("Access Ores Encyclopedia, 24h Worlds & Stats.", NamedTextColor.GRAY),
                    Component.text("Right-click to browse!", NamedTextColor.GREEN)
            ));
            item.setItemMeta(meta);
        }
        return item;
    }
}
