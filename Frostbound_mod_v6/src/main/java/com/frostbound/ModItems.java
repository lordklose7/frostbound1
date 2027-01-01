package com.frostbound;

import java.util.function.Function;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;

public class ModItems {
    public static Item FROST_BLADE, ICE_SPEAR, ICE_AXE, ICE_PICK, WARM_TEA;

    public static void register() {
        FROST_BLADE = add("frost_blade", p -> new SwordItem(ToolMaterial.IRON, 4, -2.4f, p), new Item.Properties());
        ICE_SPEAR = add("ice_spear", p -> new SwordItem(ToolMaterial.IRON, 5, -2.9f, p), new Item.Properties());
        ICE_AXE = add("ice_axe", p -> new AxeItem(ToolMaterial.IRON, 6f, -3.0f, p), new Item.Properties());
        ICE_PICK = add("ice_pickaxe", p -> new PickaxeItem(ToolMaterial.IRON, 1f, -2.8f, p), new Item.Properties());
        WARM_TEA = add("warm_tea", Tea::new, new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).alwaysEdible().build()));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
            for (Item item : new Item[] {FROST_BLADE, ICE_SPEAR, ICE_AXE, ICE_PICK, WARM_TEA}) e.accept(item);
        });
    }

    private static Item add(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("frostbound", name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key)));
    }

    static class Tea extends Item {
        Tea(Properties p) { super(p); }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
            if (!level.isClientSide) Warmth.warm(user.getUUID());
            return super.finishUsingItem(stack, level, user);
        }
    }
}
