package com.frostbound;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.Level;

public class GiantSpider extends Spider {
    public GiantSpider(EntityType<? extends Spider> type, Level level) {
        super(type, level);
    }
}
