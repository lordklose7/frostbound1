package com.frostbound;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public class FrostState extends SavedData {
    private static final Factory<FrostState> FACTORY = new Factory<>(FrostState::new, FrostState::load, null);

    public int day = 1;
    public long lastWorldDay = -1;
    public boolean finished = false;

    public static FrostState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "frostbound_nine");
    }

    private static FrostState load(CompoundTag t, HolderLookup.Provider r) {
        FrostState s = new FrostState();
        s.day = t.getInt("day");
        s.lastWorldDay = t.getLong("lastWorldDay");
        s.finished = t.getBoolean("finished");
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        t.putInt("day", day);
        t.putLong("lastWorldDay", lastWorldDay);
        t.putBoolean("finished", finished);
        return t;
    }
}
