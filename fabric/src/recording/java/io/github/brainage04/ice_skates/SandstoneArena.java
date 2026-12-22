package io.github.brainage04.ice_skates;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The sandstone and terracotta plaza of the melee picture. */
record SandstoneArena(ServerLevel level, BlockPos floor, Direction forward, Direction right) {
    private static final int HALF_WIDTH = 20;
    private static final int BACK_EXTENT = 12;
    private static final int FRONT_EXTENT = 30;
    private static final int CLEAR_HEIGHT = 16;
    private static final int CENTRE = 9;

    void build() {
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int f = -BACK_EXTENT; f <= FRONT_EXTENT; f++) {
            for (int r = -HALF_WIDTH; r <= HALF_WIDTH; r++) {
                final BlockPos pos = this.at(f, r, 0);
                CourtGround.setColumn(
                        this.level,
                        cursor,
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        paving(f, r),
                        CLEAR_HEIGHT);
            }
        }
        for (int r = -HALF_WIDTH; r <= HALF_WIDTH; r++) {
            if (Math.abs(r) > 5) {
                this.put(FRONT_EXTENT, r, 1, Blocks.SANDSTONE_WALL);
            }
        }
        for (int side : new int[] {-HALF_WIDTH, HALF_WIDTH}) {
            for (int f = -BACK_EXTENT + 2; f <= FRONT_EXTENT; f++) {
                this.put(f, side, 1, Blocks.SANDSTONE_WALL);
            }
            for (int f : new int[] {-4, 6, 16, 26, FRONT_EXTENT}) {
                this.pillar(f, side);
            }
        }
        this.pillar(FRONT_EXTENT, -6);
        this.pillar(FRONT_EXTENT, 6);
    }

    private static Block paving(final int f, final int r) {
        final boolean border =
                f == -BACK_EXTENT || f == FRONT_EXTENT || Math.abs(r) == HALF_WIDTH;
        final int fromCentre = Math.abs(f - CENTRE) + Math.abs(r);
        if (!border && (fromCentre == 12 || fromCentre == 13)) {
            return Blocks.TERRACOTTA;
        }
        if (border || Math.abs(r) == 6 || f == CENTRE) {
            return Blocks.CUT_SANDSTONE;
        }
        return (Math.abs(f) + Math.abs(r)) % 5 == 0 ? Blocks.SANDSTONE : Blocks.SMOOTH_SANDSTONE;
    }

    private void pillar(final int f, final int r) {
        this.put(f, r, 1, Blocks.CHISELED_SANDSTONE);
        this.put(f, r, 2, Blocks.CUT_SANDSTONE);
        this.put(f, r, 3, Blocks.TERRACOTTA);
        this.put(f, r, 4, Blocks.CUT_SANDSTONE);
        this.put(f, r, 5, Blocks.LANTERN);
    }

    private void put(final int f, final int r, final int y, final Block block) {
        this.level.setBlock(this.at(f, r, y), block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private BlockPos at(final int f, final int r, final int y) {
        return this.floor.relative(this.forward, f).relative(this.right, r).above(y);
    }
}
