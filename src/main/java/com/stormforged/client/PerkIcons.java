package com.stormforged.client;

import com.stormforged.perk.Perk;
import com.stormforged.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.EnumMap;

/** Which vanilla item represents each perk in the tree. */
final class PerkIcons {
    private static final EnumMap<Perk, ItemStack> CACHE = new EnumMap<>(Perk.class);
    private static ItemStack root;

    private PerkIcons() {}

    static ItemStack get(Perk perk) {
        return CACHE.computeIfAbsent(perk, p -> new ItemStack(item(p)));
    }

    static ItemStack root() {
        if (root == null) {
            root = new ItemStack(ModItems.STORMSTEEL_INGOT.get());
        }
        return root;
    }

    private static Item item(Perk perk) {
        return switch (perk) {
            case ARCANE_RESERVOIR -> Items.AMETHYST_SHARD;
            case SWIFT_RECOVERY -> Items.LAPIS_LAZULI;
            case FRUGAL_CASTING -> Items.GOLD_NUGGET;
            case MANA_SURGE -> Items.EXPERIENCE_BOTTLE;
            case KINDLED_STRIKES -> Items.BLAZE_POWDER;
            case TWIN_FLAME -> Items.FIRE_CHARGE;
            case INFERNO_MASTERY -> Items.MAGMA_CREAM;
            case PHOENIX_HEART -> Items.TOTEM_OF_UNDYING;
            case STATIC_STEP -> Items.FEATHER;
            case THUNDER_CADENCE -> Items.CLOCK;
            case TEMPEST_CALL -> Items.LIGHTNING_ROD;
            case STORM_AURA -> Items.COPPER_INGOT;
        };
    }
}
