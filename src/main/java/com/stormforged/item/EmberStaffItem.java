package com.stormforged.item;

import com.stormforged.registry.ModSounds;
import com.stormforged.perk.Perk;
import com.stormforged.perk.PerkHelper;
import com.stormforged.entity.EmberBolt;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Fires a fast fireball. Cheap and spammable. With Twin Flame it fires two. */
public class EmberStaffItem extends StaffItem {
    public EmberStaffItem(Properties properties) {
        super(properties, 15, 12);
    }

    @Override
    protected boolean cast(ServerLevel level, ServerPlayer player) {
        float[] angles = PerkHelper.has(player, Perk.TWIN_FLAME) ? new float[]{-4.0F, 4.0F} : new float[]{0.0F};
        Vec3 look = player.getLookAngle();

        for (float angle : angles) {
            Vec3 dir = look.yRot((float) Math.toRadians(angle));
            Vec3 start = player.getEyePosition().add(dir.scale(1.0D));
            EmberBolt fireball = new EmberBolt(level, player, dir.x, dir.y, dir.z);
            fireball.setPos(start.x, start.y - 0.1D, start.z);
            fireball.setDeltaMovement(dir.scale(1.5D));
            level.addFreshEntity(fireball);
            level.sendParticles(ParticleTypes.FLAME, start.x, start.y, start.z, 10, 0.08D, 0.08D, 0.08D, 0.06D);
            level.sendParticles(ParticleTypes.SMOKE, start.x, start.y, start.z, 4, 0.05D, 0.05D, 0.05D, 0.02D);
        }

        level.playSound(null, player.blockPosition(), ModSounds.EMBER_CAST.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }
}
