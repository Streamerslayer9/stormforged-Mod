package com.stormforged.registry;

import com.stormforged.Stormforged;
import com.stormforged.block.StormheartAltarBlock;
import com.stormforged.block.StormsteelBlock;
import com.stormforged.block.StormsteelOreBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Stormforged.MODID);

    public static final RegistryObject<Block> STORMSTEEL_ORE = BLOCKS.register("stormsteel_ore",
            () -> new StormsteelOreBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(3.5F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)
                    .lightLevel(state -> 4)));

    public static final RegistryObject<Block> STORMSTEEL_BLOCK = BLOCKS.register("stormsteel_block",
            () -> new StormsteelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(5.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 6)));

    public static final RegistryObject<Block> STORMHEART_ALTAR = BLOCKS.register("stormheart_altar",
            () -> new StormheartAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(4.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .lightLevel(state -> 11)));
}
