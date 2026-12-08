package com.stormforged.mana;

/** Client-side copy of the local player's mana, kept up to date by ManaSyncPacket. */
public final class ClientMana {
    private static float mana = ManaHelper.BASE_MAX;
    private static float max = ManaHelper.BASE_MAX;

    private ClientMana() {}

    public static void set(float newMana, float newMax) {
        mana = newMana;
        max = newMax;
    }

    public static float getMana() {
        return mana;
    }

    public static float getMax() {
        return max;
    }

    // One-shot flags the HUD reads to play its fail-shake and cast-pulse animations.
    private static boolean failFlag;
    private static boolean castFlag;

    public static void signalFail() {
        failFlag = true;
    }

    public static void signalCast() {
        castFlag = true;
    }

    public static boolean consumeFail() {
        boolean f = failFlag;
        failFlag = false;
        return f;
    }

    public static boolean consumeCast() {
        boolean c = castFlag;
        castFlag = false;
        return c;
    }
}
