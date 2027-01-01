package com.frostbound;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public class ModSounds {
    public static final SoundEvent WHISPER = add("whisper");
    public static final SoundEvent SCREAM = add("scream");
    public static final SoundEvent ROAR = add("roar");
    public static final SoundEvent CRACK = add("crack");
    public static final SoundEvent WIND = add("wind");
    public static final SoundEvent CRUNCH = add("crunch");
    public static final SoundEvent BLIZZARD = add("blizzard");
    public static final SoundEvent STINGER = add("stinger");
    public static final SoundEvent SPIDER = add("spider");
    public static final SoundEvent BEAST = add("beast");
    public static final SoundEvent HOWL = add("howl");
    public static final SoundEvent BREATH = add("breath");

    private static SoundEvent add(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("frostbound", name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() { }
}
