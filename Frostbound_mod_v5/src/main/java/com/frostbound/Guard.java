package com.frostbound;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Защита построек игрока. */
public class Guard {
    /** Запоминаем участки (чанки), где игрок ставил блоки. */
    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world instanceof ServerLevel level && level == level.getServer().overworld()
                    && player.getItemInHand(hand).getItem() instanceof BlockItem) {
                FrostState s = FrostState.get(level.getServer());
                if (s.builtChunks.add(ChunkPos.asLong(hit.getBlockPos().relative(hit.getDirection())))) s.setDirty();
            }
            return InteractionResult.PASS;
        });
    }

    public static boolean isPlayerChunk(FrostState s, BlockPos pos) {
        return s.builtChunks.contains(ChunkPos.asLong(pos));
    }

    /** Свободно ли место: игрок здесь не строил и вокруг только природные блоки. */
    public static boolean isFree(ServerLevel l, int cx, int cz, int r) {
        FrostState s = FrostState.get(l.getServer());
        for (int x = cx - r; x <= cx + r; x++)
            for (int z = cz - r; z <= cz + r; z++) {
                l.getChunk(x >> 4, z >> 4);
                if (isPlayerChunk(s, new BlockPos(x, 0, z))) return false;
                int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                for (int y = top - 8; y <= top + 30; y++)
                    if (!isNatural(l.getBlockState(new BlockPos(x, y, z)))) return false;
            }
        return true;
    }

    private static boolean isNatural(BlockState b) {
        return b.isAir() || b.canBeReplaced()
            || b.is(BlockTags.DIRT) || b.is(BlockTags.SAND) || b.is(BlockTags.SNOW) || b.is(BlockTags.ICE)
            || b.is(BlockTags.BASE_STONE_OVERWORLD) || b.is(BlockTags.LEAVES) || b.is(BlockTags.OVERWORLD_NATURAL_LOGS)
            || b.is(BlockTags.FLOWERS) || b.is(BlockTags.COAL_ORES) || b.is(BlockTags.IRON_ORES) || b.is(BlockTags.COPPER_ORES)
            || b.is(Blocks.GRAVEL) || b.is(Blocks.CLAY) || b.is(Blocks.SANDSTONE);
    }
}
