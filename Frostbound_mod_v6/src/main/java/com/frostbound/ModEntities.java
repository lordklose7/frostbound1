package com.frostbound;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;

public class ModEntities {
    public static EntityType<FrozenMob> FROZEN;
    public static EntityType<WatcherMob> WATCHER;
    public static EntityType<GiantSpider> SPIDER;
    public static EntityType<Wendigo> WENDIGO;

    public static void register() {
        FROZEN = add("frozen", EntityType.Builder.of(FrozenMob::new, MobCategory.MONSTER).sized(0.6f, 1.95f));
        WATCHER = add("watcher", EntityType.Builder.of(WatcherMob::new, MobCategory.MONSTER).sized(0.6f, 1.95f));
        SPIDER = add("giant_spider", EntityType.Builder.of(GiantSpider::new, MobCategory.MONSTER).sized(1.4f, 0.9f));
        WENDIGO = add("wendigo", EntityType.Builder.of(Wendigo::new, MobCategory.MONSTER).sized(0.6f, 2.9f));
        FabricDefaultAttributeRegistry.register(FROZEN, Zombie.createAttributes());
        FabricDefaultAttributeRegistry.register(WATCHER, Zombie.createAttributes());
        FabricDefaultAttributeRegistry.register(SPIDER, Spider.createAttributes());
        FabricDefaultAttributeRegistry.register(WENDIGO, EnderMan.createAttributes());
    }

    private static <T extends Entity> EntityType<T> add(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("frostbound", name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }
}
