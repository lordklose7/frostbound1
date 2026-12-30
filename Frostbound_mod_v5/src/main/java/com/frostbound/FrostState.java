package com.frostbound;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Всё, что сохраняется вместе с миром (файл data/frostbound.dat). */
public class FrostState extends SavedData {
    public static final int GOOD = 1, BAD = 2, SECRET = 3;
    private static final Factory<FrostState> FACTORY = new Factory<>(FrostState::new, FrostState::load, null);

    public int day = 1;
    public long lastWorldDay = -1;
    public int ending = 0;
    public int structures = 0;
    public int scareBlock = -1;
    public int scareDay = 0;
    public boolean scareDone = false;
    public boolean envelopeOpened = false;
    public boolean castleBuilt = false;
    public int lastEvent = 0;
    public boolean envelopeGiven = false;
    public int castleY = 0;
    public int castleDx = 0, castleDz = 0;
    public final java.util.Set<Long> builtChunks = new java.util.HashSet<>();

    public static FrostState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "frostbound");
    }

    private static FrostState load(CompoundTag t, HolderLookup.Provider r) {
        FrostState s = new FrostState();
        s.day = t.getInt("day");
        s.lastWorldDay = t.getLong("lastWorldDay");
        s.ending = t.getInt("ending");
        s.structures = t.getInt("structures");
        s.scareBlock = t.getInt("scareBlock");
        s.scareDay = t.getInt("scareDay");
        s.scareDone = t.getBoolean("scareDone");
        s.envelopeOpened = t.getBoolean("envelopeOpened");
        s.castleBuilt = t.getBoolean("castleBuilt");
        s.lastEvent = t.getInt("lastEvent");
        s.envelopeGiven = t.getBoolean("envelopeGiven");
        s.castleY = t.getInt("castleY");
        s.castleDx = t.getInt("castleDx");
        s.castleDz = t.getInt("castleDz");
        for (long c : t.getLongArray("builtChunks")) s.builtChunks.add(c);
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        t.putInt("day", day);
        t.putLong("lastWorldDay", lastWorldDay);
        t.putInt("ending", ending);
        t.putInt("structures", structures);
        t.putInt("scareBlock", scareBlock);
        t.putInt("scareDay", scareDay);
        t.putBoolean("scareDone", scareDone);
        t.putBoolean("envelopeOpened", envelopeOpened);
        t.putBoolean("castleBuilt", castleBuilt);
        t.putInt("lastEvent", lastEvent);
        t.putBoolean("envelopeGiven", envelopeGiven);
        t.putInt("castleY", castleY);
        t.putInt("castleDx", castleDx);
        t.putInt("castleDz", castleDz);
        t.putLongArray("builtChunks", builtChunks.stream().mapToLong(Long::longValue).toArray());
        return t;
    }
}
