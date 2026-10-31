package com.rendra.nexocustomoresx.models;

import java.util.UUID;

public class UserData {
    private final UUID uuid;
    private String username;
    private long firstJoin;
    private long lastSeen;
    private String language;
    private int oresMined;
    private int cropsHarvested;
    private boolean hasGuideBook;

    public UserData(UUID uuid, String username, long firstJoin, long lastSeen, String language, int oresMined, int cropsHarvested, boolean hasGuideBook) {
        this.uuid = uuid;
        this.username = username;
        this.firstJoin = firstJoin;
        this.lastSeen = lastSeen;
        this.language = language;
        this.oresMined = oresMined;
        this.cropsHarvested = cropsHarvested;
        this.hasGuideBook = hasGuideBook;
    }

    public UUID getUuid() { return uuid; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public long getFirstJoin() { return firstJoin; }
    public long getLastSeen() { return lastSeen; }
    public void setLastSeen(long lastSeen) { this.lastSeen = lastSeen; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public int getOresMined() { return oresMined; }
    public void incrementOresMined() { this.oresMined++; }
    public int getCropsHarvested() { return cropsHarvested; }
    public boolean hasGuideBook() { return hasGuideBook; }
    public void setHasGuideBook(boolean hasGuideBook) { this.hasGuideBook = hasGuideBook; }
}
