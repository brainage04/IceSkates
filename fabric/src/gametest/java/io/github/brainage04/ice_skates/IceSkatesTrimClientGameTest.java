package io.github.brainage04.ice_skates;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.minecraftmodconventions.ClientGameTestServers;
import io.github.brainage04.minecraftmodconventions.GameTestRecorderEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import org.jetbrains.annotations.Nullable;

/**
 * Photographs trimmed skates on a mannequin and compares the pattern's texture on the front, the
 * back and the outer sides with the place on the boot where it belongs.
 */
@SuppressWarnings("UnstableApiUsage") // Fabric marks its client GameTest API experimental
public final class IceSkatesTrimClientGameTest implements FabricClientGameTest {
    private static final int FLOOR = 100;
    private static final double STAND_X = 0.5D;
    private static final double STAND_Z = 0.5D;

    /** A player's model is 15/16 as large as its 16 pixels per block. */
    private static final double BLOCKS_PER_PIXEL = 0.9375D / 16;

    private static final double LEG_X = 1.9D;
    private static final double LEG_BOTTOM = 12.0D;

    private static final int PICTURE_SIZE = 800;
    private static final int FOV = 30;
    private static final double DISTANCE = 2.6D;
    private static final double EYE_HEIGHT = 0.5D;
    private static final int CAMERA_TICKS = 20;

    /** The sum over red, green and blue from which a pixel counts as covered by the trim. */
    private static final int COVERED = 60;

    /** The iron_darker palette is at least this much darker than iron, on the same sum. */
    private static final int DARKER = 60;

    private static final int GLINT = 3;

    /** The glint moves, so the trim's few pixels may lie under a dark part of it at first. */
    private static final int GLINT_PICTURES = 40;

    private static final int GLINT_TICKS = 5;

    private static final int FIRST_ROW_V = 26;
    private static final int COLUMNS = 4;
    private static final int[] SAMPLES = {20, 35, 50, 65, 80};

    /**
     * Farther from the edges on the sides of the instep and the toe: vanilla turns the legs a
     * little apart (HumanoidModel.java:225-228), which moves the toe by up to three pixels here.
     */
    private static final int[] FOOT_SAMPLES = {30, 40, 50, 60, 70};

    private static final int PERCENT = 100;
    private static final int LIGHT_GRAY = 0xD6E0F0;

    /**
     * The top and bottom of each row of pixels, down from the hip. The ankle band is between 0 and
     * 1.
     */
    private static final double[][] ROWS = {
        {3.6D, 4.4D},
        {5.2D, 6.217D},
        {6.217D, 7.233D},
        {7.233D, 8.25D},
        {8.25D, 10.95D},
        {10.95D, 12}
    };

    private static final double[][] BAND = {{4.4D, 5.2D}};
    private static final int FRONT_ROWS = 4;
    private static final double TOE_TOP = 9.9D;
    private static final double TRIM_SIDE = 2.6D;
    private static final double TRIM_MIDDLE = 2.05D;
    private static final double BAND_SIDE = 2.7D;
    private static final double INSTEP_TOP = 8.9D;
    private static final double INSTEP_FRONT = -6.6D;
    private static final double TOE_FRONT = -8.6D;
    private static final int TOE_SIDE_COLUMNS = 2;

    private static final int FRONT_U = 4;
    private static final int BACK_U = 12;

    /**
     * Turned from the front: straight, and far enough to show one side and any edge that sticks
     * out.
     */
    private static final double[] FRONT_VIEWS = {0.0D, 35.0D};

    private static final double[] BACK_VIEWS = {180.0D, 215.0D};

    private ClientGameTestContext context;
    private TestServerContext server;
    private double angle;

    @Override
    public void runTest(final ClientGameTestContext test) {
        if (GameTestRecorderEnvironment.isFilm()) {
            return;
        }
        this.context = test;
        final double[] before =
                test.computeOnClient(
                        client ->
                                new double[] {
                                    client.options.fov().get(),
                                    client.options.fovEffectScale().get(),
                                    client.options.glintStrength().get()
                                });
        test.runOnClient(
                client -> {
                    // film-setting: not filmed, and the picture's geometry needs a known lens
                    client.options.fov().set(FOV);
                    // film-setting: not filmed, and a flying spectator's view is wider
                    client.options.fovEffectScale().set(0.0D);
                    client.options.glintStrength().set(1.0D);
                });
        this.toggleHud();
        try {
            ClientGameTestServers.withDedicatedServer(
                    test, "IceSkates trim GameTest", this::checkOnServer);
        } finally {
            this.toggleHud();
            test.runOnClient(
                    client -> {
                        // film-setting: puts back what this test changed
                        client.options.fov().set((int) before[0]);
                        // film-setting: puts back what this test changed
                        client.options.fovEffectScale().set(before[1]);
                        client.options.glintStrength().set(before[2]);
                    });
        }
    }

