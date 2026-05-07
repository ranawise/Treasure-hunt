package com.treasurehunt;

import com.treasurehunt.command.TreasureCommand;
import com.treasurehunt.db.Database;
import com.treasurehunt.gui.TreasureGui;
import com.treasurehunt.listener.TreasureGuiListener;
import com.treasurehunt.listener.TreasureInteractListener;
import com.treasurehunt.listener.WorldLoadListener;
import com.treasurehunt.repository.TreasureRepository;
import com.treasurehunt.service.TreasureService;
import com.treasurehunt.util.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;
import java.util.Map;

public final class TreasureHuntPlugin extends JavaPlugin {

    private Database database;
    private TreasureRepository treasureRepository;
    private TreasureService treasureService;
    private Messages messages;
    private TreasureGui treasureGui;
    private Component guiTitleComponent;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadPluginConfig();

        try {
            database = new Database(getConfig());
            treasureRepository = new TreasureRepository(database);
            treasureService = new TreasureService(this, treasureRepository);
            treasureService.loadAll();
        } catch (SQLException e) {
            getLogger().warning("TreasureHunt disabled: could not connect to MySQL.");
            getLogger().warning("Reason: " + (e.getMessage() == null ? "unknown error" : e.getMessage()));
            getLogger().warning("Check mysql.host/mysql.port/mysql.database/mysql.username/mysql.password in config.yml.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        treasureGui = new TreasureGui(this);
        refreshGuiTitleComponent();

        TreasureCommand treasureCommand = new TreasureCommand(this);
        PluginCommand cmd = getCommand("treasure");
        if (cmd != null) {
            cmd.setExecutor(treasureCommand);
            cmd.setTabCompleter(treasureCommand);
        } else {
            getLogger().severe("Command 'treasure' missing from plugin.yml");
        }

        getServer().getPluginManager().registerEvents(new TreasureInteractListener(this), this);
        getServer().getPluginManager().registerEvents(new WorldLoadListener(this), this);
        getServer().getPluginManager().registerEvents(new TreasureGuiListener(this), this);
    }

    @Override
    public void onDisable() {
        if (database != null) {
            database.shutdown();
        }
    }

    public void reloadPluginConfig() {
        reloadConfig();
        messages = new Messages(getConfig());
        refreshGuiTitleComponent();
    }

    private void refreshGuiTitleComponent() {
        if (messages == null) {
            return;
        }
        String titleRaw = messages.raw("messages.gui-title", Map.of());
        this.guiTitleComponent = LegacyComponentSerializer.legacyAmpersand().deserialize(titleRaw);
    }

    public Messages messages() {
        return messages;
    }

    public TreasureService treasureService() {
        return treasureService;
    }

    public TreasureGui treasureGui() {
        return treasureGui;
    }

    public Component guiTitleComponent() {
        return guiTitleComponent;
    }
}
