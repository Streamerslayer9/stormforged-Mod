package com.stormforged.item;

import net.minecraft.sounds.SoundSource;
import com.stormforged.registry.ModSounds;
import com.stormforged.perk.Perk;
import com.stormforged.perk.PerkHelper;
import com.stormforged.perk.Targets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** Calls a real lightning bolt down on whatever you're looking at. */
public class StormStaffItem extends StaffItem {
    private static final double RANGE = 36.0D;
    private static final double MIN_DISTANCE = 4.0D;
    private static final double TEMPEST_RADIUS = 8.0D;
    private static final double TEMPEST_MIN_PLAYER_DISTANCE = 5.0D;
    private static final int TEMPEST_EXTRA_BOLTS = 2;

    public StormStaffItem(Properties properties) {
        super(properties, 35, 50);
    }

    @Override
    protected int cooldownFor(ServerPlayer player) {
        int base = super.cooldownFor(player);
        return PerkHelper.has(player, Perk.THUNDER_CADENCE) ? Math.round(base * 0.6F) : base;
    }

    @Override
    protected boolean cast(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(RANGE));

        BlockHitResult blockHit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean hitBlock = blockHit.getType() != HitResult.Type.MISS;
        double blockDistSqr = hitBlock ? eye.distanceToSqr(blockHit.getLocation()) : RANGE * RANGE;

        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(RANGE)).inflate(1.0D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, eye, end, searchBox,
                e -> !e.isSpectator() && e.isPickable() && e != player, blockDistSqr);

        Vec3 strike;
        if (entityHit != null) {
            strike = entityHit.getEntity().position();
        } else if (hitBlock) {
            strike = blockHit.getLocation();
        } else {
            player.displayClientMessage(
                    Component.translatable("message.stormforged.no_target").withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        if (eye.distanceToSqr(strike) < MIN_DISTANCE * MIN_DISTANCE) {
            player.displayClientMessage(
                    Component.translatable("message.stormforged.too_close").withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        telegraph(level, player, strike);
        if (!strikeAt(level, player, strike)) {
            return false;
        }

        if (PerkHelper.has(player, Perk.TEMPEST_CALL)) {
            final Vec3 center = strike;
            List<LivingEntity> extras = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(BlockPos.containing(center)).inflate(TEMPEST_RADIUS),
                    e -> Targets.isEnemy(e, player)
                            && e.position().distanceToSqr(center) > 2.25D
                            && e.distanceToSqr(player) >= TEMPEST_MIN_PLAYER_DISTANCE * TEMPEST_MIN_PLAYER_DISTANCE);
            extras.sort(Comparator.comparingDouble(e -> e.position().distanceToSqr(center)));
            for (int i = 0; i < Math.min(TEMPEST_EXTRA_BOLTS, extras.size()); i++) {
                strikeAt(level, player, extras.get(i).position());
            }
        }
        return true;
    }

    /** A crackling beam from the staff to the target, a ring of sparks and a rising column of light. */
    private static void telegraph(ServerLevel level, ServerPlayer player, Vec3 target) {
        level.playSound(null, player.blockPosition(), ModSounds.STORM_CAST.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        Vec3 from = player.getEyePosition().add(player.getLookAngle().scale(0.8D)).add(0.0D, -0.2D, 0.0D);
        Vec3 delta = target.subtract(from);
        int steps = Math.max(1, Math.min(60, (int) (delta.length() * 1.5D)));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(delta.scale(i / (double) steps));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.06D, 0.06D, 0.06D, 0.0D);
        }
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI * 2.0D / 28.0D;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    target.x + Math.cos(a) * 1.8D, target.y + 0.15D, target.z + Math.sin(a) * 1.8D,
                    1, 0.0D, 0.1D, 0.0D, 0.02D);
        }
        level.sendParticles(ParticleTypes.END_ROD, target.x, target.y + 1.0D, target.z, 14, 0.2D, 1.0D, 0.2D, 0.02D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, from.x, from.y, from.z, 12, 0.15D, 0.15D, 0.15D, 0.08D);
    }

    private static boolean strikeAt(ServerLevel level, ServerPlayer player, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) {
            return false;
        }
        bolt.moveTo(Vec3.atBottomCenterOf(BlockPos.containing(pos)));
        bolt.setCause(player);
        level.addFreshEntity(bolt);
        return true;
    }
}