    private void checkOnServer(final TestServerContext dedicatedServer) {
        this.server = dedicatedServer;
        this.server.runCommand("gamerule send_command_feedback false");
        // film-setting: not filmed, and the pictures are compared with each other
        this.server.runCommand("gamerule advance_time false");
        this.server.runCommand("gamerule spawn_mobs false");
        // film-setting: not filmed, and the pictures are compared with each other
        this.server.runCommand("time set noon");
        this.server.runCommand("fill -8 100 -8 8 100 8 gray_concrete");
        this.server.runCommand("gamemode spectator @a");
        this.server.runCommand(
                "summon mannequin %s %d %s {immovable:1b,hide_description:1b,Rotation:[0f,0f]}"
                        .formatted(STAND_X, FLOOR + 1, STAND_Z));
        this.look(0.0D);
        this.checkServerSkates();
        for (double view : FRONT_VIEWS) {
            this.look(view);
            this.checkPatterns(true);
        }
        for (double view : BACK_VIEWS) {
            this.look(view);
            this.checkPatterns(false);
        }
        this.look(0.0D);
        this.checkDecal();
        this.checkIron();
        this.checkGlint();
    }

    private void toggleHud() {
        // film-setting: not filmed, and the crosshair covers the boots
        this.context.runOnClient(client -> client.gui.hud.toggle());
    }

    private void checkPatterns(final boolean front) {
        final List<ResourceKey<TrimPattern>> patterns =
                this.context.computeOnClient(
                        client ->
                                List.copyOf(
                                        client.level
                                                .registryAccess()
                                                .lookupOrThrow(Registries.TRIM_PATTERN)
                                                .registryKeySet()));
        for (Item skates : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
            final int[] plain = this.photograph(new ItemStack(skates), "plain");
            for (ResourceKey<TrimPattern> pattern : patterns) {
                final Holder<TrimPattern> holder = this.pattern(pattern);
                final int[] trimmed =
                        this.photograph(
                                this.trimmed(skates, holder, TrimMaterials.REDSTONE),
                                pattern.identifier().getPath());
                this.checkPicture(skates, holder, plain, trimmed, front);
            }
        }
    }

    private void checkPicture(
            final Item skates,
            final Holder<TrimPattern> pattern,
            final int[] plain,
            final int[] trimmed,
            final boolean front) {
        final boolean[] texture = this.texture(pattern);
        final List<String> wrong = new ArrayList<>();
        this.forEachPoint(
                skates,
                front,
                (point, name) -> {
                    final boolean covered =
                            difference(plain[point.pixel()], trimmed[point.pixel()]) > COVERED;
                    final boolean expected = point.texel() >= 0 && texture[point.texel()];
                    if (covered != expected) {
                        wrong.add(name + (covered ? " is covered" : " is bare"));
                    }
                });
        if (!wrong.isEmpty()) {
            throw new AssertionError(
                    "%s on %s from %.0f degrees does not match the pattern at %d points: %s"
                            .formatted(
                                    pattern.value().assetId(),
                                    skates,
                                    this.angle,
                                    wrong.size(),
                                    wrong.subList(0, Math.min(wrong.size(), 8))));
        }
    }

    /** The trim shows on skates that the server put on, not only on the ones of this test. */
    private void checkServerSkates() {
        final Item skates = ModItems.iceSkates();
        final Holder<TrimPattern> coast = this.pattern(TrimPatterns.COAST);
        final int[] plain = this.photograph(new ItemStack(skates), "plain");
        this.server.runOnServer(
                minecraftServer -> {
                    final ItemStack stack = new ItemStack(skates);
                    stack.set(
                            DataComponents.TRIM,
                            new ArmorTrim(
                                    minecraftServer
                                            .registryAccess()
                                            .lookupOrThrow(Registries.TRIM_MATERIAL)
                                            .getOrThrow(TrimMaterials.REDSTONE),
                                    minecraftServer
                                            .registryAccess()
                                            .lookupOrThrow(Registries.TRIM_PATTERN)
                                            .getOrThrow(TrimPatterns.COAST)));
                    for (Entity entity : minecraftServer.overworld().getAllEntities()) {
                        if (entity.getType() == EntityTypes.MANNEQUIN) {
                            ((LivingEntity) entity).setItemSlot(EquipmentSlot.FEET, stack);
                        }
                    }
                });
        this.context.waitFor(
                client ->
                        mannequin(client)
                                .getItemBySlot(EquipmentSlot.FEET)
                                .has(DataComponents.TRIM));
        this.checkPicture(skates, coast, plain, this.photograph("ice", "server"), true);
    }

