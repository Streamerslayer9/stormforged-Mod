package com.stormforged.item;

import com.stormforged.registry.ModSounds;
import com.stormforged.mana.ClientMana;
import com.stormforged.mana.ManaHelper;
import com.stormforged.perk.ClientPerks;
import com.stormforged.perk.Perk;
import com.stormforged.perk.PerkHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Base class for every spell-casting staff. Subclasses only implement {@link #cast}. */
public abstract class StaffItem extends Item {
    private final int manaCost;
    private final int cooldownTicks;

    protected StaffItem(Properties properties, int manaCost, int cooldownTicks) {
        super(properties);
        this.manaCost = manaCost;
        this.cooldownTicks = cooldownTicks;
    }

    public int getManaCost() {
        return manaCost;
    }

    /** Cooldown in ticks for this cast. Staffs can override to react to perks. */
    protected int cooldownFor(ServerPlayer player) {
        return cooldownTicks;
    }

    /** Runs on the server. Return true if the spell actually fired (mana, cooldown and durability are then spent). */
    protected abstract boolean cast(ServerLevel level, ServerPlayer player);

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (level.isClientSide) {
            int clientCost = ManaHelper.effectiveCost(ClientPerks.has(Perk.FRUGAL_CASTING), manaCost);
            boolean enough = player.getAbilities().instabuild || ClientMana.getMana() >= clientCost;
            if (enough) {
                ClientMana.signalCast();
            } else {
                ClientMana.signalFail();
            }
            return enough ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
        }

        ServerPlayer serverPlayer = (ServerPlayer) player;
        ServerLevel serverLevel = (ServerLevel) level;
        int cost = ManaHelper.effectiveCost(PerkHelper.has(serverPlayer, Perk.FRUGAL_CASTING), manaCost);

        if (!ManaHelper.hasMana(serverPlayer, cost)) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.stormforged.no_mana").withStyle(ChatFormatting.RED), true);
            serverLevel.playSound(null, serverPlayer.blockPosition(), ModSounds.MANA_FAIL.get(),
                    SoundSource.PLAYERS, 0.6F, 1.2F);
            return InteractionResultHolder.fail(stack);
        }

        if (!cast(serverLevel, serverPlayer)) {
            return InteractionResultHolder.fail(stack);
        }

        ManaHelper.consume(serverPlayer, cost);
        player.getCooldowns().addCooldown(this, cooldownFor(serverPlayer));
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true; // permanent enchant glint
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.stormforged.mana_cost", manaCost).withStyle(ChatFormatting.AQUA));
    }
}
