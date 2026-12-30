package com.frostbound;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public class Story {
    public static final String BOSS_TAG = "frostbound_boss";
    private static final String HUNTER_TAG = "frostbound_hunter";
    private static final int CASTLE_X = 2840, CASTLE_Z = -1920;

    private static final ServerBossEvent TIMER = new ServerBossEvent(Component.literal(""), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private static final ServerBossEvent BOSS_BAR = new ServerBossEvent(Component.literal("Хозяин Зимы"), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_10);
    private static final List<Entity> ghosts = new ArrayList<>();
    private static WitherSkeleton boss;
    private static int ticks, ghostTime, bossTime;
    private static int scareTimer = -1;
    private static boolean enraged;

    public static void reset() {
        ghosts.forEach(Entity::discard);
        ghosts.clear();
        TIMER.removeAllPlayers();
        BOSS_BAR.removeAllPlayers();
        boss = null;
        enraged = false;
        scareTimer = -1;
        Warmth.clear();
    }

    public static void tick(MinecraftServer server) {
        ticks++;
        ServerLevel world = server.overworld();
        FrostState s = FrostState.get(server);

        if (ghostTime > 0 && --ghostTime == 0) {
            ghosts.forEach(Entity::discard);
            ghosts.clear();
        }

        long now = world.getDayTime() / 24000L;
        if (now != s.lastWorldDay) {
            if (s.lastWorldDay >= 0 && now > s.lastWorldDay && s.day < 56) s.day++;
            s.lastWorldDay = now;
            s.setDirty();
        }

        List<ServerPlayer> players = world.players();
        if (s.ending == FrostState.BAD) {
            if (ticks % 40 == 0)
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    p.setGameMode(GameType.SPECTATOR);
                    title(p, "§1Вечная зима");
                }
            return;
        }
        if (s.ending != 0 || players.isEmpty()) return;
        if (s.day > 55) {
            s.ending = FrostState.BAD;
            s.setDirty();
            TIMER.removeAllPlayers();
            BOSS_BAR.removeAllPlayers();
            return;
        }

        Warmth.tick(world, s.day, players, ticks);
        if (boss != null && boss.isAlive()) bossAbilities(world, players);
        scareSchedule(s, players, world.random);
        if (ticks % 20 != 0) return;

        if (s.day >= 6) world.setWeatherParameters(0, 6000, true, false);
        // С 41 дня почти вечная ночь (смене дней это не мешает)
        long time = world.getDayTime() % 24000L;
        if (s.day >= 41 && time > 1000 && time < 12500) world.setDayTime(world.getDayTime() - time + 12500);

        for (ServerPlayer p : players) atmosphere(world, s, p);
        buildStory(world, s, players.get(0));
        Events.tick(world, s, players.get(0));
        finale(world, s, players);
    }

    private static void atmosphere(ServerLevel w, FrostState s, ServerPlayer p) {
        RandomSource r = w.random;
        int day = s.day;
        BlockPos pos = p.blockPosition();

        // Снег и лёд вокруг игрока
        int tries = day < 11 ? 2 : day < 31 ? 8 : 20;
        for (int i = 0; i < tries; i++) {
            BlockPos top = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos.offset(r.nextInt(49) - 24, 0, r.nextInt(49) - 24));
            if (Guard.isPlayerChunk(s, top)) continue;
            if (day >= 6 && w.getBlockState(top.below()).is(Blocks.WATER) && day >= 26)
                w.setBlock(top.below(), Blocks.ICE.defaultBlockState(), 3);
            else if (w.getBlockState(top).isAir() && Blocks.SNOW.defaultBlockState().canSurvive(w, top))
                w.setBlock(top, Blocks.SNOW.defaultBlockState(), 3);
        }
        w.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 3, p.getZ(), Math.min(day * 4, 180), 10, 3, 10, 0.02);

        if (day >= 6 && r.nextInt(90) == 0) {
            Vec3 back = p.position().subtract(p.getLookAngle().scale(5));
            sound(w, BlockPos.containing(back), SoundEvents.SNOW_STEP, 1.5f, 0.7f);
        }
        if (day >= 16 && r.nextInt(140) == 0) sound(w, pos.offset(r.nextInt(12) - 6, 0, r.nextInt(12) - 6), ModSounds.WHISPER, 1f, 1f);
        if (day >= 11 && r.nextInt(120) == 0) sound(w, pos.offset(r.nextInt(30) - 15, 0, r.nextInt(30) - 15), SoundEvents.WOLF_HOWL, 1f, 0.5f);
        if (day >= 16 && r.nextInt(100) == 0) {
            // Силуэт вдалеке
            double a = r.nextDouble() * Math.PI * 2;
            BlockPos f = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.offset((int) (Math.cos(a) * 20), 0, (int) (Math.sin(a) * 20)));
            w.sendParticles(ParticleTypes.LARGE_SMOKE, f.getX(), f.getY() + 1.2, f.getZ(), 80, 0.2, 0.9, 0.2, 0);
        }
        if (day >= 21 && r.nextInt(150) == 0) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 0));
        if (day >= 31 && r.nextInt(180) == 0) p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
        if (day >= 31 && r.nextInt(100) == 0) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
        if (day >= 36 && r.nextInt(80) == 0) sound(w, pos, SoundEvents.WARDEN_HEARTBEAT, 1f, 0.8f);

        int limit = day >= 53 ? 5 : day >= 41 ? 3 : day >= 31 ? 1 : 0;
        if (r.nextInt(30) == 0 && w.getEntitiesOfClass(Stray.class, p.getBoundingBox().inflate(48), e -> e.getTags().contains(HUNTER_TAG)).size() < limit) {
            BlockPos at = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.offset(r.nextBoolean() ? 18 : -18, 0, r.nextInt(30) - 15));
            Stray hunter = EntityType.STRAY.spawn(w, at, EntitySpawnReason.EVENT);
            if (hunter != null) {
                hunter.addTag(HUNTER_TAG);
                hunter.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                hunter.setTarget(p);
            }
        }
    }

    /** Постройки появляются рядом с игроком на 11, 26 и 36 день. */
    private static void buildStory(ServerLevel w, FrostState s, ServerPlayer p) {
        int need = s.day >= 36 ? 3 : s.day >= 26 ? 2 : s.day >= 11 ? 1 : 0;
        if (s.structures >= need) return;
        double a = w.random.nextDouble() * Math.PI * 2;
        int distance = 45 + w.random.nextInt(60);
        int x = p.getBlockX() + (int) (Math.cos(a) * distance);
        int z = p.getBlockZ() + (int) (Math.sin(a) * distance);
        // Если место занято, через секунду попробуем другое
        if (!Guard.isFree(w, x, z, s.structures == 0 ? 5 : 7)) return;
        if (s.structures == 0) Structures.cabin(w, x, z, true);
        else if (s.structures == 1) Structures.obelisk(w, x, z);
        else Structures.spire(w, x, z);
        s.structures++;
        s.setDirty();
        sound(w, new BlockPos(x, p.getBlockY(), z), SoundEvents.BELL_BLOCK, 4f, 0.5f);
    }

    private static void finale(ServerLevel w, FrostState s, List<ServerPlayer> players) {
        if (s.day < 50) {
            TIMER.removeAllPlayers();
            return;
        }
        if (!s.envelopeGiven) {
            ServerPlayer p = players.get(0);
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
            sound(w, p.blockPosition(), SoundEvents.BELL_BLOCK, 3f, 0.5f);
            give(p, new ItemStack(ModItems.ENVELOPE));
            s.envelopeGiven = true;
            s.setDirty();
        }
        // Если конверт потерян или не прочитан, его текст приходит сам
        if (!s.envelopeOpened && s.day >= 52) {
            players.forEach(p -> p.sendSystemMessage(Component.literal(ModItems.LETTER).withStyle(ChatFormatting.AQUA)));
            s.envelopeOpened = true;
            s.setDirty();
        }
        if (!s.envelopeOpened) return;

        int left = 55 - s.day + 1;
        long time = w.getDayTime() % 24000L;
        TIMER.setName(Component.literal("Осталось дней: " + Math.min(left, 5)));
        TIMER.setProgress(Math.max(0f, Math.min(1f, (55 - s.day + 1 - time / 24000f) / 5f)));
        players.forEach(TIMER::addPlayer);

        int cx = CASTLE_X + s.castleDx, cz = CASTLE_Z + s.castleDz;
        ServerPlayer near = players.stream()
            .filter(p -> Math.abs(p.getX() - CASTLE_X) < 100 && Math.abs(p.getZ() - CASTLE_Z) < 100)
            .findFirst().orElse(null);
        if (near == null) {
            BOSS_BAR.removeAllPlayers();
            return;
        }
        if (!s.castleBuilt) {
            if (ticks % 200 != 0) return;
            int[][] spots = {{0, 0}, {64, 0}, {-64, 0}, {0, 64}, {0, -64}};
            for (int[] o : spots) {
                if (!Guard.isFree(w, CASTLE_X + o[0], CASTLE_Z + o[1], 28)) continue;
                cx = CASTLE_X + o[0];
                cz = CASTLE_Z + o[1];
                int y = Math.max(w.getSeaLevel() + 1, w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz));
                Structures.castle(w, new BlockPos(cx, y, cz));
                s.castleDx = o[0];
                s.castleDz = o[1];
                s.castleY = y;
                s.castleBuilt = true;
                s.setDirty();
                if (cx != CASTLE_X || cz != CASTLE_Z) {
                    String where = "Замок поднялся рядом: X " + cx + ", Z " + cz;
                    players.forEach(p -> p.sendSystemMessage(Component.literal(where)));
                }
                break;
            }
            if (!s.castleBuilt) {
                near.displayClientMessage(Component.literal("Замку мешают постройки"), true);
                return;
            }
        }
        if (s.day < 51 || Math.abs(near.getX() - cx) > 12 || Math.abs(near.getZ() - cz) > 12 || Math.abs(near.getY() - s.castleY) > 8) {
            if (boss != null && boss.isAlive()) BOSS_BAR.setProgress(boss.getHealth() / boss.getMaxHealth());
            return;
        }
        if (boss == null || boss.isRemoved()) {
            List<WitherSkeleton> found = w.getEntitiesOfClass(WitherSkeleton.class, near.getBoundingBox().inflate(40), e -> e.getTags().contains(BOSS_TAG));
            boss = found.isEmpty() ? spawnBoss(w, cx, s.castleY, cz) : found.get(0);
        }
        if (boss != null) {
            BOSS_BAR.setProgress(boss.getHealth() / boss.getMaxHealth());
            players.forEach(BOSS_BAR::addPlayer);
            boss.setTarget(near);
        }
    }

    /** Цикл способностей: ледяной взрыв, призыв слуг, рывок за спину. Ниже половины здоровья быстрее. */
    private static void bossAbilities(ServerLevel w, List<ServerPlayer> players) {
        ServerPlayer target = players.stream()
            .filter(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr(boss) < 900)
            .findFirst().orElse(null);
        if (target == null) return;
        boolean half = boss.getHealth() < boss.getMaxHealth() / 2;
        if (half && !enraged) {
            enraged = true;
            boss.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.38);
            title(target, "§bЗима злится");
            sound(w, boss.blockPosition(), SoundEvents.WARDEN_ROAR, 3f, 1.2f);
        }
        int cycle = half ? 300 : 450;
        int t = ++bossTime % cycle;
        if (t == cycle / 3 - 30) sound(w, boss.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, 3f, 1.5f);
        if (t > cycle / 3 - 30 && t < cycle / 3)
            w.sendParticles(ParticleTypes.SNOWFLAKE, boss.getX(), boss.getY() + 1, boss.getZ(), 15, 3, 0.2, 3, 0);
        if (t == cycle / 3) {
            w.sendParticles(ParticleTypes.EXPLOSION, boss.getX(), boss.getY() + 1, boss.getZ(), 8, 3, 1, 3, 0);
            for (ServerPlayer p : players) {
                if (p.distanceToSqr(boss) > 64 || p.isCreative() || p.isSpectator()) continue;
                p.hurtServer(w, w.damageSources().freeze(), 6f);
                p.knockback(1.5, boss.getX() - p.getX(), boss.getZ() - p.getZ());
                p.hurtMarked = true;
                Warmth.chill(p.getUUID(), 350);
            }
        }
        if (t == cycle * 2 / 3 && w.getEntitiesOfClass(Stray.class, boss.getBoundingBox().inflate(20), e -> e.getTags().contains(HUNTER_TAG)).size() < 4) {
            for (int side = -3; side <= 3; side += 6) {
                Stray minion = EntityType.STRAY.spawn(w, boss.blockPosition().offset(side, 0, 0), EntitySpawnReason.EVENT);
                if (minion != null) {
                    minion.addTag(HUNTER_TAG);
                    minion.setTarget(target);
                }
            }
        }
        if (t == cycle - 1) {
            Vec3 back = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
            BlockPos at = BlockPos.containing(back.x, target.getY(), back.z);
            if (w.getBlockState(at).isAir() && w.getBlockState(at.above()).isAir() && w.getBlockState(at.above(2)).isAir()) {
                boss.teleportTo(back.x, target.getY(), back.z);
                sound(w, at, SoundEvents.ENDERMAN_TELEPORT, 2f, 0.5f);
            }
        }
    }

    private static WitherSkeleton spawnBoss(ServerLevel w, int x, int floorY, int z) {
        BlockPos at = new BlockPos(x, floorY, z);
        WitherSkeleton b = EntityType.WITHER_SKELETON.spawn(w, at, EntitySpawnReason.EVENT);
        if (b == null) return null;
        b.addTag(BOSS_TAG);
        b.setCustomName(Component.literal("Хозяин Зимы"));
        b.setPersistenceRequired();
        b.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        b.getAttribute(Attributes.SCALE).setBaseValue(2.0);
        b.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3);
        b.setHealth(200);
        sound(w, at, ModSounds.ROAR, 4f, 1f);
        return b;
    }

    /** Один неожиданный скример на каждые 10 дней, в случайный день и момент. */
    private static void scareSchedule(FrostState s, List<ServerPlayer> players, RandomSource r) {
        int block = (s.day - 1) / 10;
        // Новый скример планируется, только когда прошлый уже случился: он не пропадает
        if (s.scareBlock < 0 || (s.scareDone && block > s.scareBlock)) {
            s.scareBlock = block;
            s.scareDay = Math.min(53, Math.max(s.day, block * 10 + 2 + r.nextInt(5)));
            s.scareDone = false;
            s.setDirty();
        }
        if (s.scareDone || s.day < s.scareDay) return;
        if (scareTimer < 0) scareTimer = 600 + r.nextInt(3000); // от 30 секунд до 3 минут
        if (scareTimer-- == 0) {
            players.forEach(Story::scare);
            s.scareDone = true;
            s.setDirty();
        }
    }

    public static void scare(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        Stray ghost = EntityType.STRAY.create(w, EntitySpawnReason.EVENT);
        if (ghost != null) {
            Vec3 at = p.position().add(look.scale(1.6));
            ghost.moveTo(at.x, at.y, at.z, p.getYRot() + 180, 0);
            ghost.setYHeadRot(p.getYRot() + 180);
            ghost.setNoAi(true);
            ghost.setInvulnerable(true);
            ghost.setSilent(true);
            w.addFreshEntity(ghost);
            ghosts.add(ghost);
            ghostTime = 25;
        }
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
        sound(w, p.blockPosition(), ModSounds.SCREAM, 2f, 1f);
        sound(w, p.blockPosition(), ModSounds.ROAR, 1.5f, 1.4f);
        title(p, "§4ОБЕРНИСЬ");
    }

    public static void goodEnding(MinecraftServer server) {
        FrostState s = end(server, FrostState.GOOD);
        if (s == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            title(p, "§6Солнце вернулось");
            armor(p, Items.NETHERITE_HELMET, "Шлем Рассвета");
            armor(p, Items.NETHERITE_CHESTPLATE, "Нагрудник Рассвета");
            armor(p, Items.NETHERITE_LEGGINGS, "Поножи Рассвета");
            armor(p, Items.NETHERITE_BOOTS, "Ботинки Рассвета");
        }
    }

    public static void secretEnding(ServerPlayer reader) {
        MinecraftServer server = reader.server;
        if (FrostState.get(server).day >= 50) return;
        for (Item clue : new Item[] {ModItems.CLUE_1, ModItems.CLUE_2, ModItems.CLUE_3}) {
            if (!reader.getInventory().contains(new ItemStack(clue))) return;
        }
        if (end(server, FrostState.SECRET) == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            title(p, "§bТы вспомнил");
            p.sendSystemMessage(Component.literal("Три голоса сложились в один. Хозяин Зимы вспомнил тепло, и конверт так никогда и не пришёл.").withStyle(ChatFormatting.AQUA));
            give(p, new ItemStack(ModItems.SUN_AMULET));
            give(p, new ItemStack(Items.TOTEM_OF_UNDYING));
        }
    }

    private static FrostState end(MinecraftServer server, int ending) {
        FrostState s = FrostState.get(server);
        if (s.ending != 0) return null;
        s.ending = ending;
        s.setDirty();
        TIMER.removeAllPlayers();
        BOSS_BAR.removeAllPlayers();
        ServerLevel w = server.overworld();
        w.setWeatherParameters(24000, 0, false, false);
        w.setDayTime(w.getDayTime() - w.getDayTime() % 24000L + 25000);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.removeAllEffects();
        return s;
    }

    public static void restore(MinecraftServer server) {
        FrostState s = FrostState.get(server);
        s.ending = 0;
        s.day = 50;
        s.lastWorldDay = server.overworld().getDayTime() / 24000L;
        s.setDirty();
        server.getPlayerList().getPlayers().forEach(p -> p.setGameMode(GameType.SURVIVAL));
    }

    private static void armor(ServerPlayer p, Item item, String name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(ChatFormatting.GOLD));
        stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        give(p, stack);
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    private static void sound(ServerLevel w, BlockPos at, SoundEvent sound, float volume, float pitch) {
        w.playSound(null, at, sound, SoundSource.AMBIENT, volume, pitch);
    }

    private static void title(ServerPlayer p, String text) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 30, 10));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(text)));
    }
}
