package com.rendra.nexocustomoresx.ui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CustomMenuHolder implements InventoryHolder {
    private final String menuKey;
    private final Map<Integer, UUID> targets = new HashMap<>();
    private Inventory inventory;

    public CustomMenuHolder(String menuKey) {
        this.menuKey = menuKey;
    }

    public String getMenuKey() {
        return menuKey;
    }

    public void bindTarget(int slot, UUID playerId) {
        targets.put(slot, playerId);
    }

    public UUID getTarget(int slot) {
        return targets.get(slot);
    }

    public void bind(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
