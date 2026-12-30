package com.frostbound;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Замерзание: 0 это тепло, 1000 это полное обморожение. */
public class Warmth {
    private static final Map<UUID, Integer> COLD = new HashMap<>();
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static void warm(UUID id) {
        COLD.put(id, 0);
    }

    public static void chill(UUID id, int amount) {
        COLD.merge(id, amount, (a, b) -> Math.min(1000, a + b));
    }

    public static void clear() {
        COLD.clear();
    }

    public static void tick(ServerLevel w, int day, List<ServerPlayer> players, int ticks) {
        for (ServerPlayer p : players) {
            UUID id = p.getUUID();
            if (!p.isAlive() || p.isCreative() || p.isSpectator()) {
                COLD.remove(id);
                continue;
            }
            int cold = COLD.getOrDefault(id, 0);
            if (ticks % 20 == 0) {
                cold = Math.max(0, Math.min(1000, cold + change(w, p, day)));
                COLD.put(id, cold);
                if (cold > 300)
                    p.displayClientMessage(Component.literal("§b❄ " + "|".repeat(cold / 50)), true);
                if (cold > 700) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            }
            // Иней по краям экрана, как в рыхлом снегу
            if (cold > 0) p.setTicksFrozen(cold * p.getTicksRequiredToFreeze() / 1000);
            if (cold >= 1000 && ticks % 40 == 0) p.hurtServer(w, w.damageSources().freeze(), 1f);
        }
    }

    private static int change(ServerLevel w, ServerPlayer p, int day) {
        BlockPos pos = p.blockPosition();
        for (BlockPos b : BlockPos.betweenClosed(pos.offset(-4, -2, -4), pos.offset(4, 2, 4))) {
            if (isHeat(w.getBlockState(b))) return -80;
        }
        if (day < 6) return -20;
        if (p.isInWater()) return 40;
        if (!w.canSeeSky(pos.above())) return -5;
        int gain = 8 + day / 3;
        int insulation = 0;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack s = p.getItemBySlot(slot);
            if (s.is(Items.LEATHER_HELMET) || s.is(Items.LEATHER_CHESTPLATE)
                || s.is(Items.LEATHER_LEGGINGS) || s.is(Items.LEATHER_BOOTS)) insulation++;
        }
        return gain * (5 - insulation) / 5;
    }

    private static boolean isHeat(BlockState s) {
        if (s.is(BlockTags.CAMPFIRES)) return s.getValue(BlockStateProperties.LIT);
        if (s.is(Blocks.FURNACE)) return s.getValue(BlockStateProperties.LIT);
        return s.is(Blocks.FIRE) || s.is(Blocks.LAVA);
    }
}
