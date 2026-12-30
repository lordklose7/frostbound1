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

    private static SoundEvent add(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("frostbound", name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() { }
}
