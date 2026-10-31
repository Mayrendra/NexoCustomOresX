package com.rendra.nexocustomoresx.hooks;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.UUID;

/**
 * Geyser & Floodgate integration for Bedrock client detection and cross-platform UI.
 */
public class GeyserHook {

    private static boolean floodgateAvailable = false;
    private static Object floodgateInstance;
    private static Method isFloodgatePlayerMethod;
    private static Method sendFormMethod;

    public static void initialize() {
        Plugin floodgate = Bukkit.getPluginManager().getPlugin("floodgate");
        if (floodgate != null && floodgate.isEnabled()) {
            try {
                Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                Method getInstanceMethod = apiClass.getMethod("getInstance");
                floodgateInstance = getInstanceMethod.invoke(null);
                isFloodgatePlayerMethod = apiClass.getMethod("isFloodgatePlayer", UUID.class);

                // sendForm(UUID uuid, Form form)
                for (Method m : apiClass.getMethods()) {
                    if (m.getName().equals("sendForm") && m.getParameterCount() == 2) {
                        sendFormMethod = m;
                        break;
                    }
                }

                floodgateAvailable = true;
                Bukkit.getLogger().info("[GeyserHook] Successfully hooked into Floodgate API for Bedrock players.");
            } catch (Exception e) {
                floodgateAvailable = false;
            }
        }
    }

    public static boolean isBedrockPlayer(Player player) {
        if (!floodgateAvailable || player == null || floodgateInstance == null || isFloodgatePlayerMethod == null) {
            return false;
        }
        try {
            return (boolean) isFloodgatePlayerMethod.invoke(floodgateInstance, player.getUniqueId());
        } catch (Exception e) {
            return false;
        }
    }

    public static void sendBedrockAlert(Player player, String message) {
        if (isBedrockPlayer(player)) {
            player.sendActionBar(Component.text(message));
        } else {
            player.sendMessage(Component.text(message));
        }
    }

    public static void sendSpecialNotification(Player player, Component title, Component subtitle) {
        Title t = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1200), Duration.ofMillis(300)));
        player.showTitle(t);
    }
}
