package com.treasurehunt.service;

import com.treasurehunt.model.ClaimResult;
import com.treasurehunt.model.Treasure;
import com.treasurehunt.repository.TreasureRepository;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.HashMap;

public final class TreasureService {

    private final Plugin plugin;
    private final TreasureRepository repository;
    private final Map<String, Treasure> byId;
    private final Map<String, Treasure> byLocationKey;
    private final Map<UUID, PendingCreate> pendingCreates;

    public TreasureService(Plugin plugin, TreasureRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
        this.byId = new HashMap<>();
        this.byLocationKey = new HashMap<>();
        this.pendingCreates = new HashMap<>();
    }

    public void loadAll() throws SQLException {
        byId.clear();
        byLocationKey.clear();
        Map<String, Treasure> loaded = repository.loadAllTreasures();
        for (Treasure t : loaded.values()) {
            index(t);
        }
    }

    public void index(Treasure t) {
        byId.put(t.getId(), t);
        if (Bukkit.getWorld(t.getWorldUuid()) != null) {
            byLocationKey.put(locationKey(t), t);
        } else {
            plugin.getLogger().warning("World not loaded for treasure " + t.getId() + ", location not active until world loads.");
        }
    }

    public void indexWorld(UUID worldUuid) {
        if (Bukkit.getWorld(worldUuid) == null) {
            return;
        }
        for (Treasure t : byId.values()) {
            if (t.getWorldUuid().equals(worldUuid)) {
                byLocationKey.put(locationKey(t), t);
            }
        }
    }

    public boolean isIdTaken(String id) throws SQLException {
        return repository.existsById(id);
    }

    public void unindex(Treasure t) {
        byId.remove(t.getId());
        byLocationKey.remove(locationKey(t));
    }

    public static String locationKey(Treasure t) {
        return locationKey(t.getWorldUuid(), t.getX(), t.getY(), t.getZ());
    }

    public static String locationKey(UUID worldUuid, int x, int y, int z) {
        return worldUuid + "|" + x + "|" + y + "|" + z;
    }

    public static String locationKey(Location loc) {
        return locationKey(loc.getWorld().getUID(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    public Optional<Treasure> findAtLocation(Location loc) {
        if (loc.getWorld() == null) {
            return Optional.empty();
        }
        String key = locationKey(loc);
        return Optional.ofNullable(byLocationKey.get(key));
    }

    public Optional<Treasure> getById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public List<Treasure> listTreasures() {
        return new ArrayList<>(byId.values());
    }

    public void setPendingCreate(UUID playerId, PendingCreate pending) {
        pendingCreates.put(playerId, pending);
    }

    public Optional<PendingCreate> takePendingCreate(UUID playerId) {
        return Optional.ofNullable(pendingCreates.remove(playerId));
    }

    public Optional<PendingCreate> peekPendingCreate(UUID playerId) {
        return Optional.ofNullable(pendingCreates.get(playerId));
    }

    public void clearPendingCreate(UUID playerId) {
        pendingCreates.remove(playerId);
    }

    public boolean createTreasure(Treasure t) throws SQLException {
        if (repository.existsById(t.getId())) {
            return false;
        }
        try {
            repository.insertTreasure(t);
        } catch (SQLException e) {
            String msg = e.getMessage();
            if (msg != null && (msg.contains("Duplicate") || msg.contains("duplicate"))) {
                return false;
            }
            throw e;
        }
        index(t);
        return true;
    }

    public boolean deleteTreasure(String id) throws SQLException {
        Treasure existing = byId.get(id);
        if (existing == null) {
            return repository.deleteTreasure(id);
        }
        boolean deleted = repository.deleteTreasure(id);
        if (deleted) {
            unindex(existing);
        }
        return deleted;
    }

    public List<UUID> listCompleted(String treasureId) throws SQLException {
        return repository.listCompletedPlayers(treasureId);
    }

    public ClaimResult tryClaim(String treasureId, UUID playerUuid) {
        return repository.tryClaimOnce(treasureId, playerUuid);
    }

    public String buildConsoleCommand(String template, String playerName) {
        String command = template == null ? "" : template.trim();

        if (command.startsWith("/")) {
            command = command.substring(1).trim();
        }

        return command
                .replace("%player%", playerName)
                .replace("%PLAYER%", playerName)
                .replace("{player}", playerName)
                .replace("{PLAYER}", playerName);
    }
}
