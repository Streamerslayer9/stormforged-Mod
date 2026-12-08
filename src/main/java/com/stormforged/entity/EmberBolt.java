package com.stormforged.entity;

import com.stormforged.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * A vanilla small fireball that leaves a trail of flame and smoke and detonates in a little burst.
 * It keeps the vanilla entity type, so no client-side renderer is needed.
 */
public class EmberBolt extends SmallFireball {
    public EmberBolt(Level level, LivingEntity shooter, double dx, double dy, double dz) {
        super(level, shooter, dx, dy, dz);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel server && this.isAlive()) {
            server.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 2, 0.05D, 0.05D, 0.05D, 0.01D);
            server.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 1, 0.04D, 0.04D, 0.04D, 0.0D);
            if (this.tickCount % 4 == 0) {
                server.sendParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 28, 0.25D, 0.25D, 0.25D, 0.09D);
            server.sendParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 6, 0.2D, 0.2D, 0.2D, 0.0D);
            server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            server.playSound(null, blockPosition(), ModSounds.EMBER_IMPACT.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        super.onHit(result);
    }
}
