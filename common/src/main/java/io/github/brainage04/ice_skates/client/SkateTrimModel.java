package io.github.brainage04.ice_skates.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.util.Unit;

/**
 * Lays the six rows of pixels that vanilla draws on boots over the worn skate's boot. Lengths are
 * in the leg's own space, where the boot's item model starts at the top of the sole ({@link
 * #SOLE}). Both kinds of skates have the same boot above it.
 */
public enum SkateTrimModel {
    ;

    private static final int TEXTURE_WIDTH = 64;
    private static final int TEXTURE_HEIGHT = 32;
    private static final int FIRST_ROW_V = 26;

    /** The pixels across each side of a boot. */
    private static final int COLUMNS = 4;

    private static final int TOE_SIDE_COLUMNS = 2;

    /** Between the boot's side at 2.5 and the ankle band and straps at 2.7, so those stay whole. */
    private static final float SIDE = 2.6F;

    /**
     * The inner sides stop inside the boot, or their edges would stand out as thin lines between
     * the two boots.
     */
    private static final float INNER_SIDE = 2.4F;

    /**
     * The front and back end just past the middle, where the boots meet, or one boot's trim would
     * show through the gaps in the other's. Vanilla's legs hang 1.9 from the middle and lean apart
     * by up to 0.1 at the toe (HumanoidModel.java:225-228).
     */
    private static final float MIDDLE = 2.05F;

    private static final float RIM = 3.6F;
    private static final float BAND_TOP = 4.4F;
    private static final float BAND_BOTTOM = 5.2F;
    private static final float STRAP_TOP = 8.25F;
    private static final float INSTEP_TOP = 8.9F;
    private static final float TOE_TOP = 9.9F;
    private static final float LAST_ROW_TOP = 10.95F;
    private static final float SOLE = 12.0F;

    private static final float INSTEP_FRONT = -6.6F;
    private static final float TOE_FRONT = -8.6F;
    private static final float INNER_TOE_FRONT = -8.4F;

    private static final List<Rows> SHAFT =
            List.of(
                    new Rows(0, 1, RIM, BAND_TOP),
                    new Rows(1, 3, BAND_BOTTOM, STRAP_TOP),
                    new Rows(4, 1, STRAP_TOP, LAST_ROW_TOP),
                    new Rows(5, 1, LAST_ROW_TOP, SOLE));
    private static final List<Rows> INSTEP =
            List.of(new Rows(4, 1, INSTEP_TOP, LAST_ROW_TOP), new Rows(5, 1, LAST_ROW_TOP, SOLE));
    private static final List<Rows> TOE =
            List.of(new Rows(4, 1, TOE_TOP, LAST_ROW_TOP), new Rows(5, 1, LAST_ROW_TOP, SOLE));

    public static final Model<Unit> RIGHT = create(false);
    public static final Model<Unit> LEFT = create(true);

    private static Model<Unit> create(final boolean left) {
        // Never a decal: that only draws where the trim touches the boot, and this one lies just
        // outside it.
        return new Model.Simple(
                new ModelPart(createCubes(left), Map.of()),
                texture -> RenderTypes.armorTrim(texture, false));
    }

    private static List<ModelPart.Cube> createCubes(final boolean left) {
        final List<ModelPart.Cube> cubes = new ArrayList<>();
        for (final Rows rows : SHAFT) {
            cubes.add(cube(left, rows, COLUMNS, SIDE, -SIDE, SIDE, Set.of(Direction.WEST)));
            cubes.add(
                    cube(
                            left,
                            rows,
                            COLUMNS,
                            SIDE,
                            -INNER_SIDE,
                            INNER_SIDE,
                            Set.of(Direction.EAST)));
            // The instep and the toe cover the front below the straps.
            final Set<Direction> faces =
                    rows.bottom() > STRAP_TOP
                            ? Set.of(Direction.SOUTH)
                            : Set.of(Direction.NORTH, Direction.SOUTH);
            cubes.add(cube(left, rows, COLUMNS, MIDDLE, -SIDE, SIDE, faces));
        }
        for (final Rows rows : INSTEP) {
            cubes.add(
                    cube(
                            left,
                            rows,
                            COLUMNS,
                            SIDE,
                            INSTEP_FRONT,
                            -SIDE,
                            Set.of(Direction.WEST, Direction.EAST)));
        }
        for (final Rows rows : TOE) {
            cubes.add(
                    cube(
                            left,
                            rows,
                            TOE_SIDE_COLUMNS,
                            SIDE,
                            TOE_FRONT,
                            INSTEP_FRONT,
                            Set.of(Direction.WEST)));
            cubes.add(
                    cube(
                            left,
                            rows,
                            TOE_SIDE_COLUMNS,
                            SIDE,
                            INNER_TOE_FRONT,
                            INSTEP_FRONT,
                            Set.of(Direction.EAST)));
            cubes.add(
                    cube(
                            left,
                            rows,
                            TOE_SIDE_COLUMNS,
                            MIDDLE,
                            TOE_FRONT,
                            INSTEP_FRONT,
                            Set.of(Direction.NORTH)));
        }
        return cubes;
    }

    /**
     * Some faces of a box from the outer side of the boot to {@code inner}. West is the outer side
     * of both boots, because mirroring swaps a cube's sides.
     */
    private static ModelPart.Cube cube(
            final boolean left,
            final Rows rows,
            final int sideColumns,
            final float inner,
            final float front,
            final float back,
            final Set<Direction> faces) {
        // A cube takes its pixels from its size before it grows.
        final float growX = (SIDE + inner - COLUMNS) / 2;
        final float growY = (rows.bottom() - rows.top() - rows.count()) / 2;
        final float growZ = (back - front - sideColumns) / 2;
        return new ModelPart.Cube(
                COLUMNS - sideColumns,
                FIRST_ROW_V + rows.first() - sideColumns,
                (left ? -inner : -SIDE) + growX,
                rows.top() + growY,
                front + growZ,
                COLUMNS,
                rows.count(),
                sideColumns,
                growX,
                growY,
                growZ,
                left,
                TEXTURE_WIDTH,
                TEXTURE_HEIGHT,
                faces);
    }

    /** Rows of the trim's pixels and the part of the boot they cover. */
    private record Rows(int first, int count, float top, float bottom) {}
}
