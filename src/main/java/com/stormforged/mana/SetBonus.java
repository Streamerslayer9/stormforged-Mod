package com.stormforged.mana;

import com.stormforged.item.StormsteelArmorItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class SetBonus {
    private SetBonus() {}

    public static boolean hasFullSet(LivingEntity entity) {
        int pieces = 0;
        for (ItemStack stack : entity.getArmorSlots()) {
            if (stack.getItem() instanceof StormsteelArmorItem) {
                pieces++;
            }
        }
        return pieces == 4;
    }
}
