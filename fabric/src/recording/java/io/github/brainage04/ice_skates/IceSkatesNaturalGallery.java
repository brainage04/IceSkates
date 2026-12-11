package io.github.brainage04.ice_skates;

import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.minecraftmodconventions.ClientGameTestServers;
import io.github.brainage04.minecraftmodconventions.ClientGameTestWaits;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Captures five natural-world 1920x1080 gallery screenshots for IceSkates without recorder HUD
 * overlays, keystrokes overlays, chat messages, or superflat platforms.
 */
@SuppressWarnings("UnstableApiUsage")
public final class IceSkatesNaturalGallery implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("IceSkatesNaturalGallery");

    private static final String OUTPUT_DIR_PROPERTY = "ice_skates.gallery.outputDir";
    private static final String GALLERY_SEED = "8675309";

    private static final Identifier RECORDING_HUD_ID =
            Identifier.fromNamespaceAndPath(
                    "minecraftmodconventions", "gametest_recording_feedback");

    private static final int SCREENSHOT_WIDTH = 1920;
    private static final int SCREENSHOT_HEIGHT = 1080;
    private static final int GALLERY_GUI_SCALE = 3;
    private static final int GALLERY_VIEW_DISTANCE = 16;
    private static final int GALLERY_SIMULATION_DISTANCE = 8;
    private static final int NORMAL_FOV = 70;
    private static final int CHUNK_WINDOW_RADIUS = 12;
    private static final int CHUNK_WAIT_TIMEOUT_TICKS = 1800;
    private static final int RENDER_STABLE_TICKS = 12;
    private static final int RENDER_WAIT_TIMEOUT_TICKS = 600;
    private static final int SYNC_TIMEOUT_TICKS = 120;
    private static final int SETTLE_TICKS = 8;

    private static final int MORNING_TIME = 4200;
    private static final int MAX_PLAYERS = 8;
    private static final int GALLERY_XP_LEVEL = 12;
    private static final double HALF_BLOCK = 0.5D;
    private static final float QUARTER_TURN_DEGREES = 90.0F;
    private static final float HALF_TURN_DEGREES = 180.0F;

    private static final int BIOME_SEARCH_RADIUS = 6400;
    private static final int BIOME_SEARCH_STEP_H = 32;
    private static final int BIOME_SEARCH_STEP_V = 64;
    private static final int BIOME_RING_SCAN_RADIUS = 1400;
    private static final int BIOME_RING_SCAN_STEP = 48;
    private static final int FROZEN_BAY_FINE_RADIUS = 32;
    private static final int FROZEN_BAY_FINE_STEP = 16;
    private static final int FROZEN_RINK_RADIUS = 44;
    private static final int FROZEN_CLEAR_CHECK_RADIUS = 10;

    private static final int CLEARING_SCAN_RADIUS = 80;
    private static final int CLEARING_SCAN_STEP = 16;
    private static final int SECOND_CLEARING_MIN_DIST = 56;
    private static final int SECOND_CLEARING_SCAN_RADIUS = 112;

    private static final int VISTA_MIN_DIST = 24;
    private static final int VISTA_MAX_DIST = 144;
    private static final int VISTA_STEP = 12;
    private static final int VISTA_HALF_WIDTH = 72;
    private static final int SCENE_CLEANUP_RADIUS = 140;
    private static final float[] CANDIDATE_YAWS = {
        0.0F, 45.0F, 90.0F, 135.0F, 180.0F, -135.0F, -90.0F, -45.0F
    };
    private static final float[] CARDINAL_YAWS = {0.0F, 90.0F, 180.0F, -90.0F};

    private static final double CLOSEUP_CAMERA_DISTANCE = 3.55D;
    private static final float CLOSEUP_FRONT_PITCH = -7.5F;
    private static final float CLOSEUP_CAMERA_YAW_OFFSET = 10.0F;
    private static final float CLOSEUP_ALEX_BODY_OFFSET = 22.0F;
    private static final float CLOSEUP_SAM_YAW_OFFSET = -24.0F;
    private static final double CLOSEUP_SAM_SIDE_OFFSET = 1.25D;
    private static final double CLOSEUP_SAM_BACK_OFFSET = -0.12D;

    private static final double OCEAN_CAMERA_DISTANCE = 4.4D;
    private static final float OCEAN_SKATE_PITCH = 9.0F;
    private static final int OCEAN_SKATE_TICKS = 14;
    private static final double OCEAN_VIEWER_LEAD = 3.2D;

    private static final int PARK_HALF_WIDTH = 11;
    private static final int PARK_BACK_EXTENT = 8;
    private static final int PARK_FRONT_EXTENT = 24;
    private static final int PARK_CLEAR_HEIGHT = 12;
    private static final double PARK_CAMERA_DISTANCE = 4.2D;
    private static final float PARK_SKATE_PITCH = 12.0F;
    private static final int PARK_SKATE_TICKS = 14;
    private static final double PARK_VIEWER_LEAD = 3.0D;

    private static final double RANGED_CAMERA_DISTANCE = 4.2D;
    private static final float RANGED_PITCH = 8.0F;
    private static final int RANGED_SKATE_TICKS = 16;
    private static final int RANGED_ARROW_FLIGHT_TICKS = 4;
    private static final double RANGED_ARROW_SPEED = 1.65D;
    private static final double EYE_HEIGHT_OFFSET = 1.52D;
    private static final double RANGED_SITE_SHIFT = 24.0D;

    private static final int ARENA_HALF_SIZE = 13;
    private static final int ARENA_CLEAR_HEIGHT = 12;
    private static final double MELEE_CAMERA_DISTANCE = 4.1D;
    private static final float MELEE_PITCH = 11.0F;
    private static final int MELEE_SKATE_TICKS = 12;
    private static final int MELEE_SWING_PRE_TICKS = 2;
    private static final double MELEE_VIEWER_LEAD = 2.6D;
    private static final double BOT_COAST_STEP_DIVISOR = 14.0D;

    private static final int ROLLER_DUST_COLOR = 0x0F0F0F;
    private static final int DYE_CRIMSON = 0xB02E26;
    private static final int DYE_CYAN = 0x169C9C;
    private static final int DYE_NAVY = 0x3C44AA;
    private static final int DYE_GOLD = 0xFED83D;
    private static final int DYE_PURPLE = 0x8932B8;

    private static final int STACK_ARROWS = 64;
    private static final int STACK_TORCHES = 32;
    private static final int STACK_STEAK = 16;
    private static final int STACK_GOLDEN_CARROTS = 20;
    private static final int STACK_COBBLESTONE = 48;

    private static final int SLOT_ZERO = 0;
    private static final int SLOT_ONE = 1;
    private static final int SLOT_TWO = 2;
    private static final int SLOT_THREE = 3;
    private static final int SLOT_FOUR = 4;
    private static final int SLOT_FIVE = 5;
    private static final int SLOT_SIX = 6;
    private static final int SLOT_SEVEN = 7;
    private static final int SLOT_EIGHT = 8;

    private static final String SHOT_CLOSEUP = "01-ice-vs-roller-skates-closeup";
    private static final String SHOT_FROZEN_OCEAN = "02-frozen-ocean-ice-skating";
    private static final String SHOT_SKATE_PARK = "03-stronghold-roller-skating";
    private static final String SHOT_ICE_RANGED = "04-ice-skating-ranged-combat";
    private static final String SHOT_ROLLER_MELEE = "05-roller-skating-melee-combat";

    @Override
    public void runTest(final ClientGameTestContext context) {
        final String outputDirValue = System.getProperty(OUTPUT_DIR_PROPERTY);
        require(
                outputDirValue != null && !outputDirValue.isBlank(),
                "Required system property " + OUTPUT_DIR_PROPERTY + " is not set");
        final Path outputDir = Path.of(outputDirValue);
        final String playerName = context.computeOnClient(client -> client.getUser().getName());

        context.runOnClient(
                client -> {
                    HudElementRegistry.removeElement(RECORDING_HUD_ID);
                    client.options.guiScale().set(GALLERY_GUI_SCALE);
                    client.options.renderDistance().set(GALLERY_VIEW_DISTANCE);
                    client.options.particles().set(ParticleStatus.ALL);
                    client.options.chunkSectionFadeInTime().set(0.0D);
                    client.options.notificationDisplayTime().set(0.5D);
                    client.options.fov().set(NORMAL_FOV);
                });

        final Properties serverProperties = naturalServerProperties();
        final GallerySites[] sitesHolder = new GallerySites[1];

        try (TestDedicatedServerContext server =
                context.worldBuilder()
                        .setUseConsistentSettings(false)
                        .adjustSettings(IceSkatesNaturalGallery::configureNormalWorld)
                        .createServer(serverProperties)) {
            final List<GalleryBot> bots = new ArrayList<>();
            boolean connected = false;
            try {
                server.runOnServer(
                        minecraftServer -> {
                            final ServerLevel level = minecraftServer.overworld();
                            if (level.isFlat()) {
                                throw new AssertionError(
                                        "Gallery world must be a normal Overworld, not superflat.");
                            }
                            configureDaylightAndRules(minecraftServer);
                            final GallerySites sites = prepareNaturalSites(level);
                            sitesHolder[0] = sites;
                            minecraftServer.setRespawnData(
                                    LevelData.RespawnData.of(
                                            level.dimension(),
                                            BlockPos.containing(sites.frozenBay().origin()),
                                            sites.frozenBay().yaw(),
                                            0.0F));
                            bots.add(GalleryBot.join(minecraftServer, level, "Sam"));
                            bots.add(GalleryBot.join(minecraftServer, level, "Kai"));
                            bots.add(GalleryBot.join(minecraftServer, level, "Noor"));
                            bots.add(GalleryBot.join(minecraftServer, level, "Maya"));
                            for (GalleryBot bot : bots) {
                                parkBot(bot.player(), sites.frozenBay().origin());
                            }
                        });

                ClientGameTestServers.connectToDedicatedServer(
                        context, server, "IceSkates Natural Gallery");
                connected = true;
                ClientGameTestServers.assertClientWorldAndPlayerAvailable(context);
                context.runOnClient(
                        client -> {
                            client.options.renderDistance().set(GALLERY_VIEW_DISTANCE);
                            client.options.broadcastOptions();
                            client.options.particles().set(ParticleStatus.ALL);
                            client.smartCull = false;
                            client.gui.hud.getChat().clearMessages(false);
                            client.gui.hud.setOverlayMessage(Component.empty(), false);
                            client.gui.toastManager().clear();
                        });

                final GallerySites sites = sitesHolder[0];
                captureCloseupShot(context, server, playerName, bots, sites.frozenBay(), outputDir);
                captureFrozenOceanShot(
                        context, server, playerName, bots, sites.frozenBay(), outputDir);
                captureIceRangedCombatShot(
                        context, server, playerName, bots, sites.frozenCombat(), outputDir);
                captureSkateParkShot(
                        context, server, playerName, bots, sites.skatePark(), outputDir);
                captureRollerMeleeCombatShot(
                        context, server, playerName, bots, sites.meleeArena(), outputDir);
            } finally {
                try {
                    server.runOnServer(
                            minecraftServer -> {
                                RuntimeException firstFailure = null;
                                for (GalleryBot bot : bots) {
                                    try {
                                        bot.close();
                                    } catch (RuntimeException failure) {
                                        if (firstFailure == null) {
                                            firstFailure = failure;
                                        } else {
                                            firstFailure.addSuppressed(failure);
                                        }
                                    }
                                }
                                if (firstFailure != null) {
                                    throw firstFailure;
                                }
                            });
                } finally {
                    if (connected) {
                        ClientGameTestServers.disconnectFromDedicatedServer(context);
                    }
                }
            }
        }
    }

    private static void configureNormalWorld(final WorldCreationUiState uiState) {
        final Holder<WorldPreset> normalPreset =
                uiState.getSettings()
                        .worldgenLoadContext()
                        .lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.NORMAL);
        uiState.setWorldType(new WorldCreationUiState.WorldTypeEntry(normalPreset));
        uiState.setSeed(GALLERY_SEED);
        uiState.setGenerateStructures(true);
        uiState.setDifficulty(Difficulty.PEACEFUL);
    }

    private static Properties naturalServerProperties() {
        final Properties properties = new Properties();
        properties.setProperty(
                "server-port", Integer.toString(ClientGameTestServers.findAvailablePort()));
        properties.setProperty("level-type", WorldPresets.NORMAL.identifier().toString());
        properties.setProperty("level-seed", GALLERY_SEED);
        properties.setProperty("generate-structures", "true");
        properties.setProperty("view-distance", Integer.toString(GALLERY_VIEW_DISTANCE));
        properties.setProperty(
                "simulation-distance", Integer.toString(GALLERY_SIMULATION_DISTANCE));
        properties.setProperty("spawn-protection", "0");
        properties.setProperty("difficulty", "peaceful");
        properties.setProperty("max-players", Integer.toString(MAX_PLAYERS));
        properties.setProperty("max-tick-time", "-1");
        return properties;
    }

    private static void configureDaylightAndRules(final MinecraftServer server) {
        server.getCommands()
                .performPrefixedCommand(
                        server.createCommandSourceStack().withSuppressedOutput(),
                        "time set " + MORNING_TIME);
        server.getCommands()
                .performPrefixedCommand(
                        server.createCommandSourceStack().withSuppressedOutput(), "weather clear");
        server.getGameRules().set(GameRules.ADVANCE_TIME, false, server);
        server.getGameRules().set(GameRules.ADVANCE_WEATHER, false, server);
        server.getGameRules().set(GameRules.SPAWN_MOBS, false, server);
        server.getGameRules().set(GameRules.PVP, true, server);
        server.getGameRules().set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, server);
        server.getGameRules().set(GameRules.RESPAWN_RADIUS, 0, server);
    }

    /**
     * Shot 1: Second-person closeup of Alex wearing Ice Skates right beside Sam
     * (crouching/shifting) wearing Roller Skates on a natural rocky shore edge overlooking the
     * Frozen Ocean, icebergs, and snowy terrain behind them.
     */
    private static void captureCloseupShot(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final String playerName,
            final List<GalleryBot> bots,
            final SceneSite bay,
            final Path outputDir) {
        final float vistaYaw = bay.yaw();
        final float alexFaceYaw = wrapDegrees(vistaYaw + HALF_TURN_DEGREES);
        final float cameraYaw = wrapDegrees(alexFaceYaw + CLOSEUP_CAMERA_YAW_OFFSET);
        final float alexBodyYaw = wrapDegrees(alexFaceYaw + CLOSEUP_ALEX_BODY_OFFSET);
        final float samYaw = wrapDegrees(alexFaceYaw + CLOSEUP_SAM_YAW_OFFSET);

        final Vec3 forward = horizontalForward(alexFaceYaw);
        final Vec3 right = horizontalRight(alexFaceYaw);
        final Vec3 alexPos = bay.origin();
        final Vec3 samPos =
                alexPos.add(right.scale(CLOSEUP_SAM_SIDE_OFFSET))
                        .add(forward.scale(CLOSEUP_SAM_BACK_OFFSET));

        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, alexPos, bots);
                    // Put both players on a natural rocky outcrop at the ice edge so Alex's
                    // stationary Ice Skates do not emit snowflakes over Sam's Roller Skates.
                    prepareCloseupRockyEdge(
                            level, BlockPos.containing(alexPos.lerp(samPos, 0.5D)).below());

                    viewer.setGameMode(GameType.SURVIVAL);
                    viewer.getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(CLOSEUP_CAMERA_DISTANCE);
                    equipViewerCloseup(viewer, level);
                    teleportPlayer(viewer, alexPos, cameraYaw, CLOSEUP_FRONT_PITCH);

                    final ServerPlayer sam = bots.get(0).player();
                    sam.setGameMode(GameType.SURVIVAL);
                    equipBotCloseupRollerSkates(sam);
                    teleportPlayer(sam, samPos, samYaw, 6.0F);
                    sam.setShiftKeyDown(true);
                    sam.setPose(Pose.CROUCHING);
                    syncBotState(level, sam);
                });

        waitForPlayerAt(context, alexPos);
        context.runOnClient(
                client -> {
                    client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    client.options.fov().set(NORMAL_FOV);
                    client.player
                            .getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(CLOSEUP_CAMERA_DISTANCE);
                    client.player.getInventory().setSelectedSlot(SLOT_EIGHT);
                    client.player.setYRot(cameraYaw);
                    client.player.setXRot(CLOSEUP_FRONT_PITCH);
                    client.player.setYBodyRot(alexBodyYaw);
                    client.player.yBodyRotO = alexBodyYaw;
                    client.player.setYHeadRot(alexFaceYaw);
                });
        waitForSceneReady(context);
        for (int tick = 0; tick < SETTLE_TICKS; tick++) {
            server.runOnServer(
                    minecraftServer -> {
                        final ServerPlayer sam = bots.get(0).player();
                        sam.setShiftKeyDown(true);
                        sam.setPose(Pose.CROUCHING);
                        sam.setYRot(samYaw);
                        sam.setYBodyRot(samYaw);
                        sam.setYHeadRot(samYaw);
                        syncBotState(minecraftServer.overworld(), sam);
                    });
            context.runOnClient(
                    client -> {
                        client.player.setYRot(cameraYaw);
                        client.player.setXRot(CLOSEUP_FRONT_PITCH);
                        client.player.setYBodyRot(alexBodyYaw);
                        client.player.yBodyRotO = alexBodyYaw;
                        client.player.setYHeadRot(alexFaceYaw);
                    });
            context.waitTick();
        }
        clearHudNoise(context);
        captureShot(context, outputDir, SHOT_CLOSEUP);
    }

    /**
     * Shot 2: Five players ice skating across a large naturally generated Frozen Ocean bay ringed
     * by natural snowy terrain and icebergs.
     */
    private static void captureFrozenOceanShot(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final String playerName,
            final List<GalleryBot> bots,
            final SceneSite bay,
            final Path outputDir) {
        final float yaw = bay.yaw();
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);
        final Vec3 viewerHero = bay.origin().add(forward.scale(2.5D));
        final Vec3 viewerStart = viewerHero.subtract(forward.scale(OCEAN_VIEWER_LEAD));

        final List<SkaterPlan> skaters =
                List.of(
                        new SkaterPlan(
                                bots.get(0),
                                viewerHero.add(forward.scale(5.8D)).add(right.scale(-5.0D)),
                                viewerHero.add(forward.scale(9.2D)).add(right.scale(-3.4D)),
                                wrapDegrees(yaw + 22.0F),
                                4.0F,
                                EnumSkateKind.ICE,
                                DYE_CYAN,
                                EnumArmorKit.IRON_EXPLORER,
                                EnumWeaponKit.ICE_SWORD_AND_TORCH,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(1),
                                viewerHero.add(forward.scale(5.4D)).add(right.scale(4.8D)),
                                viewerHero.add(forward.scale(8.8D)).add(right.scale(2.8D)),
                                wrapDegrees(yaw - 24.0F),
                                2.0F,
                                EnumSkateKind.ICE,
                                null,
                                EnumArmorKit.DIAMOND_WINTER,
                                EnumWeaponKit.PACKED_ICE_SWORD,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(2),
                                viewerHero.add(forward.scale(10.8D)).add(right.scale(-4.2D)),
                                viewerHero.add(forward.scale(14.0D)).add(right.scale(-2.6D)),
                                wrapDegrees(yaw + 28.0F),
                                0.0F,
                                EnumSkateKind.ICE,
                                DYE_CRIMSON,
                                EnumArmorKit.GOLDEN_SCOUT,
                                EnumWeaponKit.EMPTY_CASUAL,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(3),
                                viewerHero.add(forward.scale(11.6D)).add(right.scale(8.8D)),
                                viewerHero.add(forward.scale(15.0D)).add(right.scale(7.2D)),
                                wrapDegrees(yaw - 18.0F),
                                3.0F,
                                EnumSkateKind.ICE,
                                DYE_NAVY,
                                EnumArmorKit.CHAIN_SCOUT,
                                EnumWeaponKit.SPYGLASS_AND_TORCH,
                                EnumBotAction.SKATE));

        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, viewerHero, bots);
                    restoreCloseupIce(level, BlockPos.containing(bay.origin()).below());
                    freezeOceanSurface(level, BlockPos.containing(viewerHero), FROZEN_RINK_RADIUS);
                    viewer.setGameMode(GameType.SURVIVAL);
                    viewer.getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(OCEAN_CAMERA_DISTANCE);
                    equipViewerSkating(viewer, level, EnumSkateKind.ICE, false, false);
                    teleportPlayer(viewer, viewerStart, yaw, OCEAN_SKATE_PITCH);
                    stageSkatersAtStart(level, skaters);
                });

        waitForPlayerAt(context, viewerStart);
        context.runOnClient(
                client -> {
                    client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    client.options.fov().set(NORMAL_FOV);
                    client.player
                            .getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(OCEAN_CAMERA_DISTANCE);
                    client.player.getInventory().setSelectedSlot(SLOT_ZERO);
                    client.player.setYRot(yaw);
                    client.player.setXRot(OCEAN_SKATE_PITCH);
                });
        waitForSceneReady(context);
        syncAllBots(server, skaters);

        context.getInput().holdKey(options -> options.keyUp);
        try {
            runSkatingTicks(context, server, skaters, OCEAN_SKATE_TICKS, false);
            clearHudNoise(context);
            captureShot(context, outputDir, SHOT_FROZEN_OCEAN);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
    }

    /**
     * Shot 3: Five players roller skating together in a bright stone-brick and deepslate skate park
     * nestled seamlessly into a natural Overworld clearing.
     */
    private static void captureSkateParkShot(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final String playerName,
            final List<GalleryBot> bots,
            final SceneSite park,
            final Path outputDir) {
        final float yaw = park.yaw();
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);
        final Vec3 viewerHero = park.origin().add(forward.scale(2.5D));
        final Vec3 viewerStart = viewerHero.subtract(forward.scale(PARK_VIEWER_LEAD));

        final List<SkaterPlan> skaters =
                List.of(
                        new SkaterPlan(
                                bots.get(0),
                                park.origin().add(forward.scale(6.6D)).add(right.scale(-5.8D)),
                                park.origin().add(forward.scale(8.8D)).add(right.scale(-4.2D)),
                                wrapDegrees(yaw + 34.0F),
                                4.0F,
                                EnumSkateKind.ROLLER,
                                DYE_CRIMSON,
                                EnumArmorKit.LEATHER_SKATER,
                                EnumWeaponKit.EMPTY_CASUAL,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(1),
                                park.origin().add(forward.scale(10.4D)).add(right.scale(4.0D)),
                                park.origin().add(forward.scale(8.6D)).add(right.scale(2.2D)),
                                wrapDegrees(yaw - 132.0F),
                                5.0F,
                                EnumSkateKind.ROLLER,
                                DYE_CYAN,
                                EnumArmorKit.CHAIN_SCOUT,
                                EnumWeaponKit.SPYGLASS_AND_TORCH,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(2),
                                park.origin().add(forward.scale(15.2D)).add(right.scale(-3.8D)),
                                park.origin().add(forward.scale(13.2D)).add(right.scale(-1.4D)),
                                wrapDegrees(yaw + 138.0F),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_GOLD,
                                EnumArmorKit.IRON_EXPLORER,
                                EnumWeaponKit.EMPTY_CASUAL,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(3),
                                park.origin().add(forward.scale(15.6D)).add(right.scale(7.6D)),
                                park.origin().add(forward.scale(13.8D)).add(right.scale(5.8D)),
                                wrapDegrees(yaw - 122.0F),
                                3.0F,
                                EnumSkateKind.ROLLER,
                                DYE_PURPLE,
                                EnumArmorKit.GOLDEN_SCOUT,
                                EnumWeaponKit.EMPTY_CASUAL,
                                EnumBotAction.SKATE));

        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, park.origin(), bots);
                    viewer.setGameMode(GameType.SURVIVAL);
                    viewer.getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(PARK_CAMERA_DISTANCE);
                    equipViewerSkating(viewer, level, EnumSkateKind.ROLLER, false, false);
                    teleportPlayer(viewer, viewerStart, yaw, PARK_SKATE_PITCH);
                    stageSkatersAtStart(level, skaters);
                });

        waitForPlayerAt(context, viewerStart);
        context.runOnClient(
                client -> {
                    client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    client.options.fov().set(NORMAL_FOV);
                    client.player
                            .getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(PARK_CAMERA_DISTANCE);
                    client.player.getInventory().setSelectedSlot(SLOT_EIGHT);
                    client.player.setYRot(yaw);
                    client.player.setXRot(PARK_SKATE_PITCH);
                });
        waitForSceneReady(context);
        // Clear any leaves/saplings that popped after chunks settled.
        server.runOnServer(
                minecraftServer -> clearDroppedItems(minecraftServer.overworld(), park.origin()));
        syncAllBots(server, skaters);

        context.getInput().holdKey(options -> options.keyUp);
        try {
            runSkatingTicks(context, server, skaters, PARK_SKATE_TICKS, false);
            clearHudNoise(context);
            captureShot(context, outputDir, SHOT_SKATE_PARK);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
    }

    /**
     * Shot 4: Multiple players ice skating on the Frozen Ocean actively fighting with bows,
     * crossbows, and arrows mid-air.
     */
    private static void captureIceRangedCombatShot(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final String playerName,
            final List<GalleryBot> bots,
            final SceneSite combatSite,
            final Path outputDir) {
        final float yaw = combatSite.yaw();
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);
        final Vec3 viewerHero = combatSite.origin().add(forward.scale(2.5D));
        final Vec3 viewerStart = viewerHero.subtract(forward.scale(2.2D));

        final Vec3 samEnd = viewerHero.add(forward.scale(8.8D)).add(right.scale(-6.8D));
        final Vec3 noorEnd = viewerHero.add(forward.scale(13.2D)).add(right.scale(-4.0D));
        final Vec3 kaiEnd = viewerHero.add(forward.scale(12.2D)).add(right.scale(4.6D));
        final Vec3 mayaEnd = viewerHero.add(forward.scale(8.2D)).add(right.scale(7.2D));

        final List<SkaterPlan> skaters =
                List.of(
                        new SkaterPlan(
                                bots.get(0),
                                samEnd.add(right.scale(-3.2D)).add(forward.scale(1.2D)),
                                samEnd,
                                yawTowards(samEnd, viewerHero),
                                0.0F,
                                EnumSkateKind.ICE,
                                DYE_CRIMSON,
                                EnumArmorKit.DIAMOND_WINTER,
                                EnumWeaponKit.BOW_DRAWING,
                                EnumBotAction.DRAW_BOW),
                        new SkaterPlan(
                                bots.get(1),
                                kaiEnd.add(right.scale(3.4D)).add(forward.scale(-1.0D)),
                                kaiEnd,
                                yawTowards(kaiEnd, viewerHero),
                                0.0F,
                                EnumSkateKind.ICE,
                                DYE_CYAN,
                                EnumArmorKit.IRON_EXPLORER,
                                EnumWeaponKit.CHARGED_CROSSBOW,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(2),
                                noorEnd.add(right.scale(-3.0D)).add(forward.scale(-1.4D)),
                                noorEnd,
                                yawTowards(noorEnd, viewerHero),
                                0.0F,
                                EnumSkateKind.ICE,
                                null,
                                EnumArmorKit.NETHERITE_RANGER,
                                EnumWeaponKit.BOW_DRAWING,
                                EnumBotAction.DRAW_BOW),
                        new SkaterPlan(
                                bots.get(3),
                                mayaEnd.add(right.scale(3.0D)).add(forward.scale(1.6D)),
                                mayaEnd,
                                yawTowards(mayaEnd, samEnd),
                                0.0F,
                                EnumSkateKind.ICE,
                                DYE_GOLD,
                                EnumArmorKit.GOLDEN_SCOUT,
                                EnumWeaponKit.CHARGED_CROSSBOW,
                                EnumBotAction.SKATE));

        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, viewerHero, bots);
                    freezeOceanSurface(level, BlockPos.containing(viewerHero), FROZEN_RINK_RADIUS);
                    viewer.setGameMode(GameType.SURVIVAL);
                    viewer.getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(RANGED_CAMERA_DISTANCE);
                    equipViewerSkating(viewer, level, EnumSkateKind.ICE, true, false);
                    teleportPlayer(viewer, viewerStart, yaw, RANGED_PITCH);
                    stageSkatersAtStart(level, skaters);
                });

        waitForPlayerAt(context, viewerStart);
        context.runOnClient(
                client -> {
                    client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    client.options.fov().set(NORMAL_FOV);
                    client.player
                            .getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(RANGED_CAMERA_DISTANCE);
                    client.player.getInventory().setSelectedSlot(SLOT_ZERO);
                    client.player.setYRot(yaw);
                    client.player.setXRot(RANGED_PITCH);
                });
        waitForSceneReady(context);
        syncAllBots(server, skaters);

        context.getInput().holdKey(options -> options.keyUp);
        context.getInput().holdKey(options -> options.keyUse);
        try {
            startEnumBotActions(server, skaters);
            runSkatingTicks(
                    context,
                    server,
                    skaters,
                    RANGED_SKATE_TICKS - RANGED_ARROW_FLIGHT_TICKS,
                    false);
            server.runOnServer(
                    minecraftServer -> {
                        final ServerPlayer viewer = player(minecraftServer, playerName);
                        final ServerLevel level = viewer.level();
                        final ServerPlayer sam = bots.get(0).player();
                        final ServerPlayer kai = bots.get(1).player();
                        final ServerPlayer noor = bots.get(2).player();
                        final ServerPlayer maya = bots.get(3).player();

                        // Aim volleys cleanly across open ice so arrows streak visibly mid-air
                        // without hitting bots or overlapping Alex's face.
                        launchArrow(
                                level,
                                viewer,
                                viewer.position()
                                        .add(forward.scale(2.8D))
                                        .add(right.scale(-0.7D))
                                        .add(0.0D, EYE_HEIGHT_OFFSET - 0.1D, 0.0D),
                                noor.position().add(0.8D, 1.8D, 0.0D),
                                EnumArrowStyle.CRIT);
                        launchArrow(
                                level,
                                sam,
                                sam.position().add(0.0D, EYE_HEIGHT_OFFSET + 0.15D, 0.0D),
                                kai.position().add(0.0D, EYE_HEIGHT_OFFSET + 0.6D, 0.0D),
                                EnumArrowStyle.SPECTRAL);
                        launchArrow(
                                level,
                                kai,
                                kai.position().add(0.0D, EYE_HEIGHT_OFFSET + 0.1D, 0.0D),
                                viewer.position()
                                        .add(forward.scale(4.6D))
                                        .add(right.scale(-2.6D))
                                        .add(0.0D, EYE_HEIGHT_OFFSET + 0.55D, 0.0D),
                                EnumArrowStyle.CRIT);
                        launchArrow(
                                level,
                                noor,
                                noor.position().add(0.0D, EYE_HEIGHT_OFFSET + 0.1D, 0.0D),
                                viewer.position()
                                        .add(forward.scale(4.6D))
                                        .add(right.scale(2.6D))
                                        .add(0.0D, EYE_HEIGHT_OFFSET + 0.5D, 0.0D),
                                EnumArrowStyle.SPECTRAL);
                        launchArrow(
                                level,
                                maya,
                                maya.position().add(0.0D, EYE_HEIGHT_OFFSET + 0.15D, 0.0D),
                                sam.position().add(0.0D, EYE_HEIGHT_OFFSET + 0.7D, 0.0D),
                                EnumArrowStyle.CRIT);
                    });
            runSkatingTicks(context, server, skaters, RANGED_ARROW_FLIGHT_TICKS, true);
            clearHudNoise(context);
            captureShot(context, outputDir, SHOT_ICE_RANGED);
        } finally {
            context.getInput().releaseKey(options -> options.keyUse);
            context.getInput().releaseKey(options -> options.keyUp);
            stopEnumBotActions(server, skaters);
        }
    }

    /**
     * Shot 5: Multiple players wearing Roller Skates fighting each other with melee weapons
     * (swords, axes, shields, sweep and crit particles) in a weathered stone courtyard.
     */
    private static void captureRollerMeleeCombatShot(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final String playerName,
            final List<GalleryBot> bots,
            final SceneSite arena,
            final Path outputDir) {
        final float yaw = arena.yaw();
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);
        final Vec3 viewerHero = arena.origin().add(forward.scale(-2.0D));
        final Vec3 viewerStart = viewerHero.subtract(forward.scale(MELEE_VIEWER_LEAD));

        final Vec3 samEnd = viewerHero.add(forward.scale(4.4D)).add(right.scale(-2.5D));
        final Vec3 kaiEnd = viewerHero.add(forward.scale(7.0D)).add(right.scale(1.8D));
        final Vec3 noorEnd = viewerHero.add(forward.scale(8.4D)).add(right.scale(4.2D));
        final Vec3 mayaEnd = viewerHero.add(forward.scale(8.0D)).add(right.scale(-5.4D));

        final List<SkaterPlan> skaters =
                List.of(
                        new SkaterPlan(
                                bots.get(0),
                                samEnd.add(right.scale(-2.2D)).add(forward.scale(1.2D)),
                                samEnd,
                                yawTowards(samEnd, viewerHero),
                                4.0F,
                                EnumSkateKind.ROLLER,
                                DYE_CRIMSON,
                                EnumArmorKit.IRON_EXPLORER,
                                EnumWeaponKit.AXE_AND_SHIELD,
                                EnumBotAction.RAISE_SHIELD),
                        new SkaterPlan(
                                bots.get(1),
                                kaiEnd.add(right.scale(-1.8D)).add(forward.scale(-1.8D)),
                                kaiEnd,
                                yawTowards(kaiEnd, noorEnd),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_CYAN,
                                EnumArmorKit.DIAMOND_WINTER,
                                EnumWeaponKit.PACKED_ICE_SWORD_SHIELD,
                                EnumBotAction.SWING_MELEE),
                        new SkaterPlan(
                                bots.get(2),
                                noorEnd.add(right.scale(2.0D)).add(forward.scale(1.4D)),
                                noorEnd,
                                yawTowards(noorEnd, kaiEnd),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_GOLD,
                                EnumArmorKit.GOLDEN_SCOUT,
                                EnumWeaponKit.SWORD_AND_SHIELD,
                                EnumBotAction.RAISE_SHIELD),
                        new SkaterPlan(
                                bots.get(3),
                                mayaEnd.add(right.scale(-2.4D)).add(forward.scale(1.6D)),
                                mayaEnd,
                                yawTowards(mayaEnd, samEnd),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_PURPLE,
                                EnumArmorKit.NETHERITE_RANGER,
                                EnumWeaponKit.BLUE_ICE_SWORD_SHIELD,
                                EnumBotAction.SWING_MELEE));

        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, arena.origin(), bots);
                    viewer.setGameMode(GameType.SURVIVAL);
                    viewer.getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(MELEE_CAMERA_DISTANCE);
                    equipViewerSkating(viewer, level, EnumSkateKind.ROLLER, false, true);
                    teleportPlayer(viewer, viewerStart, yaw, MELEE_PITCH);
                    stageSkatersAtStart(level, skaters);
                });

        waitForPlayerAt(context, viewerStart);
        context.runOnClient(
                client -> {
                    client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    client.options.fov().set(NORMAL_FOV);
                    client.player
                            .getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(MELEE_CAMERA_DISTANCE);
                    client.player.getInventory().setSelectedSlot(SLOT_ZERO);
                    client.player.setYRot(yaw);
                    client.player.setXRot(MELEE_PITCH);
                });
        waitForSceneReady(context);
        server.runOnServer(
                minecraftServer -> clearDroppedItems(minecraftServer.overworld(), arena.origin()));
        syncAllBots(server, skaters);

        context.getInput().holdKey(options -> options.keyUp);
        try {
            startEnumBotActions(server, skaters);
            runSkatingTicks(
                    context, server, skaters, MELEE_SKATE_TICKS - MELEE_SWING_PRE_TICKS, false);
            server.runOnServer(
                    minecraftServer -> {
                        final ServerPlayer viewer = player(minecraftServer, playerName);
                        final ServerLevel level = viewer.level();
                        final ServerPlayer sam = bots.get(0).player();
                        final ServerPlayer kai = bots.get(1).player();
                        final ServerPlayer noor = bots.get(2).player();
                        final ServerPlayer maya = bots.get(3).player();

                        viewer.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
                        kai.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
                        maya.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);

                        final Vec3 frontClash =
                                viewer.position()
                                        .lerp(sam.position(), 0.58D)
                                        .add(0.0D, 1.15D, 0.0D);
                        final Vec3 midClash =
                                kai.position().lerp(noor.position(), 0.50D).add(0.0D, 1.15D, 0.0D);
                        level.sendParticles(
                                ParticleTypes.SWEEP_ATTACK,
                                frontClash.x,
                                frontClash.y,
                                frontClash.z,
                                1,
                                0.0D,
                                0.0D,
                                0.0D,
                                0.0D);
                        level.sendParticles(
                                ParticleTypes.CRIT,
                                frontClash.x,
                                frontClash.y,
                                frontClash.z,
                                8,
                                0.35D,
                                0.25D,
                                0.35D,
                                0.12D);
                        level.sendParticles(
                                ParticleTypes.SWEEP_ATTACK,
                                midClash.x,
                                midClash.y,
                                midClash.z,
                                1,
                                0.0D,
                                0.0D,
                                0.0D,
                                0.0D);
                        level.sendParticles(
                                ParticleTypes.CRIT,
                                midClash.x,
                                midClash.y,
                                midClash.z,
                                10,
                                0.35D,
                                0.25D,
                                0.35D,
                                0.12D);
                    });
            context.runOnClient(
                    client ->
                            client.player.swing(
                                    InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true));
            runSkatingTicks(context, server, skaters, MELEE_SWING_PRE_TICKS, true);
            clearHudNoise(context);
            captureShot(context, outputDir, SHOT_ROLLER_MELEE);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
            stopEnumBotActions(server, skaters);
        }
    }

    private static GallerySites prepareNaturalSites(final ServerLevel level) {
        final SceneSite frozenBay = findFrozenOceanBay(level);
        freezeOceanSurface(level, BlockPos.containing(frozenBay.origin()), FROZEN_RINK_RADIUS);

        final Vec3 combatOrigin =
                frozenBay.origin().add(horizontalRight(frozenBay.yaw()).scale(RANGED_SITE_SHIFT));
        final SceneSite frozenCombat =
                new SceneSite(combatOrigin, wrapDegrees(frozenBay.yaw() - 16.0F));
        freezeOceanSurface(level, BlockPos.containing(frozenCombat.origin()), FROZEN_RINK_RADIUS);

        final BlockPos spawn = level.getRespawnData().pos();
        final SceneSite skatePark = findScenicClearing(level, spawn, 0, CLEARING_SCAN_RADIUS);
        buildNaturalSkatePark(level, skatePark);
        clearDroppedItems(level, skatePark.origin());

        final SceneSite meleeArena =
                findScenicClearing(
                        level,
                        BlockPos.containing(skatePark.origin()),
                        SECOND_CLEARING_MIN_DIST,
                        SECOND_CLEARING_SCAN_RADIUS);
        buildStoneCourtyardArena(level, meleeArena);
        clearDroppedItems(level, meleeArena.origin());

        LOGGER.info(
                "Prepared natural gallery sites: frozenBay={} yaw={}, skatePark={} yaw={}, meleeArena={} yaw={}",
                frozenBay.origin(),
                frozenBay.yaw(),
                skatePark.origin(),
                skatePark.yaw(),
                meleeArena.origin(),
                meleeArena.yaw());
        return new GallerySites(frozenBay, frozenCombat, skatePark, meleeArena);
    }

    /**
     * Scans uncached noise biomes cheaply over a broad region around the closest Frozen Ocean to
     * find a natural Frozen Ocean bay wrapped by snowy terrain (snowy plains, snowy taiga, grove,
     * snowy slopes, snowy beach) on multiple sides, then refines the exact skating spot using
     * loaded heightmaps.
     */
    private static SceneSite findFrozenOceanBay(final ServerLevel level) {
        final Pair<BlockPos, Holder<Biome>> frozenHit =
                level.findClosestBiome3d(
                        IceSkatesNaturalGallery::isFrozenOcean,
                        BlockPos.ZERO,
                        BIOME_SEARCH_RADIUS,
                        BIOME_SEARCH_STEP_H,
                        BIOME_SEARCH_STEP_V);
        require(frozenHit != null, "Could not locate a Frozen Ocean biome in the Overworld");
        final BlockPos frozenCenter = frozenHit.getFirst();
        final int seaLevel = level.getSeaLevel();

        // Phase 1: Pure biome-noise scan (zero chunk generation) for a Frozen Ocean bay surrounded
        // by snowy land biomes across left, center-background, and right vista sectors.
        BlockPos bestBiomeAnchor = frozenCenter;
        float bestBiomeYaw = 0.0F;
        int bestBiomeScore = Integer.MIN_VALUE;

        for (int dx = -BIOME_RING_SCAN_RADIUS;
                dx <= BIOME_RING_SCAN_RADIUS;
                dx += BIOME_RING_SCAN_STEP) {
            for (int dz = -BIOME_RING_SCAN_RADIUS;
                    dz <= BIOME_RING_SCAN_RADIUS;
                    dz += BIOME_RING_SCAN_STEP) {
                final int x = frozenCenter.getX() + dx;
                final int z = frozenCenter.getZ() + dz;
                if (!isFrozenOcean(level.getUncachedNoiseBiome(x >> 2, seaLevel >> 2, z >> 2))) {
                    continue;
                }
                for (float yaw : CANDIDATE_YAWS) {
                    final int score = scoreBiomeSnowyBay(level, x, z, seaLevel, yaw);
                    if (score > bestBiomeScore) {
                        bestBiomeScore = score;
                        bestBiomeAnchor = new BlockPos(x, seaLevel, z);
                        bestBiomeYaw = yaw;
                    }
                }
            }
        }
        LOGGER.info(
                "Biome scan selected snowy-ringed Frozen Ocean anchor {} yaw {} (biomeScore {})",
                bestBiomeAnchor,
                bestBiomeYaw,
                bestBiomeScore);

        // Phase 2: Refine over loaded chunks in a small window around the winning snowy-ringed bay.
        SceneSite best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int dx = -FROZEN_BAY_FINE_RADIUS;
                dx <= FROZEN_BAY_FINE_RADIUS;
                dx += FROZEN_BAY_FINE_STEP) {
            for (int dz = -FROZEN_BAY_FINE_RADIUS;
                    dz <= FROZEN_BAY_FINE_RADIUS;
                    dz += FROZEN_BAY_FINE_STEP) {
                final int x = bestBiomeAnchor.getX() + dx;
                final int z = bestBiomeAnchor.getZ() + dz;
                if (!isFrozenOcean(level.getUncachedNoiseBiome(x >> 2, seaLevel >> 2, z >> 2))) {
                    continue;
                }
                if (!hasFlatSeaLevelRink(level, x, z, seaLevel)) {
                    continue;
                }
                for (float yaw : CANDIDATE_YAWS) {
                    final int score = scoreFrozenBayVista(level, x, z, seaLevel, yaw);
                    if (score > bestScore) {
                        bestScore = score;
                        best =
                                new SceneSite(
                                        new Vec3(x + HALF_BLOCK, seaLevel, z + HALF_BLOCK), yaw);
                    }
                }
            }
        }
        require(
                best != null,
                "Could not find a flat sea-level rink around Frozen Ocean anchor "
                        + bestBiomeAnchor);
        LOGGER.info(
                "Selected Frozen Ocean bay at {} yaw {} (score {})",
                best.origin(),
                best.yaw(),
                bestScore);
        return best;
    }

    private static int scoreBiomeSnowyBay(
            final ServerLevel level,
            final int x,
            final int z,
            final int seaLevel,
            final float yaw) {
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);

        int nearFrozen = 0;
        for (int dist = 0; dist <= 28; dist += 14) {
            for (int side = -14; side <= 14; side += 14) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                if (isFrozenOcean(level.getUncachedNoiseBiome(sx >> 2, seaLevel >> 2, sz >> 2))) {
                    nearFrozen++;
                }
            }
        }
        if (nearFrozen < 8) {
            return -10000;
        }

        int leftSnow = 0;
        int centerSnow = 0;
        int rightSnow = 0;
        int midIce = 0;
        int warmOceanPenalty = 0;
        for (int dist = 36; dist <= 144; dist += 18) {
            for (int side = -90; side <= 90; side += 18) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                final Holder<Biome> biome =
                        level.getUncachedNoiseBiome(sx >> 2, seaLevel >> 2, sz >> 2);
                if (isSnowyLand(biome)) {
                    if (side < -18) {
                        leftSnow++;
                    } else if (side > 18) {
                        rightSnow++;
                    } else if (dist >= 54) {
                        centerSnow++;
                    }
                } else if (isFrozenOcean(biome)) {
                    if (dist <= 90 && Math.abs(side) <= 54) {
                        midIce++;
                    }
                } else if (biome.is(BiomeTags.IS_OCEAN)) {
                    warmOceanPenalty++;
                }
            }
        }
        int sectorsWithSnow = 0;
        if (leftSnow >= 4) {
            sectorsWithSnow++;
        }
        if (centerSnow >= 4) {
            sectorsWithSnow++;
        }
        if (rightSnow >= 4) {
            sectorsWithSnow++;
        }
        return sectorsWithSnow * 180
                + Math.min(leftSnow, 18) * 6
                + Math.min(centerSnow, 18) * 8
                + Math.min(rightSnow, 18) * 6
                + Math.min(midIce, 24) * 5
                - warmOceanPenalty * 10;
    }

    private static boolean hasFlatSeaLevelRink(
            final ServerLevel level, final int cx, final int cz, final int seaLevel) {
        for (int dx = -FROZEN_CLEAR_CHECK_RADIUS; dx <= FROZEN_CLEAR_CHECK_RADIUS; dx += 5) {
            for (int dz = -FROZEN_CLEAR_CHECK_RADIUS; dz <= FROZEN_CLEAR_CHECK_RADIUS; dz += 5) {
                final int top =
                        loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, cx + dx, cz + dz);
                if (top > seaLevel) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int scoreFrozenBayVista(
            final ServerLevel level,
            final int x,
            final int z,
            final int seaLevel,
            final float yaw) {
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);
        int openIce = 0;
        int icebergs = 0;
        int snowyLandLeft = 0;
        int snowyLandCenter = 0;
        int snowyLandRight = 0;
        int spruceTrees = 0;
        int closeObstructions = 0;

        for (int dist = 4; dist <= 22; dist += 4) {
            for (int side = -8; side <= 8; side += 4) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                if (loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, sx, sz) > seaLevel) {
                    closeObstructions++;
                }
            }
        }

        for (int dist = VISTA_MIN_DIST; dist <= VISTA_MAX_DIST; dist += VISTA_STEP) {
            for (int side = -VISTA_HALF_WIDTH; side <= VISTA_HALF_WIDTH; side += VISTA_STEP) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                final int top = loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, sx, sz);
                final BlockState surface = level.getBlockState(new BlockPos(sx, top - 1, sz));
                final Holder<Biome> biome =
                        level.getUncachedNoiseBiome(sx >> 2, Math.max(top, seaLevel) >> 2, sz >> 2);

                if (top <= seaLevel && isFrozenOcean(biome)) {
                    openIce++;
                } else if (top >= seaLevel + 3 && surface.is(BlockTags.ICE)) {
                    icebergs++;
                } else if (top >= seaLevel + 1
                        && (isSnowyLand(biome) || surface.is(BlockTags.SNOW))) {
                    if (side < -18) {
                        snowyLandLeft++;
                    } else if (side > 18) {
                        snowyLandRight++;
                    } else {
                        snowyLandCenter++;
                    }
                }
                if (surface.is(Blocks.SPRUCE_LEAVES)) {
                    spruceTrees++;
                }
            }
        }

        final int totalSnow = snowyLandLeft + snowyLandCenter + snowyLandRight;
        int surroundBonus = 0;
        if (snowyLandLeft >= 3) {
            surroundBonus += 120;
        }
        if (snowyLandCenter >= 3) {
            surroundBonus += 140;
        }
        if (snowyLandRight >= 3) {
            surroundBonus += 120;
        }
        int score =
                surroundBonus
                        + Math.min(openIce, 50) * 4
                        + Math.min(totalSnow, 45) * 6
                        + Math.min(icebergs, 25) * 4
                        + Math.min(spruceTrees, 25) * 4
                        - closeObstructions * 30;
        if (totalSnow < 6) {
            score -= 300;
        }
        if (openIce < 18) {
            score -= 250;
        }
        return score;
    }

    /** Freezes open surface water at sea level inside the skating zone, leaving icebergs intact. */
    private static void freezeOceanSurface(
            final ServerLevel level, final BlockPos center, final int radius) {
        final int seaY = level.getSeaLevel() - 1;
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        final int radiusSq = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radiusSq) {
                    continue;
                }
                final int bx = center.getX() + dx;
                final int bz = center.getZ() + dz;
                final BlockPos surfacePos = cursor.set(bx, seaY, bz);
                final BlockState surface = level.getBlockState(surfacePos);
                final BlockState above = level.getBlockState(cursor.set(bx, seaY + 1, bz));
                if ((surface.is(Blocks.WATER) || surface.is(Blocks.FROSTED_ICE))
                        && (above.isAir() || above.is(Blocks.SNOW))) {
                    level.setBlock(
                            cursor.set(bx, seaY, bz),
                            Blocks.ICE.defaultBlockState(),
                            Block.UPDATE_CLIENTS);
                    if (above.is(Blocks.SNOW)) {
                        level.setBlock(
                                cursor.set(bx, seaY + 1, bz),
                                Blocks.AIR.defaultBlockState(),
                                Block.UPDATE_CLIENTS);
                    }
                } else if (surface.is(Blocks.ICE) && above.is(Blocks.SNOW)) {
                    level.setBlock(
                            cursor.set(bx, seaY + 1, bz),
                            Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /**
     * Places a small natural rocky outcrop at the frozen edge under Alex and Sam for Shot 1 so both
     * players' skates stand crisp and particle-free against natural stone and ice.
     */
    private static void prepareCloseupRockyEdge(final ServerLevel level, final BlockPos center) {
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) {
                    continue;
                }
                final int hash = Math.abs(dx * 7 + dz * 13);
                final Block block =
                        switch (hash % 3) {
                            case 0 -> Blocks.STONE;
                            case 1 -> Blocks.ANDESITE;
                            default -> Blocks.COBBLESTONE;
                        };
                level.setBlock(
                        cursor.set(center.getX() + dx, center.getY(), center.getZ() + dz),
                        block.defaultBlockState(),
                        Block.UPDATE_CLIENTS);
                level.setBlock(
                        cursor.set(center.getX() + dx, center.getY() + 1, center.getZ() + dz),
                        Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void restoreCloseupIce(final ServerLevel level, final BlockPos center) {
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                level.setBlock(
                        cursor.set(center.getX() + dx, center.getY(), center.getZ() + dz),
                        Blocks.ICE.defaultBlockState(),
                        Block.UPDATE_CLIENTS);
                level.setBlock(
                        cursor.set(center.getX() + dx, center.getY() + 1, center.getZ() + dz),
                        Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS);
            }
        }
    }

    private static SceneSite findScenicClearing(
            final ServerLevel level,
            final BlockPos origin,
            final int minDist,
            final int scanRadius) {
        final int minSq = minDist * minDist;
        final int seaLevel = level.getSeaLevel();
        SceneSite best = null;
        int bestScore = Integer.MIN_VALUE;

        for (int dx = -scanRadius; dx <= scanRadius; dx += CLEARING_SCAN_STEP) {
            for (int dz = -scanRadius; dz <= scanRadius; dz += CLEARING_SCAN_STEP) {
                if (dx * dx + dz * dz < minSq) {
                    continue;
                }
                final int x = origin.getX() + dx;
                final int z = origin.getZ() + dz;
                final int y = surfaceY(level, x, z);
                if (y < seaLevel + 1 || y > seaLevel + 28) {
                    continue;
                }
                final BlockPos floorPos = new BlockPos(x, y - 1, z);
                final BlockState floor = level.getBlockState(floorPos);
                if (!level.getFluidState(floorPos).isEmpty()
                        || !(floor.is(BlockTags.GRASS_BLOCKS) || floor.is(BlockTags.DIRT))) {
                    continue;
                }
                for (float yaw : CARDINAL_YAWS) {
                    final int score = scoreNaturalClearing(level, x, y, z, yaw);
                    if (score > bestScore) {
                        bestScore = score;
                        best = new SceneSite(new Vec3(x + HALF_BLOCK, y, z + HALF_BLOCK), yaw);
                    }
                }
            }
        }
        require(best != null, "Could not find a scenic clearing near " + origin);
        return best;
    }

    private static int scoreNaturalClearing(
            final ServerLevel level, final int x, final int y, final int z, final float yaw) {
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);
        int flatnessPenalty = 0;
        int waterPenalty = 0;
        for (int f = -4; f <= 20; f += 4) {
            for (int r = -10; r <= 10; r += 4) {
                final int sx = Mth.floor(x + forward.x * f + right.x * r);
                final int sz = Mth.floor(z + forward.z * f + right.z * r);
                final int sy = surfaceY(level, sx, sz);
                flatnessPenalty += Math.abs(sy - y);
                if (!level.getFluidState(new BlockPos(sx, sy - 1, sz)).isEmpty()) {
                    waterPenalty += 12;
                }
            }
        }
        int trees = 0;
        int hills = 0;
        for (int dist = 24; dist <= 64; dist += 8) {
            for (int side = -32; side <= 32; side += 8) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                final int topMotion = loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, sx, sz);
                final int topNoLeaves = surfaceY(level, sx, sz);
                if (topMotion > topNoLeaves
                        && level.getBlockState(new BlockPos(sx, topMotion - 1, sz))
                                .is(BlockTags.LEAVES)) {
                    trees++;
                }
                if (topNoLeaves >= y + 4 && topNoLeaves <= y + 26) {
                    hills++;
                }
            }
        }
        int score =
                Math.min(trees, 20) * 4
                        + Math.min(hills, 18) * 5
                        - flatnessPenalty * 2
                        - waterPenalty;
        final Holder<Biome> biome = level.getBiome(new BlockPos(x, y, z));
        if (biome.is(Biomes.PLAINS) || biome.is(Biomes.MEADOW) || biome.is(Biomes.FOREST)) {
            score += 35;
        }
        return score;
    }

    /**
     * Builds a bright, natural-world Minecraft skate park (smooth stone plaza, polished deepslate
     * quarter-pipe ramps, iron-bar grind rail funbox, lantern posts, and benches) terraced cleanly
     * into the natural clearing.
     */
    private static void buildNaturalSkatePark(final ServerLevel level, final SceneSite park) {
        final int originX = Mth.floor(park.origin().x);
        final int floorY = Mth.floor(park.origin().y) - 1;
        final int originZ = Mth.floor(park.origin().z);
        final Direction fwd = directionFromCardinalYaw(park.yaw());
        final Direction right = fwd.getClockWise();
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int f = -PARK_BACK_EXTENT; f <= PARK_FRONT_EXTENT; f++) {
            for (int r = -PARK_HALF_WIDTH; r <= PARK_HALF_WIDTH; r++) {
                final int bx = originX + fwd.getStepX() * f + right.getStepX() * r;
                final int bz = originZ + fwd.getStepZ() * f + right.getStepZ() * r;
                final boolean border =
                        f == -PARK_BACK_EXTENT
                                || f == PARK_FRONT_EXTENT
                                || Math.abs(r) == PARK_HALF_WIDTH;
                final boolean laneStripe = Math.abs(r) == 4 || f == 8 || f == 16;
                final Block floorBlock;
                if (border) {
                    floorBlock = Blocks.STONE_BRICKS;
                } else if (laneStripe) {
                    floorBlock = Blocks.POLISHED_ANDESITE;
                } else {
                    floorBlock = Blocks.SMOOTH_STONE;
                }
                setCourtColumn(level, cursor, bx, floorY, bz, floorBlock, PARK_CLEAR_HEIGHT);
            }
        }

        // Far quarter-pipe ramp along the back edge.
        for (int r = -PARK_HALF_WIDTH + 2; r <= PARK_HALF_WIDTH - 2; r++) {
            setParkBlock(
                    level,
                    originX,
                    floorY + 1,
                    originZ,
                    fwd,
                    right,
                    PARK_FRONT_EXTENT - 4,
                    r,
                    Blocks.POLISHED_DEEPSLATE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            setParkBlock(
                    level,
                    originX,
                    floorY + 1,
                    originZ,
                    fwd,
                    right,
                    PARK_FRONT_EXTENT - 3,
                    r,
                    Blocks.POLISHED_DEEPSLATE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    originX,
                    floorY + 1,
                    originZ,
                    fwd,
                    right,
                    PARK_FRONT_EXTENT - 2,
                    r,
                    Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            setParkBlock(
                    level,
                    originX,
                    floorY + 2,
                    originZ,
                    fwd,
                    right,
                    PARK_FRONT_EXTENT - 2,
                    r,
                    Blocks.POLISHED_DEEPSLATE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            for (int depth = PARK_FRONT_EXTENT - 1; depth <= PARK_FRONT_EXTENT; depth++) {
                setParkBlock(
                        level,
                        originX,
                        floorY + 1,
                        originZ,
                        fwd,
                        right,
                        depth,
                        r,
                        Blocks.STONE_BRICKS.defaultBlockState());
                setParkBlock(
                        level,
                        originX,
                        floorY + 2,
                        originZ,
                        fwd,
                        right,
                        depth,
                        r,
                        Blocks.SMOOTH_STONE.defaultBlockState());
            }
            setParkBlock(
                    level,
                    originX,
                    floorY + 3,
                    originZ,
                    fwd,
                    right,
                    PARK_FRONT_EXTENT,
                    r,
                    Blocks.IRON_BARS.defaultBlockState());
        }

        // Left side quarter-pipe ramp.
        for (int f = 4; f <= 18; f++) {
            setParkBlock(
                    level,
                    originX,
                    floorY + 1,
                    originZ,
                    fwd,
                    right,
                    f,
                    -PARK_HALF_WIDTH + 3,
                    Blocks.POLISHED_DEEPSLATE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            setParkBlock(
                    level,
                    originX,
                    floorY + 1,
                    originZ,
                    fwd,
                    right,
                    f,
                    -PARK_HALF_WIDTH + 2,
                    Blocks.POLISHED_DEEPSLATE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, right.getOpposite())
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    originX,
                    floorY + 1,
                    originZ,
                    fwd,
                    right,
                    f,
                    -PARK_HALF_WIDTH + 1,
                    Blocks.STONE_BRICKS.defaultBlockState());
            setParkBlock(
                    level,
                    originX,
                    floorY + 2,
                    originZ,
                    fwd,
                    right,
                    f,
                    -PARK_HALF_WIDTH + 1,
                    Blocks.POLISHED_DEEPSLATE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, right.getOpposite())
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    originX,
                    floorY + 1,
                    originZ,
                    fwd,
                    right,
                    f,
                    -PARK_HALF_WIDTH,
                    Blocks.STONE_BRICKS.defaultBlockState());
            setParkBlock(
                    level,
                    originX,
                    floorY + 2,
                    originZ,
                    fwd,
                    right,
                    f,
                    -PARK_HALF_WIDTH,
                    Blocks.SMOOTH_STONE.defaultBlockState());
            setParkBlock(
                    level,
                    originX,
                    floorY + 3,
                    originZ,
                    fwd,
                    right,
                    f,
                    -PARK_HALF_WIDTH,
                    Blocks.IRON_BARS.defaultBlockState());
        }

        // Low funbox + iron-bar grind rail on the right-center side.
        for (int f = 9; f <= 13; f++) {
            for (int r = 5; r <= 7; r++) {
                final BlockState state =
                        (f == 9 || f == 13)
                                ? Blocks.SMOOTH_STONE_SLAB
                                        .defaultBlockState()
                                        .setValue(SlabBlock.TYPE, SlabType.BOTTOM)
                                : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                setParkBlock(level, originX, floorY + 1, originZ, fwd, right, f, r, state);
            }
            if (f >= 10 && f <= 12) {
                setParkBlock(level, originX, floorY + 2, originZ, fwd, right, f, 6, railAlong(fwd));
            }
        }

        // Spectator benches and lantern posts.
        for (int f = 4; f <= 7; f++) {
            setParkBlock(
                    level,
                    originX,
                    floorY + 1,
                    originZ,
                    fwd,
                    right,
                    f,
                    PARK_HALF_WIDTH - 1,
                    Blocks.OAK_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, right)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
        }
        placeLanternPost(level, originX, floorY, originZ, fwd, right, 3, PARK_HALF_WIDTH);
        placeLanternPost(level, originX, floorY, originZ, fwd, right, 16, PARK_HALF_WIDTH);
        placeLanternPost(level, originX, floorY, originZ, fwd, right, 3, -PARK_HALF_WIDTH);
        placeLanternPost(
                level,
                originX,
                floorY + 2,
                originZ,
                fwd,
                right,
                PARK_FRONT_EXTENT,
                -PARK_HALF_WIDTH + 2);
        placeLanternPost(
                level,
                originX,
                floorY + 2,
                originZ,
                fwd,
                right,
                PARK_FRONT_EXTENT,
                PARK_HALF_WIDTH - 2);
        for (int r = -PARK_HALF_WIDTH; r <= PARK_HALF_WIDTH; r += 4) {
            setParkBlock(
                    level,
                    originX,
                    floorY,
                    originZ,
                    fwd,
                    right,
                    -PARK_BACK_EXTENT,
                    r,
                    Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        }
    }

    /**
     * Builds a sunlit weathered stone-brick courtyard arena nestled into a second natural clearing
     * for Shot 5 (roller skating melee combat).
     */
    private static void buildStoneCourtyardArena(final ServerLevel level, final SceneSite arena) {
        final int originX = Mth.floor(arena.origin().x);
        final int floorY = Mth.floor(arena.origin().y) - 1;
        final int originZ = Mth.floor(arena.origin().z);
        final Direction fwd = directionFromCardinalYaw(arena.yaw());
        final Direction right = fwd.getClockWise();
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int f = -ARENA_HALF_SIZE; f <= ARENA_HALF_SIZE; f++) {
            for (int r = -ARENA_HALF_SIZE; r <= ARENA_HALF_SIZE; r++) {
                final int bx = originX + fwd.getStepX() * f + right.getStepX() * r;
                final int bz = originZ + fwd.getStepZ() * f + right.getStepZ() * r;
                final int hash = Math.abs(f * 31 + r * 17);
                final Block floorBlock;
                if (Math.abs(f) == ARENA_HALF_SIZE || Math.abs(r) == ARENA_HALF_SIZE) {
                    floorBlock = Blocks.STONE_BRICKS;
                } else if (hash % 7 == 0) {
                    floorBlock = Blocks.MOSSY_STONE_BRICKS;
                } else if (hash % 5 == 0) {
                    floorBlock = Blocks.CRACKED_STONE_BRICKS;
                } else if (hash % 3 == 0) {
                    floorBlock = Blocks.COBBLESTONE;
                } else {
                    floorBlock = Blocks.STONE_BRICKS;
                }
                setCourtColumn(level, cursor, bx, floorY, bz, floorBlock, ARENA_CLEAR_HEIGHT);
            }
        }

        for (int i = -ARENA_HALF_SIZE; i <= ARENA_HALF_SIZE; i++) {
            if (Math.abs(i) > 3) {
                setParkBlock(
                        level,
                        originX,
                        floorY + 1,
                        originZ,
                        fwd,
                        right,
                        ARENA_HALF_SIZE,
                        i,
                        Blocks.STONE_BRICK_WALL.defaultBlockState());
                setParkBlock(
                        level,
                        originX,
                        floorY + 1,
                        originZ,
                        fwd,
                        right,
                        i,
                        -ARENA_HALF_SIZE,
                        Blocks.STONE_BRICK_WALL.defaultBlockState());
                setParkBlock(
                        level,
                        originX,
                        floorY + 1,
                        originZ,
                        fwd,
                        right,
                        i,
                        ARENA_HALF_SIZE,
                        Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }
        final int[] pillarCoords = {-ARENA_HALF_SIZE, -5, 5, ARENA_HALF_SIZE};
        for (int side : new int[] {-ARENA_HALF_SIZE, ARENA_HALF_SIZE}) {
            for (int f : pillarCoords) {
                if (f == -ARENA_HALF_SIZE && Math.abs(side) == ARENA_HALF_SIZE) {
                    continue;
                }
                buildStonePillar(level, originX, floorY, originZ, fwd, right, f, side);
            }
        }
        buildStonePillar(level, originX, floorY, originZ, fwd, right, ARENA_HALF_SIZE, -4);
        buildStonePillar(level, originX, floorY, originZ, fwd, right, ARENA_HALF_SIZE, 4);
    }

    private static void buildStonePillar(
            final ServerLevel level,
            final int originX,
            final int floorY,
            final int originZ,
            final Direction fwd,
            final Direction right,
            final int f,
            final int r) {
        setParkBlock(
                level,
                originX,
                floorY + 1,
                originZ,
                fwd,
                right,
                f,
                r,
                Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        setParkBlock(
                level,
                originX,
                floorY + 2,
                originZ,
                fwd,
                right,
                f,
                r,
                Blocks.STONE_BRICKS.defaultBlockState());
        setParkBlock(
                level,
                originX,
                floorY + 3,
                originZ,
                fwd,
                right,
                f,
                r,
                Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
        setParkBlock(
                level,
                originX,
                floorY + 4,
                originZ,
                fwd,
                right,
                f,
                r,
                Blocks.LANTERN.defaultBlockState());
    }

    private static void placeLanternPost(
            final ServerLevel level,
            final int originX,
            final int baseY,
            final int originZ,
            final Direction fwd,
            final Direction right,
            final int f,
            final int r) {
        setParkBlock(
                level,
                originX,
                baseY + 1,
                originZ,
                fwd,
                right,
                f,
                r,
                Blocks.OAK_FENCE.defaultBlockState());
        setParkBlock(
                level,
                originX,
                baseY + 2,
                originZ,
                fwd,
                right,
                f,
                r,
                Blocks.OAK_FENCE.defaultBlockState());
        setParkBlock(
                level,
                originX,
                baseY + 3,
                originZ,
                fwd,
                right,
                f,
                r,
                Blocks.LANTERN.defaultBlockState());
    }

    private static BlockState railAlong(final Direction fwd) {
        final BlockState base = Blocks.IRON_BARS.defaultBlockState();
        if (fwd.getAxis() == Direction.Axis.Z) {
            return base.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
        }
        return base.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true);
    }

    private static void setCourtColumn(
            final ServerLevel level,
            final BlockPos.MutableBlockPos cursor,
            final int x,
            final int floorY,
            final int z,
            final Block floorBlock,
            final int clearHeight) {
        // Clear from top down first so tall grass / flowers do not pop into dropped items.
        for (int dy = clearHeight; dy >= 1; dy--) {
            final BlockPos airPos = cursor.set(x, floorY + dy, z);
            if (!level.getBlockState(airPos).isAir()) {
                level.setBlock(
                        airPos,
                        Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        level.setBlock(
                cursor.set(x, floorY, z),
                floorBlock.defaultBlockState(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (int y = floorY - 1; y >= floorY - 5; y--) {
            final BlockPos belowPos = cursor.set(x, y, z);
            if (level.getBlockState(belowPos).isAir() || !level.getFluidState(belowPos).isEmpty()) {
                level.setBlock(
                        belowPos,
                        Blocks.STONE.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } else {
                break;
            }
        }
    }

    private static void setParkBlock(
            final ServerLevel level,
            final int originX,
            final int y,
            final int originZ,
            final Direction fwd,
            final Direction right,
            final int f,
            final int r,
            final BlockState state) {
        final int bx = originX + fwd.getStepX() * f + right.getStepX() * r;
        final int bz = originZ + fwd.getStepZ() * f + right.getStepZ() * r;
        level.setBlock(new BlockPos(bx, y, bz), state, Block.UPDATE_CLIENTS);
    }

    private static Direction directionFromCardinalYaw(final float yaw) {
        final float wrapped = wrapDegrees(yaw);
        if (Math.abs(wrapped) < 45.0F) {
            return Direction.SOUTH;
        }
        if (wrapped >= 45.0F && wrapped < 135.0F) {
            return Direction.WEST;
        }
        if (wrapped <= -45.0F && wrapped > -135.0F) {
            return Direction.EAST;
        }
        return Direction.NORTH;
    }

    private static void stageSkatersAtStart(
            final ServerLevel level, final List<SkaterPlan> skaters) {
        for (SkaterPlan plan : skaters) {
            final ServerPlayer bot = plan.bot().player();
            bot.stopUsingItem();
            bot.removeAllEffects();
            bot.setArrowCount(0);
            bot.setStingerCount(0);
            bot.setShiftKeyDown(false);
            bot.setPose(Pose.STANDING);
            bot.setGameMode(GameType.SURVIVAL);
            equipBotSkater(bot, level, plan);
            teleportPlayer(bot, plan.startPos(), plan.yaw(), plan.pitch());
            syncBotState(level, bot);
        }
    }

    /**
     * Broadcasts every equipment slot and ticks the bot so tracking clients immediately render
     * updated armor, skates, weapons, and cleared effects across scenes.
     */
    private static void syncBotState(final ServerLevel level, final ServerPlayer bot) {
        bot.doTick();
        final List<Pair<EquipmentSlot, ItemStack>> equipment = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            equipment.add(Pair.of(slot, bot.getItemBySlot(slot).copy()));
        }
        level.getChunkSource()
                .sendToTrackingPlayers(
                        bot, new ClientboundSetEquipmentPacket(bot.getId(), equipment));
    }

    private static void syncAllBots(
            final TestDedicatedServerContext server, final List<SkaterPlan> skaters) {
        server.runOnServer(
                minecraftServer -> {
                    final ServerLevel level = minecraftServer.overworld();
                    for (SkaterPlan plan : skaters) {
                        syncBotState(level, plan.bot().player());
                    }
                });
    }

    private static void startEnumBotActions(
            final TestDedicatedServerContext server, final List<SkaterPlan> skaters) {
        server.runOnServer(
                minecraftServer -> {
                    final ServerLevel level = minecraftServer.overworld();
                    for (SkaterPlan plan : skaters) {
                        final ServerPlayer bot = plan.bot().player();
                        if (plan.action() == EnumBotAction.DRAW_BOW) {
                            bot.startUsingItem(InteractionHand.MAIN_HAND);
                        } else if (plan.action() == EnumBotAction.RAISE_SHIELD) {
                            bot.startUsingItem(InteractionHand.OFF_HAND);
                        }
                        syncBotState(level, bot);
                    }
                });
    }

    private static void stopEnumBotActions(
            final TestDedicatedServerContext server, final List<SkaterPlan> skaters) {
        server.runOnServer(
                minecraftServer -> {
                    for (SkaterPlan plan : skaters) {
                        final ServerPlayer bot = plan.bot().player();
                        bot.stopUsingItem();
                        bot.setShiftKeyDown(false);
                    }
                });
    }

    private static void runSkatingTicks(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final List<SkaterPlan> skaters,
            final int ticks,
            final boolean continuePastEnd) {
        for (int step = 1; step <= ticks; step++) {
            final double progress = (double) step / (double) Math.max(ticks, 1);
            final boolean spawnParticles = (step % 2 == 0);
            server.runOnServer(
                    minecraftServer -> {
                        final ServerLevel level = minecraftServer.overworld();
                        for (SkaterPlan plan : skaters) {
                            final ServerPlayer bot = plan.bot().player();
                            final Vec3 nextPos;
                            if (continuePastEnd) {
                                final Vec3 vel =
                                        plan.endPos()
                                                .subtract(plan.startPos())
                                                .scale(1.0D / BOT_COAST_STEP_DIVISOR);
                                nextPos = bot.position().add(vel);
                            } else {
                                nextPos = plan.startPos().lerp(plan.endPos(), progress);
                            }
                            final Vec3 delta = nextPos.subtract(bot.position());
                            bot.setPos(nextPos.x, nextPos.y, nextPos.z);
                            bot.setYRot(plan.yaw());
                            bot.setYHeadRot(plan.yaw());
                            bot.setYBodyRot(plan.yaw());
                            bot.setXRot(plan.pitch());
                            bot.setDeltaMovement(delta);
                            bot.setOnGround(true);
                            bot.doTick();
                            if (spawnParticles) {
                                final ParticleOptions particle =
                                        plan.skateKind() == EnumSkateKind.ICE
                                                ? ParticleTypes.SNOWFLAKE
                                                : new DustParticleOptions(ROLLER_DUST_COLOR, 1.0F);
                                level.sendParticles(
                                        particle,
                                        nextPos.x - delta.x * 1.5D,
                                        nextPos.y + 0.12D,
                                        nextPos.z - delta.z * 1.5D,
                                        2,
                                        0.12D,
                                        0.04D,
                                        0.12D,
                                        0.01D);
                            }
                        }
                    });
            context.waitTick();
        }
    }

    private static void launchArrow(
            final ServerLevel level,
            final ServerPlayer shooter,
            final Vec3 origin,
            final Vec3 target,
            final EnumArrowStyle style) {
        final Vec3 direction = target.subtract(origin).normalize();
        final Vec3 start = origin.add(direction.scale(1.25D));
        final AbstractArrow projectile;
        if (style == EnumArrowStyle.SPECTRAL) {
            projectile =
                    new SpectralArrow(
                            level,
                            start.x,
                            start.y,
                            start.z,
                            new ItemStack(Items.SPECTRAL_ARROW),
                            new ItemStack(Items.BOW));
        } else {
            projectile =
                    new Arrow(
                            level,
                            start.x,
                            start.y,
                            start.z,
                            new ItemStack(Items.ARROW),
                            new ItemStack(Items.BOW));
        }
        projectile.setOwner(shooter);
        projectile.setCritArrow(true);
        projectile.shoot(
                direction.x, direction.y + 0.05D, direction.z, (float) RANGED_ARROW_SPEED, 0.0F);
        level.addFreshEntity(projectile);
    }

    private static void equipViewerCloseup(final ServerPlayer viewer, final ServerLevel level) {
        viewer.getInventory().clearContent();
        viewer.getInventory().setItem(SLOT_ZERO, new ItemStack(ModItems.blueIceSword()));
        viewer.getInventory().setItem(SLOT_ONE, new ItemStack(Items.DIAMOND_PICKAXE));
        viewer.getInventory().setItem(SLOT_TWO, new ItemStack(ModItems.rollerSkates()));
        viewer.getInventory().setItem(SLOT_THREE, new ItemStack(Items.BOW));
        viewer.getInventory().setItem(SLOT_FOUR, new ItemStack(Items.COOKED_BEEF, STACK_STEAK));
        viewer.getInventory().setItem(SLOT_FIVE, new ItemStack(Items.TORCH, STACK_TORCHES));
        viewer.getInventory()
                .setItem(SLOT_SIX, new ItemStack(Items.COBBLESTONE, STACK_COBBLESTONE));
        viewer.getInventory().setItem(SLOT_SEVEN, new ItemStack(Items.SPYGLASS));
        viewer.getInventory().setSelectedSlot(SLOT_EIGHT);

        viewer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        viewer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        viewer.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        viewer.setItemSlot(EquipmentSlot.FEET, skateStack(level, EnumSkateKind.ICE, null, false));
        viewer.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        restoreVitals(viewer);
    }

    private static void equipBotCloseupRollerSkates(final ServerPlayer bot) {
        bot.getInventory().clearContent();
        bot.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
        bot.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        bot.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.rollerSkates()));
        bot.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        bot.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        restoreVitals(bot);
    }

    private static void equipViewerSkating(
            final ServerPlayer viewer,
            final ServerLevel level,
            final EnumSkateKind skateKind,
            final boolean rangedCombat,
            final boolean meleeCombat) {
        viewer.getInventory().clearContent();
        if (rangedCombat) {
            viewer.getInventory().setItem(SLOT_ZERO, new ItemStack(Items.BOW));
            viewer.getInventory().setItem(SLOT_ONE, chargedCrossbow());
            viewer.getInventory().setItem(SLOT_TWO, new ItemStack(ModItems.blueIceSword()));
            viewer.getInventory()
                    .setItem(SLOT_THREE, new ItemStack(Items.GOLDEN_CARROT, STACK_GOLDEN_CARROTS));
            viewer.getInventory().setItem(SLOT_FOUR, new ItemStack(Items.ARROW, STACK_ARROWS));
            viewer.getInventory().setItem(SLOT_FIVE, new ItemStack(Items.TORCH, STACK_TORCHES));
            viewer.getInventory().setItem(SLOT_SIX, new ItemStack(Items.SPYGLASS));
            viewer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            viewer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            viewer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            viewer.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ARROW));
            viewer.getInventory().setSelectedSlot(SLOT_ZERO);
        } else if (meleeCombat) {
            viewer.getInventory().setItem(SLOT_ZERO, new ItemStack(ModItems.blueIceSword()));
            viewer.getInventory().setItem(SLOT_ONE, new ItemStack(Items.DIAMOND_AXE));
            viewer.getInventory().setItem(SLOT_TWO, new ItemStack(Items.BOW));
            viewer.getInventory()
                    .setItem(SLOT_THREE, new ItemStack(Items.GOLDEN_CARROT, STACK_GOLDEN_CARROTS));
            viewer.getInventory().setItem(SLOT_FOUR, new ItemStack(Items.COOKED_BEEF, STACK_STEAK));
            viewer.getInventory().setItem(SLOT_FIVE, new ItemStack(Items.TORCH, STACK_TORCHES));
            viewer.getInventory().setItem(SLOT_SIX, new ItemStack(Items.WATER_BUCKET));
            viewer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            viewer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            viewer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            viewer.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            viewer.getInventory().setSelectedSlot(SLOT_ZERO);
        } else {
            viewer.getInventory().setItem(SLOT_ZERO, new ItemStack(ModItems.packedIceSword()));
            viewer.getInventory().setItem(SLOT_ONE, new ItemStack(Items.DIAMOND_PICKAXE));
            viewer.getInventory().setItem(SLOT_TWO, new ItemStack(Items.BOW));
            viewer.getInventory()
                    .setItem(SLOT_THREE, new ItemStack(Items.COOKED_BEEF, STACK_STEAK));
            viewer.getInventory().setItem(SLOT_FOUR, new ItemStack(Items.TORCH, STACK_TORCHES));
            viewer.getInventory().setItem(SLOT_FIVE, new ItemStack(Items.SPYGLASS));
            viewer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            viewer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            viewer.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            viewer.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            viewer.getInventory().setSelectedSlot(SLOT_ZERO);
        }
        viewer.setItemSlot(
                EquipmentSlot.FEET,
                skateStack(
                        level, skateKind, null, skateKind == EnumSkateKind.ICE && !rangedCombat));
        restoreVitals(viewer);
    }

    private static void equipBotSkater(
            final ServerPlayer bot, final ServerLevel level, final SkaterPlan plan) {
        bot.getInventory().clearContent();
        switch (plan.armor()) {
            case IRON_EXPLORER -> {
                bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                bot.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            }
            case DIAMOND_WINTER -> {
                bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                bot.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            }
            case GOLDEN_SCOUT -> {
                bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
                bot.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            }
            case CHAIN_SCOUT -> {
                bot.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
                bot.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            }
            case LEATHER_SKATER -> {
                bot.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                final ItemStack tunic = new ItemStack(Items.LEATHER_CHESTPLATE);
                tunic.set(DataComponents.DYED_COLOR, new DyedItemColor(DYE_CYAN));
                bot.setItemSlot(EquipmentSlot.CHEST, tunic);
                bot.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            }
            case NETHERITE_RANGER -> {
                bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                bot.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            }
        }
        bot.setItemSlot(
                EquipmentSlot.FEET, skateStack(level, plan.skateKind(), plan.dyeColor(), false));

        switch (plan.weapon()) {
            case EMPTY_CASUAL -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                bot.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case ICE_SWORD_AND_TORCH -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.iceSword()));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TORCH));
            }
            case PACKED_ICE_SWORD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.packedIceSword()));
                bot.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case SPYGLASS_AND_TORCH -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SPYGLASS));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TORCH));
            }
            case BOW_DRAWING -> {
                bot.getInventory().setItem(SLOT_ONE, new ItemStack(Items.ARROW, STACK_ARROWS));
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ARROW));
            }
            case CHARGED_CROSSBOW -> {
                bot.getInventory().setItem(SLOT_ONE, new ItemStack(Items.ARROW, STACK_ARROWS));
                bot.setItemSlot(EquipmentSlot.MAINHAND, chargedCrossbow());
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case AXE_AND_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case SWORD_AND_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case PACKED_ICE_SWORD_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.packedIceSword()));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case BLUE_ICE_SWORD_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.blueIceSword()));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
        }
        restoreVitals(bot);
    }

    private static ItemStack skateStack(
            final ServerLevel level,
            final EnumSkateKind kind,
            final Integer dyeColor,
            final boolean withTrim) {
        final Item item =
                kind == EnumSkateKind.ICE ? ModItems.iceSkates() : ModItems.rollerSkates();
        final ItemStack stack = new ItemStack(item);
        if (dyeColor != null) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(dyeColor));
        }
        if (withTrim) {
            stack.set(
                    DataComponents.TRIM,
                    new ArmorTrim(
                            level.registryAccess()
                                    .lookupOrThrow(Registries.TRIM_MATERIAL)
                                    .getOrThrow(TrimMaterials.DIAMOND),
                            level.registryAccess()
                                    .lookupOrThrow(Registries.TRIM_PATTERN)
                                    .getOrThrow(TrimPatterns.COAST)));
        }
        return stack;
    }

    private static ItemStack chargedCrossbow() {
        final ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.set(
                DataComponents.CHARGED_PROJECTILES,
                ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
        return crossbow;
    }

    private static void restoreVitals(final ServerPlayer player) {
        player.removeAllEffects();
        player.setArrowCount(0);
        player.setStingerCount(0);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(FoodConstants.MAX_FOOD);
        player.setExperienceLevels(GALLERY_XP_LEVEL);
        player.setExperiencePoints(0);
    }

    private static void resetScene(
            final ServerLevel level, final Vec3 center, final List<GalleryBot> bots) {
        for (GalleryBot bot : bots) {
            final ServerPlayer player = bot.player();
            player.stopUsingItem();
            player.removeAllEffects();
            player.setArrowCount(0);
            player.setStingerCount(0);
            player.setShiftKeyDown(false);
            player.setPose(Pose.STANDING);
            player.setLastClientInput(Input.EMPTY);
            parkBot(player, center);
        }
        final AABB box = new AABB(center, center).inflate(SCENE_CLEANUP_RADIUS);
        level.getEntitiesOfClass(AbstractArrow.class, box).forEach(Entity::discard);
        level.getEntitiesOfClass(ItemEntity.class, box).forEach(Entity::discard);
    }

    private static void clearDroppedItems(final ServerLevel level, final Vec3 center) {
        final AABB box = new AABB(center, center).inflate(SCENE_CLEANUP_RADIUS);
        level.getEntitiesOfClass(ItemEntity.class, box).forEach(Entity::discard);
    }

    private static void parkBot(final ServerPlayer bot, final Vec3 anchor) {
        bot.setGameMode(GameType.SPECTATOR);
        teleportPlayer(bot, anchor.add(0.0D, 45.0D, -70.0D), 0.0F, 0.0F);
    }

    private static void teleportPlayer(
            final ServerPlayer player, final Vec3 pos, final float yaw, final float pitch) {
        player.teleportTo(player.level(), pos.x, pos.y, pos.z, Set.of(), yaw, pitch, true);
        player.setYHeadRot(yaw);
        player.setYBodyRot(yaw);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
    }

    private static void waitForPlayerAt(final ClientGameTestContext context, final Vec3 target) {
        context.waitFor(
                client ->
                        client.player != null && client.player.position().distanceTo(target) < 1.2D,
                SYNC_TIMEOUT_TICKS);
    }

    private static void waitForSceneReady(final ClientGameTestContext context) {
        ClientGameTestWaits.waitForChunkWindow(
                context, CHUNK_WINDOW_RADIUS, CHUNK_WAIT_TIMEOUT_TICKS);
        ClientGameTestWaits.waitForRenderSettled(
                context, RENDER_STABLE_TICKS, RENDER_WAIT_TIMEOUT_TICKS);
        context.waitTicks(SETTLE_TICKS);
    }

    private static void clearHudNoise(final ClientGameTestContext context) {
        context.runOnClient(
                client -> {
                    client.gui.hud.getChat().clearMessages(false);
                    client.gui.hud.setOverlayMessage(Component.empty(), false);
                    client.gui.toastManager().clear();
                });
        context.waitTick();
    }

    private static void captureShot(
            final ClientGameTestContext context, final Path outputDir, final String name) {
        context.takeScreenshot(
                TestScreenshotOptions.of(name)
                        .disableCounterPrefix()
                        .withSize(SCREENSHOT_WIDTH, SCREENSHOT_HEIGHT)
                        .withDestinationDir(outputDir));
    }

    private static boolean isFrozenOcean(final Holder<Biome> biome) {
        return biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN);
    }

    private static boolean isSnowyLand(final Holder<Biome> biome) {
        return biome.is(Biomes.SNOWY_PLAINS)
                || biome.is(Biomes.SNOWY_TAIGA)
                || biome.is(Biomes.GROVE)
                || biome.is(Biomes.SNOWY_SLOPES)
                || biome.is(Biomes.SNOWY_BEACH)
                || biome.is(Biomes.ICE_SPIKES);
    }

    private static int surfaceY(final ServerLevel level, final int x, final int z) {
        return loadedHeight(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static int loadedHeight(
            final ServerLevel level, final Heightmap.Types type, final int x, final int z) {
        return level.getChunk(x >> 4, z >> 4).getHeight(type, x & 15, z & 15) + 1;
    }

    private static Vec3 horizontalForward(final float yawDegrees) {
        final float rad = (float) Math.toRadians(yawDegrees);
        return new Vec3(-Mth.sin(rad), 0.0D, Mth.cos(rad));
    }

    private static Vec3 horizontalRight(final float yawDegrees) {
        final float rad = (float) Math.toRadians(yawDegrees);
        return new Vec3(-Mth.cos(rad), 0.0D, -Mth.sin(rad));
    }

    private static float yawTowards(final Vec3 from, final Vec3 to) {
        final Vec3 delta = to.subtract(from);
        return (float) Math.toDegrees(Math.atan2(delta.z, delta.x)) - QUARTER_TURN_DEGREES;
    }

    private static float wrapDegrees(final float yaw) {
        return Mth.wrapDegrees(yaw);
    }

    private static ServerPlayer player(final MinecraftServer server, final String name) {
        final ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        require(player != null, "Expected player " + name + " to remain connected");
        return player;
    }

    private static void require(final boolean condition, final String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private enum EnumSkateKind {
        ICE,
        ROLLER
    }

    private enum EnumBotAction {
        SKATE,
        DRAW_BOW,
        RAISE_SHIELD,
        SWING_MELEE
    }

    private enum EnumArmorKit {
        IRON_EXPLORER,
        DIAMOND_WINTER,
        GOLDEN_SCOUT,
        CHAIN_SCOUT,
        LEATHER_SKATER,
        NETHERITE_RANGER
    }

    private enum EnumWeaponKit {
        EMPTY_CASUAL,
        ICE_SWORD_AND_TORCH,
        PACKED_ICE_SWORD,
        SPYGLASS_AND_TORCH,
        BOW_DRAWING,
        CHARGED_CROSSBOW,
        AXE_AND_SHIELD,
        SWORD_AND_SHIELD,
        PACKED_ICE_SWORD_SHIELD,
        BLUE_ICE_SWORD_SHIELD
    }

    private enum EnumArrowStyle {
        CRIT,
        SPECTRAL
    }

    private record SceneSite(Vec3 origin, float yaw) {}

    private record GallerySites(
            SceneSite frozenBay,
            SceneSite frozenCombat,
            SceneSite skatePark,
            SceneSite meleeArena) {}

    private record SkaterPlan(
            GalleryBot bot,
            Vec3 startPos,
            Vec3 endPos,
            float yaw,
            float pitch,
            EnumSkateKind skateKind,
            Integer dyeColor,
            EnumArmorKit armor,
            EnumWeaponKit weapon,
            EnumBotAction action) {}

    /**
     * A real tracked {@link ServerPlayer} backed by an in-memory Netty channel so the client
     * renders genuine multiplayer skaters, skate models, armor, held weapons, and animations.
     */
    private static final class GalleryBot implements AutoCloseable {
        private final MinecraftServer server;
        private final ServerPlayer player;
        private final EmbeddedChannel channel;

        private GalleryBot(
                final MinecraftServer server,
                final ServerPlayer player,
                final EmbeddedChannel channel) {
            this.server = server;
            this.player = player;
            this.channel = channel;
        }

        private static GalleryBot join(
                final MinecraftServer server, final ServerLevel level, final String name) {
            final GameProfile profile = UUIDUtil.createOfflineProfile(name);
            final ServerPlayer player =
                    new ServerPlayer(server, level, profile, ClientInformation.createDefault());
            final ServerPlayer[] playerRef = new ServerPlayer[] {player};
            final Connection connection = new Connection(PacketFlow.SERVERBOUND);
            final EmbeddedChannel channel =
                    new EmbeddedChannel(
                            new ChannelOutboundHandlerAdapter() {
                                @Override
                                public void write(
                                        final ChannelHandlerContext ctx,
                                        final Object msg,
                                        final ChannelPromise promise) {
                                    if (msg instanceof ClientboundKeepAlivePacket keepAlive) {
                                        final ServerPlayer target = playerRef[0];
                                        if (target != null && target.connection != null) {
                                            server.execute(
                                                    () ->
                                                            target.connection.handleKeepAlive(
                                                                    new ServerboundKeepAlivePacket(
                                                                            keepAlive.getId())));
                                        }
                                    }
                                    ReferenceCountUtil.release(msg);
                                    promise.setSuccess();
                                }
                            },
                            connection);
            server.getPlayerList()
                    .placeNewPlayer(
                            connection, player, CommonListenerCookie.createInitial(profile, false));
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            player.setGameMode(GameType.SURVIVAL);
            return new GalleryBot(server, player, channel);
        }

        private ServerPlayer player() {
            return this.player;
        }

        @Override
        public void close() {
            this.player.stopUsingItem();
            this.server.getPlayerList().remove(this.player);
            this.channel.close();
        }
    }
}
