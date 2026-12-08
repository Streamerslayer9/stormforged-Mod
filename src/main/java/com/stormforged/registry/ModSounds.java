package com.stormforged.registry;

import com.stormforged.Stormforged;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Custom sounds. Files live in assets/stormforged/sounds and are mapped in sounds.json. */
public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Stormforged.MODID);

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(Stormforged.MODID, name)));
    }

    public static final RegistryObject<SoundEvent> EMBER_CAST = reg("ember_cast");
    public static final RegistryObject<SoundEvent> EMBER_IMPACT = reg("ember_impact");
    public static final RegistryObject<SoundEvent> STORM_CAST = reg("storm_cast");
    public static final RegistryObject<SoundEvent> STORM_ZAP = reg("storm_zap");
    public static final RegistryObject<SoundEvent> INFERNO_CAST = reg("inferno_cast");
    public static final RegistryObject<SoundEvent> MANA_FAIL = reg("mana_fail");
    public static final RegistryObject<SoundEvent> PERK_HOVER = reg("perk_hover");
    public static final RegistryObject<SoundEvent> PERK_CHARGE = reg("perk_charge");
    public static final RegistryObject<SoundEvent> PERK_UNLOCK = reg("perk_unlock");
    public static final RegistryObject<SoundEvent> PERK_MASTERY = reg("perk_mastery");
    public static final RegistryObject<SoundEvent> PERK_DENY = reg("perk_deny");
    public static final RegistryObject<SoundEvent> PERK_RESET = reg("perk_reset");
    public static final RegistryObject<SoundEvent> ALTAR_OPEN = reg("altar_open");
    public static final RegistryObject<SoundEvent> ALTAR_RECHARGE = reg("altar_recharge");
    public static final RegistryObject<SoundEvent> SET_AWAKEN = reg("set_awaken");
    public static final RegistryObject<SoundEvent> SET_FIZZLE = reg("set_fizzle");
    public static final RegistryObject<SoundEvent> PHOENIX_RISE = reg("phoenix_rise");
    public static final RegistryObject<SoundEvent> WISP_AMBIENT = reg("wisp_ambient");
    public static final RegistryObject<SoundEvent> WISP_HURT = reg("wisp_hurt");
    public static final RegistryObject<SoundEvent> WISP_DEATH = reg("wisp_death");
    public static final RegistryObject<SoundEvent> WISP_ZAP = reg("wisp_zap");
}
