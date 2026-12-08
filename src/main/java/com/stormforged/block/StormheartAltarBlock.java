package com.stormforged.block;

import com.stormforged.registry.ModSounds;
import com.stormforged.mana.ManaHelper;
import com.stormforged.network.ModNetwork;
import com.stormforged.network.OpenPerkScreenPacket;
import com.stormforged.perk.PerkEvents;
import com.stormforged.perk.PerkHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.PacketDistributor;

/**
 * Right-click to open the perk tree. Sneak + right-click to fully recharge your mana.
 * Constantly orbited by sparks and rising motes.
 */
public class StormheartAltarBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 12.0D, 15.0D);

    public StormheartAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ServerPlayer serverPlayer = (ServerPlayer) player;
        ServerLevel server = (ServerLevel) level;
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.0D;
        double cz = pos.getZ() + 0.5D;

        if (player.isShiftKeyDown()) {
            float max = ManaHelper.getMax(serverPlayer);
            if (ManaHelper.getMana(serverPlayer) >= max - 0.5F) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.stormforged.altar_full").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            ManaHelper.setMana(serverPlayer, max);
            ManaHelper.sync(serverPlayer);
            for (int i = 0; i < 64; i++) {
                double a = i * 0.4D;
                double h = i * 0.03D;
                server.sendParticles(i % 2 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.END_ROD,
                        cx + Math.cos(a) * 0.9D, cy + h, cz + Math.sin(a) * 0.9D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            server.sendParticles(ParticleTypes.ENCHANT, serverPlayer.getX(), serverPlayer.getY() + 1.0D,
                    serverPlayer.getZ(), 40, 0.4D, 0.8D, 0.4D, 0.6D);
            server.playSound(null, pos, ModSounds.ALTAR_RECHARGE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            server.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.3F, 2.0F);
            serverPlayer.displayClientMessage(
                    Component.translatable("message.stormforged.altar_recharge").withStyle(ChatFormatting.AQUA), true);
        } else {
            PerkHelper.sync(serverPlayer, PerkEvents.NONE, -1);
            ManaHelper.sync(serverPlayer);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer), new OpenPerkScreenPacket());
            server.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.2D, cz, 18, 0.25D, 0.3D, 0.25D, 0.05D);
            server.playSound(null, pos, ModSounds.ALTAR_OPEN.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double cx = pos.getX() + 0.5D;
        double cz = pos.getZ() + 0.5D;
        double time = level.getGameTime() * 0.12D;
        for (int k = 0; k < 2; k++) {
            double a = time + k * Math.PI;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, cx + Math.cos(a) * 0.62D, pos.getY() + 1.0D + Math.sin(time * 1.7D + k) * 0.12D,
                    cz + Math.sin(a) * 0.62D, 0.0D, 0.0D, 0.0D);
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.END_ROD, cx + (random.nextDouble() - 0.5D) * 0.5D, pos.getY() + 0.95D,
                    cz + (random.nextDouble() - 0.5D) * 0.5D, 0.0D, 0.03D + random.nextDouble() * 0.02D, 0.0D);
        }
        if (random.nextInt(14) == 0) {
            level.addParticle(ParticleTypes.FLAME, cx + (random.nextDouble() - 0.5D) * 0.7D, pos.getY() + 0.9D,
                    cz + (random.nextDouble() - 0.5D) * 0.7D, 0.0D, 0.01D, 0.0D);
        }
    }
}
