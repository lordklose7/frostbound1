package com.frostbound;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public class FrostboundClient implements ClientModInitializer {
    private static final ResourceLocation DEAD = ResourceLocation.fromNamespaceAndPath("frostbound", "textures/gui/face_dead.png");
    private static final ResourceLocation SPIDER = ResourceLocation.fromNamespaceAndPath("frostbound", "textures/gui/face_spider.png");

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.FROZEN, FrozenRenderer::new);
        EntityRendererRegistry.register(ModEntities.WATCHER, WatcherRenderer::new);
        EntityRendererRegistry.register(ModEntities.SPIDER, SpiderMobRenderer::new);
        EntityRendererRegistry.register(ModEntities.WENDIGO, WendigoRenderer::new);

        // Скример на весь экран
        HudRenderCallback.EVENT.register((graphics, delta) -> {
            if (System.currentTimeMillis() >= Shared.faceUntil) return;
            int width = graphics.guiWidth(), height = graphics.guiHeight();
            int size = Math.max(width, height);
            int shakeX = (int) (Math.random() * 16) - 8, shakeY = (int) (Math.random() * 16) - 8;
            graphics.fill(0, 0, width, height, 0xFF000000);
            graphics.blit(RenderType::guiTextured, Shared.face == 2 ? SPIDER : DEAD,
                (width - size) / 2 + shakeX, (height - size) / 2 + shakeY, 0f, 0f, size, size, size, size);
        });
    }
}