    /** A pattern that a data pack marks as a decal shows like any other. */
    private void checkDecal() {
        final Holder<TrimPattern> coast = this.pattern(TrimPatterns.COAST);
        final Holder<TrimPattern> decal =
                Holder.direct(new TrimPattern(coast.value().assetId(), Component.empty(), true));
        final Item skates = ModItems.iceSkates();
        this.checkPicture(
                skates,
                decal,
                this.photograph(new ItemStack(skates), "plain"),
                this.photograph(this.trimmed(skates, decal, TrimMaterials.REDSTONE), "decal"),
                true);
    }

    /** Undyed skates are as light as iron, so iron takes vanilla's darker palette on them. */
    private void checkIron() {
        final Holder<TrimPattern> flow = this.pattern(TrimPatterns.FLOW);
        for (Item skates : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
            final ItemStack undyed = this.trimmed(skates, flow, TrimMaterials.IRON);
            final ItemStack dyed = undyed.copy();
            dyed.set(DataComponents.DYED_COLOR, new DyedItemColor(LIGHT_GRAY));
            final int darker =
                    this.trimBrightness(skates, flow, this.photograph(dyed, "iron-dyed"))
                            - this.trimBrightness(
                                    skates, flow, this.photograph(undyed, "iron-undyed"));
            if (darker < DARKER) {
                throw new AssertionError(
                        "An iron trim on undyed %s must be darker than on dyed ones, but differs by %d"
                                .formatted(skates, darker));
            }
        }
    }

    /** The enchantment glint lies over the trim. */
    private void checkGlint() {
        final Holder<TrimPattern> flow = this.pattern(TrimPatterns.FLOW);
        for (Item skates : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
            final ItemStack trimmed = this.trimmed(skates, flow, TrimMaterials.REDSTONE);
            final ItemStack enchanted = trimmed.copy();
            enchanted.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            final int[] noGlint = this.photograph(trimmed, "no-glint");
            this.checkPicture(
                    skates, flow, this.photograph(new ItemStack(skates), "plain"), noGlint, true);
            final int bare = this.trimBrightness(skates, flow, noGlint);
            int brighter = 0;
            for (int i = 0; i < GLINT_PICTURES && brighter < GLINT; i++) {
                this.context.waitTicks(GLINT_TICKS);
                brighter =
                        this.trimBrightness(skates, flow, this.photograph(enchanted, "glint"))
                                - bare;
            }
            if (brighter < GLINT) {
                throw new AssertionError(
                        "The glint must lie over the trim of enchanted %s, but it adds %d"
                                .formatted(skates, brighter));
            }
        }
    }

    private int trimBrightness(
            final Item skates, final Holder<TrimPattern> pattern, final int[] picture) {
        final boolean[] texture = this.texture(pattern);
        final int[] sum = new int[2];
        this.forEachPoint(
                skates,
                true,
                (point, _) -> {
                    if (point.texel() >= 0 && texture[point.texel()]) {
                        sum[0] += difference(0, picture[point.pixel()]);
                        sum[1]++;
                    }
                });
        return sum[0] / sum[1];
    }

