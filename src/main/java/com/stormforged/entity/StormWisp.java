package com.stormforged.entity;

import net.minecraft.sounds.SoundEvent;
import com.stormforged.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.Level;

/**
 * A storm-charged blaze: flies and throws fireballs like its cousin, but crackles with static, shrugs off lightning
 * and zaps anything it's hunting every few seconds.
 */
public class StormWisp extends Blaze {
    public StormWisp(EntityType<? extends StormWisp> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createWispAttributes() {
        return Blaze.createAttributes()
                .add(Attributes.MAX_HEALTH, 26.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.LIGHTNING_BOLT)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.WISP_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.WISP_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.WISP_DEATH.get();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(2) == 0) {
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                    this.getRandomX(0.6D), this.getRandomY(), this.getRandomZ(0.6D), 0.0D, 0.02D, 0.0D);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = this.getTarget();
        if (target != null && this.tickCount % 80 == 0 && this.distanceToSqr(target) < 100.0D
                && this.hasLineOfSight(target) && this.level() instanceof ServerLevel server) {
            target.hurt(this.damageSources().lightningBolt(), 3.0F);
            double dx = target.getX() - this.getX();
            double dy = target.getY(0.5D) - this.getY(0.5D);
            double dz = target.getZ() - this.getZ();
            for (int i = 0; i <= 10; i++) {
                double f = i / 10.0D;
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX() + dx * f, this.getY(0.5D) + dy * f,
                        this.getZ() + dz * f, 1, 0.08D, 0.08D, 0.08D, 0.0D);
            }
            server.playSound(null, this.blockPosition(), ModSounds.WISP_ZAP.get(),
                    SoundSource.HOSTILE, 0.8F, 1.0F);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.5D), this.getZ(),
                    40, 0.5D, 0.7D, 0.5D, 0.2D);
            server.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(0.5D), this.getZ(),
                    16, 0.4D, 0.6D, 0.4D, 0.1D);
        }
        super.die(source);
    }
}
