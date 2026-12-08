package com.stormforged.event;

import com.stormforged.registry.ModSounds;
import com.stormforged.Stormforged;
import com.stormforged.mana.ManaHelper;
import com.stormforged.mana.SetBonus;
import com.stormforged.perk.Perk;
import com.stormforged.perk.PerkEvents;
import com.stormforged.perk.PerkHelper;
import com.stormforged.perk.Targets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = Stormforged.MODID)
public class ModEvents {
    /** Players who currently wear the full set (so we can play the awaken / fizzle effects on change). */
    private static final Set<UUID> SET_ACTIVE = ConcurrentHashMap.newKeySet();

    private static final float ARC_CHANCE = 0.20F;
    private static final float ARC_DAMAGE = 4.0F;
    private static final int ARC_MAX_TARGETS = 3;

    private static final long PHOENIX_COOLDOWN_TICKS = 6000L; // 5 minutes
    private static final double PHOENIX_RADIUS = 6.0D;
    private static final float PHOENIX_DAMAGE = 10.0F;

    private static final int AURA_INTERVAL_TICKS = 30;
    private static final double AURA_RADIUS = 4.0D;
    private static final float AURA_DAMAGE = 3.0F;
    private static final int AURA_MAX_TARGETS = 3;

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }

        ManaHelper.tick(player);

        boolean fullSet = SetBonus.hasFullSet(player);
        boolean wasActive = SET_ACTIVE.contains(player.getUUID());
        if (fullSet && !wasActive) {
            SET_ACTIVE.add(player.getUUID());
            setAwakened(player);
        } else if (!fullSet && wasActive) {
            SET_ACTIVE.remove(player.getUUID());
            setFizzled(player);
        }
        if (fullSet && player.tickCount % 6 == 0 && !player.isSpectator()) {
            ambientAura(player);
        }

        if (SetBonus.hasFullSet(player)) {
            MobEffectInstance current = player.getEffect(MobEffects.FIRE_RESISTANCE);
            if (current == null || current.getDuration() < 40) {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, true, false, true));
            }
        }

        if (player.tickCount % 20 == 0) {
            PerkHelper.updateAttributes(player);
        }
        if (player.tickCount % AURA_INTERVAL_TICKS == 0 && PerkHelper.has(player, Perk.STORM_AURA)) {
            stormAura(player);
        }
    }

    private static void stormAura(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(AURA_RADIUS),
                e -> Targets.isEnemy(e, player) && e.distanceToSqr(player) <= AURA_RADIUS * AURA_RADIUS);
        if (nearby.isEmpty()) {
            return;
        }
        nearby.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));

        Vec3 from = player.position().add(0, player.getBbHeight() * 0.6D, 0);
        for (int i = 0; i < Math.min(AURA_MAX_TARGETS, nearby.size()); i++) {
            LivingEntity target = nearby.get(i);
            target.hurt(level.damageSources().lightningBolt(), AURA_DAMAGE);
            Vec3 to = target.position().add(0, target.getBbHeight() / 2.0D, 0);
            for (int k = 0; k <= 10; k++) {
                Vec3 p = from.lerp(to, k / 10.0D);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.08D, 0.08D, 0.08D, 0.0D);
            }
        }
        level.playSound(null, player.blockPosition(), ModSounds.STORM_ZAP.get(),
                SoundSource.PLAYERS, 0.5F, 1.0F);
    }

    private static void setAwakened(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        for (int i = 0; i < 60; i++) {
            double a = i * 0.45D;
            double h = i * 0.035D;
            double rad = 1.1D - h * 0.15D;
            ParticleOptions p = i % 2 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME;
            level.sendParticles(p, x + Math.cos(a) * rad, y + h, z + Math.sin(a) * rad, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.sendParticles(ParticleTypes.END_ROD, x, y + 1.0D, z, 24, 0.3D, 0.6D, 0.3D, 0.12D);
        level.playSound(null, player.blockPosition(), ModSounds.SET_AWAKEN.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6F, 1.5F);
        player.displayClientMessage(
                Component.translatable("message.stormforged.set_awakened").withStyle(ChatFormatting.GOLD), true);
    }

    private static void setFizzled(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.0D, player.getZ(),
                16, 0.3D, 0.6D, 0.3D, 0.02D);
        level.playSound(null, player.blockPosition(), ModSounds.SET_FIZZLE.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    /** Crackles and embers that cling to anyone wearing the full set. */
    private static void ambientAura(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        RandomSource r = player.getRandom();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                player.getX() + (r.nextDouble() - 0.5D) * 0.9D,
                player.getY() + r.nextDouble() * player.getBbHeight(),
                player.getZ() + (r.nextDouble() - 0.5D) * 0.9D,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        if (r.nextInt(3) == 0) {
            level.sendParticles(ParticleTypes.FLAME,
                    player.getX() + (r.nextDouble() - 0.5D) * 0.6D, player.getY() + 0.1D,
                    player.getZ() + (r.nextDouble() - 0.5D) * 0.6D,
                    1, 0.0D, 0.02D, 0.0D, 0.01D);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SET_ACTIVE.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ player lifecycle

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PerkHelper.updateAttributes(player);
            PerkHelper.sync(player, PerkEvents.NONE, -1);
            ManaHelper.sync(player);
        }
    }

    /** Carry mana, perks and the Phoenix timer across death and dimension changes. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag from = event.getOriginal().getPersistentData();
        CompoundTag to = event.getEntity().getPersistentData();
        for (String key : new String[]{ManaHelper.KEY, PerkHelper.KEY, PerkHelper.PHOENIX_KEY}) {
            if (from.contains(key)) {
                to.put(key, from.get(key).copy());
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PerkHelper.updateAttributes(player);
            ManaHelper.setMana(player, ManaHelper.getMax(player));
            ManaHelper.sync(player);
            PerkHelper.sync(player, PerkEvents.NONE, -1);
        }
    }

    // ------------------------------------------------------------------ combat

    /** Full set = immune to lightning. */
    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getSource().is(DamageTypes.LIGHTNING_BOLT)
                && SetBonus.hasFullSet(player)) {
            event.setCanceled(true);
        }
    }

    /** Kindled Strikes perk and the armor set's Static Arc. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getDirectEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim == player) {
            return;
        }

        if (PerkHelper.has(player, Perk.KINDLED_STRIKES)) {
            victim.setSecondsOnFire(3);
        }

        if (!SetBonus.hasFullSet(player)
                || !(victim.level() instanceof ServerLevel level)
                || player.getRandom().nextFloat() >= ARC_CHANCE) {
            return;
        }

        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                victim.getBoundingBox().inflate(4.0D),
                e -> e != victim && Targets.isEnemy(e, player));
        if (nearby.isEmpty()) {
            return;
        }

        int arcs = 0;
        for (LivingEntity target : nearby) {
            if (arcs++ >= ARC_MAX_TARGETS) {
                break;
            }
            target.hurt(level.damageSources().lightningBolt(), ARC_DAMAGE);

            Vec3 from = victim.position().add(0, victim.getBbHeight() / 2.0D, 0);
            Vec3 to = target.position().add(0, target.getBbHeight() / 2.0D, 0);
            for (int i = 0; i <= 8; i++) {
                Vec3 p = from.lerp(to, i / 8.0D);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
        }
        level.playSound(null, victim.blockPosition(), ModSounds.STORM_ZAP.get(),
                SoundSource.PLAYERS, 0.7F, 1.1F);
    }

    /** Phoenix Heart (cheat death) and Mana Surge (restore mana on kill). */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();

        if (dead instanceof ServerPlayer player && tryPhoenix(player, event.getSource())) {
            event.setCanceled(true);
            return;
        }

        if (event.getSource().getEntity() instanceof ServerPlayer killer
                && killer != dead
                && PerkHelper.has(killer, Perk.MANA_SURGE)) {
            ManaHelper.restore(killer, ManaHelper.SURGE_RESTORE);
            killer.serverLevel().sendParticles(ParticleTypes.ENCHANT,
                    killer.getX(), killer.getY() + 1.0D, killer.getZ(), 14, 0.4D, 0.5D, 0.4D, 0.4D);
        }
    }

    private static boolean tryPhoenix(ServerPlayer player, DamageSource source) {
        if (!PerkHelper.has(player, Perk.PHOENIX_HEART) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (now < player.getPersistentData().getLong(PerkHelper.PHOENIX_KEY)) {
            return false;
        }
        player.getPersistentData().putLong(PerkHelper.PHOENIX_KEY, now + PHOENIX_COOLDOWN_TICKS);

        player.setHealth(10.0F);
        player.removeAllEffects();
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3));

        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(PHOENIX_RADIUS),
                e -> Targets.isEnemy(e, player) && e.distanceToSqr(player) <= PHOENIX_RADIUS * PHOENIX_RADIUS);
        for (LivingEntity victim : victims) {
            victim.hurt(level.damageSources().playerAttack(player), PHOENIX_DAMAGE);
            victim.setSecondsOnFire(8);
            Vec3 away = victim.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            victim.push(away.x * 1.6D, 0.6D, away.z * 1.6D);
            victim.hurtMarked = true;
        }

        for (int r = 1; r <= (int) PHOENIX_RADIUS; r++) {
            int points = 14 + r * 8;
            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0D) * i / points;
                level.sendParticles(ParticleTypes.FLAME,
                        player.getX() + Math.cos(angle) * r, player.getY() + 0.2D, player.getZ() + Math.sin(angle) * r,
                        1, 0.0D, 0.15D, 0.0D, 0.05D);
            }
        }
        level.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.0D, player.getZ(),
                40, 0.8D, 0.8D, 0.8D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 1.0D, player.getZ(),
                3, 0.6D, 0.4D, 0.6D, 0.0D);
        level.playSound(null, player.blockPosition(), ModSounds.PHOENIX_RISE.get(), SoundSource.PLAYERS, 1.2F, 1.0F);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8F, 0.9F);

        player.displayClientMessage(
                Component.translatable("message.stormforged.phoenix").withStyle(ChatFormatting.GOLD), true);
        return true;
    }
}
