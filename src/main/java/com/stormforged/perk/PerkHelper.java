package com.stormforged.perk;

import com.stormforged.registry.ModSounds;
import com.stormforged.mana.ManaHelper;
import com.stormforged.network.ModNetwork;
import com.stormforged.network.PerkSyncPacket;
import com.stormforged.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/** Server-side perk logic: storage, unlocking, respec and passive attribute upkeep. */
public final class PerkHelper {
    public static final String KEY = "stormforged_perks";
    public static final String PHOENIX_KEY = "stormforged_phoenix_ready_at";

    private static final UUID SPEED_UUID = UUID.fromString("5b2f3a52-8d7c-4c0e-9f14-0d3c6a5e7b11");

    private PerkHelper() {}

    public static int getMask(Player player) {
        return player.getPersistentData().getInt(KEY);
    }

    public static void setMask(Player player, int mask) {
        player.getPersistentData().putInt(KEY, mask);
    }

    public static boolean has(Player player, Perk perk) {
        return (getMask(player) & perk.bit()) != 0;
    }

    public static int countIngots(Player player) {
        int total = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(ModItems.STORMSTEEL_INGOT.get())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void removeIngots(Player player, int amount) {
        int remaining = amount;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(ModItems.STORMSTEEL_INGOT.get())) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
        inv.setChanged();
    }

    public static void tryUnlock(ServerPlayer player, int perkId) {
        Perk perk = Perk.byId(perkId);
        if (perk == null) {
            return;
        }
        int mask = getMask(player);
        if ((mask & perk.bit()) != 0) {
            sync(player, PerkEvents.NONE, perkId);
            return;
        }
        Perk parent = perk.parent();
        if (parent != null && (mask & parent.bit()) == 0) {
            sync(player, PerkEvents.DENIED_LOCKED, perkId);
            return;
        }
        boolean creative = player.getAbilities().instabuild;
        if (!creative && countIngots(player) < perk.cost) {
            sync(player, PerkEvents.DENIED_COST, perkId);
            return;
        }
        if (!creative) {
            removeIngots(player, perk.cost);
        }
        setMask(player, mask | perk.bit());
        updateAttributes(player);
        ManaHelper.sync(player);
        sync(player, PerkEvents.UNLOCKED, perkId);
        playUnlockEffects(player, perk);
    }

    /** Wipes every perk and hands back all the ingots that were spent. */
    public static void reset(ServerPlayer player) {
        int mask = getMask(player);
        if (mask == 0) {
            return;
        }
        int refund = player.getAbilities().instabuild ? 0 : Perk.totalCost(mask);
        setMask(player, 0);
        updateAttributes(player);
        while (refund > 0) {
            int batch = Math.min(64, refund);
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.STORMSTEEL_INGOT.get(), batch));
            refund -= batch;
        }
        ManaHelper.setMana(player, ManaHelper.getMana(player)); // re-clamp to the new max
        ManaHelper.sync(player);
        sync(player, PerkEvents.RESET, -1);
    }

    public static void sync(ServerPlayer player, int event, int perkId) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PerkSyncPacket(getMask(player), event, perkId));
    }

    /** Keeps attribute-based perks (movement speed) in line with the unlocked set. */
    public static void updateAttributes(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        boolean wanted = has(player, Perk.STATIC_STEP);
        AttributeModifier existing = speed.getModifier(SPEED_UUID);
        if (wanted && existing == null) {
            speed.addPermanentModifier(new AttributeModifier(SPEED_UUID, "Stormforged Static Step",
                    0.10D, AttributeModifier.Operation.MULTIPLY_BASE));
        } else if (!wanted && existing != null) {
            speed.removeModifier(SPEED_UUID);
        }
    }

    /** World-side flair for everyone nearby: a rising helix of branch-coloured particles. */
    private static void playUnlockEffects(ServerPlayer player, Perk perk) {
        ServerLevel level = player.serverLevel();
        ParticleOptions type = switch (perk.branch) {
            case ARCANE -> ParticleTypes.SOUL_FIRE_FLAME;
            case EMBER -> ParticleTypes.FLAME;
            case STORM -> ParticleTypes.ELECTRIC_SPARK;
        };
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        for (int i = 0; i < 48; i++) {
            double angle = i * 0.5D;
            level.sendParticles(type, x + Math.cos(angle) * 0.9D, y + i * 0.045D, z + Math.sin(angle) * 0.9D,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.sendParticles(ParticleTypes.END_ROD, x, y + 1.0D, z, 30, 0.4D, 0.6D, 0.4D, 0.08D);
        level.playSound(player, x, y, z, ModSounds.PERK_UNLOCK.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
    }
}
