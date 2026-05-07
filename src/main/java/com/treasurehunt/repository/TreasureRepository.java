package com.treasurehunt.repository;

import com.treasurehunt.db.Database;
import com.treasurehunt.model.ClaimResult;
import com.treasurehunt.model.Treasure;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class TreasureRepository {

    private final Database database;

    public TreasureRepository(Database database) {
        this.database = database;
    }

    public Map<String, Treasure> loadAllTreasures() throws SQLException {
        Map<String, Treasure> byId = new LinkedHashMap<>();
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, world_uuid, x, y, z, command_text FROM treasures ORDER BY id")) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Treasure t = mapRow(rs);
                    byId.put(t.getId(), t);
                }
            }
        }
        return byId;
    }

    public boolean existsById(String id) throws SQLException {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM treasures WHERE id = ? LIMIT 1")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insertTreasure(Treasure treasure) throws SQLException {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO treasures (id, world_uuid, x, y, z, command_text) VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, treasure.getId());
            ps.setString(2, treasure.getWorldUuid().toString());
            ps.setInt(3, treasure.getX());
            ps.setInt(4, treasure.getY());
            ps.setInt(5, treasure.getZ());
            ps.setString(6, treasure.getCommandText());
            ps.executeUpdate();
        }
    }

    public boolean deleteTreasure(String id) throws SQLException {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM treasures WHERE id = ?")) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public ClaimResult tryClaimOnce(String treasureId, UUID playerUuid) {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO treasure_completions (treasure_id, player_uuid) VALUES (?, ?)")) {
            ps.setString(1, treasureId);
            ps.setString(2, playerUuid.toString());
            ps.executeUpdate();
            return ClaimResult.FIRST_CLAIM;
        } catch (SQLIntegrityConstraintViolationException e) {
            return ClaimResult.ALREADY_CLAIMED;
        } catch (SQLException e) {
            Throwable cause = e.getCause();
            if (cause instanceof SQLIntegrityConstraintViolationException) {
                return ClaimResult.ALREADY_CLAIMED;
            }
            String msg = e.getMessage();
            if (msg != null && msg.contains("Duplicate entry")) {
                return ClaimResult.ALREADY_CLAIMED;
            }
            return ClaimResult.ERROR;
        }
    }

    public List<UUID> listCompletedPlayers(String treasureId) throws SQLException {
        List<UUID> list = new ArrayList<>();
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT player_uuid FROM treasure_completions WHERE treasure_id = ? ORDER BY completed_at")) {
            ps.setString(1, treasureId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(UUID.fromString(rs.getString(1)));
                }
            }
        }
        return list;
    }

    public Optional<Treasure> findById(String id) throws SQLException {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, world_uuid, x, y, z, command_text FROM treasures WHERE id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    private static Treasure mapRow(ResultSet rs) throws SQLException {
        return new Treasure(
                rs.getString("id"),
                UUID.fromString(rs.getString("world_uuid")),
                rs.getInt("x"),
                rs.getInt("y"),
                rs.getInt("z"),
                rs.getString("command_text"));
    }
}
