package com.frostbound;

import java.util.function.Function;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ModItems {
    public static final String LETTER = "Ты прожил здесь 50 дней. Ты видел, как этот мир умирал. Теперь у тебя есть 5 дней, чтобы спасти его.\nX: 2840  Z: -1920\nНе опоздай.";
    public static Item ENVELOPE, CLUE_1, CLUE_2, CLUE_3, WARM_TEA, SUN_AMULET;

    public static void register() {
        ENVELOPE = add("envelope", Envelope::new, new Item.Properties().stacksTo(1).fireResistant());
        CLUE_1 = add("clue_1", p -> new Clue(p, "«Солнце не погасло. Его заперли подо льдом.»"), new Item.Properties().stacksTo(1));
        CLUE_2 = add("clue_2", p -> new Clue(p, "«Я считал дни. Их было пятьдесят. Всегда пятьдесят.»"), new Item.Properties().stacksTo(1));
        CLUE_3 = add("clue_3", p -> new Clue(p, "«Зимой правит тот, кто забыл тепло. Собери три голоса и вспомни за него.»"), new Item.Properties().stacksTo(1));
        WARM_TEA = add("warm_tea", Tea::new, new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).alwaysEdible().build()));
        SUN_AMULET = add("sun_amulet", Amulet::new, new Item.Properties().stacksTo(1));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
            e.accept(ENVELOPE);
            e.accept(CLUE_1);
            e.accept(CLUE_2);
            e.accept(CLUE_3);
            e.accept(WARM_TEA);
            e.accept(SUN_AMULET);
        });
    }

    private static Item add(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("frostbound", name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key)));
    }

    static class Envelope extends Item {
        Envelope(Properties p) { super(p); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.literal(LETTER).withStyle(ChatFormatting.AQUA));
                FrostState s = FrostState.get(sp.server);
                s.envelopeOpened = true;
                s.setDirty();
            }
            return InteractionResult.SUCCESS;
        }
    }

    static class Clue extends Item {
        private final String text;

        Clue(Properties p, String text) {
            super(p);
            this.text = text;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.GRAY));
                Story.secretEnding(sp);
            }
            return InteractionResult.SUCCESS;
        }
    }

    static class Tea extends Item {
        Tea(Properties p) { super(p); }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
            if (!level.isClientSide) {
                Warmth.warm(user.getUUID());
                user.removeEffect(MobEffects.WEAKNESS);
                user.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                user.removeEffect(MobEffects.DIG_SLOWDOWN);
                user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 0));
            }
            return super.finishUsingItem(stack, level, user);
        }
    }

    static class Amulet extends Item {
        Amulet(Properties p) { super(p); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level instanceof ServerLevel sl) {
                player.removeEffect(MobEffects.DARKNESS);
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0));
                for (Monster m : sl.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(8))) {
                    m.hurtServer(sl, sl.damageSources().magic(), 8f);
                }
                sl.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1f, 1.6f);
                player.getCooldowns().addCooldown(stack, 900);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
