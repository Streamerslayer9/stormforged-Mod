package com.stormforged;

import net.minecraftforge.common.ForgeConfigSpec;

/** Common config (config/stormforged-common.toml). Read on the server whenever mana is calculated. */
public final class StormforgedConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.DoubleValue MAX_MANA;
    public static final ForgeConfigSpec.DoubleValue REGEN_PER_SECOND;
    public static final ForgeConfigSpec.DoubleValue SET_BONUS_MANA;
    public static final ForgeConfigSpec.DoubleValue RESERVOIR_BONUS_MANA;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Mana balance").push("mana");
        MAX_MANA = builder
                .comment("Base maximum mana for every player.")
                .defineInRange("baseMaxMana", 100.0D, 10.0D, 10000.0D);
        REGEN_PER_SECOND = builder
                .comment("Mana regenerated per second before any bonuses.")
                .defineInRange("regenPerSecond", 4.0D, 0.1D, 1000.0D);
        SET_BONUS_MANA = builder
                .comment("Extra maximum mana while wearing the full Stormsteel armor set.")
                .defineInRange("setBonusMana", 50.0D, 0.0D, 10000.0D);
        RESERVOIR_BONUS_MANA = builder
                .comment("Extra maximum mana from the Arcane Reservoir perk.")
                .defineInRange("reservoirPerkMana", 25.0D, 0.0D, 10000.0D);
        builder.pop();
        SPEC = builder.build();
    }

    private StormforgedConfig() {}
}
