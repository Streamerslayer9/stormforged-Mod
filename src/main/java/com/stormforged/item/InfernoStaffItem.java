package com.stormforged.item;

import com.stormforged.registry.ModSounds;
import com.stormforged.perk.Perk;
import com.stormforged.perk.PerkHelper;
import com.stormforged.perk.Targets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Fiery shockwave: damages, ignites and knocks back everything around the caster. */
public class InfernoStaffItem extends StaffItem {
    private static final double BASE_RADIUS = 6.0D;
    private static final float BASE_DAMAGE = 8.0F;

    public InfernoStaffItem(Properties properties) {
        super(properties, 50, 100);
    }

    @Override
    protected boolean cast(ServerLevel level, ServerPlayer player) {
        boolean mastery = PerkHelper.has(player, Perk.INFERNO_MASTERY);
        double radius = BASE_RADIUS + (mastery ? 2.0D : 0.0D);
        float damage = BASE_DAMAGE + (mastery ? 4.0F : 0.0F);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius, 2.0D, radius),
                e -> Targets.isEnemy(e, player) && e.distanceToSqr(player) <= radius * radius);

        for (LivingEntity target : targets) {
            target.hurt(level.damageSources().playerAttack(player), damage);
            target.setSecondsOnFire(6);
            Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            target.push(away.x * 0.9D, 0.4D, away.z * 0.9D);
            target.hurtMarked = true;
        }

        // Expanding ring of flames
        for (int r = 1; r <= (int) radius; r++) {
            int points = 12 + r * 6;
            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0D) * i / points;
                level.sendParticles(ParticleTypes.FLAME,
                        player.getX() + Math.cos(angle) * r, player.getY() + 0.2D, player.getZ() + Math.sin(angle) * r,
                        1, 0.0D, 0.05D, 0.0D, 0.02D);
            }
        }
        for (int i = 0; i < 40; i++) {
            double a = i * 0.5D;
            level.sendParticles(ParticleTypes.FLAME,
                    player.getX() + Math.cos(a) * 1.2D, player.getY() + i * 0.05D, player.getZ() + Math.sin(a) * 1.2D,
                    1, 0.0D, 0.05D, 0.0D, 0.02D);
        }
        level.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.0D, player.getZ(),
                20, radius * 0.3D, 0.4D, radius * 0.3D, 0.0D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 0.5D, player.getZ(),
                20, radius * 0.25D, 0.3D, radius * 0.25D, 0.02D);
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.5D, player.getZ(),
                4, radius * 0.3D, 0.2D, radius * 0.3D, 0.0D);
        level.playSound(null, player.blockPosition(), ModSounds.INFERNO_CAST.get(), SoundSource.PLAYERS, 1.4F, 1.0F);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.4F);
        return true;
    }
}
