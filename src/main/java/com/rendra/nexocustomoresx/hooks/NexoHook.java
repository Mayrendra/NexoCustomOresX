package com.rendra.nexocustomoresx.hooks;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import org.bukkit.block.data.BlockData;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Nexo API Hook for detecting and manipulating custom blocks, crops, and items.
 */
public class NexoHook {

    private static boolean nexoAvailable = false;
    private static Class<?> nexoBlocksClass;
    private static Class<?> nexoItemsClass;
    private static final Map<String, BlockData> blockDataCache = new ConcurrentHashMap<>();

    public static void initialize(Logger logger) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("Nexo");
        if (plugin != null && plugin.isEnabled()) {
            try {
                nexoBlocksClass = Class.forName("com.nexomc.nexo.api.NexoBlocks");
                nexoItemsClass = Class.forName("com.nexomc.nexo.api.NexoItems");
                nexoAvailable = true;
                logger.info("[NexoHook] Hooked into Nexo API v" + plugin.getDescription().getVersion());
            } catch (ClassNotFoundException e) {
                logger.warning("[NexoHook] Nexo plugin found but API classes not resolved: " + e.getMessage());
                nexoAvailable = false;
            }
        } else {
            logger.info("[NexoHook] Nexo plugin not active. Running with internal fallback definitions.");
            nexoAvailable = false;
        }
    }

    public static boolean isAvailable() {
        return nexoAvailable;
    }

    public static boolean isItemRegistryReady() {
        return getBlockData("aurium_ore") != null;
    }

    public static BlockData getBlockData(String itemId) {
        if (!nexoAvailable || itemId == null) return null;
        BlockData cached = blockDataCache.get(itemId);
        if (cached != null) return cached.clone();
        try {
            Method method = nexoBlocksClass.getMethod("blockData", String.class);
            Object result = method.invoke(null, itemId);
            if (result instanceof BlockData data) {
                blockDataCache.put(itemId, data.clone());
                return data.clone();
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean isCustomBlock(Block block) {
        if (!nexoAvailable || block == null) return false;
        try {
            Method m = nexoBlocksClass.getMethod("isCustomBlock", Block.class);
            return (boolean) m.invoke(null, block);
        } catch (Exception e) {
            return false;
        }
    }

    /** Places a registered Nexo block at a generated ore location. */
    public static boolean placeCustomBlock(String itemId, Location location) {
        if (!nexoAvailable || itemId == null || location == null) return false;
        try {
            Method place = nexoBlocksClass.getMethod("place", String.class, Location.class);
            Object result = place.invoke(null, itemId, location);
            return !(result instanceof Boolean placed) || placed;
        } catch (Exception e) {
            return false;
        }
    }

    public static String getCustomBlockId(Block block) {
        if (!nexoAvailable || block == null) return null;
        try {
            Method m = nexoBlocksClass.getMethod("customBlockMechanic", Block.class);
            Object mechanic = m.invoke(null, block);
            if (mechanic != null) {
                try {
                    Method getItemId = mechanic.getClass().getMethod("getItemID");
                    return (String) getItemId.invoke(mechanic);
                } catch (NoSuchMethodException ex) {
                    Method getItemId = mechanic.getClass().getMethod("itemID");
                    return (String) getItemId.invoke(mechanic);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static String getItemId(ItemStack item) {
        if (!nexoAvailable || item == null) return null;
        try {
            Method m = nexoItemsClass.getMethod("idFromItem", ItemStack.class);
            return (String) m.invoke(null, item);
        } catch (Exception e) {
            return null;
        }
    }

    public static ItemStack getItem(String itemId) {
        if (!nexoAvailable || itemId == null) return null;
        try {
            Method m = nexoItemsClass.getMethod("itemFromId", String.class);
            Object result = m.invoke(null, itemId);
            if (result instanceof ItemStack) {
                return (ItemStack) result;
            } else if (result != null) {
                Method buildMethod = result.getClass().getMethod("build");
                return (ItemStack) buildMethod.invoke(result);
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
