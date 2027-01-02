package com.frostbound;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;

public class Frostbound implements ModInitializer {
    @Override
    public void onInitialize() {
        ModSounds.register();
        ModItems.register();
        ModEntities.register();
        ServerTickEvents.END_SERVER_TICK.register(Story::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Story.reset());

        // С 5 по 9 день спать нельзя
        EntitySleepEvents.ALLOW_SLEEPING.register((player, pos) -> {
            if (player instanceof ServerPlayer sp) {
                int day = FrostState.get(sp.server).day;
                if (day >= 5 && day <= 9) {
                    sp.displayClientMessage(Component.literal("§7Ты не можешь уснуть. Кто-то смотрит."), true);
                    return Player.BedSleepingProblem.OTHER_PROBLEM;
                }
            }
            return null;
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof Wolf wolf && !wolf.isTame() && !wolf.isBaby() && entity.level() instanceof ServerLevel level) {
                level.addFreshEntity(new ItemEntity(level, wolf.getX(), wolf.getY() + 0.3, wolf.getZ(),
                    new ItemStack(ModItems.WOLF_PELT, 1 + level.random.nextInt(2))));
            }
        });

        // Паук убил: скример
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p && source.getEntity() instanceof GiantSpider) Story.spiderDeath(p);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> Story.afterRespawn(newPlayer));

        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) -> dispatcher.register(
            Commands.literal("frostbound")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("day")
                    .executes(c -> say(c.getSource(), "День " + FrostState.get(c.getSource().getServer()).day))
                    .then(Commands.argument("value", IntegerArgumentType.integer(1, 10)).executes(c -> {
                        FrostState s = FrostState.get(c.getSource().getServer());
                        s.day = IntegerArgumentType.getInteger(c, "value");
                        s.lastWorldDay = c.getSource().getServer().overworld().getDayTime() / 24000L;
                        s.setDirty();
                        return say(c.getSource(), "Установлен день " + s.day);
                    })))
                .then(Commands.literal("scare").executes(c -> {
                    Story.scare(c.getSource().getPlayerOrException());
                    return 1;
                }))));
    }

    private static int say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
