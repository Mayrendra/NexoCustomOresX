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
    private static boolean registryWarningLogged = false;

    public static void registerFlags(Logger logger) {
        try {
            Class.forName("com.sk89q.worldguard.WorldGuard");
            worldGuardAvailable = true;
            FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
            FLAG_MINE_CUSTOM_ORES = registerOrFind(registry, "mine-custom-ores", logger);
            FLAG_HARVEST_CUSTOM_CROPS = registerOrFind(registry, "harvest-custom-crops", logger);
        } catch (ClassNotFoundException e) {
            logger.warning("[WorldGuardHook] WorldGuard not present. Region protection bypassed.");
            worldGuardAvailable = false;
        } catch (Exception e) {
            // WorldGuard is present, so query failures remain fail-closed. A PlugMan
            // hot-load after the flag registry is frozen is expected and not fatal.
            worldGuardAvailable = true;
            if (!registryWarningLogged) {
                logger.warning("[WorldGuardHook] Custom flags could not be registered because WorldGuard's registry is locked. Standard BUILD/INTERACT protection remains active; restart the server to register custom flags.");
                registryWarningLogged = true;
            }
        }
    }

    private static StateFlag registerOrFind(FlagRegistry registry, String name, Logger logger) {
        Flag<?> existing = registry.get(name);
        if (existing instanceof StateFlag stateFlag) return stateFlag;
        if (existing != null) {
            logger.warning("[WorldGuardHook] Flag '" + name + "' already exists with a different type; its custom check is disabled.");
            return null;
        }
        try {
            StateFlag flag = new StateFlag(name, true);
            registry.register(flag);
            logger.info("[WorldGuardHook] Registered custom flag: " + name);
            return flag;
        } catch (FlagConflictException e) {
            Flag<?> conflict = registry.get(name);
            return conflict instanceof StateFlag stateFlag ? stateFlag : null;
        } catch (IllegalStateException e) {
            if (!registryWarningLogged) {
                logger.warning("[WorldGuardHook] Custom flags could not be registered because WorldGuard's registry is locked. Standard BUILD/INTERACT protection remains active; restart the server to register custom flags.");
                registryWarningLogged = true;
            }
            return null;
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
