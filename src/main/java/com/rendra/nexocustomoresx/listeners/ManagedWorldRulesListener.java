package com.rendra.nexocustomoresx.listeners;

import com.rendra.nexocustomoresx.NexoCustomOresX;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Entity;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Keeps managed-world trees stable and optionally suppresses natural vanilla mob spawning. */
public final class ManagedWorldRulesListener implements Listener {
    private final NexoCustomOresX plugin;

    public ManagedWorldRulesListener(NexoCustomOresX plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLeavesDecay(LeavesDecayEvent event) {
        if (!plugin.isManagedOreWorld(event.getBlock().getWorld().getName())) return;
        if (plugin.getWorldgenConfig().getBoolean("tree_protection.cancel_leaf_decay", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntitySpawn(EntitySpawnEvent event) {
        if (event instanceof CreatureSpawnEvent) return;
        if (!plugin.isManagedOreWorld(event.getEntity().getWorld().getName())) return;
        if (!plugin.getMobsConfig().getBoolean("disable_vanilla_natural_spawns", true)) return;
        if (!(event.getEntity() instanceof Mob)) return;

        // Some vanilla mobs (for example Ghasts and Phantoms) do not expose a spawn reason.
        if (isMythicMob(event.getEntity())) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (!plugin.isManagedOreWorld(event.getEntity().getWorld().getName())) return;
        if (!plugin.getMobsConfig().getBoolean("disable_vanilla_natural_spawns", true)) return;
        if (!(event.getEntity() instanceof Mob)) return;
        String reason = event.getSpawnReason().name().toUpperCase(Locale.ROOT);
        Set<String> allowed = plugin.getMobsConfig().getStringList("allowed_spawn_reasons").stream()
                .map(value -> value.toUpperCase(Locale.ROOT)).collect(Collectors.toSet());
        if (allowed.contains(reason)) return;

        Set<String> blocked = plugin.getMobsConfig().getStringList("blocked_vanilla_spawn_reasons").stream()
                .map(value -> value.toUpperCase(Locale.ROOT)).collect(Collectors.toSet());
        if (blocked.contains(reason) && !isMythicMob(event.getEntity())) event.setCancelled(true);
    }

    /** Optional, reflection-only MythicMobs recognition keeps it out of the hard API graph. */
    private boolean isMythicMob(Entity entity) {
        Plugin mythic = Bukkit.getPluginManager().getPlugin("MythicMobs");
        if (mythic == null || !mythic.isEnabled()) return false;
        try {
            Object manager = mythic.getClass().getMethod("getMobManager").invoke(mythic);
            if (manager == null) {
                Class<?> api = Class.forName("io.lumine.mythic.bukkit.MythicBukkit", false, mythic.getClass().getClassLoader());
                Object instance = api.getMethod("inst").invoke(null);
                manager = instance.getClass().getMethod("getMobManager").invoke(instance);
            }
            if (manager == null) return false;
            for (var method : manager.getClass().getMethods()) {
                if (method.getName().equals("getActiveMob") && method.getParameterCount() == 1
                        && method.getParameterTypes()[0] == java.util.UUID.class) {
                    Object result = method.invoke(manager, entity.getUniqueId());
                    if (result instanceof java.util.Optional<?> optional) return optional.isPresent();
                    if (result != null) return true;
                }
                if (method.getName().equals("getMythicMobInstance") && method.getParameterCount() == 1
                        && method.getParameterTypes()[0].isAssignableFrom(entity.getClass())) {
                    if (method.invoke(manager, entity) != null) return true;
                }
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // No compatible optional Mythic API: ordinary configured spawn reasons still work.
        }
        return false;
    }
}
