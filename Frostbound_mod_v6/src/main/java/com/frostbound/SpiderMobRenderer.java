package com.frostbound;

import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public class SpiderMobRenderer extends SpiderRenderer<GiantSpider> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath("frostbound", "textures/entity/giant_spider.png");

    public SpiderMobRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
