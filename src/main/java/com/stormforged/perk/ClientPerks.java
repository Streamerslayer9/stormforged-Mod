package com.stormforged.perk;

import java.util.ArrayDeque;

/** Client-side copy of the local player's unlocked perks plus a queue of animation events. */
public final class ClientPerks {
    public record Event(int type, int perkId) {}

    private static int mask;
    private static final ArrayDeque<Event> EVENTS = new ArrayDeque<>();

    private ClientPerks() {}

    public static void update(int newMask, int event, int perkId) {
        mask = newMask;
        if (event != PerkEvents.NONE) {
            EVENTS.add(new Event(event, perkId));
            while (EVENTS.size() > 16) {
                EVENTS.poll();
            }
        }
    }

    public static boolean has(Perk perk) {
        return perk != null && (mask & perk.bit()) != 0;
    }

    public static int getMask() {
        return mask;
    }

    public static Event poll() {
        return EVENTS.poll();
    }

    public static void clearEvents() {
        EVENTS.clear();
    }
}
