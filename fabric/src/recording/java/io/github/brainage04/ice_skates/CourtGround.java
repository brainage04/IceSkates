package io.github.brainage04.ice_skates;

import io.github.brainage04.minecraftmodconventions.ClientGameTestScenes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

final class CourtGround {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int FOUNDATION_DEPTH = 6;

    private CourtGround() {}

    static void blendIntoTerrain(
            final ServerLevel level,
            final BlockPos.MutableBlockPos cursor,
            final int x,
            final int floorY,
            final int z) {
        final int surface = ClientGameTestScenes.topY(
                        level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (surface > floorY + 2) {
            for (int y = surface + 6; y >= floorY + 2; y--) {
                level.setBlock(cursor.set(x, y, z), Blocks.AIR.defaultBlockState(), FLAGS);
            }
            level.setBlock(
                    cursor.set(x, floorY + 1, z), Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS);
        } else if (surface < floorY - 1) {
            for (int y = surface; y < floorY; y++) {
                level.setBlock(cursor.set(x, y, z), Blocks.DIRT.defaultBlockState(), FLAGS);
            }
            level.setBlock(cursor.set(x, floorY, z), Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS);
        }
    }

    static void setColumn(
            final ServerLevel level,
            final BlockPos.MutableBlockPos cursor,
            final int x,
            final int floorY,
            final int z,
            final Block floor,
            final int clearHeight) {
        for (int y = floorY + clearHeight; y > floorY; y--) {
            if (!level.getBlockState(cursor.set(x, y, z)).isAir()) {
                level.setBlock(cursor, Blocks.AIR.defaultBlockState(), FLAGS);
            }
        }
        level.setBlock(cursor.set(x, floorY, z), floor.defaultBlockState(), FLAGS);
        for (int y = floorY - 1; y >= floorY - FOUNDATION_DEPTH; y--) {
            final BlockState below = level.getBlockState(cursor.set(x, y, z));
            if (!below.isAir() && below.getFluidState().isEmpty()) {
                break;
            }
            level.setBlock(cursor, Blocks.STONE.defaultBlockState(), FLAGS);
        }
    }
}
