package com.treasurehunt.model;

import java.util.UUID;

public final class Treasure {

    private final String id;
    private final UUID worldUuid;
    private final int x;
    private final int y;
    private final int z;
    private final String commandText;

    public Treasure(String id, UUID worldUuid, int x, int y, int z, String commandText) {
        this.id = id;
        this.worldUuid = worldUuid;
        this.x = x;
        this.y = y;
        this.z = z;
        this.commandText = commandText;
    }

    public String getId() {
        return id;
    }

    public UUID getWorldUuid() {
        return worldUuid;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public String getCommandText() {
        return commandText;
    }
}
