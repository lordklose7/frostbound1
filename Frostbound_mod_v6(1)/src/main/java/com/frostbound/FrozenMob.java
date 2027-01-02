package com.frostbound;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

/** Замёрзший: бывший житель этого мира. */
public class FrozenMob extends Zombie {
    public FrozenMob(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }
}
