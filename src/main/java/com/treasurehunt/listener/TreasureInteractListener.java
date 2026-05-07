package com.treasurehunt.listener;

import com.treasurehunt.TreasureHuntPlugin;
import com.treasurehunt.model.ClaimResult;
import com.treasurehunt.model.Treasure;
import com.treasurehunt.service.PendingCreate;
import com.treasurehunt.util.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.Optional;

public final class TreasureInteractListener implements Listener {

    private final TreasureHuntPlugin plugin;

    public TreasureInteractListener(TreasureHuntPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        Player player = event.getPlayer();
        Location loc = block.getLocation();

        Optional<PendingCreate> pendingOpt = plugin.treasureService().takePendingCreate(player.getUniqueId());
        if (pendingOpt.isPresent()) {
            event.setCancelled(true);
            PendingCreate pc = pendingOpt.get();
            try {
                if (plugin.treasureService().isIdTaken(pc.getTreasureId())) {
                    plugin.messages().send(player, "messages.duplicate-id");
                    return;
                }
                Treasure t = new Treasure(
                        pc.getTreasureId(),
                        loc.getWorld().getUID(),
                        loc.getBlockX(),
                        loc.getBlockY(),
                        loc.getBlockZ(),
                        pc.getCommandText());
                boolean ok = plugin.treasureService().createTreasure(t);
                if (!ok) {
                    plugin.messages().send(player, "messages.duplicate-id");
                    return;
                }
                plugin.messages().send(
                        player,
                        "messages.treasure-created",
                        Messages.mapOf(
                                "id",
                                t.getId(),
                                "world",
                                loc.getWorld().getName(),
                                "x",
                                Integer.toString(t.getX()),
                                "y",
                                Integer.toString(t.getY()),
                                "z",
                                Integer.toString(t.getZ())));
            } catch (Exception e) {
                plugin.getLogger().severe("Failed to create treasure: " + e.getMessage());
                e.printStackTrace();
                player.sendMessage("Could not save treasure. See console.");
            }
            return;
        }

        Optional<Treasure> treasure = plugin.treasureService().findAtLocation(loc);
        if (treasure.isEmpty()) {
            return;
        }
        event.setCancelled(true);
        Treasure t = treasure.get();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            ClaimResult result = plugin.treasureService().tryClaim(t.getId(), player.getUniqueId());
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (result == ClaimResult.FIRST_CLAIM) {
                    String cmd = plugin.treasureService().buildConsoleCommand(t.getCommandText(), player.getName());
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                    plugin.messages().send(player, "messages.treasure-found");
                } else if (result == ClaimResult.ALREADY_CLAIMED) {
                    plugin.messages().send(player, "messages.already-found");
                } else {
                    plugin.messages().send(player, "messages.claim-error");
                }
            });
        });
    }
}
