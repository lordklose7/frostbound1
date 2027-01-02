package com.frostbound;

import java.util.function.Function;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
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

    public static Item WOLF_HOOD, WOLF_CLOAK, WOLF_PANTS, WOLF_BOOTS, WOLF_PELT;

    public static void register() {
        FROST_BLADE = add("frost_blade", p -> new SwordItem(ToolMaterial.IRON, 4, -2.4f, p), new Item.Properties());
        ICE_SPEAR = add("ice_spear", p -> new SwordItem(ToolMaterial.IRON, 5, -2.9f, p), new Item.Properties());
        ICE_AXE = add("ice_axe", p -> new AxeItem(ToolMaterial.IRON, 6f, -3.0f, p), new Item.Properties());
        ICE_PICK = add("ice_pickaxe", p -> new PickaxeItem(ToolMaterial.IRON, 1f, -2.8f, p), new Item.Properties());
        WARM_TEA = add("warm_tea", Tea::new, new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).alwaysEdible().build()));
        ArmorMaterial wolf = new ArmorMaterial(20, Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 3,
            ArmorType.LEGGINGS, 3, ArmorType.BOOTS, 3, ArmorType.BODY, 3), 12, SoundEvents.ARMOR_EQUIP_LEATHER,
            2f, 0f, ItemTags.REPAIRS_LEATHER_ARMOR,
            ResourceKey.create(EquipmentAssets.ROOT_ID, ResourceLocation.fromNamespaceAndPath("frostbound", "wolf")));
        WOLF_PELT = add("wolf_pelt", Item::new, new Item.Properties());
        // Капюшон надевается как объёмная модель с ушами
        ResourceLocation hoodId = ResourceLocation.fromNamespaceAndPath("frostbound", "wolf_hood");
        WOLF_HOOD = add("wolf_hood", Item::new, wolfProps().durability(220)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                .setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).build())
            .attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(hoodId, 3, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(hoodId, 2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD)
                .build()));
        WOLF_CLOAK = add("wolf_cloak", p -> new ArmorItem(wolf, ArmorType.CHESTPLATE, p), wolfProps());
        WOLF_PANTS = add("wolf_pants", p -> new ArmorItem(wolf, ArmorType.LEGGINGS, p), wolfProps());
        WOLF_BOOTS = add("wolf_boots", p -> new ArmorItem(wolf, ArmorType.BOOTS, p), wolfProps());
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
            for (Item item : new Item[] {FROST_BLADE, ICE_SPEAR, ICE_AXE, ICE_PICK, WARM_TEA,
                    WOLF_PELT, WOLF_HOOD, WOLF_CLOAK, WOLF_PANTS, WOLF_BOOTS}) e.accept(item);
        });
    }

    private static Item.Properties wolfProps() {
        return new Item.Properties().rarity(Rarity.EPIC).component(DataComponents.LORE,
            new ItemLore(List.of(Component.literal("Тёплая броня из волчьей шкуры.").withStyle(ChatFormatting.GRAY))));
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
