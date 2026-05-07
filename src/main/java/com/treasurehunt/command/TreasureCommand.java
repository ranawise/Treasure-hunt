package com.treasurehunt.command;

import com.treasurehunt.TreasureHuntPlugin;
import com.treasurehunt.model.Treasure;
import com.treasurehunt.service.PendingCreate;
import com.treasurehunt.util.Messages;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

public final class TreasureCommand implements CommandExecutor, TabCompleter {

    private final TreasureHuntPlugin plugin;

    public TreasureCommand(TreasureHuntPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("treasurehunt.admin")) {
            plugin.messages().send(sender, "messages.no-permission");
            return true;
        }
        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        try {
            switch (sub) {
                case "create" -> handleCreate(sender, args);
                case "delete" -> handleDelete(sender, args);
                case "completed" -> handleCompleted(sender, args);
                case "list" -> handleList(sender);
                case "gui" -> handleGui(sender);
                default -> sendUsage(sender);
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Command error: " + e.getMessage());
            e.printStackTrace();
            sender.sendMessage("An error occurred. See console.");
        }
        return true;
    }

    private void handleCreate(CommandSender sender, String[] args) throws Exception {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return;
        }
        if (args.length < 3) {
            sender.sendMessage("Usage: /treasure create <id> <command...>");
            return;
        }
        String id = args[1];
        if (!id.matches("[a-zA-Z0-9_-]+")) {
            sender.sendMessage("Id must be alphanumeric with _ or -.");
            return;
        }
        String commandText = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length));
        if (plugin.treasureService().peekPendingCreate(player.getUniqueId()).isPresent()) {
            plugin.messages().send(sender, "messages.already-in-create-mode");
            return;
        }
        plugin.treasureService().setPendingCreate(player.getUniqueId(), new PendingCreate(id, commandText));
        player.sendMessage("Left- or right-click the block you want as treasure for id \"" + id + "\".");
    }

    private void handleDelete(CommandSender sender, String[] args) throws Exception {
        if (args.length < 2) {
            sender.sendMessage("Usage: /treasure delete <id>");
            return;
        }
        String id = args[1];
        boolean removed = plugin.treasureService().deleteTreasure(id);
        if (removed) {
            plugin.messages().send(sender, "messages.treasure-deleted", Messages.mapOf("id", id));
        } else {
            plugin.messages().send(sender, "messages.treasure-not-found", Messages.mapOf("id", id));
        }
    }

    private void handleCompleted(CommandSender sender, String[] args) throws Exception {
        if (args.length < 2) {
            sender.sendMessage("Usage: /treasure completed <id>");
            return;
        }
        String id = args[1];
        if (plugin.treasureService().getById(id).isEmpty()) {
            plugin.messages().send(sender, "messages.treasure-not-found", Messages.mapOf("id", id));
            return;
        }
        List<UUID> players = plugin.treasureService().listCompleted(id);
        if (players.isEmpty()) {
            sender.sendMessage("No players have completed treasure \"" + id + "\" yet.");
            return;
        }
        String names = players.stream()
                .map(u -> {
                    OfflinePlayer op = Bukkit.getOfflinePlayer(u);
                    String n = op.getName();
                    return n != null ? n + " (" + u + ")" : u.toString();
                })
                .collect(Collectors.joining(", "));
        sender.sendMessage("Completed \"" + id + "\": " + names);
    }

    private void handleList(CommandSender sender) {
        List<Treasure> list = plugin.treasureService().listTreasures();
        if (list.isEmpty()) {
            sender.sendMessage("No treasures defined.");
            return;
        }
        sender.sendMessage("Treasures (" + list.size() + "):");
        for (Treasure t : list) {
            sender.sendMessage(" - " + t.getId() + " @ "
                    + t.getWorldUuid() + " " + t.getX() + "," + t.getY() + "," + t.getZ());
        }
    }

    private void handleGui(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return;
        }
        plugin.treasureGui().open(player, 0);
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage("Usage: /treasure <create|delete|completed|list|gui> ...");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("treasurehunt.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> out = new ArrayList<>();
            String p = args[0].toLowerCase(Locale.ROOT);
            for (String s : new String[] {"create", "delete", "completed", "list", "gui"}) {
                if (s.startsWith(p)) {
                    out.add(s);
                }
            }
            return out;
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("delete") || args[0].equalsIgnoreCase("completed"))) {
            String p = args[1].toLowerCase(Locale.ROOT);
            List<String> ids = new ArrayList<>();
            for (Treasure t : plugin.treasureService().listTreasures()) {
                if (t.getId().toLowerCase(Locale.ROOT).startsWith(p)) {
                    ids.add(t.getId());
                }
            }
            return ids;
        }
        return Collections.emptyList();
    }
}
