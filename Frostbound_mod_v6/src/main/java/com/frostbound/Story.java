package com.frostbound;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public class Story {
    private static int ticks;
    private static int scareIn = -1;
    private static final Map<UUID, Integer> STING = new HashMap<>();
    private static final Map<UUID, Integer> PENDING = new HashMap<>();   // скример через N тиков
    private static final Map<UUID, Integer> RESPAWN = new HashMap<>();
    private static final List<WatcherMob> SPIES = new ArrayList<>();
    private static final Map<WatcherMob, Integer> SPY_AGE = new HashMap<>();
    private static WatcherMob ghost;
    private static int ghostTime;

    public static void reset() {
        SPIES.forEach(Entity::discard);
        SPIES.clear();
        SPY_AGE.clear();
        PENDING.clear();
        STING.clear();
        RESPAWN.clear();
        if (ghost != null) ghost.discard();
        ghost = null;
        scareIn = -1;
        Shared.fog = 0f;
        Shared.faceUntil = 0L;
        Warmth.clear();
        Ambience.clear();
    }

    public static void tick(MinecraftServer server) {
        ticks++;
        ServerLevel w = server.overworld();
        FrostState s = FrostState.get(server);
        long now = w.getDayTime() / 24000L;
        if (now != s.lastWorldDay) {
            if (s.lastWorldDay >= 0 && now > s.lastWorldDay && s.day < 10) s.day++;
            s.lastWorldDay = now;
            s.setDirty();
        }
        if (ghost != null && --ghostTime <= 0) {
            ghost.discard();
            ghost = null;
        }
        List<ServerPlayer> players = w.players();
        if (players.isEmpty()) return;
        if (s.day >= 10) {
            finish(w, s, players);
            return;
        }
        s.finished = false;

        // Вечная зима: снег идёт всегда
        if (ticks % 100 == 1) w.setWeatherParameters(0, 6000, true, false);

        float time = (w.getDayTime() % 24000L) / 24000f;
        float fog = s.day == 7 ? 0.75f : s.day == 8 ? 0.93f : s.day == 9 ? 0.8f * (1f - time) : s.day == 6 ? 0.3f : 0f;
        Shared.fog = fog;

        Ambience.tick(w, s.day, players);
        Warmth.tick(w, s.day, players, ticks);
        pending(server);
        spies(players);
        scares(s.day, time, players, w.random);
        if (ticks % 20 == 0)
            for (ServerPlayer p : players)
                if (!p.isSpectator()) horror(w, s.day, time, p);
    }

    private static void horror(ServerLevel w, int day, float time, ServerPlayer p) {
        RandomSource r = w.random;
        BlockPos pos = p.blockPosition();
        if (day == 5 && r.nextInt(90) == 0) sound(w, pos.offset(r.nextInt(20) - 10, 0, r.nextInt(20) - 10), ModSounds.CRACK, 1f, 0.7f);
        if (day < 6 || day == 9 && time > 0.5f) return;

        // Хруст шагов за спиной
        if (r.nextInt(day >= 8 ? 20 : 35) == 0) {
            Vec3 back = p.position().subtract(flatLook(p).scale(4));
            sound(w, BlockPos.containing(back), ModSounds.CRUNCH, 1.2f, 0.7f);
        }
        if (r.nextInt(day >= 7 ? 35 : 55) == 0) sound(w, pos.offset(r.nextInt(8) - 4, 1, r.nextInt(8) - 4), ModSounds.WHISPER, 1f, 0.9f);
        if (r.nextInt(70) == 0) sound(w, pos, ModSounds.BREATH, 0.8f, 1f);
        // Кто-то стоит вдалеке и смотрит
        if (SPIES.isEmpty() && r.nextInt(day >= 7 ? 12 : 18) == 0 && !peek(w, p) && r.nextBoolean()) spy(w, p);
        if (day >= 7 && r.nextInt(60) == 0) sound(w, pos, SoundEvents.WARDEN_HEARTBEAT, 1.5f, 0.9f);

        if (day >= 7 && w.getEntitiesOfClass(GiantSpider.class, p.getBoundingBox().inflate(48), e -> true).size() < (day == 8 ? 2 : 1)
                && r.nextInt(day == 8 ? 35 : 60) == 0) {
            GiantSpider spider = ModEntities.SPIDER.spawn(w, around(w, p, 22), EntitySpawnReason.EVENT);
            if (spider != null) {
                spider.getAttribute(Attributes.SCALE).setBaseValue(2.2);
                spider.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
                spider.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6);
                spider.setHealth(40);
                spider.setTarget(p);
                sound(w, spider.blockPosition(), ModSounds.SPIDER, 3f, 1f);
            }
        }
        if (day == 8) {
            // Самая жесть: звери и новые твари
            if (r.nextInt(18) == 0) sound(w, around(w, p, 16), r.nextBoolean() ? ModSounds.BEAST : ModSounds.HOWL, 3f, 0.7f + r.nextFloat() * 0.6f);
            if (r.nextInt(50) == 0 && w.getEntitiesOfClass(Wendigo.class, p.getBoundingBox().inflate(48), e -> true).isEmpty()) {
                Wendigo wendigo = ModEntities.WENDIGO.spawn(w, around(w, p, 26), EntitySpawnReason.EVENT);
                if (wendigo != null) {
                    wendigo.getAttribute(Attributes.SCALE).setBaseValue(1.25);
                    wendigo.setTarget(p);
                    sound(w, wendigo.blockPosition(), ModSounds.SCREAM, 4f, 0.6f);
                }
            }
            if (r.nextInt(45) == 0 && w.getEntitiesOfClass(FrozenMob.class, p.getBoundingBox().inflate(48), e -> true).size() < 3) {
                FrozenMob frozen = ModEntities.FROZEN.spawn(w, around(w, p, 18), EntitySpawnReason.EVENT);
                if (frozen != null) {
                    frozen.setBaby(false);
                    frozen.setTarget(p);
                }
            }
        }
    }

    private static Vec3 flatLook(ServerPlayer p) {
        return Vec3.directionFromRotation(0, p.getYRot());
    }

    private static BlockPos around(ServerLevel w, ServerPlayer p, int distance) {
        double a = w.random.nextDouble() * Math.PI * 2;
        return w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            p.blockPosition().offset((int) (Math.cos(a) * distance), 0, (int) (Math.sin(a) * distance)));
    }

    private static WatcherMob figure(ServerLevel w, Vec3 at, float yaw) {
        WatcherMob mob = ModEntities.WATCHER.create(w, EntitySpawnReason.EVENT);
        if (mob == null) return null;
        mob.moveTo(at.x, at.y, at.z, yaw, 0);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setNoAi(true);
        mob.setBaby(false);
        mob.setSilent(true);
        mob.setInvulnerable(true);
        w.addFreshEntity(mob);
        return mob;
    }

    private static void spy(ServerLevel w, ServerPlayer p) {
        BlockPos b = around(w, p, 28);
        float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - b.getX()), p.getZ() - b.getZ()));
        WatcherMob mob = figure(w, Vec3.atBottomCenterOf(b), yaw);
        if (mob != null) {
            SPIES.add(mob);
            SPY_AGE.put(mob, 600);
        }
    }

    /** Фигура исчезает, если на неё посмотреть или подойти. */
    private static void spies(List<ServerPlayer> players) {
        for (WatcherMob mob : new ArrayList<>(SPIES)) {
            int left = SPY_AGE.getOrDefault(mob, 0) - 1;
            for (ServerPlayer p : players) {
                Vec3 to = mob.getEyePosition().subtract(p.getEyePosition()).normalize();
                if (left > 3 && p.getViewVector(1f).dot(to) > 0.975 && p.hasLineOfSight(mob)) left = 3;
                if (p.distanceToSqr(mob) < 144) left = 0;
            }
            SPY_AGE.put(mob, left);
            if (left <= 0) {
                ((ServerLevel) mob.level()).sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 1.4, mob.getZ(), 40, 0.3, 0.8, 0.3, 0.01);
                mob.discard();
                SPIES.remove(mob);
                SPY_AGE.remove(mob);
            }
        }
    }

    private static void scares(int day, float time, List<ServerPlayer> players, RandomSource r) {
        if (day < 6 || day == 9 && time > 0.35f) {
            scareIn = -1;
            return;
        }
        if (scareIn < 0) {
            int base = day == 6 ? 2400 : day == 7 ? 1400 : day == 8 ? 700 : 2000;
            scareIn = base + r.nextInt(base);
        }
        if (scareIn-- == 0) players.forEach(Story::scare);
    }

    /** Сначала тишина и сердце, потом удар. */
    public static void scare(ServerPlayer p) {
        p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 2f, 0.7f);
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
        PENDING.put(p.getUUID(), 30 + p.getRandom().nextInt(50));
    }

    private static void jumpscare(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        if (p.getRandom().nextInt(3) > 0) {
            Shared.showFace(3, 3600);
            STING.put(p.getUUID(), 40);
        } else {
            // Разворачивает тебя, а оно стоит вплотную
            float yaw = p.getYRot() + 180;
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, 0);
            if (ghost != null) ghost.discard();
            ghost = figure(w, p.position().add(Vec3.directionFromRotation(0, yaw).scale(0.9)).add(0, -0.2, 0), yaw + 180);
            ghostTime = 30;
            p.playNotifySound(ModSounds.STINGER, SoundSource.HOSTILE, 1.5f, 1f);
            p.playNotifySound(ModSounds.SCREAM, SoundSource.HOSTILE, 1.5f, 1f);
        }
    }

    public static void spiderDeath(ServerPlayer p) {
        Shared.showFace(2, 1800);
        p.playNotifySound(ModSounds.STINGER, SoundSource.HOSTILE, 1.5f, 0.8f);
        p.playNotifySound(ModSounds.SPIDER, SoundSource.HOSTILE, 2f, 0.8f);
        RESPAWN.put(p.getUUID(), 0);
    }

    public static void afterRespawn(ServerPlayer p) {
        if (RESPAWN.remove(p.getUUID()) != null) {
            p.playNotifySound(ModSounds.SPIDER, SoundSource.HOSTILE, 1f, 0.6f);
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§4Они помнят твой запах")));
        }
    }

    private static void pending(MinecraftServer server) {
        if (PENDING.isEmpty()) {
            stings(server);
            return;
        }
        stings(server);
        PENDING.replaceAll((id, left) -> left - 1);
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if (PENDING.getOrDefault(p.getUUID(), 1) <= 0) jumpscare(p);
        PENDING.values().removeIf(left -> left <= 0);
    }

    private static void stings(MinecraftServer server) {
        if (STING.isEmpty()) return;
        STING.replaceAll((id, left) -> left - 1);
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if (STING.getOrDefault(p.getUUID(), 1) <= 0) {
                p.playNotifySound(ModSounds.STINGER, SoundSource.HOSTILE, 1.5f, 1f);
                p.playNotifySound(ModSounds.SCREAM, SoundSource.HOSTILE, 1.5f, 0.8f);
            }
        STING.values().removeIf(left -> left <= 0);
    }

    /** Выглядывает из-за ствола дерева. Возвращает false, если подходящего дерева нет. */
    private static boolean peek(ServerLevel w, ServerPlayer p) {
        Vec3 look = flatLook(p);
        for (int i = 0; i < 300; i++) {
            BlockPos trunk = p.blockPosition().offset(w.random.nextInt(49) - 24, 1, w.random.nextInt(49) - 24);
            if (!w.getBlockState(trunk).is(BlockTags.LOGS) || !w.getBlockState(trunk.above()).is(BlockTags.LOGS)) continue;
            Vec3 d = new Vec3(trunk.getX() + 0.5 - p.getX(), 0, trunk.getZ() + 0.5 - p.getZ());
            double distance = d.length();
            d = d.normalize();
            double dot = look.dot(d);
            if (distance < 10 || dot < 0.5 || dot > 0.93) continue;   // только краем глаза
            int side = w.random.nextBoolean() ? 1 : -1;
            Vec3 at = new Vec3(trunk.getX() + 0.5 + d.x * 0.8 - d.z * 0.65 * side, trunk.getY() - 1,
                trunk.getZ() + 0.5 + d.z * 0.8 + d.x * 0.65 * side);
            BlockPos feet = BlockPos.containing(at);
            if (!w.getBlockState(feet.above()).canBeReplaced() || w.getBlockState(feet.below()).isAir()) continue;
            float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - at.x), p.getZ() - at.z));
            WatcherMob mob = figure(w, at, yaw);
            if (mob == null) return false;
            SPIES.add(mob);
            SPY_AGE.put(mob, 600);
            return true;
        }
        return false;
    }

    /** 10 день: всё вернулось в норму. */
    private static void finish(ServerLevel w, FrostState s, List<ServerPlayer> players) {
        if (s.finished) return;
        reset();
        List<Entity> monsters = new ArrayList<>();
        for (Entity e : w.getAllEntities())
            if (e instanceof WatcherMob || e instanceof FrozenMob || e instanceof GiantSpider || e instanceof Wendigo) monsters.add(e);
        monsters.forEach(Entity::discard);
        w.setWeatherParameters(48000, 0, false, false);
        players.forEach(p -> p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6Всё закончилось"))));
        s.finished = true;
        s.setDirty();
    }

    private static void sound(ServerLevel w, BlockPos at, SoundEvent sound, float volume, float pitch) {
        w.playSound(null, at, sound, SoundSource.AMBIENT, volume, pitch);
    }
}
