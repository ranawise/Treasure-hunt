package com.treasurehunt.service;

public final class PendingCreate {

    private final String treasureId;
    private final String commandText;

    public PendingCreate(String treasureId, String commandText) {
        this.treasureId = treasureId;
        this.commandText = commandText;
    }

    public String getTreasureId() {
        return treasureId;
    }

    public String getCommandText() {
        return commandText;
    }
}
