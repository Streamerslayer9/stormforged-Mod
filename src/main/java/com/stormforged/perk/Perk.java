package com.stormforged.perk;

import java.util.Locale;

/** Every perk in the tree. Each branch is a straight chain of four; tier 1 hangs off the central Stormheart. */
public enum Perk {
    ARCANE_RESERVOIR(Branch.ARCANE, 1, 2),
    SWIFT_RECOVERY(Branch.ARCANE, 2, 3),
    FRUGAL_CASTING(Branch.ARCANE, 3, 5),
    MANA_SURGE(Branch.ARCANE, 4, 6),

    KINDLED_STRIKES(Branch.EMBER, 1, 2),
    TWIN_FLAME(Branch.EMBER, 2, 4),
    INFERNO_MASTERY(Branch.EMBER, 3, 6),
    PHOENIX_HEART(Branch.EMBER, 4, 10),

    STATIC_STEP(Branch.STORM, 1, 2),
    THUNDER_CADENCE(Branch.STORM, 2, 4),
    TEMPEST_CALL(Branch.STORM, 3, 6),
    STORM_AURA(Branch.STORM, 4, 8);

    public enum Branch {
        ARCANE(0x4FC3FF, 0.0F, -1.0F, "arcane"),
        EMBER(0xFF7A1A, -0.866F, 0.5F, "ember"),
        STORM(0xFFE44D, 0.866F, 0.5F, "storm");

        public final int color;
        public final float dx;
        public final float dy;
        public final String id;

        Branch(int color, float dx, float dy, String id) {
            this.color = color;
            this.dx = dx;
            this.dy = dy;
            this.id = id;
        }

        public String nameKey() {
            return "branch.stormforged." + id;
        }
    }

    public final Branch branch;
    public final int tier;
    /** Cost in Stormsteel Ingots. */
    public final int cost;

    Perk(Branch branch, int tier, int cost) {
        this.branch = branch;
        this.tier = tier;
        this.cost = cost;
    }

    public int bit() {
        return 1 << ordinal();
    }

    /** The perk that must be unlocked first, or null if this one hangs directly off the Stormheart. */
    public Perk parent() {
        return tier == 1 ? null : values()[ordinal() - 1];
    }

    public String nameKey() {
        return "perk.stormforged." + name().toLowerCase(Locale.ROOT);
    }

    public String descKey() {
        return nameKey() + ".desc";
    }

    public static Perk byId(int id) {
        Perk[] all = values();
        return id >= 0 && id < all.length ? all[id] : null;
    }

    public static int totalCost(int mask) {
        int total = 0;
        for (Perk perk : values()) {
            if ((mask & perk.bit()) != 0) {
                total += perk.cost;
            }
        }
        return total;
    }
}
