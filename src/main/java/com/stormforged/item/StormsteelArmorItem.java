package com.stormforged.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class StormsteelArmorItem extends ArmorItem {
    public StormsteelArmorItem(Type type, Properties properties) {
        super(ModArmorMaterials.STORMSTEEL, type, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.stormforged.set_title").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.stormforged.set_1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.stormforged.set_2").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.stormforged.set_3").withStyle(ChatFormatting.AQUA));
    }
}
