package com.stormforged.registry;

import com.stormforged.Stormforged;
import com.stormforged.entity.StormWisp;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Stormforged.MODID);

    public static final RegistryObject<EntityType<StormWisp>> STORM_WISP = ENTITY_TYPES.register("storm_wisp",
            () -> EntityType.Builder.of(StormWisp::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("storm_wisp"));
}
