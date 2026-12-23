package io.github.brainage04.ice_skates;

import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.minecraftmodconventions.ClientGameTestScenes;
import io.github.brainage04.minecraftmodconventions.GalleryBot;
import io.github.brainage04.minecraftmodconventions.GalleryKit;
import io.github.brainage04.minecraftmodconventions.GalleryView;
import io.github.brainage04.minecraftmodconventions.NaturalGallery;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Takes the five store pictures of IceSkates. */
@SuppressWarnings("UnstableApiUsage") // Fabric marks its client GameTest API experimental
public final class IceSkatesNaturalGallery implements FabricClientGameTest {
    private static final String CLOSEUP = "01-ice-skates-closeup";
    private static final String FROZEN_OCEAN = "02-frozen-ocean-ice-skating";
    private static final String SKATE_PARK = "03-skate-park-roller-skating";
    private static final String ICE_RANGED = "04-ice-skating-ranged-combat";
    private static final String ROLLER_MELEE = "05-roller-skating-melee-combat";

    private static final List<String> SKATERS =
            List.of("156ee", "d3rLord3", "Deluxe_Dave", "GodsBoomm", "Hyeoni777");

    // The places are picked for the frozen-icy-cliff-falls world in gallery-worlds.json.
    private static final GalleryView CLOSEUP_SITE =
            new GalleryView(-1647.5D, 63.0D, -5199.5D, 180.0F, -11.5F);
    private static final GalleryView OCEAN_SITE =
            new GalleryView(-2191.5D, 63.0D, 4528.5D, 150.0F, 10.5F);
    private static final GalleryView PARK_SITE =
            new GalleryView(496.5D, 69.0D, -335.5D, 180.0F, 16.5F);
    private static final GalleryView RANGED_SITE =
            new GalleryView(-1271.5D, 63.0D, 3880.5D, 60.0F, 0.0F);
    private static final GalleryView MELEE_SITE =
            new GalleryView(-2223.5D, 79.0D, 896.5D, 0.0F, 4.0F);

    private static final int CLOSEUP_POSE_TICKS = 4;
    private static final int OCEAN_TICKS = 18;
    private static final int PARK_TICKS = 16;
    private static final int RANGED_TICKS = 13;
    private static final int ARROW_FLIGHT_TICKS = 5;
    private static final float ARROW_SPEED = 2.1F;
    private static final double ARROW_NOCK_DISTANCE = 1.4D;
    private static final int MELEE_TICKS = 12;
    private static final int SWING_TICKS = 2;
    private static final double TORSO_HEIGHT = 1.15D;
    private static final double COAST_STEP_DIVISOR = 16.0D;
    private static final int ROLLER_DUST_COLOR = 0x0F0F0F;

    private NaturalGallery gallery;
    private List<GalleryBot> bots;

    @Override
    public void runTest(final ClientGameTestContext context) {
        NaturalGallery.run(
                context,
                Difficulty.PEACEFUL,
                level -> {
                    new SkatePark(
                                    level,
                                    BlockPos.containing(PARK_SITE.position()).below(),
                                    Direction.NORTH,
                                    Direction.EAST)
                            .build();
                    new SandstoneArena(
                                    level,
                                    BlockPos.containing(MELEE_SITE.position()).below(),
                                    Direction.SOUTH,
                                    Direction.WEST)
                            .build();
                    // The client times out when this runs after it joined.
                    clearRink(level, CLOSEUP_SITE);
                    clearRink(level, oceanHero());
                    FrozenRink.freeze(level, rangedHero().position());
                    return CLOSEUP_SITE;
                },
                this::takePictures);
    }

    private void takePictures(final NaturalGallery session) {
        this.gallery = session;
        this.bots = this.gallery.join(SKATERS.stream().map(this.gallery.roster()::friend).toList());
        if (this.gallery.wants(CLOSEUP)) {
            this.closeup();
        }
        if (this.gallery.wants(FROZEN_OCEAN)) {
            this.frozenOcean();
        }
        if (this.gallery.wants(SKATE_PARK)) {
            this.skatePark();
        }
        if (this.gallery.wants(ICE_RANGED)) {
            this.iceRanged();
        }
        if (this.gallery.wants(ROLLER_MELEE)) {
            this.rollerMelee();
        }
    }

