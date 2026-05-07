package com.treasurehunt.listener;

import com.treasurehunt.TreasureHuntPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

public final class WorldLoadListener implements Listener {

    private final TreasureHuntPlugin plugin;

    public WorldLoadListener(TreasureHuntPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        plugin.treasureService().indexWorld(event.getWorld().getUID());
    }
}
