package com.stormforged.perk;

/** Event codes carried by PerkSyncPacket so the client screen knows what to animate. */
public final class PerkEvents {
    public static final int NONE = 0;
    public static final int UNLOCKED = 1;
    public static final int DENIED_COST = 2;
    public static final int DENIED_LOCKED = 3;
    public static final int RESET = 4;

    private PerkEvents() {}
}
