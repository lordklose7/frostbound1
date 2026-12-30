package com.frostbound;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.levelgen.Heightmap;

/** Разовые сюжетные события. Срок игроку нигде не называется. */
public class Events {
    public static void tick(ServerLevel w, FrostState s, ServerPlayer p) {
        if (s.lastEvent == s.day) return;
        BlockPos pos = p.blockPosition();
        switch (s.day) {
            case 3 -> say(p, "Как тихо сегодня. Даже снег падает беззвучно.");
            case 8 -> {
                sound(w, pos.offset(6, 0, 0), SoundEvents.WOODEN_DOOR_OPEN, 1f);
                say(p, "Где-то скрипнула дверь.");
            }
            case 13 -> {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0));
                say(p, "Свет будто стал слабее. Ветра не было.");
            }
            case 18 -> {
                for (Animal a : w.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(30)))
                    a.getLookControl().setLookAt(p);
                say(p, "Животные смотрят на тебя.");
            }
            case 23 -> {
                int vx = p.getBlockX() + 60 + w.random.nextInt(60), vz = p.getBlockZ() + w.random.nextInt(81) - 40;
                if (!Guard.isFree(w, vx, vz, 23)) return; // попробуем другое место позже
                Structures.village(w, vx, vz);
                sound(w, pos.offset(30, 0, 10), SoundEvents.BELL_BLOCK, 0.5f);
                say(p, "Вдалеке на востоке звонит колокол.");
            }
            case 28 -> {
                sound(w, pos, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.6f);
                say(p, "Кто-то стучит.");
            }
            case 33 -> {
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                sound(w, pos, SoundEvents.WARDEN_HEARTBEAT, 1f);
                say(p, "«Ты уже был здесь».");
            }
            case 38 -> {
                for (int i = 0; i < 6; i++) {
                    BlockPos at = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                        pos.offset(w.random.nextInt(60) - 30, 0, w.random.nextInt(60) - 30));
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(w, EntitySpawnReason.EVENT);
                    if (bolt != null) {
                        bolt.moveTo(at.getX(), at.getY(), at.getZ());
                        bolt.setVisualOnly(true);
                        w.addFreshEntity(bolt);
                    }
                }
                say(p, "Гроза зимой.");
            }
            case 43 -> {
                sound(w, pos, SoundEvents.WARDEN_ROAR, 0.4f);
                say(p, "Оно проснулось.");
            }
            case 48 -> say(p, "Напиши что-нибудь на память. Пока помнишь.");
            default -> { }
        }
        s.lastEvent = s.day;
        s.setDirty();
    }

    private static void say(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("§7§o" + text));
    }

    private static void sound(ServerLevel w, BlockPos at, SoundEvent sound, float volume) {
        w.playSound(null, at, sound, SoundSource.AMBIENT, volume, 0.6f);
    }
}
