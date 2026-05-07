package com.treasurehunt.gui;

import com.treasurehunt.TreasureHuntPlugin;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class TreasureGuiHolder implements InventoryHolder {

    private final TreasureHuntPlugin plugin;
    private final int page;
    private Inventory inventory;

    public TreasureGuiHolder(TreasureHuntPlugin plugin, int page) {
        this.plugin = plugin;
        this.page = page;
    }

    public void attach(Inventory inventory) {
        this.inventory = inventory;
    }

    public TreasureHuntPlugin plugin() {
        return plugin;
    }

    public int page() {
        return page;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