    /** Points on the front or the back of both boots, and on the outer side that the view shows. */
    private void forEachPoint(
            final Item skates, final boolean front, final BiConsumer<Point, String> check) {
        final double sole = skates == ModItems.iceSkates() ? 3.4D : 4.25D;
        for (int side : new int[] {-1, 1}) {
            for (int row = 0; row < ROWS.length; row++) {
                if (!front) {
                    this.across(sole, side, row, ROWS[row], TRIM_SIDE, BACK_U, check);
                } else if (row < FRONT_ROWS) {
                    this.across(sole, side, row, ROWS[row], -TRIM_SIDE, FRONT_U, check);
                } else {
                    final double top = Math.max(ROWS[row][0], TOE_TOP);
                    this.across(
                            sole,
                            side,
                            row,
                            new double[] {top, ROWS[row][1]},
                            TOE_FRONT,
                            FRONT_U,
                            check);
                }
            }
            this.across(sole, side, -1, BAND[0], front ? -BAND_SIDE : BAND_SIDE, 0, check);
        }
        if (this.angle % 180 != 0) {
            // The camera turns towards the left boot in front and the right boot behind.
            final int side = front ? 1 : -1;
            for (int row = 0; row < ROWS.length; row++) {
                this.along(
                        sole,
                        side,
                        row,
                        ROWS[row],
                        TRIM_SIDE,
                        TRIM_SIDE,
                        -TRIM_SIDE,
                        0,
                        SAMPLES,
                        check);
            }
            for (int row = FRONT_ROWS; row < ROWS.length; row++) {
                this.along(
                        sole,
                        side,
                        row,
                        new double[] {Math.max(ROWS[row][0], INSTEP_TOP), ROWS[row][1]},
                        TRIM_SIDE,
                        -TRIM_SIDE,
                        INSTEP_FRONT,
                        0,
                        FOOT_SAMPLES,
                        check);
                this.along(
                        sole,
                        side,
                        row,
                        new double[] {Math.max(ROWS[row][0], TOE_TOP), ROWS[row][1]},
                        TRIM_SIDE,
                        INSTEP_FRONT,
                        TOE_FRONT,
                        COLUMNS - TOE_SIDE_COLUMNS,
                        FOOT_SAMPLES,
                        check);
            }
            this.along(
                    sole, side, -1, BAND[0], BAND_SIDE, TRIM_SIDE, -TRIM_SIDE, 0, SAMPLES, check);
        }
    }

    private void across(
            final double sole,
            final int side,
            final int row,
            final double[] height,
            final double z,
            final int firstU,
            final BiConsumer<Point, String> check) {
        final double width = (TRIM_SIDE + TRIM_MIDDLE) / COLUMNS;
        for (int column = 0; column < COLUMNS; column++) {
            for (int sample : SAMPLES) {
                final double fromOuter = (column + sample / (double) PERCENT) * width;
                // The front's pixels run from the outer side inwards, the back's outwards.
                final int u = firstU + (firstU == BACK_U ? COLUMNS - 1 - column : column);
                this.point(
                        sole,
                        side * (LEG_X + TRIM_SIDE - fromOuter),
                        height,
                        z,
                        row,
                        u,
                        side,
                        check);
            }
        }
        // Where the boots meet, both show their innermost column.
        this.point(
                sole,
                0,
                height,
                z,
                row,
                firstU == BACK_U ? BACK_U : firstU + COLUMNS - 1,
                side,
                check);
    }

    private void along(
            final double sole,
            final int side,
            final int row,
            final double[] height,
            final double x,
            final double back,
            final double front,
            final int firstColumn,
            final int[] samples,
            final BiConsumer<Point, String> check) {
        final double width = (back - front) / (COLUMNS - firstColumn);
        for (int column = firstColumn; column < COLUMNS; column++) {
            for (int sample : samples) {
                // The outer side's pixels run from the back to the front.
                final double z = back - (column - firstColumn + sample / (double) PERCENT) * width;
                this.point(sole, side * (LEG_X + x), height, z, row, column, side, check);
            }
        }
    }

    private void point(
            final double sole,
            final double x,
            final double[] height,
            final double z,
            final int row,
            final int u,
            final int side,
            final BiConsumer<Point, String> check) {
        // Above the middle, where the buckles do not hide the front.
        final double y = height[0] + (height[1] - height[0]) * 0.35D;
        final double up = (LEG_BOTTOM + sole - y) * BLOCKS_PER_PIXEL - EYE_HEIGHT;
        final double radians = Math.toRadians(this.angle);
        final double east = x * BLOCKS_PER_PIXEL;
        final double south = -z * BLOCKS_PER_PIXEL;
        final double depth = DISTANCE - east * Math.sin(radians) - south * Math.cos(radians);
        final double right = east * Math.cos(radians) - south * Math.sin(radians);
        final double scale = PICTURE_SIZE / 2.0D / Math.tan(Math.toRadians(FOV / 2.0D)) / depth;
        final int pixelX = (int) (PICTURE_SIZE / 2.0D + right * scale);
        final int pixelY = (int) (PICTURE_SIZE / 2.0D - up * scale);
        check.accept(
                new Point(pixelY * PICTURE_SIZE + pixelX, row < 0 ? -1 : row * COLUMNS * 4 + u),
                "%s boot %s column %d (%d, %d)"
                        .formatted(
                                side < 0 ? "right" : "left",
                                row < 0 ? "ankle band" : "row " + row,
                                u,
                                pixelX,
                                pixelY));
    }

