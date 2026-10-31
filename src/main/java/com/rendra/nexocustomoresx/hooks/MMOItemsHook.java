package com.rendra.nexocustomoresx.hooks;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.logging.Logger;

/**
 * Hook for MMOItems.
 * Maps custom ores to Tier 2/3/4 weapon materials and Rough/Attack/Defense/Control/Radiant gems.
 * 
 * Ore Mapping Specifications:
 * - Aurium: Surface down to Y 0 | Tier 2 Weapons | All Rough Gems
 * - Sunstone: Deserts & Badlands | Tier 3 Weapons | Attack Gems
 * - Moonstone: Deep caves (Night) | Defense Gems & Armor
 * - Frostite: Tundra & Ice Mountains | Control Gems (Slow, Freeze CC)
 * - Voidite: Deepest (Below Y -40) | Tier 4 Weapons | Radiant Gems
 */
public class MMOItemsHook {

    private static boolean mmoItemsAvailable = false;
    private static Object mmoItemsInstance;
    private static Method getItemMethod;

    public static void initialize(Logger logger) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("MMOItems");
        if (plugin != null && plugin.isEnabled()) {
            try {
                Class<?> mmoItemsClass = Class.forName("net.Indyuce.mmoitems.MMOItems");
                Object mmoPlugin = mmoItemsClass.getField("plugin").get(null);

                for (Method m : mmoPlugin.getClass().getMethods()) {
                    if (m.getName().equals("getItem") && m.getParameterCount() == 2) {
                        getItemMethod = m;
                        mmoItemsInstance = mmoPlugin;
                        break;
                    }
                }

                mmoItemsAvailable = true;
                logger.info("[MMOItemsHook] Successfully connected to MMOItems v" + plugin.getDescription().getVersion());
            } catch (Exception e) {
                logger.warning("[MMOItemsHook] MMOItems found but reflection failed: " + e.getMessage());
                mmoItemsAvailable = false;
            }
        } else {
            logger.info("[MMOItemsHook] MMOItems not detected. Custom items resolve through Nexo definitions.");
            mmoItemsAvailable = false;
        }
    }

    public static boolean isAvailable() {
        return mmoItemsAvailable;
    }

    public static ItemStack getItem(String type, String id) {
        if (!mmoItemsAvailable || getItemMethod == null || mmoItemsInstance == null) {
            return null;
        }
        try {
            Object result = getItemMethod.invoke(mmoItemsInstance, type, id);
            if (result instanceof ItemStack) {
                return (ItemStack) result;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static ItemStack getOreDrop(String oreId) {
        if (!mmoItemsAvailable) return null;

        return switch (oreId) {
            case "aurium_ore", "aurium_deepslate_ore" -> getItem("MATERIAL", "AURIUM_CHUNK");
            case "sunstone_ore", "sunstone_deepslate_ore" -> getItem("MATERIAL", "SUNSTONE_CRYSTAL");
            case "moonstone_ore", "moonstone_deepslate_ore" -> getItem("MATERIAL", "MOONSTONE_SHARD");
            case "frostite_ore", "frostite_deepslate_ore" -> getItem("MATERIAL", "FROSTITE_CLUSTER");
            case "voidite_ore", "voidite_deepslate_ore" -> getItem("MATERIAL", "VOIDITE_SCRAP");
            default -> null;
        };
    }
}
