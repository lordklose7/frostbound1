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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Холод с 5 по 9 день. Греют факел, печь, костёр, бег и прыжки. */
public class Warmth {
    private static final Map<UUID, Integer> COLD = new HashMap<>();

    public static void warm(UUID id) { COLD.put(id, 0); }

    public static void clear() { COLD.clear(); }

    public static void tick(ServerLevel w, int day, List<ServerPlayer> players, int ticks) {
        for (ServerPlayer p : players) {
            UUID id = p.getUUID();
            if (day < 5 || day > 9 || !p.isAlive() || p.isCreative() || p.isSpectator()) {
                COLD.remove(id);
                continue;
            }
            int cold = COLD.getOrDefault(id, 0);
            if (ticks % 20 == 0) {
                cold = Math.max(0, Math.min(1000, cold + change(w, p, day)));
                COLD.put(id, cold);
                if (cold > 250)
                    p.displayClientMessage(Component.literal("§b❄ " + "|".repeat(cold / 50)), true);
                if (cold > 700) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            }
            if (cold > 0) p.setTicksFrozen(cold * p.getTicksRequiredToFreeze() / 1000);
            if (cold >= 1000 && ticks % 40 == 0) p.hurtServer(w, w.damageSources().freeze(), 1f);
        }
    }

    private static int change(ServerLevel w, ServerPlayer p, int day) {
        BlockPos pos = p.blockPosition();
        for (BlockPos b : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
            if (isHeat(w.getBlockState(b))) return -80;
        }
        if (p.isSprinting() || !p.onGround() && !p.isInWater()) return -30;
        int gain = day == 9 ? 7 : 2 * day - 2;
        if (!w.canSeeSky(pos.above())) gain /= 3;
        // Каждая часть волчьей одежды убирает пятую часть холода
        int pieces = 0;
        if (p.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.WOLF_HOOD)) pieces++;
        if (p.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.WOLF_CLOAK)) pieces++;
        if (p.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.WOLF_PANTS)) pieces++;
        if (p.getItemBySlot(EquipmentSlot.FEET).is(ModItems.WOLF_BOOTS)) pieces++;
        return gain * (5 - pieces) / 5;
    }

    private static boolean isHeat(BlockState s) {
        if (s.is(BlockTags.CAMPFIRES) || s.is(Blocks.FURNACE) || s.is(Blocks.SMOKER) || s.is(Blocks.BLAST_FURNACE))
            return s.getValue(BlockStateProperties.LIT);
        return s.is(Blocks.FIRE) || s.is(Blocks.LAVA) || s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH)
            || s.is(Blocks.SOUL_TORCH) || s.is(Blocks.SOUL_WALL_TORCH) || s.is(Blocks.LANTERN);
    }
}
