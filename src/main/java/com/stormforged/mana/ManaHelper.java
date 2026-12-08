package com.stormforged.mana;

import com.stormforged.StormforgedConfig;
import com.stormforged.network.ManaSyncPacket;
import com.stormforged.network.ModNetwork;
import com.stormforged.perk.Perk;
import com.stormforged.perk.PerkHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

/** Server-side mana logic. Mana is stored in the player's persistent data, so it survives relogging. */
public final class ManaHelper {
    // Mana amounts come from config/stormforged-common.toml. BASE_MAX is only the client-side display default.
    public static final float BASE_MAX = 100.0F;
    public static final float SWIFT_RECOVERY_MULT = 1.3F;
    public static final float FRUGAL_MULT = 0.85F;
    public static final float SURGE_RESTORE = 8.0F;
    // ----------------------------------

    public static final String KEY = "stormforged_mana";

    private ManaHelper() {}

    public static float getMax(Player player) {
        float max = StormforgedConfig.MAX_MANA.get().floatValue();
        if (SetBonus.hasFullSet(player)) {
            max += StormforgedConfig.SET_BONUS_MANA.get().floatValue();
        }
        if (PerkHelper.has(player, Perk.ARCANE_RESERVOIR)) {
            max += StormforgedConfig.RESERVOIR_BONUS_MANA.get().floatValue();
        }
        return max;
    }

    public static float getMana(Player player) {
        if (!player.getPersistentData().contains(KEY)) {
            return getMax(player); // new players start full
        }
        return Math.min(player.getPersistentData().getFloat(KEY), getMax(player));
    }

    public static void setMana(Player player, float value) {
        player.getPersistentData().putFloat(KEY, Mth.clamp(value, 0.0F, getMax(player)));
    }

    public static int effectiveCost(boolean frugal, int base) {
        return frugal ? Math.max(1, Math.round(base * FRUGAL_MULT)) : base;
    }

    public static boolean hasMana(Player player, float cost) {
        return player.getAbilities().instabuild || getMana(player) >= cost;
    }

    public static void consume(ServerPlayer player, float cost) {
        if (player.getAbilities().instabuild) {
            return;
        }
        setMana(player, getMana(player) - cost);
        sync(player);
    }

    public static void restore(ServerPlayer player, float amount) {
        setMana(player, getMana(player) + amount);
        sync(player);
    }

    /** Called once per server tick for every player. */
    public static void tick(ServerPlayer player) {
        float max = getMax(player);
        float current = getMana(player);
        if (current < max) {
            float regen = StormforgedConfig.REGEN_PER_SECOND.get().floatValue() / 20.0F;
            if (SetBonus.hasFullSet(player)) {
                regen *= 2.0F;
            }
            if (PerkHelper.has(player, Perk.SWIFT_RECOVERY)) {
                regen *= SWIFT_RECOVERY_MULT;
            }
            setMana(player, current + regen);
        }
        if (player.tickCount % 5 == 0) {
            sync(player);
        }
    }

    public static void sync(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ManaSyncPacket(getMana(player), getMax(player)));
    }
}
