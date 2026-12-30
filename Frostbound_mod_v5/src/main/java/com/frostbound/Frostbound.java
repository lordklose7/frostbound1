package com.frostbound;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class Frostbound implements ModInitializer {
    @Override
    public void onInitialize() {
        ModSounds.register();
        ModItems.register();
        Guard.register();
        ServerTickEvents.END_SERVER_TICK.register(Story::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Story.reset());
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity.getTags().contains(Story.BOSS_TAG) && entity.getServer() != null) {
                Story.goodEnding(entity.getServer());
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) -> dispatcher.register(
            Commands.literal("frostbound")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("day")
                    .executes(c -> say(c.getSource(), "День " + FrostState.get(c.getSource().getServer()).day))
                    .then(Commands.argument("value", IntegerArgumentType.integer(1, 56)).executes(c -> {
                        FrostState s = FrostState.get(c.getSource().getServer());
                        s.day = IntegerArgumentType.getInteger(c, "value");
                        s.lastWorldDay = c.getSource().getServer().overworld().getDayTime() / 24000L;
                        s.setDirty();
                        return say(c.getSource(), "Установлен день " + s.day);
                    })))
                .then(Commands.literal("scare").executes(c -> {
                    Story.scare(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("restore").executes(c -> {
                    Story.restore(c.getSource().getServer());
                    return say(c.getSource(), "Мир восстановлен, снова день 50");
                }))));
    }

    private static int say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
