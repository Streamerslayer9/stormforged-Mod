package com.stormforged.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Storage block that gives off a faint static shimmer across its top. */
public class StormsteelBlock extends Block {
    public StormsteelBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(20) != 0 || level.getBlockState(pos.above()).isSolidRender(level, pos.above())) {
            return;
        }
        level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                pos.getX() + random.nextDouble(), pos.getY() + 1.05D, pos.getZ() + random.nextDouble(),
                0.0D, 0.02D, 0.0D);
    }
}