    private void closeup() {
        final GalleryView view =
                new GalleryView(CLOSEUP_SITE.position(), 0.0F, CLOSEUP_SITE.pitch());
        final GalleryView friendView = view.movedTo(view.at(-0.08D, 1.52D, 0.0D));
        final ServerPlayer friend = this.bots.getFirst().player();
        this.gallery.onServer(
                viewer -> {
                    this.gallery.clearScene(viewer.level(), CLOSEUP_SITE.position());
                    iceKit().vitals(20.0F, 20, 27, 0.62F, 0.0F).equip(viewer);
                    view.place(viewer);
                    iceKit().equip(friend);
                    friend.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.rollerSkates()));
                    trimSkates(viewer, TrimMaterials.GOLD);
                    trimSkates(friend, TrimMaterials.REDSTONE);
                    friend.setGameMode(GameType.SURVIVAL);
                    friendView.place(friend);
                });
        this.gallery.cameraDistance(4.15D);
        this.gallery.look(view, CameraType.THIRD_PERSON_FRONT);
        this.gallery.settle();
        final ClientGameTestContext context = this.gallery.context();
        context.getInput().holdKey(options -> options.keyShift);
        try {
            for (int tick = 0; tick < CLOSEUP_POSE_TICKS; tick++) {
                final Vec3 camera =
                        context.computeOnClient(
                                client -> client.gameRenderer.mainCamera().position());
                this.gallery.onServer(_ -> crouchFacing(this.bots.getFirst(), camera));
                this.gallery.turnClient(view);
                context.waitTick();
            }
            context.runOnClient(client -> client.particleEngine.clearParticles());
            this.capture(CLOSEUP);
        } finally {
            context.getInput().releaseKey(options -> options.keyShift);
        }
    }

    private static void crouchFacing(final GalleryBot bot, final Vec3 point) {
        final ServerPlayer player = bot.player();
        player.setShiftKeyDown(true);
        player.setPose(Pose.CROUCHING);
        final Vec3 eye = player.position().add(0.0D, player.getEyeHeight(Pose.CROUCHING), 0.0D);
        new GalleryView(
                        player.position(),
                        GalleryView.yawTowards(eye, point),
                        GalleryView.pitchTowards(eye, point))
                .place(player);
        bot.sync();
    }

    private void frozenOcean() {
        final GalleryView hero = oceanHero();
        final List<Skater> skaters =
                List.of(
                        this.iceSkater(
                                0, hero, 15.0D, -3.5D, 11.5D, -10.5D, EnumAction.USE_MAIN_HAND),
                        this.iceSkater(
                                1, hero, 11.5D, 4.5D, 14.5D, 12.5D, EnumAction.USE_MAIN_HAND),
                        this.iceSkater(2, hero, 29.0D, -2.0D, 19.0D, -6.0D, EnumAction.SKATE),
                        this.iceSkater(3, hero, 30.0D, 4.0D, 22.0D, 9.5D, EnumAction.USE_MAIN_HAND),
                        this.iceSkater(4, hero, 21.0D, -19.0D, 30.0D, -12.5D, EnumAction.SKATE));
        this.gallery.cameraDistance(4.6D);
        this.stage(
                hero.movedTo(hero.at(-4.8D, 0.0D, 0.0D)),
                CameraType.THIRD_PERSON_BACK,
                skaters,
                viewer -> {
                    this.gallery.clearScene(viewer.level(), hero.position());
                    return iceKit().selected(1).vitals(18.0F, 18, 14, 0.35F, 0.0F);
                });
        this.whileSkating(
                skaters,
                () -> {
                    this.skate(skaters, OCEAN_TICKS, false);
                    this.capture(FROZEN_OCEAN);
                });
    }

    private void skatePark() {
        final GalleryView park = PARK_SITE;
        final List<Skater> skaters =
                List.of(
                        this.parkSkater(
                                0,
                                park.at(18.5D, -13.5D, -3.0D),
                                park.at(24.0D, -12.0D, -1.0D),
                                -6.0F),
                        this.parkSkater(
                                1, park.at(11.5D, 13.5D, 0.0D), park.at(15.0D, 12.0D, 1.0D), -6.0F),
                        this.parkSkater(
                                2, park.at(16.0D, -2.5D, 1.0D), park.at(21.0D, -1.5D, 1.0D), 2.0F),
                        this.parkSkater(
                                3,
                                park.at(32.5D, 13.5D, 0.0D),
                                park.at(38.0D, 12.0D, 2.0D),
                                -10.0F),
                        this.parkSkater(
                                4,
                                park.at(39.5D, -11.5D, 0.0D),
                                park.at(42.5D, -3.5D, 0.0D),
                                2.0F));
        this.gallery.cameraDistance(6.0D);
        this.stage(
                park.movedTo(park.at(-1.1D, 0.0D, 0.0D)),
                CameraType.THIRD_PERSON_BACK,
                skaters,
                viewer -> {
                    this.gallery.clearScene(viewer.level(), park.position());
                    return rollerKit().vitals(20.0F, 19, 8, 0.78F, 0.0F);
                });
        this.whileSkating(
                skaters,
                () -> {
                    this.skateOnGround(skaters);
                    this.capture(SKATE_PARK);
                });
    }

    private void iceRanged() {
        final GalleryView hero = rangedHero();
        final Vec3 opponent = hero.at(17.5D, 0.0D, 0.0D);
        final Vec3 leftNear = hero.at(20.0D, -15.5D, 0.0D);
        final Vec3 leftFar = hero.at(28.5D, -7.5D, 0.0D);
        final Vec3 rightFar = hero.at(28.5D, 7.5D, 0.0D);
        final Vec3 rightNear = hero.at(20.0D, 15.5D, 0.0D);
        final List<Skater> skaters =
                List.of(
                        this.archer(0, hero.at(22.5D, 1.8D, 0.0D), opponent),
                        this.archer(1, hero.at(17.0D, -21.0D, 0.0D), leftNear),
                        this.archer(2, hero.at(34.0D, -4.0D, 0.0D), leftFar),
                        this.archer(3, hero.at(34.0D, 4.0D, 0.0D), rightFar),
                        this.archer(4, hero.at(17.0D, 21.0D, 0.0D), rightNear));
        this.stage(
                hero.movedTo(hero.at(-3.4D, 0.0D, 0.0D)),
                CameraType.FIRST_PERSON,
                skaters,
                viewer -> {
                    this.gallery.clearScene(viewer.level(), hero.position());
                    return iceKit().selected(2).vitals(14.0F, 17, 31, 0.48F, 4.0F);
                });
        this.gallery.context().getInput().holdKey(options -> options.keyUse);
        try {
            this.whileSkating(
                    skaters,
                    () -> {
                        this.skate(skaters, RANGED_TICKS, false);
                        this.gallery.onServer(viewer -> this.shootArrows(viewer, hero));
                        this.skate(skaters, ARROW_FLIGHT_TICKS, true);
                        this.gallery.clearHud();
                        this.gallery.aimAt(this.bots.getFirst().player(), TORSO_HEIGHT);
                        this.capture(ICE_RANGED);
                    });
        } finally {
            this.gallery.context().getInput().releaseKey(options -> options.keyUse);
        }
    }

    private void shootArrows(final ServerPlayer viewer, final GalleryView hero) {
        final ServerPlayer opponent = this.bots.getFirst().player();
        final GalleryView from = hero.movedTo(viewer.position());
        shoot(
                viewer,
                from.at(5.8D, 0.35D, Avatar.DEFAULT_EYE_HEIGHT - 0.15D),
                opponent.position().add(0.0D, TORSO_HEIGHT + 0.15D, 0.0D),
                false);
        shoot(
                opponent,
                hero.movedTo(opponent.position())
                        .at(0.0D, -0.65D, Avatar.DEFAULT_EYE_HEIGHT + 0.05D),
                from.at(5.5D, -1.4D, Avatar.DEFAULT_EYE_HEIGHT + 0.25D),
                true);
        shootAt(this.bots.get(1).player(), this.bots.get(2).player(), false);
        shootAt(this.bots.get(3).player(), this.bots.get(4).player(), true);
    }

    private static void shootAt(
            final ServerPlayer shooter, final ServerPlayer target, final boolean spectral) {
        shoot(
                shooter,
                shooter.position().add(0.0D, Avatar.DEFAULT_EYE_HEIGHT + 0.1D, 0.0D),
                target.position().add(0.0D, Avatar.DEFAULT_EYE_HEIGHT + 0.45D, 0.0D),
                spectral);
    }

    private static void shoot(
            final ServerPlayer shooter, final Vec3 from, final Vec3 to, final boolean spectral) {
        final Vec3 nock = from.add(to.subtract(from).normalize().scale(ARROW_NOCK_DISTANCE));
        ClientGameTestScenes.shootArrow(shooter.level(), shooter, nock, to, ARROW_SPEED, spectral);
    }

    private void rollerMelee() {
        final GalleryView hero = MELEE_SITE.movedTo(MELEE_SITE.at(1.0D, 0.0D, 0.0D));
        final Vec3 opponent = hero.at(3.8D, 0.0D, 0.0D);
        final Vec3 leftNear = hero.at(11.0D, -8.2D, 0.0D);
        final Vec3 leftFar = hero.at(12.8D, -4.8D, 0.0D);
        final Vec3 rightFar = hero.at(12.5D, 4.8D, 0.0D);
        final Vec3 rightNear = hero.at(11.2D, 8.4D, 0.0D);
        final List<Skater> fighters =
                List.of(
                        this.fighter(
                                0, hero.at(6.0D, -1.2D, 0.0D), opponent, EnumAction.RAISE_SHIELD),
                        this.fighter(1, hero.at(9.4D, -10.8D, 0.0D), leftNear, EnumAction.SKATE),
                        this.fighter(
                                2, hero.at(14.4D, -2.4D, 0.0D), leftFar, EnumAction.RAISE_SHIELD),
                        this.fighter(3, hero.at(10.9D, 2.4D, 0.0D), rightFar, EnumAction.SKATE),
                        this.fighter(4, hero.at(12.6D, 10.8D, 0.0D), rightNear, EnumAction.SKATE));
        final List<Skater> skaters =
                List.of(
                        fighters.get(0),
                        fighters.get(1).facing(fighters.get(2), SWING_TICKS),
                        fighters.get(2).facing(fighters.get(1), SWING_TICKS),
                        fighters.get(3).facing(fighters.get(4), SWING_TICKS),
                        fighters.get(4).facing(fighters.get(3), SWING_TICKS));
        this.stage(
                hero.movedTo(hero.at(-2.8D, 0.0D, 0.0D)),
                CameraType.FIRST_PERSON,
                skaters,
                viewer -> {
                    this.gallery.clearScene(viewer.level(), MELEE_SITE.position());
                    return rollerKit().vitals(15.0F, 16, 19, 0.85F, 2.0F);
                });
        this.whileSkating(
                skaters,
                () -> {
                    this.skate(skaters, MELEE_TICKS, false);
                    this.gallery.onServer(this::clash);
                    this.gallery.context().runOnClient(client -> swing(client.player));
                    this.skate(skaters, SWING_TICKS, true);
                    this.gallery.clearHud();
                    this.gallery.aimAt(this.bots.getFirst().player(), TORSO_HEIGHT);
                    this.capture(ROLLER_MELEE);
                });
    }

    private void clash(final ServerPlayer viewer) {
        swing(viewer);
        swing(this.bots.get(3).player());
        swing(this.bots.get(4).player());
        spark(viewer, this.bots.get(0).player(), 0.65D);
        spark(this.bots.get(1).player(), this.bots.get(2).player(), 0.52D);
        spark(this.bots.get(3).player(), this.bots.get(4).player(), 0.50D);
    }

    private static void swing(final Player player) {
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }

    private static void spark(
            final ServerPlayer attacker, final ServerPlayer target, final double share) {
        final Vec3 at =
                attacker.position().lerp(target.position(), share).add(0.0D, TORSO_HEIGHT, 0.0D);
        attacker.level()
                .sendParticles(
                        ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        attacker.level()
                .sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 9, 0.35D, 0.25D, 0.35D, 0.12D);
    }

    private static GalleryView oceanHero() {
        return OCEAN_SITE.movedTo(OCEAN_SITE.at(4.0D, 0.0D, 0.0D));
    }

    private static GalleryView rangedHero() {
        return RANGED_SITE.movedTo(RANGED_SITE.at(3.0D, 0.0D, 0.0D));
    }

    private static void clearRink(final ServerLevel level, final GalleryView site) {
        FrozenRink.freeze(level, site.position());
        FrozenRink.clearIcebergs(level, site.position(), site.yaw());
    }

    private void stage(
            final GalleryView start,
            final CameraType camera,
            final List<Skater> skaters,
            final Function<ServerPlayer, GalleryKit> prepare) {
        this.gallery.onServer(
                viewer -> {
                    viewer.setGameMode(GameType.SURVIVAL);
                    final GalleryKit kit = prepare.apply(viewer);
                    kit.equip(viewer);
                    start.place(viewer);
                    for (Skater skater : skaters) {
                        final ServerPlayer player = skater.bot().player();
                        player.setGameMode(GameType.SURVIVAL);
                        kit.equip(player);
                        skater.at(skater.start()).place(player);
                    }
                    this.trimEveryone(viewer);
                    skaters.forEach(skater -> skater.bot().sync());
                });
        this.gallery.look(start, camera);
        this.gallery.settle();
        this.gallery.onServer(_ -> skaters.forEach(skater -> skater.bot().sync()));
    }

    private void whileSkating(final List<Skater> skaters, final Runnable action) {
        final ClientGameTestContext context = this.gallery.context();
        context.getInput().holdKey(options -> options.keyUp);
        try {
            this.gallery.onServer(_ -> skaters.forEach(Skater::act));
            action.run();
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
    }

    /** Moves the skaters along their lines, or lets them coast on at that speed. */
    private void skate(final List<Skater> skaters, final int ticks, final boolean coast) {
        for (int step = 1; step <= ticks; step++) {
            final double progress = (double) step / ticks;
            final boolean trail = step % 2 == 0;
            this.gallery.onServer(
                    _ -> {
                        for (Skater skater : skaters) {
                            final Vec3 from = skater.bot().player().position();
                            final Vec3 line = skater.end().subtract(skater.start());
                            final Vec3 to =
                                    coast
                                            ? from.add(line.scale(1.0D / COAST_STEP_DIVISOR))
                                            : skater.start().add(line.scale(progress));
                            // An archer who has shot looks along the shot.
                            final boolean turns =
                                    !coast || skater.action() != EnumAction.USE_MAIN_HAND;
                            skater.moveTo(to, to.subtract(from), trail, turns);
                        }
                    });
            this.gallery.context().waitTick();
        }
    }

    private void skateOnGround(final List<Skater> skaters) {
        for (int step = 1; step <= PARK_TICKS; step++) {
            final double progress = (double) step / PARK_TICKS;
            final boolean trail = step % 2 == 0;
            this.gallery.onServer(
                    _ -> {
                        for (Skater skater : skaters) {
                            skater.moveTo(skater.onGround(progress), Vec3.ZERO, trail, true);
                        }
                    });
            this.gallery.context().waitTick();
        }
    }

    private void capture(final String name) {
        this.gallery.clearHud();
        this.gallery
                .context()
                .runOnClient(
                        client -> {
                            for (AbstractClientPlayer skater : client.level.players()) {
                                for (EquipmentSlot slot : EquipmentSlot.values()) {
                                    ClientGameTestScenes.require(
                                            slot == EquipmentSlot.FEET
                                                    || skater.isSpectator()
                                                    || ItemStack.matches(
                                                            client.player.getItemBySlot(slot),
                                                            skater.getItemBySlot(slot)),
                                            name
                                                    + ": other "
                                                    + slot
                                                    + " on "
                                                    + skater.getScoreboardName());
                                }
                            }
                        });
        this.gallery.capture(name);
    }

    private Skater iceSkater(
            final int bot,
            final GalleryView hero,
            final double startAhead,
            final double startRight,
            final double endAhead,
            final double endRight,
            final EnumAction action) {
        final Vec3 start = hero.at(startAhead, startRight, 0.0D);
        final Vec3 end = hero.at(endAhead, endRight, 0.0D);
        return new Skater(
                this.bots.get(bot),
                start,
                end,
                GalleryView.yawTowards(start, end),
                2.0F,
                ParticleTypes.SNOWFLAKE,
                action,
                () -> null);
    }

    private Skater parkSkater(final int bot, final Vec3 start, final Vec3 end, final float pitch) {
        return new Skater(
                this.bots.get(bot),
                start,
                end,
                GalleryView.yawTowards(start, end),
                pitch,
                rollerDust(),
                EnumAction.SKATE,
                () -> null);
    }

    private Skater archer(final int bot, final Vec3 start, final Vec3 end) {
        return new Skater(
                this.bots.get(bot),
                start,
                end,
                GalleryView.yawTowards(start, end),
                0.0F,
                ParticleTypes.SNOWFLAKE,
                EnumAction.USE_MAIN_HAND,
                () -> this.rival(bot));
    }

    private Skater fighter(
            final int bot, final Vec3 start, final Vec3 end, final EnumAction action) {
        return new Skater(
                this.bots.get(bot),
                start,
                end,
                GalleryView.yawTowards(start, end),
                2.0F,
                rollerDust(),
                action,
                () -> this.rival(bot));
    }

    /** The first fights the viewer, the others fight in pairs. */
    private ServerPlayer rival(final int bot) {
        final int other = bot % 2 == 0 ? bot - 1 : bot + 1;
        return bot == 0
                ? this.gallery.viewer(this.bots.getFirst().player().level().getServer())
                : this.bots.get(other).player();
    }

    private static ParticleOptions rollerDust() {
        return new DustParticleOptions(ROLLER_DUST_COLOR, 1.0F);
    }

    private static void trimSkates(
            final ServerPlayer player, final ResourceKey<TrimMaterial> material) {
        final RegistryAccess registries = player.level().registryAccess();
        player.getItemBySlot(EquipmentSlot.FEET)
                .set(
                        DataComponents.TRIM,
                        new ArmorTrim(
                                registries
                                        .lookupOrThrow(Registries.TRIM_MATERIAL)
                                        .getOrThrow(material),
                                registries
                                        .lookupOrThrow(Registries.TRIM_PATTERN)
                                        .getOrThrow(TrimPatterns.COAST)));
    }

    /** Everyone but the third skater wears a trim, and neighbours wear different ones. */
    private void trimEveryone(final ServerPlayer viewer) {
        trimSkates(viewer, TrimMaterials.GOLD);
        trimSkates(this.bots.get(0).player(), TrimMaterials.REDSTONE);
        trimSkates(this.bots.get(1).player(), TrimMaterials.EMERALD);
        trimSkates(this.bots.get(3).player(), TrimMaterials.AMETHYST);
        // Diamond is lost on blue ice, and resin beside the orange laces of roller skates.
        final boolean onIce = viewer.getItemBySlot(EquipmentSlot.FEET).is(ModItems.iceSkates());
        trimSkates(this.bots.get(4).player(), onIce ? TrimMaterials.RESIN : TrimMaterials.DIAMOND);
    }

    private static GalleryKit iceKit() {
        return GalleryKit.wearing(
                        new ItemStack(Items.IRON_HELMET),
                        new ItemStack(Items.DIAMOND_CHESTPLATE),
                        new ItemStack(Items.IRON_LEGGINGS),
                        new ItemStack(ModItems.iceSkates()))
                .hotbar(
                        new ItemStack(ModItems.blueIceSword()),
                        new ItemStack(Items.DIAMOND_SPEAR),
                        new ItemStack(Items.BOW),
                        new ItemStack(Items.DIAMOND_PICKAXE),
                        new ItemStack(Items.COOKED_BEEF, 24),
                        new ItemStack(Items.GOLDEN_APPLE, 5),
                        new ItemStack(ModItems.rollerSkates()),
                        new ItemStack(Items.PACKED_ICE, 48),
                        new ItemStack(Items.WATER_BUCKET))
                .backpack(new ItemStack(Items.ARROW, 64));
    }

    private static GalleryKit rollerKit() {
        return GalleryKit.wearing(
                        Items.IRON_HELMET,
                        Items.DIAMOND_CHESTPLATE,
                        Items.DIAMOND_LEGGINGS,
                        ModItems.rollerSkates())
                .offhand(Items.SHIELD)
                .hotbar(
                        new ItemStack(ModItems.blueIceSword()),
                        new ItemStack(Items.DIAMOND_AXE),
                        new ItemStack(Items.BOW),
                        new ItemStack(Items.DIAMOND_PICKAXE),
                        new ItemStack(Items.COOKED_BEEF, 24),
                        new ItemStack(Items.GOLDEN_APPLE, 5),
                        new ItemStack(Items.LAVA_BUCKET),
                        new ItemStack(Items.OAK_PLANKS, 48),
                        new ItemStack(Items.WATER_BUCKET))
                .backpack(new ItemStack(Items.ARROW, 64));
    }

    private enum EnumAction {
        SKATE,
        USE_MAIN_HAND,
        RAISE_SHIELD
    }

    private record Skater(
            GalleryBot bot,
            Vec3 start,
            Vec3 end,
            float yaw,
            float pitch,
            ParticleOptions trail,
            EnumAction action,
            Supplier<ServerPlayer> rival) {
        private GalleryView at(final Vec3 position) {
            return new GalleryView(position, this.yaw, this.pitch);
        }

        private void act() {
            if (this.action != EnumAction.SKATE) {
                this.bot
                        .player()
                        .startUsingItem(
                                this.action == EnumAction.RAISE_SHIELD
                                        ? InteractionHand.OFF_HAND
                                        : InteractionHand.MAIN_HAND);
            }
            this.bot.sync();
        }

        private Vec3 onGround(final double progress) {
            final ServerPlayer player = this.bot.player();
            final Vec3 point = this.start.lerp(this.end, progress);
            final double above = Math.max(this.start.y, this.end.y) + 1;
            final Vec3 drop = new Vec3(0.0D, -SkatePark.CLEAR_HEIGHT, 0.0D);
            final Vec3 fall =
                    Entity.collideBoundingBox(
                            player,
                            drop,
                            player.getDimensions(Pose.STANDING)
                                    .makeBoundingBox(point.x, above, point.z),
                            player.level(),
                            List.of());
            ClientGameTestScenes.require(fall.y > drop.y, "No skate park under " + point);
            return new Vec3(point.x, above + fall.y, point.z);
        }

        private void turn(final ServerPlayer player, final Vec3 from) {
            final ServerPlayer opponent = this.rival.get();
            final float turn =
                    opponent == null ? this.yaw : GalleryView.yawTowards(from, opponent.position());
            player.setYRot(turn);
            player.setYHeadRot(turn);
            player.setYBodyRot(turn);
            player.setXRot(
                    opponent == null
                            ? this.pitch
                            : GalleryView.pitchTowards(from, opponent.position()));
        }

        /** Where the skater is after coasting on past the end for this many ticks. */
        private Vec3 coasted(final int ticks) {
            return this.end.add(this.end.subtract(this.start).scale(ticks / COAST_STEP_DIVISOR));
        }

        /**
         * Looks at the place where the other one ends up, since a head follows a moving one late.
         */
        private Skater facing(final Skater other, final int coastTicks) {
            final Vec3 from = this.coasted(coastTicks);
            final Vec3 to = other.coasted(coastTicks);
            return new Skater(
                    this.bot,
                    this.start,
                    this.end,
                    GalleryView.yawTowards(from, to),
                    GalleryView.pitchTowards(from, to),
                    this.trail,
                    this.action,
                    () -> null);
        }

        private void moveTo(
                final Vec3 to, final Vec3 velocity, final boolean leaveTrail, final boolean turns) {
            final ServerPlayer player = this.bot.player();
            final Vec3 step = to.subtract(player.position());
            player.setPos(to);
            if (turns) {
                this.turn(player, to);
            }
            player.setDeltaMovement(velocity);
            player.setOnGround(true);
            player.doTick();
            if (leaveTrail) {
                player.level()
                        .sendParticles(
                                this.trail,
                                to.x - step.x * 1.6D,
                                to.y + 0.12D,
                                to.z - step.z * 1.6D,
                                2,
                                0.14D,
                                0.04D,
                                0.14D,
                                0.01D);
            }
        }
    }
}
