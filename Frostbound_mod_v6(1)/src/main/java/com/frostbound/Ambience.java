package com.frostbound;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Хруст снега под ногами и порывы метели. */
public class Ambience {
    private static final Map<UUID, Vec3> LAST_STEP = new HashMap<>();
    private static int blizzardLeft = 0;
    private static int nextBlizzard = 1200;

    public static void clear() {
        LAST_STEP.clear();
        blizzardLeft = 0;
        nextBlizzard = 1200;
    }

    public static void tick(ServerLevel w, int day, List<ServerPlayer> players) {
        for (ServerPlayer p : players) step(w, p);

        if (blizzardLeft == 0 && day <= 9 && --nextBlizzard <= 0) {
            blizzardLeft = 600; // 30 секунд
            nextBlizzard = 2000 + w.random.nextInt(4000); // следующая через 2-5 минут
        }
        if (blizzardLeft == 0) return;
        blizzardLeft--;
        for (ServerPlayer p : players) {
            BlockPos pos = p.blockPosition();
            if (!w.canSeeSky(pos.above())) continue;
            if (blizzardLeft % 190 == 0 || blizzardLeft == 599)
                w.playSound(null, pos, ModSounds.BLIZZARD, SoundSource.AMBIENT, 2f, 1f);
            if (blizzardLeft % 2 == 0) {
                for (int i = 0; i < 25; i++) {
                    BlockPos flake = pos.offset(w.random.nextInt(17) - 8, w.random.nextInt(5), w.random.nextInt(17) - 8);
                    if (w.canSeeSky(flake))
                        w.sendParticles(ParticleTypes.SNOWFLAKE, flake.getX(), flake.getY(), flake.getZ(), 2, 0.6, 0.3, 0.6, 0.15);
                }
            }
        }
    }

    private static void step(ServerLevel w, ServerPlayer p) {
        Vec3 now = p.position();
        Vec3 last = LAST_STEP.get(p.getUUID());
        if (last == null || last.distanceToSqr(now) > 25) {
            LAST_STEP.put(p.getUUID(), now);
            return;
        }
        double dx = now.x - last.x, dz = now.z - last.z;
        if (dx * dx + dz * dz < 2.0) return; // ещё не сделал шаг
        LAST_STEP.put(p.getUUID(), now);
        if (!p.onGround() || p.isSpectator() || p.isShiftKeyDown()) return;
        BlockPos feet = p.blockPosition();
        if (w.getBlockState(feet).is(Blocks.SNOW) || w.getBlockState(feet.below()).is(Blocks.SNOW_BLOCK)
                || w.getBlockState(feet.below()).is(Blocks.GRASS_BLOCK)
                && w.getBlockState(feet.below()).getOptionalValue(net.minecraft.world.level.block.SnowyDirtBlock.SNOWY).orElse(false)) {
            w.playSound(null, feet, ModSounds.CRUNCH, SoundSource.PLAYERS, 0.7f, 0.9f + w.random.nextFloat() * 0.2f);
        }
    }
}
