package com.stormforged.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Ore that crackles with little sparks on its exposed faces. */
public class StormsteelOreBlock extends DropExperienceBlock {
    public StormsteelOreBlock(Properties properties) {
        super(properties, UniformInt.of(2, 5));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(12) != 0) {
            return;
        }
        Direction face = Direction.getRandom(random);
        BlockPos neighbor = pos.relative(face);
        if (level.getBlockState(neighbor).isSolidRender(level, neighbor)) {
            return;
        }
        double x = pos.getX() + 0.5D + (face.getStepX() != 0 ? face.getStepX() * 0.55D : (random.nextDouble() - 0.5D) * 0.9D);
        double y = pos.getY() + 0.5D + (face.getStepY() != 0 ? face.getStepY() * 0.55D : (random.nextDouble() - 0.5D) * 0.9D);
        double z = pos.getZ() + 0.5D + (face.getStepZ() != 0 ? face.getStepZ() * 0.55D : (random.nextDouble() - 0.5D) * 0.9D);
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0.0D, 0.0D, 0.0D);
    }
}
