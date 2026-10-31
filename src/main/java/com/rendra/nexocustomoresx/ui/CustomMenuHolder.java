package com.rendra.nexocustomoresx.ui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class CustomMenuHolder implements InventoryHolder {
    private final String menuKey;
    private Inventory inventory;

    public CustomMenuHolder(String menuKey) {
        this.menuKey = menuKey;
    }

    public String getMenuKey() {
        return menuKey;
    }

    public void bind(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
