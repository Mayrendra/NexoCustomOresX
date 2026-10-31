package com.rendra.nexocustomoresx.hooks;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.logging.Logger;

/**
 * WorldGuard 7.x integration layer.
 * Registers custom flags 'mine-custom-ores' and 'harvest-custom-crops'.
 */
public class WorldGuardHook {

    private static StateFlag FLAG_MINE_CUSTOM_ORES;
    private static StateFlag FLAG_HARVEST_CUSTOM_CROPS;
    private static boolean worldGuardAvailable = false;

    public static void registerFlags(Logger logger) {
        try {
            Class.forName("com.sk89q.worldguard.WorldGuard");
            FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();

            try {
                StateFlag flag = new StateFlag("mine-custom-ores", true);
                registry.register(flag);
                FLAG_MINE_CUSTOM_ORES = flag;
                logger.info("[WorldGuardHook] Registered custom flag: mine-custom-ores");
            } catch (FlagConflictException e) {
                Flag<?> existing = registry.get("mine-custom-ores");
                if (existing instanceof StateFlag sf) {
                    FLAG_MINE_CUSTOM_ORES = sf;
                }
            }

            try {
                StateFlag flag = new StateFlag("harvest-custom-crops", true);
                registry.register(flag);
                FLAG_HARVEST_CUSTOM_CROPS = flag;
                logger.info("[WorldGuardHook] Registered custom flag: harvest-custom-crops");
            } catch (FlagConflictException e) {
                Flag<?> existing = registry.get("harvest-custom-crops");
                if (existing instanceof StateFlag sf) {
                    FLAG_HARVEST_CUSTOM_CROPS = sf;
                }
            }

            worldGuardAvailable = true;
        } catch (ClassNotFoundException e) {
            logger.warning("[WorldGuardHook] WorldGuard not present. Region protection bypassed.");
            worldGuardAvailable = false;
        } catch (Exception e) {
            // PlugMan/hot-load can happen after WorldGuard locks its flag registry.
            // Continue with standard BUILD/INTERACT checks; custom flags are unavailable
            // until a full server restart registers them during onLoad.
            logger.warning("[WorldGuardHook] Custom flags unavailable (usually loaded after WorldGuard registry lock): " + e.getMessage()
                    + ". Standard WorldGuard BUILD/INTERACT checks remain enabled; restart the server to register custom flags.");
            worldGuardAvailable = true;
        }
    }

    public static boolean isAvailable() {
        return worldGuardAvailable;
    }

    public static boolean canMineCustomOre(Player player, Location location) {
        if (!worldGuardAvailable || player.hasPermission("nexocustomores.bypass.worldguard") || player.isOp()) {
            return true;
        }

        try {
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionQuery query = container.createQuery();
            com.sk89q.worldedit.util.Location weLoc = BukkitAdapter.adapt(location);
            com.sk89q.worldguard.LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);

            if (FLAG_MINE_CUSTOM_ORES != null) {
                StateFlag.State state = query.queryState(weLoc, localPlayer, FLAG_MINE_CUSTOM_ORES);
                if (state == StateFlag.State.DENY) {
                    return false;
                }
            }

            return query.testState(weLoc, localPlayer, com.sk89q.worldguard.protection.flags.Flags.BUILD);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean canHarvestCrop(Player player, Location location) {
        if (!worldGuardAvailable || player.hasPermission("nexocustomores.bypass.worldguard") || player.isOp()) {
            return true;
        }

        try {
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionQuery query = container.createQuery();
            com.sk89q.worldedit.util.Location weLoc = BukkitAdapter.adapt(location);
            com.sk89q.worldguard.LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);

            if (FLAG_HARVEST_CUSTOM_CROPS != null) {
                StateFlag.State state = query.queryState(weLoc, localPlayer, FLAG_HARVEST_CUSTOM_CROPS);
                if (state == StateFlag.State.DENY) {
                    return false;
                }
            }

            return query.testState(weLoc, localPlayer, com.sk89q.worldguard.protection.flags.Flags.INTERACT);
        } catch (Exception e) {
            return false;
        }
    }
}