    /** Which of the pixels that vanilla draws on boots the pattern fills. */
    private boolean[] texture(final Holder<TrimPattern> pattern) {
        final String prefix = EquipmentClientInfo.LayerType.HUMANOID.trimAssetPrefix();
        final Identifier file =
                pattern.value()
                        .assetId()
                        .withPath(path -> "textures/" + prefix + "/" + path + ".png");
        try (InputStream stream =
                        this.context.computeOnClient(
                                client -> client.getResourceManager().open(file));
                NativeImage image = NativeImage.read(stream)) {
            final boolean[] filled = new boolean[ROWS.length * COLUMNS * 4];
            for (int i = 0; i < filled.length; i++) {
                filled[i] =
                        image.getPixel(i % (COLUMNS * 4), FIRST_ROW_V + i / (COLUMNS * 4)) >>> 24
                                != 0;
            }
            return filled;
        } catch (IOException exception) {
            throw new AssertionError("Cannot read " + file, exception);
        }
    }

    private int[] photograph(final ItemStack skates, final String name) {
        this.context.runOnClient(
                client -> mannequin(client).setItemSlot(EquipmentSlot.FEET, skates));
        return this.photograph(skates.is(ModItems.iceSkates()) ? "ice" : "roller", name);
    }

    private int[] photograph(final String kind, final String name) {
        this.context.waitTick();
        try (InputStream stream =
                        Files.newInputStream(
                                this.context.takeScreenshot(
                                        TestScreenshotOptions.of(
                                                        "trim-%s-%s-%.0f"
                                                                .formatted(kind, name, this.angle))
                                                .disableCounterPrefix()
                                                .withSize(PICTURE_SIZE, PICTURE_SIZE)));
                NativeImage image = NativeImage.read(stream)) {
            final int[] pixels = new int[PICTURE_SIZE * PICTURE_SIZE];
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = image.getPixel(i % PICTURE_SIZE, i / PICTURE_SIZE);
            }
            return pixels;
        } catch (IOException exception) {
            throw new AssertionError("Cannot read the picture of " + name, exception);
        }
    }

    private ItemStack trimmed(
            final Item skates,
            final Holder<TrimPattern> pattern,
            final ResourceKey<TrimMaterial> material) {
        final ItemStack stack = new ItemStack(skates);
        stack.set(
                DataComponents.TRIM,
                this.context.computeOnClient(
                        client ->
                                new ArmorTrim(
                                        client.level
                                                .registryAccess()
                                                .lookupOrThrow(Registries.TRIM_MATERIAL)
                                                .getOrThrow(material),
                                        pattern)));
        return stack;
    }

    private Holder<TrimPattern> pattern(final ResourceKey<TrimPattern> key) {
        return this.context.computeOnClient(
                client ->
                        client.level
                                .registryAccess()
                                .lookupOrThrow(Registries.TRIM_PATTERN)
                                .getOrThrow(key));
    }

    /** Looks level at the boots, turned from their front. */
    private void look(final double degrees) {
        this.angle = degrees;
        final double radians = Math.toRadians(degrees);
        this.server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer player =
                            minecraftServer.getPlayerList().getPlayers().getFirst();
                    player.teleportTo(
                            minecraftServer.overworld(),
                            STAND_X + Math.sin(radians) * DISTANCE,
                            FLOOR + 1 + EYE_HEIGHT - player.getEyeHeight(),
                            STAND_Z + Math.cos(radians) * DISTANCE,
                            Set.of(),
                            (float) (180.0D - degrees),
                            0.0F,
                            true);
                });
        this.context.waitFor(client -> mannequin(client) != null);
        this.context.waitTicks(CAMERA_TICKS);
    }

    private static @Nullable LivingEntity mannequin(final Minecraft client) {
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity.getType() == EntityTypes.MANNEQUIN) {
                return (LivingEntity) entity;
            }
        }
        return null;
    }

    private static int difference(final int first, final int second) {
        int sum = 0;
        for (int shift = 0; shift < 24; shift += 8) {
            sum += Math.abs((first >> shift & 0xFF) - (second >> shift & 0xFF));
        }
        return sum;
    }

    /** A point of the picture and the pixel of the pattern there, or -1 for the ankle band. */
    private record Point(int pixel, int texel) {}
}
