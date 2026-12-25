package io.github.brainage04.ice_skates;

import io.github.brainage04.minecraftmodconventions.ClientGameTestScenes;
import io.github.brainage04.minecraftmodconventions.GalleryView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Turns a natural frozen ocean into a skating rink with a clear horizon. */
final class FrozenRink {
    private static final int FREEZE_RADIUS = 120;
    private static final int CLEAR_AHEAD = 220;
    private static final int CLEAR_BEHIND = 20;
    private static final int CLEAR_HALF_WIDTH = 170;
    private static final int ICEBERG_MAX_HEIGHT = 48;
    private static final int SHORE_SEARCH_RADIUS = 6;
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private FrozenRink() {}

    static void freeze(final ServerLevel level, final Vec3 centre) {
        final int seaY = level.getSeaLevel() - 1;
        final int cx = Mth.floor(centre.x);
        final int cz = Mth.floor(centre.z);
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        cx - FREEZE_RADIUS,
                        seaY,
                        cz - FREEZE_RADIUS,
                        cx + FREEZE_RADIUS,
                        seaY,
                        cz + FREEZE_RADIUS)) {
            if (Mth.square(pos.getX() - cx) + Mth.square(pos.getZ() - cz)
                    > FREEZE_RADIUS * FREEZE_RADIUS) {
                continue;
            }
            final BlockState surface = level.getBlockState(pos);
            final BlockState above = level.getBlockState(pos.above());
            final boolean snowed = above.is(Blocks.SNOW);
            final boolean open = surface.is(Blocks.WATER) || surface.is(Blocks.FROSTED_ICE);
            if (open && (above.isAir() || snowed)) {
                level.setBlock(pos, Blocks.ICE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            if (snowed && (open || surface.is(Blocks.ICE))) {
                level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Leaves the snowy land and mountains around the rink as they are. */
    static void clearIcebergs(final ServerLevel level, final Vec3 centre, final float yaw) {
        final Vec3 forward = GalleryView.forward(yaw);
        final Vec3 right = GalleryView.right(yaw);
        final int reach = Mth.ceil(Math.hypot(CLEAR_AHEAD, CLEAR_HALF_WIDTH));
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                final double along = dx * forward.x + dz * forward.z;
                final double across = Math.abs(dx * right.x + dz * right.z);
                if (along >= -CLEAR_BEHIND && along <= CLEAR_AHEAD && across <= CLEAR_HALF_WIDTH) {
                    clearColumn(level, Mth.floor(centre.x) + dx, Mth.floor(centre.z) + dz);
                }
            }
        }
    }

    private static void clearColumn(final ServerLevel level, final int x, final int z) {
        final int seaY = level.getSeaLevel() - 1;
        final int top =
                Math.min(
                        ClientGameTestScenes.topY(level, Heightmap.Types.MOTION_BLOCKING, x, z),
                        seaY + ICEBERG_MAX_HEIGHT);
        if (top <= seaY + 1) {
            return;
        }
        final BlockPos sea = new BlockPos(x, seaY, z);
        final Holder<Biome> biome = level.getBiome(sea.above());
        if (biome.is(Biomes.SNOWY_SLOPES)
                || biome.is(Biomes.GROVE)
                || biome.is(Biomes.FROZEN_PEAKS)
                || biome.is(Biomes.JAGGED_PEAKS)) {
            return;
        }
        final boolean ocean = isFrozenOcean(biome) || biome.is(Biomes.ICE_SPIKES);
        if (!ocean && !reachesOntoLand(level, sea, top)) {
            return;
        }
        boolean cleared = false;
        for (BlockPos pos : BlockPos.betweenClosed(sea.above(), sea.atY(top))) {
            final BlockState state = level.getBlockState(pos);
            if (isIceberg(state) || ocean && state.is(Blocks.SNOW)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
                cleared = true;
            }
        }
        final BlockState surface = level.getBlockState(sea);
        if (cleared
                && (isIceberg(surface) || surface.is(Blocks.SNOW) || surface.is(Blocks.WATER))) {
            level.setBlock(sea, Blocks.ICE.defaultBlockState(), SILENT);
        }
    }

    private static boolean reachesOntoLand(
            final ServerLevel level, final BlockPos sea, final int top) {
        boolean snow = false;
        for (BlockPos pos : BlockPos.betweenClosed(sea, sea.atY(top))) {
            final BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE)) {
                return true;
            }
            snow |= state.is(Blocks.SNOW_BLOCK) && pos.getY() > sea.getY();
        }
        return snow && nearFrozenOcean(level, sea.above());
    }

    private static boolean nearFrozenOcean(final ServerLevel level, final BlockPos pos) {
        for (int dx = -SHORE_SEARCH_RADIUS; dx <= SHORE_SEARCH_RADIUS; dx += 2) {
            for (int dz = -SHORE_SEARCH_RADIUS; dz <= SHORE_SEARCH_RADIUS; dz += 2) {
                if (isFrozenOcean(level.getBiome(pos.offset(dx, 0, dz)))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isFrozenOcean(final Holder<Biome> biome) {
        return biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN);
    }

    private static boolean isIceberg(final BlockState state) {
        return state.is(Blocks.PACKED_ICE)
                || state.is(Blocks.BLUE_ICE)
                || state.is(Blocks.ICE)
                || state.is(Blocks.SNOW_BLOCK);
    }
}
