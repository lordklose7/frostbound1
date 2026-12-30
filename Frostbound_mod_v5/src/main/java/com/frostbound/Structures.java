package com.frostbound;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public class Structures {
    private static BlockPos surface(ServerLevel l, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    private static void set(ServerLevel l, BlockPos p, BlockState s) {
        if (l.getBlockEntity(p) == null) l.setBlock(p, s, 3);
    }

    private static void box(ServerLevel l, BlockPos o, int r, int height, BlockState wall, BlockState floor) {
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                set(l, o.offset(x, -1, z), floor);
                boolean edge = Math.abs(x) == r || Math.abs(z) == r;
                for (int y = 0; y < height; y++)
                    set(l, o.offset(x, y, z), edge ? wall : Blocks.AIR.defaultBlockState());
            }
    }

    private static void chest(ServerLevel l, BlockPos p, Item... loot) {
        if (l.getBlockEntity(p) != null) return; // чужой сундук не перезаписываем
        set(l, p, Blocks.CHEST.defaultBlockState());
        if (l.getBlockEntity(p) instanceof ChestBlockEntity c)
            for (int i = 0; i < loot.length; i++) c.setItem(i * 2, new ItemStack(loot[i]));
    }

    /** Заброшенная хижина с дырявыми стенами. */
    public static void village(ServerLevel l, int x, int z) {
        int[][] houses = {{-14, -10}, {13, -12}, {-12, 13}, {15, 9}, {0, -18}};
        for (int[] h : houses) cabin(l, x + h[0], z + h[1], false);
        BlockPos o = surface(l, x, z);
        box(l, o, 2, 1, Blocks.STONE_BRICKS.defaultBlockState(), Blocks.BLUE_ICE.defaultBlockState());
        set(l, o, Blocks.BLUE_ICE.defaultBlockState());
        set(l, o.above(), Blocks.SOUL_LANTERN.defaultBlockState());
    }

    public static void cabin(ServerLevel l, int x, int z, boolean clue) {
        BlockPos o = surface(l, x, z);
        box(l, o, 3, 4, Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState());
        for (int y = 0; y < 2; y++) set(l, o.offset(0, y, 3), Blocks.AIR.defaultBlockState());
        set(l, o.offset(3, 2, 1), Blocks.COBWEB.defaultBlockState());
        set(l, o.offset(-3, 3, -2), Blocks.AIR.defaultBlockState());
        set(l, o.offset(2, 0, 2), Blocks.SOUL_CAMPFIRE.defaultBlockState());
        if (clue) chest(l, o.offset(-2, 0, -2), ModItems.CLUE_1, ModItems.WARM_TEA, Items.BREAD);
        else chest(l, o.offset(-2, 0, -2), ModItems.WARM_TEA, Items.BREAD);
    }

    /** Чёрный обелиск. */
    public static void obelisk(ServerLevel l, int x, int z) {
        BlockPos o = surface(l, x, z);
        box(l, o, 3, 1, Blocks.AIR.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState());
        for (int y = 0; y < 12; y++) set(l, o.above(y), Blocks.OBSIDIAN.defaultBlockState());
        set(l, o.above(12), Blocks.SOUL_LANTERN.defaultBlockState());
        chest(l, o.offset(2, 0, 0), ModItems.CLUE_2, ModItems.WARM_TEA);
    }

    /** Огромный ледяной шпиль. */
    public static void spire(ServerLevel l, int x, int z) {
        BlockPos o = surface(l, x, z);
        for (int y = 0; y < 30; y++) {
            int r = 4 - y / 7;
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    if (Math.abs(dx) + Math.abs(dz) <= r) set(l, o.offset(dx, y, dz), Blocks.BLUE_ICE.defaultBlockState());
        }
        set(l, o.above(30), Blocks.SEA_LANTERN.defaultBlockState());
        chest(l, o.offset(5, 0, 0), ModItems.CLUE_3, ModItems.SUN_AMULET);
    }

    public static void castle(ServerLevel l, BlockPos o) {
        BlockState ice = Blocks.PACKED_ICE.defaultBlockState();
        BlockState blue = Blocks.BLUE_ICE.defaultBlockState();
        box(l, o, 26, 6, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.SNOW_BLOCK.defaultBlockState());
        for (int sx = -26; sx <= 26; sx += 26)
            for (int sz = -26; sz <= 26; sz += 26) {
                if (sx == 0 && sz >= 0) continue;
                for (int y = 0; y < 14; y++)
                    for (int dx = -1; dx <= 1; dx++)
                        for (int dz = -1; dz <= 1; dz++)
                            set(l, o.offset(sx + dx, y, sz + dz), y == 13 ? Blocks.SOUL_LANTERN.defaultBlockState() : ice);
            }
        for (int x = -3; x <= 3; x++)
            for (int y = 0; y < 6; y++) set(l, o.offset(x, y, 26), Blocks.AIR.defaultBlockState());
        box(l, o, 14, 12, ice, Blocks.SNOW_BLOCK.defaultBlockState());
        for (int i = -14; i <= 14; i += 2) {
            set(l, o.offset(i, 12, -14), blue);
            set(l, o.offset(i, 12, 14), blue);
            set(l, o.offset(-14, 9, i), blue);
            set(l, o.offset(14, 9, i), blue);
        }
        for (int sx = -14; sx <= 14; sx += 28)
            for (int sz = -14; sz <= 14; sz += 28)
                for (int y = 0; y < 24; y++)
                    for (int dx = -2; dx <= 2; dx++)
                        for (int dz = -2; dz <= 2; dz++)
                            set(l, o.offset(sx + dx, y, sz + dz), y == 23 ? Blocks.SEA_LANTERN.defaultBlockState() : blue);
        for (int x = -2; x <= 2; x++)
            for (int y = 0; y < 5; y++) set(l, o.offset(x, y, 14), Blocks.AIR.defaultBlockState());
        for (int z = -8; z <= 8; z += 8)
            for (int x = -8; x <= 8; x += 16) {
                for (int y = 0; y < 5; y++) set(l, o.offset(x, y, z), blue);
                set(l, o.offset(x, 5, z), Blocks.SOUL_LANTERN.defaultBlockState());
            }
        chest(l, o.offset(-11, 0, 11), ModItems.WARM_TEA, ModItems.WARM_TEA, Items.GOLDEN_APPLE, Items.IRON_SWORD);
        chest(l, o.offset(11, 0, 11), ModItems.SUN_AMULET, Items.COOKED_BEEF, Items.BOW);
    }
}
