package com.stormforged.registry;

import com.stormforged.Stormforged;
import com.stormforged.item.AltarBlockItem;
import com.stormforged.item.EmberStaffItem;
import com.stormforged.item.InfernoStaffItem;
import com.stormforged.item.ModTiers;
import com.stormforged.item.StormStaffItem;
import com.stormforged.item.StormbrandBladeItem;
import com.stormforged.item.StormsteelArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Stormforged.MODID);

    // Materials
    public static final RegistryObject<Item> RAW_STORMSTEEL = ITEMS.register("raw_stormsteel",
            () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> STORMSTEEL_INGOT = ITEMS.register("stormsteel_ingot",
            () -> new Item(new Item.Properties().fireResistant().rarity(Rarity.UNCOMMON)));

    // Block items
    public static final RegistryObject<Item> STORMSTEEL_ORE = ITEMS.register("stormsteel_ore",
            () -> new BlockItem(ModBlocks.STORMSTEEL_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> STORMSTEEL_BLOCK = ITEMS.register("stormsteel_block",
            () -> new BlockItem(ModBlocks.STORMSTEEL_BLOCK.get(), new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> STORMHEART_ALTAR = ITEMS.register("stormheart_altar",
            () -> new AltarBlockItem(ModBlocks.STORMHEART_ALTAR.get(),
                    new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    // Staffs (rarity colours their names in the tooltip)
    public static final RegistryObject<Item> EMBER_STAFF = ITEMS.register("ember_staff",
            () -> new EmberStaffItem(new Item.Properties().stacksTo(1).durability(320).fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> STORM_STAFF = ITEMS.register("storm_staff",
            () -> new StormStaffItem(new Item.Properties().stacksTo(1).durability(220).fireResistant().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> INFERNO_STAFF = ITEMS.register("inferno_staff",
            () -> new InfernoStaffItem(new Item.Properties().stacksTo(1).durability(180).fireResistant().rarity(Rarity.EPIC)));

    // Weapon and tools
    public static final RegistryObject<Item> STORMBRAND_BLADE = ITEMS.register("stormbrand_blade",
            () -> new StormbrandBladeItem(new Item.Properties().fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> STORMSTEEL_PICKAXE = ITEMS.register("stormsteel_pickaxe",
            () -> new PickaxeItem(ModTiers.STORMSTEEL, 1, -2.8F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> STORMSTEEL_AXE = ITEMS.register("stormsteel_axe",
            () -> new AxeItem(ModTiers.STORMSTEEL, 5.0F, -3.0F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> STORMSTEEL_SHOVEL = ITEMS.register("stormsteel_shovel",
            () -> new ShovelItem(ModTiers.STORMSTEEL, 1.5F, -3.0F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> STORMSTEEL_HOE = ITEMS.register("stormsteel_hoe",
            () -> new HoeItem(ModTiers.STORMSTEEL, -3, 0.0F, new Item.Properties().fireResistant()));

    // Armor
    public static final RegistryObject<Item> STORMSTEEL_HELMET = ITEMS.register("stormsteel_helmet",
            () -> new StormsteelArmorItem(ArmorItem.Type.HELMET, new Item.Properties().fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> STORMSTEEL_CHESTPLATE = ITEMS.register("stormsteel_chestplate",
            () -> new StormsteelArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> STORMSTEEL_LEGGINGS = ITEMS.register("stormsteel_leggings",
            () -> new StormsteelArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> STORMSTEEL_BOOTS = ITEMS.register("stormsteel_boots",
            () -> new StormsteelArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().fireResistant().rarity(Rarity.RARE)));

    // Spawn egg
    public static final RegistryObject<Item> STORM_WISP_SPAWN_EGG = ITEMS.register("storm_wisp_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.STORM_WISP, 0x1B2B4F, 0xFFE44D, new Item.Properties()));
}
