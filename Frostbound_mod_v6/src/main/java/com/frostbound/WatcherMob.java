package com.frostbound;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Смотритель: двигается, только пока на него не смотрят. */
public class WatcherMob extends Zombie {
    public WatcherMob(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide && !isNoAi()) {
            boolean watched = false;
            for (Player p : level().players()) {
                if (p.isSpectator() || p.distanceToSqr(this) > 4096) continue;
                Vec3 to = getEyePosition().subtract(p.getEyePosition()).normalize();
                if (p.getViewVector(1f).dot(to) > 0.85 && p.hasLineOfSight(this)) watched = true;
            }
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(watched ? 0.0 : 0.33);
            if (watched) {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
            }
        }
        super.aiStep();
    }
}
