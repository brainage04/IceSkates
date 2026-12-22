package io.github.brainage04.ice_skates;

import io.github.brainage04.minecraftmodconventions.ClientGameTestScenes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;

/** The skate park of the roller skating picture, built on the terrain it stands on. */
record SkatePark(
        ServerLevel level, BlockPos floor, Direction forward, Direction right) {
    private static final int HALF_WIDTH = 27;
    private static final int BACK_EXTENT = 8;
    private static final int FRONT_EXTENT = 54;
    static final int CLEAR_HEIGHT = 18;
    private static final int BLEND_MARGIN = 4;

    private static final Block TEAL = Blocks.CONCRETE.pick(DyeColor.CYAN);
    private static final Block COPPER =
            Blocks.CUT_COPPER.waxed().pick(WeatheringCopper.WeatherState.UNAFFECTED);
    private static final Block PATINA =
            Blocks.CUT_COPPER.waxed().pick(WeatheringCopper.WeatherState.WEATHERED);
    private static final Block TRIM = Blocks.POLISHED_DEEPSLATE;
    private static final int BAY = 4;

    void build() {
        this.deck();
        this.bowl();
        this.street();
        this.halfPipe(6, 18, 9, 21, 2, true);
        for (int r = 10; r <= 20; r++) {
            this.transition(3, r, this.forward, 2);
        }
        this.halfPipe(22, 42, 9, 25, 4, false);
        this.quarters();
        this.grandstand();
        this.lamp(8, -20, 0);
        this.lamp(20, 9, 0);
        this.lamp(34, -20, 0);
        this.lamp(44, 20, 0);
        this.lamp(52, -16, 4);
        this.lamp(52, 16, 4);
        final List<Feature> trees =
                this.level
                        .getBiome(this.floor.above())
                        .value()
                        .getGenerationSettings()
                        .features()
                        .stream()
                        .flatMap(step -> step.stream())
                        .flatMap(placed -> placed.value().getFeatures())
                        .map(Holder::value)
                        .filter(TreeFeature.class::isInstance)
                        .toList();
        ClientGameTestScenes.require(!trees.isEmpty(), "No native tree features for skate park at " + this.floor);
        this.plant(trees, 5, -23);
        this.plant(trees, 16, 24);
        this.plant(trees, 31, -24);
        this.plant(trees, 45, -24);
        this.plant(trees, 48, 23);
        this.plant(trees, 49, -21);
    }

    private void put(final int f, final int r, final int y, final BlockState state) {
        this.level.setBlock(
                this.floor.relative(this.forward, f).relative(this.right, r).above(y),
                state,
                Block.UPDATE_CLIENTS);
    }

    private void put(final int f, final int r, final int y, final Block block) {
        this.put(f, r, y, block.defaultBlockState());
    }

    private void post(
            final int f, final int r, final int bottom, final int top, final Block block) {
        for (int y = bottom; y <= top; y++) {
            this.put(f, r, y, block);
        }
    }

    private void deck() {
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        final int width = HALF_WIDTH + BLEND_MARGIN;
        for (int f = -BACK_EXTENT - BLEND_MARGIN;
                f <= FRONT_EXTENT + BLEND_MARGIN;
                f++) {
            for (int r = -width; r <= width; r++) {
                final int x =
                        this.floor.getX()
                                + this.forward.getStepX() * f
                                + this.right.getStepX() * r;
                final int z =
                        this.floor.getZ()
                                + this.forward.getStepZ() * f
                                + this.right.getStepZ() * r;
                final int end = Math.min(f + BACK_EXTENT, FRONT_EXTENT - f);
                final int side = HALF_WIDTH - Math.abs(r);
                final int edge = Math.min(Math.min(end, side), end + side - 5);
                if (edge < 0) {
                    CourtGround.blendIntoTerrain(this.level, cursor, x, this.floor.getY(), z);
                    continue;
                }
                final Block paving;
                if (edge == 0) {
                    paving = TRIM;
                } else if (edge <= 2) {
                    paving = Blocks.POLISHED_ANDESITE;
                } else if (Math.abs(r) == 5) {
                    paving = TEAL;
                } else if (Math.abs(r) == 6 || (f == 9 - Math.abs(r) && Math.abs(r) < 4)) {
                    paving = Blocks.SMOOTH_QUARTZ;
                } else if (Math.abs(r) < 5) {
                    paving = Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY);
                } else {
                    paving = Blocks.SMOOTH_STONE;
                }
                CourtGround.setColumn(
                        this.level, cursor, x, this.floor.getY(), z, paving, CLEAR_HEIGHT);
            }
        }
    }

    private void bowl() {
        final int radius = 7;
        final int depth = 3;
        for (int f = 6; f <= 26; f++) {
            for (int r = -20; r <= -6; r++) {
                final int df = f - 16;
                final int dr = r + 13;
                final int end = Math.max(0, Math.abs(df) - 3);
                final int ring = Mth.ceil(Math.sqrt(end * end + dr * dr));
                if (ring > radius) {
                    continue;
                }
                final Direction uphill =
                        end > Math.abs(dr)
                                ? (df > 0 ? this.forward : this.forward.getOpposite())
                                : (dr > 0 ? this.right : this.right.getOpposite());
                this.put(f, r, -depth - 1, Blocks.STONE);
                this.put(f, r, -depth, Blocks.SMOOTH_QUARTZ);
                this.post(f, r, 1 - depth, 0, Blocks.AIR);
                if (ring == radius) {
                    this.put(f, r, -2, Blocks.SMOOTH_QUARTZ);
                    this.put(f, r, -1, TEAL);
                    this.put(f, r, 0, TRIM);
                } else if (ring >= radius - 2) {
                    final int y = ring - radius;
                    this.post(f, r, 1 - depth, y - 1, Blocks.SMOOTH_QUARTZ);
                    this.put(
                            f,
                            r,
                            y,
                            Blocks.SMOOTH_QUARTZ_STAIRS
                                    .defaultBlockState()
                                    .setValue(StairBlock.FACING, uphill));
                } else if (ring == radius - 3) {
                    this.put(f, r, 1 - depth, Blocks.SMOOTH_QUARTZ_SLAB);
                }
            }
        }
    }

    private void street() {
        for (int r = -3; r <= 3; r++) {
            this.transition(14, r, this.forward, 1);
            this.transition(24, r, this.forward.getOpposite(), 1);
            for (int f = 16; f <= 22; f++) {
                this.put(f, r, 1, Math.abs(r) == 3 ? COPPER : Blocks.SMOOTH_STONE);
            }
        }
        for (int f = 16; f <= 22; f++) {
            this.put(f, 2, 2, railAlong(this.forward));
            this.put(f, 4, 1, TRIM);
            if (f > 16 && f < 22) {
                this.put(f, 4, 2, Blocks.POLISHED_DEEPSLATE_SLAB);
            }
        }
        for (int f = 6; f <= 11; f++) {
            this.put(f, -4, 1, railAlong(this.forward));
        }
        for (int r = -17; r <= -8; r++) {
            this.transition(31, r, this.forward, 2);
            this.transition(38, r, this.forward.getOpposite(), 2);
            this.put(34, r, 1, TRIM);
            this.put(35, r, 1, TRIM);
            this.put(34, r, 2, TEAL);
            this.put(35, r, 2, COPPER);
        }
    }

    private void transition(final int f, final int r, final Direction uphill, final int rise) {
        final int df =
                uphill == this.forward ? 1 : uphill == this.forward.getOpposite() ? -1 : 0;
        final int dr = uphill == this.right ? 1 : uphill == this.right.getOpposite() ? -1 : 0;
        this.put(f, r, 1, Blocks.SMOOTH_STONE_SLAB);
        final BlockState step =
                Blocks.SMOOTH_QUARTZ_STAIRS
                        .defaultBlockState()
                        .setValue(StairBlock.FACING, uphill);
        for (int h = 1; h <= rise; h++) {
            this.post(f + df * h, r + dr * h, 1, h - 1, TRIM);
            this.put(f + df * h, r + dr * h, h, step);
        }
    }

    private void halfPipe(
            final int near,
            final int far,
            final int left,
            final int rightEdge,
            final int rise,
            final boolean entryBank) {
        for (int r = left; r <= rightEdge; r++) {
            this.transition(near + rise + 2, r, this.forward.getOpposite(), rise);
            this.transition(far - rise - 2, r, this.forward, rise);
            for (int sign = -1; sign <= 1; sign += 2) {
                final int back = sign < 0 ? near : far;
                final boolean rib = (r - left) % BAY == 0;
                this.post(back - sign, r, 1, rise - 1, TEAL);
                this.put(back - sign, r, rise, COPPER);
                this.put(back, r, 1, TRIM);
                if (rib) {
                    this.post(back, r, 2, rise - 1, Blocks.STRIPPED_SPRUCE_LOG);
                }
                this.put(back, r, rise, Blocks.SMOOTH_STONE);
                if (!entryBank || back == far) {
                    this.put(back, r, rise + 1, railAlong(this.right));
                }
            }
        }
    }

    private void quarters() {
        for (int f = 28; f <= 33; f++) {
            this.transition(f, -18, this.right.getOpposite(), 2);
            this.put(f, -21, 1, TRIM);
            this.put(f, -21, 2, COPPER);
        }
        for (int f = 35; f <= 43; f++) {
            this.transition(f, -19, this.right.getOpposite(), 3);
            this.post(f, -23, 1, 2, TRIM);
            this.put(f, -23, 3, COPPER);
            this.put(f, -23, 4, railAlong(this.forward));
        }
        for (int r = -17; r <= 17; r++) {
            final int rise = Math.abs(r) < 6 ? 2 : 4;
            this.transition(50 - rise, r, this.forward, rise);
            for (int f = 51; f <= 53; f++) {
                this.post(f, r, 1, rise - 1, TRIM);
                this.put(f, r, rise, f == 51 ? COPPER : Blocks.SMOOTH_STONE);
            }
            this.put(53, r, rise + 1, railAlong(this.right));
        }
    }

    private void grandstand() {
        final BlockState seat =
                Blocks.SPRUCE_STAIRS
                        .defaultBlockState()
                        .setValue(StairBlock.FACING, this.right.getOpposite());
        for (int f = 12; f <= 24; f++) {
            for (int row = 0; row < 4; row++) {
                this.post(f, -22 - row, 1, row, TRIM);
                this.put(f, -22 - row, row + 1, seat);
            }
            this.post(f, -26, 1, 4, TRIM);
            this.put(f, -26, 5, railAlong(this.forward));
            if (f % BAY == 0) {
                this.post(f, -26, 5, 7, Blocks.STRIPPED_SPRUCE_LOG);
                this.post(f, -21, 1, 7, Blocks.STRIPPED_SPRUCE_LOG);
                this.put(
                        f,
                        -20,
                        7,
                        Blocks.WALL_BANNER
                                .pick(f % (2 * BAY) == 0 ? DyeColor.ORANGE : DyeColor.CYAN)
                                .defaultBlockState()
                                .setValue(WallBannerBlock.FACING, this.right));
                this.put(f, -22, 7, Blocks.SPRUCE_PLANKS);
                this.put(
                        f,
                        -22,
                        6,
                        Blocks.LANTERN
                                .defaultBlockState()
                                .setValue(LanternBlock.HANGING, true));
            }
        }
        for (int f = 11; f <= 25; f++) {
            for (int r = -27; r <= -20; r++) {
                final boolean eave = r == -20 || r == -27;
                this.put(f, r, 8, eave ? Blocks.DARK_OAK_SLAB : Blocks.SPRUCE_PLANKS);
                if (r >= -25 && r <= -22) {
                    this.put(f, r, 9, f % BAY == 0 ? COPPER : PATINA);
                }
            }
        }
    }

    private void lamp(final int f, final int r, final int base) {
        this.put(f, r, base + 1, TRIM);
        this.post(f, r, base + 2, base + 5, Blocks.SPRUCE_FENCE);
        this.put(f, r, base + 6, COPPER);
        this.put(f, r, base + 7, Blocks.POLISHED_DEEPSLATE_SLAB);
        for (int side = -1; side <= 1; side += 2) {
            this.put(f, r + side, base + 6, Blocks.DARK_OAK_PLANKS);
            this.put(
                    f,
                    r + side,
                    base + 5,
                    Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    private void plant(final List<Feature> trees, final int f, final int r) {
        for (int df = -3; df <= 3; df++) {
            for (int dr = -2; dr <= 2; dr++) {
                if (df * df + 2 * dr * dr <= 9) {
                    this.put(f + df, r + dr, 0, Blocks.GRASS_BLOCK);
                }
            }
        }
        final BlockPos pos =
                this.floor.relative(this.forward, f).relative(this.right, r).above();
        final RandomSource random = RandomSource.create(this.level.getSeed() ^ pos.asLong());
        final Feature tree = trees.get(random.nextInt(trees.size()));
        ClientGameTestScenes.require(
                tree.place(this.level, this.level.getChunkSource().getGenerator(), random, pos),
                "Could not grow skate park tree at " + pos);
    }

    private static BlockState railAlong(final Direction fwd) {
        final BlockState base = Blocks.IRON_BARS.defaultBlockState();
        if (fwd.getAxis() == Direction.Axis.Z) {
            return base.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
        }
        return base.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true);
    }
}
