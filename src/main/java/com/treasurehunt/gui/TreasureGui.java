package com.treasurehunt.gui;

import com.treasurehunt.TreasureHuntPlugin;
import com.treasurehunt.model.Treasure;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class TreasureGui {

    private static final int PAIRS = 26;
    private static final int SLOT_PREV = 52;
    private static final int SLOT_NEXT = 53;

    private final TreasureHuntPlugin plugin;

    public TreasureGui(TreasureHuntPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player, int page) {
        List<Treasure> all = new ArrayList<>(plugin.treasureService().listTreasures());
        all.sort(Comparator.comparing(Treasure::getId, String.CASE_INSENSITIVE_ORDER));
        int perPage = PAIRS;
        int total = all.size();
        int maxPage = total == 0 ? 0 : (total - 1) / perPage;
        int safePage = Math.max(0, Math.min(page, maxPage));

        Component title = plugin.guiTitleComponent();
        TreasureGuiHolder holder = new TreasureGuiHolder(plugin, safePage);
        Inventory inv = Bukkit.createInventory(holder, 54, title);
        holder.attach(inv);

        int start = safePage * perPage;
        for (int i = 0; i < perPage && start + i < total; i++) {
            Treasure t = all.get(start + i);
            int base = i * 2;
            inv.setItem(base, treasureIcon(t));
            inv.setItem(base + 1, deleteIcon(t.getId()));
        }

        if (safePage > 0) {
            inv.setItem(SLOT_PREV, navItem(Material.ARROW, "Previous page"));
        }
        if (safePage < maxPage) {
            inv.setItem(SLOT_NEXT, navItem(Material.ARROW, "Next page"));
        }

        player.openInventory(inv);
    }

    private ItemStack treasureIcon(Treasure t) {
        ItemStack stack = new ItemStack(Material.PAPER);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&e" + t.getId()));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(t.getWorldUuid().toString()));
            lore.add(Component.text(t.getX() + ", " + t.getY() + ", " + t.getZ()));
            String cmd = t.getCommandText();
            if (cmd.length() > 80) {
                cmd = cmd.substring(0, 77) + "...";
            }
            lore.add(Component.text(cmd));
            meta.lore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack deleteIcon(String id) {
        ItemStack stack = new ItemStack(Material.RED_CONCRETE);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&cDelete"));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(id));
            lore.add(Component.text("Click to remove this treasure."));
            meta.lore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack navItem(Material material, String name) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(name));
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
