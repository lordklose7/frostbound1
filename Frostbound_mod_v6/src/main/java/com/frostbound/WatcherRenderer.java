package com.frostbound;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public class WatcherRenderer extends MobRenderer<WatcherMob, LivingEntityRenderState, LankyModel> {
    public static final ModelLayerLocation LAYER =
        new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("frostbound", "lanky"), "main");
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath("frostbound", "textures/entity/lanky.png");

    public WatcherRenderer(EntityRendererProvider.Context context) {
        super(context, new LankyModel(context.bakeLayer(LAYER)), 0.4f);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public ResourceLocation getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
