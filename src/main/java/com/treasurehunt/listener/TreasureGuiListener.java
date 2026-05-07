package com.treasurehunt.listener;

import com.treasurehunt.TreasureHuntPlugin;
import com.treasurehunt.gui.TreasureGuiHolder;
import com.treasurehunt.util.Messages;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class TreasureGuiListener implements Listener {

    private static final int PAIRS = 26;
    private static final int SLOT_PREV = 52;
    private static final int SLOT_NEXT = 53;

    private final TreasureHuntPlugin plugin;

    public TreasureGuiListener(TreasureHuntPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof TreasureGuiHolder tgh)) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(top)) {
            return;
        }

        int page = tgh.page();
        int slot = event.getSlot();

        if (slot == SLOT_PREV && page > 0) {
            plugin.treasureGui().open(player, page - 1);
            return;
        }
        if (slot == SLOT_NEXT) {
            int size = plugin.treasureService().listTreasures().size();
            int maxPage = size == 0 ? 0 : (size - 1) / PAIRS;
            if (page < maxPage) {
                plugin.treasureGui().open(player, page + 1);
            }
            return;
        }

        if (slot % 2 == 1 && slot < PAIRS * 2) {
            String id = extractDeleteId(event.getCurrentItem());
            if (id != null && !id.isBlank()) {
                try {
                    boolean ok = plugin.treasureService().deleteTreasure(id);
                    if (ok) {
                        plugin.messages().send(player, "messages.treasure-deleted", Messages.mapOf("id", id));
                    } else {
                        plugin.messages().send(player, "messages.treasure-not-found", Messages.mapOf("id", id));
                    }
                } catch (Exception e) {
                    plugin.getLogger().severe("GUI delete failed: " + e.getMessage());
                    e.printStackTrace();
                }
                plugin.treasureGui().open(player, page);
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof TreasureGuiHolder) {
            event.setCancelled(true);
        }
    }

    private String extractDeleteId(ItemStack item) {
        if (item == null) {
            return null;
        }
        if (!item.hasItemMeta() || item.getItemMeta() == null || item.getItemMeta().lore() == null) {
            return null;
        }
        if (item.getItemMeta().lore().isEmpty()) {
            return null;
        }
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(item.getItemMeta().lore().get(0));
    }
}
