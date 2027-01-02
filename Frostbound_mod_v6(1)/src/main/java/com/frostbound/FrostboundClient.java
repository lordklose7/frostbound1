package com.frostbound;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public class FrostboundClient implements ClientModInitializer {
    private static final ResourceLocation DEAD = ResourceLocation.fromNamespaceAndPath("frostbound", "textures/gui/face_dead.png");
    private static final ResourceLocation SPIDER = ResourceLocation.fromNamespaceAndPath("frostbound", "textures/gui/face_spider.png");

    private static final ResourceLocation PEEK = ResourceLocation.fromNamespaceAndPath("frostbound", "textures/gui/peek.png");

    /** Скример по кадрам: выглядывает, тянется, бросается, помехи. */
    private static void sequence(GuiGraphics g, int width, int height) {
        float t = (3600 - (Shared.faceUntil - System.currentTimeMillis())) / 1000f;
        if (t < 2.9f) {
            g.fill(0, 0, width, height, t < 0.6f ? 0x99000000 : 0xC0000000);
            if (t < 0.6f) return;
            // высота фигуры и место головы на экране для каждой стадии
            float scale, headX, headY;
            if (t < 1.3f) { scale = 1.5f; headX = 1.0f; headY = 0.22f; }        // краешек из-за угла
            else if (t < 2.0f) { scale = 1.6f; headX = 0.82f; headY = 0.25f; }  // высунулся
            else if (t < 2.5f) { scale = 2.4f; headX = 0.62f; headY = 0.35f; }  // тянется
            else { scale = 4.8f; headX = 0.5f; headY = 0.45f; }                 // бросок
            int h = (int) (height * scale);
            int w = h * 297 / 512;
            int x = (int) (width * headX - w * 0.45f);
            int y = (int) (height * headY - h * 0.11f);
            g.blit(RenderType::guiTextured, PEEK, x, y, 0f, 0f, w, h, w, h);
        } else {
            int frame = (int) (System.currentTimeMillis() / 60 % 3);
            ResourceLocation noise = ResourceLocation.fromNamespaceAndPath("frostbound", "textures/gui/static" + frame + ".png");
            int shake = (int) (Math.random() * 20) - 10;
            g.fill(0, 0, width, height, 0xFF000000);
            g.blit(RenderType::guiTextured, noise, shake - 10, -10, 0f, 0f, width + 20, height + 20, width + 20, height + 20);
        }
    }

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.FROZEN, FrozenRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(WatcherRenderer.LAYER, LankyModel::create);
        EntityRendererRegistry.register(ModEntities.WATCHER, WatcherRenderer::new);
        EntityRendererRegistry.register(ModEntities.SPIDER, SpiderMobRenderer::new);
        EntityRendererRegistry.register(ModEntities.WENDIGO, WendigoRenderer::new);

        // Скример на весь экран
        HudRenderCallback.EVENT.register((graphics, delta) -> {
            if (System.currentTimeMillis() >= Shared.faceUntil) return;
            int width = graphics.guiWidth(), height = graphics.guiHeight();
            if (Shared.face == 3) {
                sequence(graphics, width, height);
                return;
            }
            int size = Math.max(width, height);
            int shakeX = (int) (Math.random() * 16) - 8, shakeY = (int) (Math.random() * 16) - 8;
            graphics.fill(0, 0, width, height, 0xFF000000);
            graphics.blit(RenderType::guiTextured, Shared.face == 2 ? SPIDER : DEAD,
                (width - size) / 2 + shakeX, (height - size) / 2 + shakeY, 0f, 0f, size, size, size, size);
        });
    }
}
