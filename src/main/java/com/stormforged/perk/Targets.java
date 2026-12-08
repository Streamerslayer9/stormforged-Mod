package com.stormforged.perk;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/** Shared "is this something my area spells should hurt" check. */
public final class Targets {
    private Targets() {}

    public static boolean isEnemy(LivingEntity target, Player owner) {
        return target != owner
                && target.isAlive()
                && !(target instanceof Player)
                && !(target instanceof ArmorStand)
                && !(target instanceof TamableAnimal pet && pet.isOwnedBy(owner));
    }
}
