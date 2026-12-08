package com.stormforged.client;

import com.stormforged.Stormforged;
import com.stormforged.entity.StormWisp;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Renders the custom wisp model at full brightness, like a blaze. */
public class StormWispRenderer extends MobRenderer<StormWisp, StormWispModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Stormforged.MODID, "textures/entity/storm_wisp.png");

    public StormWispRenderer(EntityRendererProvider.Context context) {
        super(context, new StormWispModel(context.bakeLayer(StormWispModel.LAYER)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(StormWisp entity) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(StormWisp entity, BlockPos pos) {
        return 15;
    }
}
