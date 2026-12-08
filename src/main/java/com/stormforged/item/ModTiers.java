package com.stormforged.item;

import com.stormforged.registry.ModItems;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;

public class ModTiers {
    public static final ForgeTier STORMSTEEL = new ForgeTier(
            3,        // mining level (diamond)
            1800,     // durability
            8.0F,     // mining speed
            3.0F,     // attack damage bonus
            18,       // enchantability
            BlockTags.NEEDS_DIAMOND_TOOL,
            () -> Ingredient.of(ModItems.STORMSTEEL_INGOT.get()));
}
