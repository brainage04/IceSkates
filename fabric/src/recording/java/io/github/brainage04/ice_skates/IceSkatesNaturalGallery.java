package io.github.brainage04.ice_skates;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Pair;
import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.minecraftmodconventions.ClientGameTestServers;
import io.github.brainage04.minecraftmodconventions.ClientGameTestWaits;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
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
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
 * Captures five natural-world 1920x1080 gallery screenshots for IceSkates using verified Mojang
 * roster skins, without recorder HUD overlays, locator bars, chat messages, or superflat terrain.
 */
@SuppressWarnings("UnstableApiUsage")
public final class IceSkatesNaturalGallery implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("IceSkatesNaturalGallery");

    private static final String OUTPUT_DIR_PROPERTY = "ice_skates.gallery.outputDir";
    private static final String ROSTER_FILE_PROPERTY = "ice_skates.gallery.rosterFile";
    private static final String SHOTS_FILTER_PROPERTY = "ice_skates.gallery.shots";
    private static final String SEED_PROPERTY = "ice_skates.gallery.seed";
    private static final String DEFAULT_SEED = "8675309";
    private static final String FILTER_ALL = "all";

    private static final List<String> BOT_ROSTER_NAMES =
            List.of("156ee", "d3rLord3", "Deluxe_Dave", "GodsBoomm", "Hyeoni777");
    private static final String DELUXE_DAVE_NAME = "Deluxe_Dave";
    private static final double OPPONENT_AIM_TORSO_HEIGHT = 1.15D;
    private static final double MAX_COMBAT_AIM_ERROR_DEGREES = 1.5D;
    private static final int RINK_ICEBERG_CLEAR_DIST = 220;
    private static final int RINK_ICEBERG_CLEAR_BACK = 20;
    private static final int RINK_ICEBERG_CLEAR_HALF_WIDTH = 170;
    private static final int RINK_ICEBERG_MAX_HEIGHT = 48;
    private static final int RINK_ICEBERG_CORE_SEARCH_RADIUS = 6;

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
    private static final int SYNC_TIMEOUT_TICKS = 160;
    private static final int SKIN_WAIT_TICKS = 400;
    private static final int SETTLE_TICKS = 10;
    private static final int MAX_PLAYERS = 10;

    private static final double HALF_BLOCK = 0.5D;
    private static final float QUARTER_TURN_DEGREES = 90.0F;
    private static final float HALF_TURN_DEGREES = 180.0F;
    private static final int SCENE_CLEANUP_RADIUS = 180;
    private static final double BOT_COAST_STEP_DIVISOR = 16.0D;
    private static final double PARK_BOT_OFFSET_Y = 60.0D;
    private static final double PARK_BOT_OFFSET_Z = -90.0D;

    // Frozen Ocean hillclimb search constants.
    private static final int OCEAN_SCAN_HALF_EXTENT = 5600;
    private static final int OCEAN_SCAN_STEP = 128;
    private static final int OCEAN_BASIN_CHECK_RADIUS = 160;
    private static final int OCEAN_BASIN_CHECK_STEP = 32;
    private static final int OCEAN_BASIN_MIN_SEPARATION = 384;
    private static final int OCEAN_TOP_BASINS = 10;
    private static final int OCEAN_FINE_RADIUS = 80;
    private static final int OCEAN_FINE_STEP = 32;
    private static final int OCEAN_HILLCLIMB_STEP_LARGE = 16;
    private static final int OCEAN_HILLCLIMB_STEP_SMALL = 8;
    private static final int OCEAN_HILLCLIMB_MAX_ITERS = 8;
    private static final int OCEAN_FLAT_NEAR_MAX_DIST = 96;
    private static final int OCEAN_FLAT_NEAR_HALF_WIDTH = 56;
    private static final int OCEAN_FLAT_MID_MAX_DIST = 144;
    private static final int OCEAN_FLAT_MID_HALF_WIDTH = 80;
    private static final int OCEAN_CENTER_LANE_HALF_WIDTH = 40;
    private static final int OCEAN_SKATER_ZONE_MAX_DIST = 48;
    private static final int OCEAN_SKATER_ZONE_HALF_WIDTH = 36;
    private static final int OCEAN_SKATER_ZONE_STEP = 2;
    private static final int MAX_OCEAN_NEAR_OBSTRUCTIONS = 5;
    private static final int MAX_OCEAN_MID_OBSTRUCTIONS = 15;
    private static final int OCEAN_FREEZE_RADIUS = 120;
    private static final int SECOND_OCEAN_MIN_DIST = 512;
    private static final float[] VISTA_YAWS = {
        0.0F, 30.0F, 60.0F, 90.0F, 120.0F, 150.0F, 180.0F, -150.0F, -120.0F, -90.0F, -60.0F, -30.0F
    };
    private static final float[] CARDINAL_YAWS = {0.0F, 90.0F, 180.0F, -90.0F};

    // Biome search constants for skate park and warm melee arena.
    private static final int LAND_BIOME_SEARCH_RADIUS = 6400;
    private static final int LAND_BIOME_STEP_H = 32;
    private static final int LAND_BIOME_STEP_V = 64;
    private static final int LAND_SCAN_RADIUS = 128;
    private static final int LAND_SCAN_STEP = 16;
    private static final int LAND_MAX_ABOVE_SEA = 32;

    // Shot 1: Ice Skates closeup.
    private static final double CLOSEUP_CAMERA_DISTANCE = 4.15D;
    private static final float CLOSEUP_PITCH = -11.5F;
    private static final int CLOSEUP_POSE_TICKS = 4;
    private static final double CLOSEUP_FRIEND_SIDE_OFFSET = 1.52D;
    private static final double CLOSEUP_FRIEND_BACK_OFFSET = -0.08D;

    // Shot 2: Vast Frozen Ocean ice skating with spears.
    private static final double OCEAN_CAMERA_DISTANCE = 4.6D;
    private static final float OCEAN_SKATE_PITCH = 10.5F;
    private static final int OCEAN_SKATE_TICKS = 18;
    private static final double OCEAN_VIEWER_LEAD = 4.8D;

    // Shot 3: Large proper skate park in Plains/Meadow.
    private static final int PARK_HALF_WIDTH = 27;
    private static final int PARK_BACK_EXTENT = 8;
    private static final int PARK_FRONT_EXTENT = 54;
    private static final int PARK_CLEAR_HEIGHT = 18;
    private static final int PARK_BLEND_MARGIN = 4;
    private static final double PARK_CAMERA_DISTANCE = 6.0D;
    private static final float PARK_SKATE_PITCH = 16.5F;
    private static final int PARK_SKATE_TICKS = 16;
    private static final double PARK_VIEWER_LEAD = 3.6D;

    // Shot 4: Distinct Frozen Ocean ranged 1v1 combat.
    private static final int RANGED_SKATE_TICKS = 18;
    private static final int RANGED_ARROW_FLIGHT_TICKS = 5;
    private static final double RANGED_ARROW_SPEED = 2.1D;
    private static final double RANGED_VIEWER_LEAD = 3.4D;

    // Shot 5: Distinct Savanna/Desert sandstone plaza melee 1v1s.
    private static final int ARENA_HALF_WIDTH = 20;
    private static final int ARENA_BACK_EXTENT = 12;
    private static final int ARENA_FRONT_EXTENT = 30;
    private static final int ARENA_CLEAR_HEIGHT = 16;
    private static final float MELEE_PITCH = 4.0F;
    private static final int MELEE_SKATE_TICKS = 14;
    private static final int MELEE_SWING_PRE_TICKS = 2;
    private static final double MELEE_VIEWER_LEAD = 2.8D;

    // Skate colors and particles.
    private static final int ROLLER_DUST_COLOR = 0x0F0F0F;
    private static final int DYE_CRIMSON = 0xB02E26;
    private static final int DYE_CYAN = 0x169C9C;
    private static final int DYE_NAVY = 0x3C44AA;
    private static final int DYE_AMBER = 0xF9801D;
    private static final int DYE_PURPLE = 0x8932B8;
    private static final int DYE_EMERALD = 0x3AB3DA;

    private static final int STACK_ARROWS = 64;
    private static final int STACK_STEAK = 24;
    private static final int STACK_PORKCHOP = 20;
    private static final int STACK_BREAD = 18;
    private static final int STACK_GAPPLES = 5;
    private static final int STACK_PEARLS = 8;
    private static final int STACK_BLOCKS = 48;
    private static final int STACK_TORCHES = 32;

    private static final int SLOT_ZERO = 0;
    private static final int SLOT_ONE = 1;
    private static final int SLOT_TWO = 2;
    private static final int SLOT_THREE = 3;
    private static final int SLOT_FOUR = 4;
    private static final int SLOT_FIVE = 5;
    private static final int SLOT_SIX = 6;
    private static final int SLOT_SEVEN = 7;
    private static final int SLOT_EIGHT = 8;
    private static final int SLOT_INV_ARROWS = 9;

    enum EnumGalleryShot {
        CLOSEUP("01-ice-skates-closeup", 4200),
        FROZEN_OCEAN("02-frozen-ocean-ice-skating", 2600),
        SKATE_PARK("03-skate-park-roller-skating", 5800),
        ICE_RANGED("04-ice-skating-ranged-combat", 12350),
        ROLLER_MELEE("05-roller-skating-melee-combat", 3400);

        final String filename;
        final int ticks;

        EnumGalleryShot(final String filename, final int ticks) {
            this.filename = filename;
            this.ticks = ticks;
        }

        void setTime(final MinecraftServer server) {
            server.clockManager()
                    .setTotalTicks(server.registryAccess().getOrThrow(WorldClocks.OVERWORLD), this.ticks);
        }
    }

    @Override
    public void runTest(final ClientGameTestContext context) {
        final String outputDirValue = System.getProperty(OUTPUT_DIR_PROPERTY);
        require(
                outputDirValue != null && !outputDirValue.isBlank(),
                "Required system property " + OUTPUT_DIR_PROPERTY + " is not set");
        final Path outputDir = Path.of(outputDirValue);

        final String rosterPathValue = System.getProperty(ROSTER_FILE_PROPERTY);
        require(
                rosterPathValue != null && !rosterPathValue.isBlank(),
                "Required system property " + ROSTER_FILE_PROPERTY + " is not set");
        final GalleryRoster roster = loadRoster(Path.of(rosterPathValue));

        final String seed = System.getProperty(SEED_PROPERTY, DEFAULT_SEED);
        final Set<Integer> enabledShots =
                parseShotFilter(System.getProperty(SHOTS_FILTER_PROPERTY, FILTER_ALL));
        final String playerName = context.computeOnClient(client -> client.getUser().getName());
        require(
                playerName.equals(roster.viewer().name()),
                "Gallery viewer username must match roster owner '"
                        + roster.viewer().name()
                        + "', got '"
                        + playerName
                        + "'");

        context.runOnClient(
                client -> {
                    HudElementRegistry.removeElement(RECORDING_HUD_ID);
                    client.options.guiScale().set(GALLERY_GUI_SCALE);
                    client.options.renderDistance().set(GALLERY_VIEW_DISTANCE);
                    client.options.particles().set(ParticleStatus.ALL);
                    client.options.chunkSectionFadeInTime().set(0.0D);
                    client.options.notificationDisplayTime().set(0.5D);
                    client.options.fov().set(NORMAL_FOV);
                    for (PlayerModelPart part : PlayerModelPart.values()) {
                        client.options.setModelPart(part, true);
                    }
                });

        final Properties serverProperties = naturalServerProperties(seed);
        final GallerySites[] sitesHolder = new GallerySites[1];

        try (TestDedicatedServerContext server =
                context.worldBuilder()
                        .setUseConsistentSettings(false)
                        .adjustSettings(uiState -> configureNormalWorld(uiState, seed))
                        .createServer(serverProperties)) {
            final List<GalleryBot> bots = new ArrayList<>();
            Throwable primaryFailure = null;
            try {
                server.runOnServer(
                        minecraftServer -> {
                            final ServerLevel level = minecraftServer.overworld();
                            require(
                                    !level.isFlat(),
                                    "Gallery world must be a normal Overworld, not superflat.");
                            configureDaylightAndRules(minecraftServer);
                            final GallerySites sites =
                                    prepareNaturalSites(level, enabledShots, seed);
                            sitesHolder[0] = sites;
                            final SceneSite respawnSite = firstNonNullSite(sites);
                            minecraftServer.setRespawnData(
                                    LevelData.RespawnData.of(
                                            level.dimension(),
                                            BlockPos.containing(respawnSite.origin()),
                                            respawnSite.yaw(),
                                            0.0F));
                            for (RosterPlayer botRoster : roster.bots()) {
                                bots.add(GalleryBot.join(minecraftServer, level, botRoster));
                            }
                            for (GalleryBot bot : bots) {
                                parkBot(bot.player(), respawnSite.origin());
                            }
                        });

                ClientGameTestServers.connectToDedicatedServer(
                        context, server, "IceSkates Natural Gallery");
                ClientGameTestServers.assertClientWorldAndPlayerAvailable(context);
                applyClientGallerySettings(context);

                applyViewerRosterSkin(context, server, playerName, roster.viewer());
                applyClientGallerySettings(context);
                waitForRosterSkins(context);
                applySlimArmOverride(context, DELUXE_DAVE_NAME);

                final GallerySites sites = sitesHolder[0];
                if (enabledShots.contains(1)) {
                    captureCloseupShot(
                            context, server, playerName, bots, sites.oceanCloseup(), outputDir);
                }
                if (enabledShots.contains(2)) {
                    captureFrozenOceanShot(
                            context, server, playerName, bots, sites.oceanSkating(), outputDir);
                }
                if (enabledShots.contains(3)) {
                    captureSkateParkShot(
                            context, server, playerName, bots, sites.skatePark(), outputDir);
                }
                if (enabledShots.contains(4)) {
                    captureIceRangedCombatShot(
                            context, server, playerName, bots, sites.oceanCombat(), outputDir);
                }
                if (enabledShots.contains(5)) {
                    captureRollerMeleeCombatShot(
                            context, server, playerName, bots, sites.meleeArena(), outputDir);
                }
            } catch (Throwable failure) {
                primaryFailure = failure;
                throw failure;
            } finally {
                try {
                    server.runOnServer(
                            minecraftServer -> {
                                RuntimeException closeFailure = null;
                                for (GalleryBot bot : bots) {
                                    try {
                                        bot.close();
                                    } catch (RuntimeException failure) {
                                        if (closeFailure == null) {
                                            closeFailure = failure;
                                        } else {
                                            closeFailure.addSuppressed(failure);
                                        }
                                    }
                                }
                                if (closeFailure != null) {
                                    throw closeFailure;
                                }
                            });
                } catch (Throwable teardownFailure) {
                    if (primaryFailure != null) {
                        primaryFailure.addSuppressed(teardownFailure);
                    } else {
                        primaryFailure = teardownFailure;
                        throw teardownFailure;
                    }
                } finally {
                    try {
                        ClientGameTestServers.disconnectFromDedicatedServer(context);
                    } catch (Throwable disconnectFailure) {
                        if (primaryFailure != null) {
                            primaryFailure.addSuppressed(disconnectFailure);
                        } else {
                            throw disconnectFailure;
                        }
                    }
                }
            }
        }
    }

    private static void applyClientGallerySettings(final ClientGameTestContext context) {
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
    }

    private static SceneSite firstNonNullSite(final GallerySites sites) {
        if (sites.oceanCloseup() != null) {
            return sites.oceanCloseup();
        }
        if (sites.oceanSkating() != null) {
            return sites.oceanSkating();
        }
        if (sites.oceanCombat() != null) {
            return sites.oceanCombat();
        }
        if (sites.skatePark() != null) {
            return sites.skatePark();
        }
        require(sites.meleeArena() != null, "Expected at least one prepared gallery site");
        return sites.meleeArena();
    }

    private static Set<Integer> parseShotFilter(final String raw) {
        final Set<Integer> shots = new HashSet<>();
        if (raw == null || raw.isBlank() || FILTER_ALL.equalsIgnoreCase(raw.trim())) {
            for (int i = 1; i <= 5; i++) {
                shots.add(i);
            }
            return shots;
        }
        for (String token : raw.split(",")) {
            final String trimmed = token.trim();
            if (!trimmed.isEmpty()) {
                final int parsed = Integer.parseInt(trimmed);
                require(parsed >= 1 && parsed <= 5, "Unsupported shot index: " + parsed);
                shots.add(parsed);
            }
        }
        require(!shots.isEmpty(), "Shot filter produced no shots: " + raw);
        return shots;
    }

    private static GalleryRoster loadRoster(final Path rosterPath) {
        require(
                Files.isRegularFile(rosterPath),
                "Required Mojang gallery roster file does not exist: " + rosterPath);
        try {
            final String raw = Files.readString(rosterPath, StandardCharsets.UTF_8);
            final JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
            final String ownerName = requiredString(root, "owner");
            final JsonArray playersArray = root.getAsJsonArray("players");
            require(
                    playersArray != null && !playersArray.isEmpty(),
                    "Roster players array missing");

            RosterPlayer viewer = null;
            final List<RosterPlayer> allPlayers = new ArrayList<>();
            for (JsonElement element : playersArray) {
                final RosterPlayer parsed = parseRosterPlayer(element.getAsJsonObject());
                allPlayers.add(parsed);
                if (parsed.name().equals(ownerName)) {
                    viewer = parsed;
                }
            }
            require(viewer != null, "Owner '" + ownerName + "' not found in roster " + rosterPath);

            final List<RosterPlayer> selectedBots = new ArrayList<>();
            for (String botName : BOT_ROSTER_NAMES) {
                final RosterPlayer match =
                        allPlayers.stream()
                                .filter(p -> p.name().equals(botName))
                                .findFirst()
                                .orElseThrow(
                                        () ->
                                                new AssertionError(
                                                        "Roster player '"
                                                                + botName
                                                                + "' missing from "
                                                                + rosterPath));
                selectedBots.add(match);
            }
            LOGGER.info(
                    "Loaded verified Mojang gallery roster: viewer={}, bots={}",
                    viewer.name(),
                    selectedBots.stream().map(RosterPlayer::name).toList());
            return new GalleryRoster(viewer, selectedBots);
        } catch (IOException e) {
            throw new IllegalStateException("Failed reading gallery roster " + rosterPath, e);
        }
    }

    private static RosterPlayer parseRosterPlayer(final JsonObject obj) {
        final String name = requiredString(obj, "name");
        final UUID uuid = UUID.fromString(requiredString(obj, "uuid"));
        final String texturesValue = requiredString(obj, "textures_value");
        final String texturesSignature = requiredString(obj, "textures_signature");
        return new RosterPlayer(name, uuid, texturesValue, texturesSignature);
    }

    private static String requiredString(final JsonObject obj, final String key) {
        require(
                obj.has(key) && !obj.get(key).isJsonNull(),
                "Missing required key '" + key + "' in gallery roster");
        final String value = obj.get(key).getAsString();
        require(!value.isBlank(), "Blank required key '" + key + "' in gallery roster");
        return value;
    }

    private static GameProfile buildProfile(final RosterPlayer entry, final UUID overrideId) {
        final ImmutableMultimap.Builder<String, Property> builder = ImmutableMultimap.builder();
        builder.put(
                "textures",
                new Property("textures", entry.texturesValue(), entry.texturesSignature()));
        return new GameProfile(overrideId, entry.name(), new PropertyMap(builder.build()));
    }

    private static void applyViewerRosterSkin(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final String playerName,
            final RosterPlayer viewerRoster) {
        final Object previousPlayer = context.computeOnClient(client -> client.player);
        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final GameProfile texturedProfile =
                            buildProfile(viewerRoster, viewer.getUUID());
                    final RegistryFriendlyByteBuf buf =
                            new RegistryFriendlyByteBuf(
                                    Unpooled.buffer(), minecraftServer.registryAccess());
                    try {
                        final EnumSet<ClientboundPlayerInfoUpdatePacket.Action> actions =
                                EnumSet.of(
                                        ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,
                                        ClientboundPlayerInfoUpdatePacket.Action.UPDATE_GAME_MODE,
                                        ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LISTED,
                                        ClientboundPlayerInfoUpdatePacket.Action.UPDATE_HAT);
                        buf.writeEnumSet(actions, ClientboundPlayerInfoUpdatePacket.Action.class);
                        buf.writeVarInt(1);
                        buf.writeUUID(viewer.getUUID());
                        ByteBufCodecs.PLAYER_NAME.encode(buf, texturedProfile.name());
                        ByteBufCodecs.GAME_PROFILE_PROPERTIES.encode(
                                buf, texturedProfile.properties());
                        GameType.STREAM_CODEC.encode(buf, viewer.gameMode());
                        buf.writeBoolean(true);
                        buf.writeBoolean(true);
                        final ClientboundPlayerInfoUpdatePacket addPacket =
                                ClientboundPlayerInfoUpdatePacket.STREAM_CODEC.decode(buf);
                        viewer.connection.send(
                                new ClientboundPlayerInfoRemovePacket(List.of(viewer.getUUID())));
                        viewer.connection.send(addPacket);
                        // AbstractClientPlayer caches its initial PlayerInfo
                        // (AbstractClientPlayer.java:35-41). A same-dimension respawn recreates
                        // LocalPlayer so it binds to the updated textured PlayerInfo
                        // (ClientPacketListener.java:1251-1308).
                        viewer.connection.send(
                                new ClientboundRespawnPacket(
                                        viewer.createCommonSpawnInfo(viewer.level()),
                                        ClientboundRespawnPacket.KEEP_ALL_DATA));
                        viewer.connection.send(
                                new ClientboundGameEventPacket(
                                        ClientboundGameEventPacket.LEVEL_CHUNKS_LOAD_START, 0.0F));
                        viewer.connection.teleport(
                                viewer.getX(),
                                viewer.getY(),
                                viewer.getZ(),
                                viewer.getYRot(),
                                viewer.getXRot());
                    } finally {
                        buf.release();
                    }
                });
        context.waitFor(
                client ->
                        client.gui.screen() == null
                                && client.player != null
                                && client.player != previousPlayer
                                && !client.player.isRemoved(),
                SYNC_TIMEOUT_TICKS);
        context.waitTick();
    }

    private static void waitForRosterSkins(final ClientGameTestContext context) {
        context.waitFor(
                client -> {
                    if (client.getConnection() == null || client.player == null) {
                        return false;
                    }
                    for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
                        info.getSkin();
                        final CompletableFuture<?> future =
                                client.getSkinManager().get(info.getProfile());
                        if (!future.isDone()) {
                            return false;
                        }
                    }
                    final PlayerSkin viewerSkin = client.player.getSkin();
                    final String viewerPath = viewerSkin.body().texturePath().getPath();
                    return viewerSkin.secure() && !isDefaultSkinPath(viewerPath);
                },
                SKIN_WAIT_TICKS);
        context.runOnClient(
                client -> {
                    require(client.getConnection() != null, "Expected active client connection");
                    require(client.player != null, "Expected active local player");
                    require(client.level != null, "Expected active client level");
                    for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
                        assertVerifiedSkin(info.getProfile().name(), info.getSkin());
                    }
                    assertVerifiedSkin(
                            client.player.getGameProfile().name() + " (LocalPlayer)",
                            client.player.getSkin());
                    for (AbstractClientPlayer entity : client.level.players()) {
                        assertVerifiedSkin(
                                entity.getGameProfile().name() + " (Entity)", entity.getSkin());
                    }
                });
    }

    private static boolean isDefaultSkinPath(final String texturePath) {
        return texturePath.contains("entity/player/wide/")
                || texturePath.contains("entity/player/slim/");
    }

    private static void assertVerifiedSkin(final String label, final PlayerSkin skin) {
        final String texturePath = skin.body().texturePath().getPath();
        LOGGER.info(
                "Verified Mojang skin '{}' -> {} (secure={})", label, texturePath, skin.secure());
        require(
                skin.secure() && !isDefaultSkinPath(texturePath),
                "Player '"
                        + label
                        + "' did not load a verified Mojang skin: path="
                        + texturePath
                        + " secure="
                        + skin.secure());
    }

    /**
     * Overrides the client skin model to 3px slim arms for {@code targetName} so textures authored
     * for slim arms (Deluxe_Dave) render without black inner-arm seams. PlayerInfo.skinLookup
     * (PlayerInfo.java:17, 83-89) feeds AbstractClientPlayer.getSkin()
     * (AbstractClientPlayer.java:59-62) and EntityRenderDispatcher.getAvatarRenderer()
     * (EntityRenderDispatcher.java:98-106).
     */
    private static void applySlimArmOverride(
            final ClientGameTestContext context, final String targetName) {
        context.runOnClient(
                client -> {
                    require(client.getConnection() != null, "Expected active client connection");
                    boolean applied = false;
                    for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
                        if (!targetName.equalsIgnoreCase(info.getProfile().name())) {
                            continue;
                        }
                        // Force lazy skinLookup initialization before wrapping
                        // (PlayerInfo.java:83-88).
                        info.getSkin();
                        try {
                            final Field lookupField =
                                    PlayerInfo.class.getDeclaredField("skinLookup");
                            lookupField.setAccessible(true);
                            @SuppressWarnings("unchecked")
                            final Supplier<PlayerSkin> original =
                                    (Supplier<PlayerSkin>) lookupField.get(info);
                            final Supplier<PlayerSkin> slimSupplier =
                                    () -> {
                                        final PlayerSkin base = original.get();
                                        return new PlayerSkin(
                                                base.body(),
                                                base.cape(),
                                                base.elytra(),
                                                PlayerModelType.SLIM,
                                                base.secure());
                                    };
                            lookupField.set(info, slimSupplier);
                        } catch (ReflectiveOperationException e) {
                            throw new IllegalStateException(
                                    "Failed to apply SLIM arm model override for " + targetName, e);
                        }
                        require(
                                info.getSkin().model() == PlayerModelType.SLIM,
                                "Expected SLIM model for "
                                        + targetName
                                        + ", got "
                                        + info.getSkin().model());
                        applied = true;
                    }
                    require(applied, "Expected PlayerInfo entry for " + targetName);
                });
        context.waitTick();
    }

    private static void configureNormalWorld(
            final WorldCreationUiState uiState, final String seed) {
        final Holder<WorldPreset> normalPreset =
                uiState.getSettings()
                        .worldgenLoadContext()
                        .lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.NORMAL);
        uiState.setWorldType(new WorldCreationUiState.WorldTypeEntry(normalPreset));
        uiState.setSeed(seed);
        uiState.setGenerateStructures(true);
        uiState.setDifficulty(Difficulty.PEACEFUL);
    }

    private static Properties naturalServerProperties(final String seed) {
        final Properties properties = new Properties();
        properties.setProperty(
                "server-port", Integer.toString(ClientGameTestServers.findAvailablePort()));
        properties.setProperty("level-type", WorldPresets.NORMAL.identifier().toString());
        properties.setProperty("level-seed", seed);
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
        EnumGalleryShot.CLOSEUP.setTime(server);
        server.getCommands()
                .performPrefixedCommand(
                        server.createCommandSourceStack().withSuppressedOutput(), "weather clear");
        server.getGameRules().set(GameRules.ADVANCE_TIME, false, server);
        server.getGameRules().set(GameRules.ADVANCE_WEATHER, false, server);
        server.getGameRules().set(GameRules.SPAWN_MOBS, false, server);
        server.getGameRules().set(GameRules.PVP, true, server);
        server.getGameRules().set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, server);
        server.getGameRules().set(GameRules.RESPAWN_RADIUS, 0, server);
        // Disable peaceful health/food regen so varied playthrough vitals persist until capture
        // (GameRules.java:62, ServerPlayer.java:756-773, FoodData.java:44-59).
        server.getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, server);
        // Disable waypoint locator bar via vanilla game rule (GameRules.java:49 in 26.3).
        server.getGameRules().set(GameRules.LOCATOR_BAR, false, server);
    }

    /**
     * Shot 1: Brainage and 156ee standing side-by-side on natural Frozen Ocean ice, both wearing
     * Ice Skates, both crouching/shifting, both looking straight into the camera while holding
     * swords and raising shields ("saying cheese"). Roller skates sit cleanly in the hotbar.
     */
    private static void captureCloseupShot(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final String playerName,
            final List<GalleryBot> bots,
            final SceneSite oceanSite,
            final Path outputDir) {
        final float vistaYaw = oceanSite.yaw();
        final float cameraYaw = wrapDegrees(vistaYaw + HALF_TURN_DEGREES);
        final Vec3 forward = horizontalForward(cameraYaw);
        final Vec3 right = horizontalRight(cameraYaw);
        final Vec3 viewerPos = oceanSite.origin();
        final Vec3 friendPos =
                viewerPos
                        .add(right.scale(CLOSEUP_FRIEND_SIDE_OFFSET))
                        .add(forward.scale(CLOSEUP_FRIEND_BACK_OFFSET));

        server.runOnServer(
                minecraftServer -> {
                    EnumGalleryShot.CLOSEUP.setTime(minecraftServer);
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, viewerPos, bots);
                    freezeOceanSurface(level, BlockPos.containing(viewerPos), OCEAN_FREEZE_RADIUS);
                    clearStrayOceanIcebergs(level, viewerPos, vistaYaw);

                    viewer.setGameMode(GameType.SURVIVAL);
                    viewer.getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(CLOSEUP_CAMERA_DISTANCE);
                    equipViewerCloseup(viewer, level);
                    teleportPlayer(viewer, viewerPos, cameraYaw, CLOSEUP_PITCH);

                    final ServerPlayer friend = bots.get(0).player();
                    friend.setGameMode(GameType.SURVIVAL);
                    equipBotCloseup(friend, level);
                    teleportPlayer(friend, friendPos, cameraYaw, CLOSEUP_PITCH);
                    friend.setShiftKeyDown(true);
                    friend.setPose(Pose.CROUCHING);
                    friend.startUsingItem(InteractionHand.OFF_HAND);
                    syncBotState(level, friend);
                });

        waitForPlayerAt(context, viewerPos);
        context.runOnClient(
                client -> {
                    client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    client.options.fov().set(NORMAL_FOV);
                    client.player
                            .getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(CLOSEUP_CAMERA_DISTANCE);
                    client.player.getInventory().setSelectedSlot(SLOT_ZERO);
                    client.player.setYRot(cameraYaw);
                    client.player.setXRot(CLOSEUP_PITCH);
                    client.player.setYBodyRot(cameraYaw);
                    client.player.yBodyRotO = cameraYaw;
                    client.player.setYHeadRot(cameraYaw);
                });
        waitForSceneReady(context);

        context.getInput().holdKey(options -> options.keyShift);
        context.getInput().holdKey(options -> options.keyUse);
        try {
            final float crouchEyeHeight =
                    server.computeOnServer(
                            minecraftServer ->
                                    bots.get(0).player().getDimensions(Pose.CROUCHING).eyeHeight());
            // Let crouch eye-height and shield raise settle, then aim friend directly at live
            // camera.
            for (int tick = 0; tick < CLOSEUP_POSE_TICKS; tick++) {
                final Vec3 camPos =
                        context.computeOnClient(
                                client -> client.gameRenderer.mainCamera().position());
                final Vec3 friendEye = friendPos.add(0.0D, crouchEyeHeight, 0.0D);
                final float friendYaw = yawTowards(friendEye, camPos);
                final float friendPitch = pitchTowards(friendEye, camPos);
                server.runOnServer(
                        minecraftServer -> {
                            final ServerPlayer viewer = player(minecraftServer, playerName);
                            applyPlaythroughVitals(viewer, 20.0F, 0.0F, 20, 27, 0.62F);
                            final ServerPlayer friend = bots.get(0).player();
                            friend.setShiftKeyDown(true);
                            friend.setPose(Pose.CROUCHING);
                            if (!friend.isUsingItem()) {
                                friend.startUsingItem(InteractionHand.OFF_HAND);
                            }
                            friend.setYRot(friendYaw);
                            friend.setYBodyRot(friendYaw);
                            friend.setYHeadRot(friendYaw);
                            friend.setXRot(friendPitch);
                            syncBotState(minecraftServer.overworld(), friend);
                        });
                context.runOnClient(
                        client -> {
                            client.player.setYRot(cameraYaw);
                            client.player.setXRot(CLOSEUP_PITCH);
                            client.player.setYBodyRot(cameraYaw);
                            client.player.yBodyRotO = cameraYaw;
                            client.player.setYHeadRot(cameraYaw);
                        });
                context.waitTick();
            }
            clearHudNoise(context);
            captureShot(context, outputDir, EnumGalleryShot.CLOSEUP);
        } finally {
            context.getInput().releaseKey(options -> options.keyUse);
            context.getInput().releaseKey(options -> options.keyShift);
            server.runOnServer(
                    minecraftServer -> {
                        final ServerPlayer friend = bots.get(0).player();
                        friend.stopUsingItem();
                        friend.setShiftKeyDown(false);
                        friend.setPose(Pose.STANDING);
                    });
        }
    }

    /**
     * Shot 2: Wide-open flat Frozen Ocean skating with realistic high-speed player spacing,
     * iron-to-diamond gear, standard hotbar, and 26.3 spears.
     */
    private static void captureFrozenOceanShot(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final String playerName,
            final List<GalleryBot> bots,
            final SceneSite oceanSite,
            final Path outputDir) {
        final float yaw = oceanSite.yaw();
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);
        final Vec3 viewerHero = oceanSite.origin().add(forward.scale(4.0D));
        final Vec3 viewerStart = viewerHero.subtract(forward.scale(OCEAN_VIEWER_LEAD));

        final Vec3 s0Start = viewerHero.add(forward.scale(15.0D)).add(right.scale(-3.5D));
        final Vec3 s0End = viewerHero.add(forward.scale(11.5D)).add(right.scale(-10.5D));
        final Vec3 s1Start = viewerHero.add(forward.scale(11.5D)).add(right.scale(4.5D));
        final Vec3 s1End = viewerHero.add(forward.scale(14.5D)).add(right.scale(12.5D));
        final Vec3 s2Start = viewerHero.add(forward.scale(29.0D)).add(right.scale(-2.0D));
        final Vec3 s2End = viewerHero.add(forward.scale(19.0D)).add(right.scale(-6.0D));
        final Vec3 s3Start = viewerHero.add(forward.scale(30.0D)).add(right.scale(4.0D));
        final Vec3 s3End = viewerHero.add(forward.scale(22.0D)).add(right.scale(9.5D));
        final Vec3 s4Start = viewerHero.add(forward.scale(21.0D)).add(right.scale(-19.0D));
        final Vec3 s4End = viewerHero.add(forward.scale(30.0D)).add(right.scale(-12.5D));

        final List<SkaterPlan> skaters =
                List.of(
                        new SkaterPlan(
                                bots.get(0),
                                s0Start,
                                s0End,
                                yawTowards(s0Start, s0End),
                                3.0F,
                                EnumSkateKind.ICE,
                                DYE_CYAN,
                                EnumArmorKit.FULL_IRON,
                                EnumWeaponKit.DIAMOND_SPEAR_SHIELD,
                                EnumBotAction.COUCH_SPEAR),
                        new SkaterPlan(
                                bots.get(1),
                                s1Start,
                                s1End,
                                yawTowards(s1Start, s1End),
                                2.0F,
                                EnumSkateKind.ICE,
                                DYE_CRIMSON,
                                EnumArmorKit.MIXED_DIAMOND_CHEST,
                                EnumWeaponKit.IRON_SPEAR_NO_SHIELD,
                                EnumBotAction.COUCH_SPEAR),
                        new SkaterPlan(
                                bots.get(2),
                                s2Start,
                                s2End,
                                yawTowards(s2Start, s2End),
                                1.0F,
                                EnumSkateKind.ICE,
                                DYE_NAVY,
                                EnumArmorKit.FULL_DIAMOND,
                                EnumWeaponKit.BLUE_ICE_SWORD_SHIELD,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(3),
                                s3Start,
                                s3End,
                                yawTowards(s3Start, s3End),
                                2.0F,
                                EnumSkateKind.ICE,
                                DYE_AMBER,
                                EnumArmorKit.MIXED_IRON_DIAMOND,
                                EnumWeaponKit.DIAMOND_SPEAR_NO_SHIELD,
                                EnumBotAction.COUCH_SPEAR),
                        new SkaterPlan(
                                bots.get(4),
                                s4Start,
                                s4End,
                                yawTowards(s4Start, s4End),
                                1.0F,
                                EnumSkateKind.ICE,
                                DYE_PURPLE,
                                EnumArmorKit.FULL_IRON,
                                EnumWeaponKit.PACKED_ICE_SWORD_NO_SHIELD,
                                EnumBotAction.SKATE));

        server.runOnServer(
                minecraftServer -> {
                    EnumGalleryShot.FROZEN_OCEAN.setTime(minecraftServer);
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, viewerHero, bots);
                    freezeOceanSurface(level, BlockPos.containing(viewerHero), OCEAN_FREEZE_RADIUS);
                    clearStrayOceanIcebergs(level, viewerHero, yaw);
                    viewer.setGameMode(GameType.SURVIVAL);
                    viewer.getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(OCEAN_CAMERA_DISTANCE);
                    equipViewerFrozenOcean(viewer, level);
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
                    client.player.getInventory().setSelectedSlot(SLOT_ONE);
                    client.player.setYRot(yaw);
                    client.player.setXRot(OCEAN_SKATE_PITCH);
                });
        waitForSceneReady(context);
        syncAllBots(server, skaters);

        context.getInput().holdKey(options -> options.keyUp);
        try {
            startBotActions(server, skaters);
            runSkatingTicks(context, server, skaters, OCEAN_SKATE_TICKS, false);
            clearHudNoise(context);
            captureShot(context, outputDir, EnumGalleryShot.FROZEN_OCEAN);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
            stopBotActions(server, skaters);
        }
    }

    /**
     * Shot 3: Large, proper skate park (quarter pipes, half pipe, mini ramp, recessed bowl, banks,
     * funbox + grind rails) in a natural Plains/Meadow biome. All players skate casually wearing
     * Roller Skates with zero combat armor and zero combat items.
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
                                park.origin()
                                        .add(forward.scale(18.5D))
                                        .add(right.scale(-13.5D))
                                        .add(0.0D, -3.0D, 0.0D),
                                park.origin()
                                        .add(forward.scale(24.0D))
                                        .add(right.scale(-12.5D))
                                        .add(0.0D, -1.0D, 0.0D),
                                wrapDegrees(yaw + 14.0F),
                                -6.0F,
                                EnumSkateKind.ROLLER,
                                DYE_CRIMSON,
                                EnumArmorKit.CASUAL_NONE,
                                EnumWeaponKit.EMPTY_CASUAL,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(1),
                                park.origin().add(forward.scale(11.5D)).add(right.scale(13.5D)),
                                park.origin()
                                        .add(forward.scale(15.0D))
                                        .add(right.scale(14.5D))
                                        .add(0.0D, 1.0D, 0.0D),
                                wrapDegrees(yaw + 10.0F),
                                -6.0F,
                                EnumSkateKind.ROLLER,
                                DYE_CYAN,
                                EnumArmorKit.CASUAL_NONE,
                                EnumWeaponKit.EMPTY_CASUAL,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(2),
                                park.origin()
                                        .add(forward.scale(16.0D))
                                        .add(right.scale(-1.2D))
                                        .add(0.0D, 1.0D, 0.0D),
                                park.origin()
                                        .add(forward.scale(21.0D))
                                        .add(right.scale(0.6D))
                                        .add(0.0D, 1.0D, 0.0D),
                                wrapDegrees(yaw + 18.0F),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_AMBER,
                                EnumArmorKit.CASUAL_NONE,
                                EnumWeaponKit.EMPTY_CASUAL,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(3),
                                park.origin().add(forward.scale(32.5D)).add(right.scale(13.5D)),
                                park.origin()
                                        .add(forward.scale(38.0D))
                                        .add(right.scale(14.5D))
                                        .add(0.0D, 2.0D, 0.0D),
                                wrapDegrees(yaw + 8.0F),
                                -10.0F,
                                EnumSkateKind.ROLLER,
                                DYE_PURPLE,
                                EnumArmorKit.CASUAL_NONE,
                                EnumWeaponKit.EMPTY_CASUAL,
                                EnumBotAction.SKATE),
                        new SkaterPlan(
                                bots.get(4),
                                park.origin().add(forward.scale(39.5D)).add(right.scale(-11.5D)),
                                park.origin().add(forward.scale(42.5D)).add(right.scale(-3.5D)),
                                wrapDegrees(yaw + 58.0F),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_NAVY,
                                EnumArmorKit.CASUAL_NONE,
                                EnumWeaponKit.EMPTY_CASUAL,
                                EnumBotAction.SKATE));

        server.runOnServer(
                minecraftServer -> {
                    EnumGalleryShot.SKATE_PARK.setTime(minecraftServer);
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, park.origin(), bots);
                    viewer.setGameMode(GameType.SURVIVAL);
                    viewer.getAttribute(Attributes.CAMERA_DISTANCE)
                            .setBaseValue(PARK_CAMERA_DISTANCE);
                    equipViewerSkateParkCasual(viewer, level);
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
                    client.player.getInventory().setSelectedSlot(SLOT_ZERO);
                    client.player.setYRot(yaw);
                    client.player.setXRot(PARK_SKATE_PITCH);
                });
        waitForSceneReady(context);
        server.runOnServer(
                minecraftServer -> clearDroppedItems(minecraftServer.overworld(), park.origin()));
        syncAllBots(server, skaters);

        context.getInput().holdKey(options -> options.keyUp);
        try {
            runSkatingTicks(context, server, skaters, PARK_SKATE_TICKS, false);
            clearHudNoise(context);
            captureShot(context, outputDir, EnumGalleryShot.SKATE_PARK);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
    }

    /**
     * Shot 4: Distinct Frozen Ocean first-person ranged 1v1 combat looking directly at the
     * opponent, framed with two flanking 1v1 duels across the ice.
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
        final Vec3 viewerHero = combatSite.origin().add(forward.scale(3.0D));
        final Vec3 viewerStart = viewerHero.subtract(forward.scale(RANGED_VIEWER_LEAD));

        // Duel A (Viewer vs bot 0): dead-center directly ahead of the first-person camera.
        final Vec3 duelAOppEnd = viewerHero.add(forward.scale(17.5D));

        // Duel B (Left arena 1v1: bot 1 vs bot 2): framed on the left wing of the first-person FOV.
        final Vec3 duelBLeftEnd = viewerHero.add(forward.scale(20.0D)).add(right.scale(-15.5D));
        final Vec3 duelBRightEnd = viewerHero.add(forward.scale(28.5D)).add(right.scale(-7.5D));

        // Duel C (Right arena 1v1: bot 3 vs bot 4): framed on the right wing of the first-person
        // FOV.
        final Vec3 duelCLeftEnd = viewerHero.add(forward.scale(28.5D)).add(right.scale(7.5D));
        final Vec3 duelCRightEnd = viewerHero.add(forward.scale(20.0D)).add(right.scale(15.5D));

        final List<SkaterPlan> skaters =
                List.of(
                        // Duel A opponent facing viewer directly with bow drawn.
                        new SkaterPlan(
                                bots.get(0),
                                duelAOppEnd.add(forward.scale(5.0D)).add(right.scale(1.8D)),
                                duelAOppEnd,
                                yawTowards(duelAOppEnd, viewerHero),
                                0.0F,
                                EnumSkateKind.ICE,
                                DYE_CRIMSON,
                                EnumArmorKit.FULL_DIAMOND,
                                EnumWeaponKit.BOW_SHIELD,
                                EnumBotAction.DRAW_BOW),
                        // Duel B left duelist drawing bow toward Duel B right.
                        new SkaterPlan(
                                bots.get(1),
                                duelBLeftEnd.add(right.scale(-5.5D)).add(forward.scale(-3.0D)),
                                duelBLeftEnd,
                                yawTowards(duelBLeftEnd, duelBRightEnd),
                                0.0F,
                                EnumSkateKind.ICE,
                                DYE_CYAN,
                                EnumArmorKit.MIXED_DIAMOND_CHEST,
                                EnumWeaponKit.BOW_NO_SHIELD,
                                EnumBotAction.DRAW_BOW),
                        // Duel B right duelist couching Diamond Spear + shield toward Duel B left.
                        new SkaterPlan(
                                bots.get(2),
                                duelBRightEnd.add(forward.scale(5.5D)).add(right.scale(3.5D)),
                                duelBRightEnd,
                                yawTowards(duelBRightEnd, duelBLeftEnd),
                                0.0F,
                                EnumSkateKind.ICE,
                                DYE_NAVY,
                                EnumArmorKit.FULL_IRON,
                                EnumWeaponKit.DIAMOND_SPEAR_SHIELD,
                                EnumBotAction.COUCH_SPEAR),
                        // Duel C left duelist drawing bow toward Duel C right.
                        new SkaterPlan(
                                bots.get(3),
                                duelCLeftEnd.add(forward.scale(5.5D)).add(right.scale(-3.5D)),
                                duelCLeftEnd,
                                yawTowards(duelCLeftEnd, duelCRightEnd),
                                0.0F,
                                EnumSkateKind.ICE,
                                DYE_PURPLE,
                                EnumArmorKit.MIXED_IRON_DIAMOND,
                                EnumWeaponKit.BOW_NO_SHIELD,
                                EnumBotAction.DRAW_BOW),
                        // Duel C right duelist skating with Iron Spear + shield toward Duel C left.
                        new SkaterPlan(
                                bots.get(4),
                                duelCRightEnd.add(right.scale(5.5D)).add(forward.scale(-3.0D)),
                                duelCRightEnd,
                                yawTowards(duelCRightEnd, duelCLeftEnd),
                                0.0F,
                                EnumSkateKind.ICE,
                                DYE_EMERALD,
                                EnumArmorKit.FULL_IRON,
                                EnumWeaponKit.IRON_SPEAR_SHIELD,
                                EnumBotAction.COUCH_SPEAR));

        server.runOnServer(
                minecraftServer -> {
                    EnumGalleryShot.ICE_RANGED.setTime(minecraftServer);
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, viewerHero, bots);
                    freezeOceanSurface(level, BlockPos.containing(viewerHero), OCEAN_FREEZE_RADIUS);
                    viewer.setGameMode(GameType.SURVIVAL);
                    equipViewerIceRanged(viewer, level);
                    teleportPlayer(viewer, viewerStart, yaw, 0.0F);
                    stageSkatersAtStart(level, skaters);
                });

        waitForPlayerAt(context, viewerStart);
        context.runOnClient(
                client -> {
                    client.options.setCameraType(CameraType.FIRST_PERSON);
                    client.options.fov().set(NORMAL_FOV);
                    client.player.getInventory().setSelectedSlot(SLOT_TWO);
                    client.player.setYRot(yaw);
                    client.player.setXRot(0.0F);
                });
        waitForSceneReady(context);
        syncAllBots(server, skaters);

        context.getInput().holdKey(options -> options.keyUp);
        context.getInput().holdKey(options -> options.keyUse);
        try {
            startBotActions(server, skaters);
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
                        final ServerPlayer oppA = bots.get(0).player();
                        final ServerPlayer bLeft = bots.get(1).player();
                        final ServerPlayer bRight = bots.get(2).player();
                        final ServerPlayer cLeft = bots.get(3).player();
                        final ServerPlayer cRight = bots.get(4).player();

                        launchArrow(
                                level,
                                viewer,
                                viewer.position()
                                        .add(forward.scale(5.8D))
                                        .add(right.scale(0.35D))
                                        .add(0.0D, Avatar.DEFAULT_EYE_HEIGHT - 0.15D, 0.0D),
                                oppA.position().add(0.0D, OPPONENT_AIM_TORSO_HEIGHT + 0.15D, 0.0D),
                                EnumArrowStyle.CRIT);
                        launchArrow(
                                level,
                                oppA,
                                oppA.position()
                                        .add(right.scale(-0.65D))
                                        .add(0.0D, Avatar.DEFAULT_EYE_HEIGHT + 0.05D, 0.0D),
                                viewer.position()
                                        .add(forward.scale(5.5D))
                                        .add(right.scale(-1.4D))
                                        .add(0.0D, Avatar.DEFAULT_EYE_HEIGHT + 0.25D, 0.0D),
                                EnumArrowStyle.SPECTRAL);
                        launchArrow(
                                level,
                                bLeft,
                                bLeft.position().add(0.0D, Avatar.DEFAULT_EYE_HEIGHT + 0.1D, 0.0D),
                                bRight.position()
                                        .add(0.0D, Avatar.DEFAULT_EYE_HEIGHT + 0.45D, 0.0D),
                                EnumArrowStyle.CRIT);
                        launchArrow(
                                level,
                                cLeft,
                                cLeft.position().add(0.0D, Avatar.DEFAULT_EYE_HEIGHT + 0.1D, 0.0D),
                                cRight.position()
                                        .add(0.0D, Avatar.DEFAULT_EYE_HEIGHT + 0.45D, 0.0D),
                                EnumArrowStyle.SPECTRAL);
                    });
            runSkatingTicks(context, server, skaters, RANGED_ARROW_FLIGHT_TICKS, true);
            clearHudNoise(context);
            aimViewerDirectlyAtOpponent(
                    context, server, playerName, bots.get(0).player().getScoreboardName());
            captureShot(context, outputDir, EnumGalleryShot.ICE_RANGED);
        } finally {
            context.getInput().releaseKey(options -> options.keyUse);
            context.getInput().releaseKey(options -> options.keyUp);
            stopBotActions(server, skaters);
        }
    }

    /**
     * Shot 5: Distinct sunlit sandstone and terracotta plaza arena in a Savanna/Desert biome with
     * first-person melee combat looking directly at the opponent, flanked by two background 1v1s.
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
        final Vec3 viewerHero = arena.origin().add(forward.scale(1.0D));
        final Vec3 viewerStart = viewerHero.subtract(forward.scale(MELEE_VIEWER_LEAD));

        // Duel A (Foreground dead-center): Viewer vs bot 0 directly in front of first-person
        // camera.
        final Vec3 duelAOppEnd = viewerHero.add(forward.scale(3.8D));

        // Duel B (Mid-left melee 1v1): bot 1 vs bot 2 framed cleanly left of Duel A.
        final Vec3 duelBLeftEnd = viewerHero.add(forward.scale(11.0D)).add(right.scale(-8.2D));
        final Vec3 duelBRightEnd = viewerHero.add(forward.scale(12.8D)).add(right.scale(-4.8D));

        // Duel C (Mid-right melee 1v1): bot 3 vs bot 4 framed cleanly right of Duel A.
        final Vec3 duelCLeftEnd = viewerHero.add(forward.scale(12.5D)).add(right.scale(4.8D));
        final Vec3 duelCRightEnd = viewerHero.add(forward.scale(11.2D)).add(right.scale(8.4D));

        final List<SkaterPlan> skaters =
                List.of(
                        // Duel A opponent: axe + raised shield directly facing viewer.
                        new SkaterPlan(
                                bots.get(0),
                                duelAOppEnd.add(forward.scale(2.2D)).add(right.scale(-1.2D)),
                                duelAOppEnd,
                                yawTowards(duelAOppEnd, viewerHero),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_CRIMSON,
                                EnumArmorKit.FULL_IRON,
                                EnumWeaponKit.AXE_SHIELD,
                                EnumBotAction.RAISE_SHIELD),
                        // Duel B left: Diamond Spear (no shield) couching into Duel B right.
                        new SkaterPlan(
                                bots.get(1),
                                duelBLeftEnd.add(right.scale(-2.6D)).add(forward.scale(-1.6D)),
                                duelBLeftEnd,
                                yawTowards(duelBLeftEnd, duelBRightEnd),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_CYAN,
                                EnumArmorKit.MIXED_DIAMOND_CHEST,
                                EnumWeaponKit.DIAMOND_SPEAR_NO_SHIELD,
                                EnumBotAction.COUCH_SPEAR),
                        // Duel B right: Packed Ice Sword + raised shield.
                        new SkaterPlan(
                                bots.get(2),
                                duelBRightEnd.add(right.scale(2.4D)).add(forward.scale(1.6D)),
                                duelBRightEnd,
                                yawTowards(duelBRightEnd, duelBLeftEnd),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_NAVY,
                                EnumArmorKit.FULL_DIAMOND,
                                EnumWeaponKit.PACKED_ICE_SWORD_SHIELD,
                                EnumBotAction.RAISE_SHIELD),
                        // Duel C left: Diamond Axe (no shield) swinging at Duel C right.
                        new SkaterPlan(
                                bots.get(3),
                                duelCLeftEnd.add(right.scale(-2.4D)).add(forward.scale(-1.6D)),
                                duelCLeftEnd,
                                yawTowards(duelCLeftEnd, duelCRightEnd),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_AMBER,
                                EnumArmorKit.MIXED_IRON_DIAMOND,
                                EnumWeaponKit.AXE_NO_SHIELD,
                                EnumBotAction.SWING_MELEE),
                        // Duel C right: Diamond Sword (no shield) swinging back.
                        new SkaterPlan(
                                bots.get(4),
                                duelCRightEnd.add(right.scale(2.4D)).add(forward.scale(1.4D)),
                                duelCRightEnd,
                                yawTowards(duelCRightEnd, duelCLeftEnd),
                                2.0F,
                                EnumSkateKind.ROLLER,
                                DYE_PURPLE,
                                EnumArmorKit.FULL_IRON,
                                EnumWeaponKit.DIAMOND_SWORD_NO_SHIELD,
                                EnumBotAction.SWING_MELEE));

        server.runOnServer(
                minecraftServer -> {
                    EnumGalleryShot.ROLLER_MELEE.setTime(minecraftServer);
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    final ServerLevel level = viewer.level();
                    resetScene(level, arena.origin(), bots);
                    viewer.setGameMode(GameType.SURVIVAL);
                    equipViewerRollerMelee(viewer, level);
                    teleportPlayer(viewer, viewerStart, yaw, MELEE_PITCH);
                    stageSkatersAtStart(level, skaters);
                });

        waitForPlayerAt(context, viewerStart);
        context.runOnClient(
                client -> {
                    client.options.setCameraType(CameraType.FIRST_PERSON);
                    client.options.fov().set(NORMAL_FOV);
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
            startBotActions(server, skaters);
            runSkatingTicks(
                    context, server, skaters, MELEE_SKATE_TICKS - MELEE_SWING_PRE_TICKS, false);
            server.runOnServer(
                    minecraftServer -> {
                        final ServerPlayer viewer = player(minecraftServer, playerName);
                        final ServerLevel level = viewer.level();
                        final ServerPlayer oppA = bots.get(0).player();
                        final ServerPlayer bLeft = bots.get(1).player();
                        final ServerPlayer bRight = bots.get(2).player();
                        final ServerPlayer cLeft = bots.get(3).player();
                        final ServerPlayer cRight = bots.get(4).player();

                        viewer.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
                        cLeft.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
                        cRight.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);

                        spawnClashParticles(level, viewer.position().lerp(oppA.position(), 0.65D));
                        spawnClashParticles(level, bLeft.position().lerp(bRight.position(), 0.52D));
                        spawnClashParticles(level, cLeft.position().lerp(cRight.position(), 0.50D));
                    });
            context.runOnClient(
                    client ->
                            client.player.swing(
                                    InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true));
            runSkatingTicks(context, server, skaters, MELEE_SWING_PRE_TICKS, true);
            clearHudNoise(context);
            aimViewerDirectlyAtOpponent(
                    context, server, playerName, bots.get(0).player().getScoreboardName());
            captureShot(context, outputDir, EnumGalleryShot.ROLLER_MELEE);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
            stopBotActions(server, skaters);
        }
    }

    /**
     * Aims the first-person camera directly at the live opponent entity's chest/torso and verifies
     * the alignment so combat shots never look off to the side.
     */
    private static void aimViewerDirectlyAtOpponent(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final String playerName,
            final String opponentName) {
        final float[] aimed = new float[2];
        context.runOnClient(
                client -> {
                    require(
                            client.player != null && client.level != null,
                            "Expected live client player and level for combat aim");
                    AbstractClientPlayer target = null;
                    for (AbstractClientPlayer other : client.level.players()) {
                        if (opponentName.equalsIgnoreCase(other.getScoreboardName())) {
                            target = other;
                            break;
                        }
                    }
                    require(
                            target != null,
                            "Expected combat opponent " + opponentName + " on client");
                    final Vec3 viewerEye = client.player.getEyePosition();
                    final Vec3 targetCenter =
                            target.position().add(0.0D, OPPONENT_AIM_TORSO_HEIGHT, 0.0D);
                    final float aimYaw = yawTowards(viewerEye, targetCenter);
                    final float aimPitch = pitchTowards(viewerEye, targetCenter);
                    aimed[0] = aimYaw;
                    aimed[1] = aimPitch;
                    client.player.setYRot(aimYaw);
                    client.player.yRotO = aimYaw;
                    client.player.setYHeadRot(aimYaw);
                    client.player.yHeadRotO = aimYaw;
                    client.player.setXRot(aimPitch);
                    client.player.xRotO = aimPitch;
                    final Vec3 look = client.player.getViewVector(1.0F).normalize();
                    final Vec3 expected = targetCenter.subtract(viewerEye).normalize();
                    final double angleDeg =
                            Math.toDegrees(Math.acos(Mth.clamp(look.dot(expected), -1.0D, 1.0D)));
                    require(
                            angleDeg <= MAX_COMBAT_AIM_ERROR_DEGREES,
                            "Combat camera not aimed directly at "
                                    + opponentName
                                    + ": error="
                                    + angleDeg
                                    + " deg");
                });
        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer viewer = player(minecraftServer, playerName);
                    viewer.setYRot(aimed[0]);
                    viewer.setYHeadRot(aimed[0]);
                    viewer.setXRot(aimed[1]);
                });
    }

    private static void spawnClashParticles(final ServerLevel level, final Vec3 pos) {
        final Vec3 burst = pos.add(0.0D, 1.15D, 0.0D);
        level.sendParticles(
                ParticleTypes.SWEEP_ATTACK, burst.x, burst.y, burst.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(
                ParticleTypes.CRIT, burst.x, burst.y, burst.z, 9, 0.35D, 0.25D, 0.35D, 0.12D);
    }

    private static GallerySites prepareNaturalSites(
            final ServerLevel level, final Set<Integer> enabledShots, final String seed) {
        SceneSite oceanCloseup = null;
        SceneSite oceanSkating = null;
        SceneSite oceanCombat = null;
        final List<SceneSite> usedOceanSites = new ArrayList<>();
        final int neededRinks =
                (enabledShots.contains(1) ? 1 : 0) + (enabledShots.contains(2) ? 1 : 0);
        if (neededRinks > 0) {
            final List<SceneSite> snowyRinks = findSnowyRimmedIceRinks(level, neededRinks, seed);
            int idx = 0;
            if (enabledShots.contains(1)) {
                oceanCloseup = snowyRinks.get(idx++);
                usedOceanSites.add(oceanCloseup);
                freezeOceanSurface(
                        level, BlockPos.containing(oceanCloseup.origin()), OCEAN_FREEZE_RADIUS);
            }
            if (enabledShots.contains(2)) {
                oceanSkating = snowyRinks.get(idx++);
                usedOceanSites.add(oceanSkating);
                freezeOceanSurface(
                        level, BlockPos.containing(oceanSkating.origin()), OCEAN_FREEZE_RADIUS);
            }
        }
        if (enabledShots.contains(4)) {
            final List<SceneSite> openOceans =
                    findHugeFlatFrozenOceans(level, 1, seed, usedOceanSites);
            oceanCombat = openOceans.get(0);
            freezeOceanSurface(
                    level, BlockPos.containing(oceanCombat.origin()), OCEAN_FREEZE_RADIUS);
        }

        SceneSite skatePark = null;
        if (enabledShots.contains(3)) {
            skatePark = findPlainsSiteForSkatePark(level);
            buildLargeSkatePark(level, skatePark);
            clearDroppedItems(level, skatePark.origin());
        }

        SceneSite meleeArena = null;
        if (enabledShots.contains(5)) {
            meleeArena = findWarmBiomeSiteForMeleeArena(level);
            buildSandstonePlazaArena(level, meleeArena);
            clearDroppedItems(level, meleeArena.origin());
        }

        LOGGER.info(
                "Prepared v2 natural gallery sites: oceanCloseup={}, oceanSkating={}, oceanCombat={}, skatePark={}, meleeArena={}",
                oceanCloseup,
                oceanSkating,
                oceanCombat,
                skatePark,
                meleeArena);
        return new GallerySites(oceanCloseup, oceanSkating, oceanCombat, skatePark, meleeArena);
    }

    /**
     * Locates massive naturally generated Frozen Ocean / frozen bay ice rinks framed by surrounding
     * snowy land biomes (Snowy Plains, Snowy Taiga, Snowy Slopes, Grove, Frozen Peaks, Jagged
     * Peaks, Snowy Beach) with real snow on the ground.
     */
    private static List<SceneSite> findSnowyRimmedIceRinks(
            final ServerLevel level, final int requiredCount, final String seed) {
        final int seaLevel = level.getSeaLevel();
        final List<ScoredPos> candidates = new ArrayList<>();
        for (int x = -OCEAN_SCAN_HALF_EXTENT; x <= OCEAN_SCAN_HALF_EXTENT; x += OCEAN_SCAN_STEP) {
            for (int z = -OCEAN_SCAN_HALF_EXTENT;
                    z <= OCEAN_SCAN_HALF_EXTENT;
                    z += OCEAN_SCAN_STEP) {
                if (!isFrozenOcean(level.getUncachedNoiseBiome(x >> 2, seaLevel >> 2, z >> 2))) {
                    continue;
                }
                final int score = scoreSnowyRinkNoise(level, x, z, seaLevel);
                if (score > 0) {
                    candidates.add(new ScoredPos(x, z, score));
                }
            }
        }
        require(
                !candidates.isEmpty(),
                "Seed '" + seed + "' yielded no snowy-rimmed frozen ice rink candidate");
        candidates.sort(Comparator.comparingInt(ScoredPos::score).reversed());

        final List<ScoredPos> distinctBasins = new ArrayList<>();
        final int minSepSq = OCEAN_BASIN_MIN_SEPARATION * OCEAN_BASIN_MIN_SEPARATION;
        for (ScoredPos candidate : candidates) {
            boolean farEnough = true;
            for (ScoredPos kept : distinctBasins) {
                final long dx = candidate.x() - kept.x();
                final long dz = candidate.z() - kept.z();
                if (dx * dx + dz * dz < minSepSq) {
                    farEnough = false;
                    break;
                }
            }
            if (farEnough) {
                distinctBasins.add(candidate);
                if (distinctBasins.size() >= OCEAN_TOP_BASINS) {
                    break;
                }
            }
        }

        final List<ScoredSite> ranked = new ArrayList<>();
        for (ScoredPos basin : distinctBasins) {
            ScoredSite bestInBasin = null;
            for (int dx = -OCEAN_FINE_RADIUS; dx <= OCEAN_FINE_RADIUS; dx += OCEAN_FINE_STEP) {
                for (int dz = -OCEAN_FINE_RADIUS; dz <= OCEAN_FINE_RADIUS; dz += OCEAN_FINE_STEP) {
                    final int x = basin.x() + dx;
                    final int z = basin.z() + dz;
                    if (!isFrozenOcean(
                            level.getUncachedNoiseBiome(x >> 2, seaLevel >> 2, z >> 2))) {
                        continue;
                    }
                    final ScoredSite probe = bestYawAtSnowyRink(level, x, z, seaLevel);
                    if (bestInBasin == null || probe.score() > bestInBasin.score()) {
                        bestInBasin = probe;
                    }
                }
            }
            if (bestInBasin != null && bestInBasin.skaterZoneObstructions() == 0) {
                LOGGER.info(
                        "Snowy-rimmed ice rink candidate at {} yaw {} score={} skaterObstructions={} nearObstructions={}",
                        bestInBasin.site().origin(),
                        bestInBasin.site().yaw(),
                        bestInBasin.score(),
                        bestInBasin.skaterZoneObstructions(),
                        bestInBasin.nearObstructions());
                ranked.add(bestInBasin);
            }
        }
        ranked.sort(Comparator.comparingInt(ScoredSite::score).reversed());

        final List<SceneSite> chosen = new ArrayList<>();
        final int minSepSitesSq = SECOND_OCEAN_MIN_DIST * SECOND_OCEAN_MIN_DIST;
        for (ScoredSite candidate : ranked) {
            boolean farFromAll = true;
            for (SceneSite kept : chosen) {
                final double dx = kept.origin().x - candidate.site().origin().x;
                final double dz = kept.origin().z - candidate.site().origin().z;
                if (dx * dx + dz * dz < minSepSitesSq) {
                    farFromAll = false;
                    break;
                }
            }
            if (farFromAll) {
                chosen.add(candidate.site());
                if (chosen.size() >= requiredCount) {
                    break;
                }
            }
        }
        require(
                chosen.size() >= requiredCount,
                "Seed '"
                        + seed
                        + "' yielded only "
                        + chosen.size()
                        + " snowy-rimmed frozen ice rink site(s) (required "
                        + requiredCount
                        + ")");
        return chosen;
    }

    private static int scoreSnowyRinkNoise(
            final ServerLevel level, final int cx, final int cz, final int seaLevel) {
        int innerFrozen = 0;
        int innerLandPenalty = 0;
        int outerSnowyLand = 0;
        int outerWarmPenalty = 0;
        for (int dx = -OCEAN_BASIN_CHECK_RADIUS;
                dx <= OCEAN_BASIN_CHECK_RADIUS;
                dx += OCEAN_BASIN_CHECK_STEP) {
            for (int dz = -OCEAN_BASIN_CHECK_RADIUS;
                    dz <= OCEAN_BASIN_CHECK_RADIUS;
                    dz += OCEAN_BASIN_CHECK_STEP) {
                final int distSq = dx * dx + dz * dz;
                if (distSq > OCEAN_BASIN_CHECK_RADIUS * OCEAN_BASIN_CHECK_RADIUS) {
                    continue;
                }
                final Holder<Biome> biome =
                        level.getUncachedNoiseBiome((cx + dx) >> 2, seaLevel >> 2, (cz + dz) >> 2);
                if (distSq <= 64 * 64) {
                    if (isFrozenOcean(biome)) {
                        innerFrozen++;
                    } else {
                        innerLandPenalty += 40;
                    }
                } else {
                    if (isSnowyLandBiome(biome)) {
                        outerSnowyLand++;
                    } else if (!isFrozenOcean(biome)) {
                        outerWarmPenalty += 12;
                    }
                }
            }
        }
        if (innerFrozen < 6 || outerSnowyLand < 4) {
            return Integer.MIN_VALUE;
        }
        return innerFrozen * 18 + outerSnowyLand * 22 - innerLandPenalty - outerWarmPenalty;
    }

    private static ScoredSite bestYawAtSnowyRink(
            final ServerLevel level, final int x, final int z, final int seaLevel) {
        ScoredSite best = null;
        for (float yaw : VISTA_YAWS) {
            final ScoredSite candidate = evaluateSnowyRinkVista(level, x, z, seaLevel, yaw);
            if (best == null || candidate.score() > best.score()) {
                best = candidate;
            }
        }
        return best;
    }

    private static ScoredSite evaluateSnowyRinkVista(
            final ServerLevel level,
            final int x,
            final int z,
            final int seaLevel,
            final float yaw) {
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);

        int skaterZoneObstructions = 0;
        int flatRink = 0;
        int nearObstructions = 0;
        int snowyBackdropHits = 0;
        int snowyHillsHits = 0;
        int nonSnowLandPenalty = 0;
        int iceSpikesPenalty = 0;

        for (int dist = -10; dist <= 52; dist += 4) {
            final int maxSide = dist < 8 ? 16 : 36;
            for (int side = -maxSide; side <= maxSide; side += 4) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                final int top = loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, sx, sz);
                if (top > seaLevel) {
                    final Holder<Biome> biome =
                            level.getUncachedNoiseBiome(sx >> 2, seaLevel >> 2, sz >> 2);
                    if (!isFrozenOcean(biome)) {
                        skaterZoneObstructions++;
                    } else {
                        nearObstructions++;
                    }
                } else {
                    flatRink++;
                }
            }
        }

        for (int dist = 60; dist <= 156; dist += 12) {
            for (int side = -96; side <= 96; side += 12) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                final Holder<Biome> biome =
                        level.getUncachedNoiseBiome(sx >> 2, seaLevel >> 2, sz >> 2);
                final int topNoLeaves = surfaceY(level, sx, sz);
                if (isSnowyLandBiome(biome) && topNoLeaves >= seaLevel) {
                    final BlockState topBlock =
                            level.getBlockState(new BlockPos(sx, topNoLeaves, sz));
                    final BlockState groundBlock =
                            level.getBlockState(new BlockPos(sx, topNoLeaves - 1, sz));
                    if (topBlock.is(BlockTags.SNOW) || groundBlock.is(BlockTags.SNOW)) {
                        snowyBackdropHits++;
                        if (topNoLeaves >= seaLevel + 3 && topNoLeaves <= seaLevel + 36) {
                            snowyHillsHits++;
                        }
                    }
                } else if (biome.is(Biomes.ICE_SPIKES)) {
                    iceSpikesPenalty++;
                } else if (!isFrozenOcean(biome) && topNoLeaves > seaLevel) {
                    nonSnowLandPenalty++;
                }
            }
        }

        final int score =
                flatRink * 6
                        + Math.min(snowyBackdropHits, 60) * 32
                        + Math.min(snowyHillsHits, 35) * 28
                        - skaterZoneObstructions * 2000
                        - nearObstructions * 120
                        - nonSnowLandPenalty * 45
                        - iceSpikesPenalty * 180;
        return new ScoredSite(
                new SceneSite(new Vec3(x + HALF_BLOCK, seaLevel, z + HALF_BLOCK), yaw),
                score,
                skaterZoneObstructions,
                nearObstructions,
                0);
    }

    private static boolean isSnowyLandBiome(final Holder<Biome> biome) {
        return biome.is(Biomes.SNOWY_PLAINS)
                || biome.is(Biomes.SNOWY_TAIGA)
                || biome.is(Biomes.SNOWY_SLOPES)
                || biome.is(Biomes.GROVE)
                || biome.is(Biomes.FROZEN_PEAKS)
                || biome.is(Biomes.JAGGED_PEAKS)
                || biome.is(Biomes.SNOWY_BEACH);
    }

    /**
     * Removes stray floating icebergs (including overhanging arches and packed/blue-ice or
     * snow-block edges spilling onto adjacent beaches) across the rotated rink vista while leaving
     * surrounding natural snowy mountain biomes, snow layers on land, and trees untouched.
     */
    private static void clearStrayOceanIcebergs(
            final ServerLevel level, final Vec3 origin, final float vistaYaw) {
        final Vec3 forward = horizontalForward(vistaYaw);
        final Vec3 right = horizontalRight(vistaYaw);
        final int seaY = level.getSeaLevel() - 1;
        final int ox = Mth.floor(origin.x);
        final int oz = Mth.floor(origin.z);
        final double[] alongCorners = {-RINK_ICEBERG_CLEAR_BACK, RINK_ICEBERG_CLEAR_DIST};
        final double[] acrossCorners = {
            -RINK_ICEBERG_CLEAR_HALF_WIDTH, RINK_ICEBERG_CLEAR_HALF_WIDTH
        };
        double minDxD = Double.POSITIVE_INFINITY;
        double maxDxD = Double.NEGATIVE_INFINITY;
        double minDzD = Double.POSITIVE_INFINITY;
        double maxDzD = Double.NEGATIVE_INFINITY;
        for (double a : alongCorners) {
            for (double s : acrossCorners) {
                final double cx = forward.x * a + right.x * s;
                final double cz = forward.z * a + right.z * s;
                minDxD = Math.min(minDxD, cx);
                maxDxD = Math.max(maxDxD, cx);
                minDzD = Math.min(minDzD, cz);
                maxDzD = Math.max(maxDzD, cz);
            }
        }
        final int minDx = Mth.floor(minDxD);
        final int maxDx = Mth.ceil(maxDxD);
        final int minDz = Mth.floor(minDzD);
        final int maxDz = Mth.ceil(maxDzD);
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = minDx; dx <= maxDx; dx++) {
            for (int dz = minDz; dz <= maxDz; dz++) {
                final double along = dx * forward.x + dz * forward.z;
                if (along < -RINK_ICEBERG_CLEAR_BACK || along > RINK_ICEBERG_CLEAR_DIST) {
                    continue;
                }
                final double across = Math.abs(dx * right.x + dz * right.z);
                if (across > RINK_ICEBERG_CLEAR_HALF_WIDTH) {
                    continue;
                }
                final int bx = ox + dx;
                final int bz = oz + dz;
                final int top = loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, bx, bz);
                if (top <= seaY + 1) {
                    continue;
                }
                final int maxClearY = Math.min(top, seaY + RINK_ICEBERG_MAX_HEIGHT);
                final Holder<Biome> biome = level.getBiome(cursor.set(bx, seaY + 1, bz));
                if (isSnowyMountainBiome(biome)) {
                    continue;
                }
                final boolean oceanOrSpikes = isFrozenOcean(biome) || biome.is(Biomes.ICE_SPIKES);
                boolean clearColumn =
                        oceanOrSpikes
                                || columnHasPackedOrBlueIce(level, cursor, bx, bz, seaY, maxClearY);
                if (!clearColumn
                        && columnHasSnowBlockAboveSea(level, cursor, bx, bz, seaY, maxClearY)
                        && hasNearbyFrozenOcean(level, cursor, bx, bz, seaY)) {
                    clearColumn = true;
                }
                if (!clearColumn) {
                    continue;
                }
                boolean clearedAny = false;
                for (int y = maxClearY; y >= seaY + 1; y--) {
                    final BlockState state = level.getBlockState(cursor.set(bx, y, bz));
                    final boolean remove =
                            oceanOrSpikes ? isIcebergMaterial(state) : isSolidIcebergBlock(state);
                    if (remove) {
                        level.setBlock(
                                cursor.set(bx, y, bz),
                                Blocks.AIR.defaultBlockState(),
                                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        clearedAny = true;
                    }
                }
                if (clearedAny) {
                    final BlockState seaBlock = level.getBlockState(cursor.set(bx, seaY, bz));
                    if (isIcebergMaterial(seaBlock) || seaBlock.is(Blocks.WATER)) {
                        level.setBlock(
                                cursor.set(bx, seaY, bz),
                                Blocks.ICE.defaultBlockState(),
                                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }

    private static boolean isSnowyMountainBiome(final Holder<Biome> biome) {
        return biome.is(Biomes.SNOWY_SLOPES)
                || biome.is(Biomes.GROVE)
                || biome.is(Biomes.FROZEN_PEAKS)
                || biome.is(Biomes.JAGGED_PEAKS);
    }

    private static boolean isSolidIcebergBlock(final BlockState state) {
        return state.is(Blocks.PACKED_ICE)
                || state.is(Blocks.BLUE_ICE)
                || state.is(Blocks.ICE)
                || state.is(Blocks.SNOW_BLOCK);
    }

    private static boolean columnHasPackedOrBlueIce(
            final ServerLevel level,
            final BlockPos.MutableBlockPos cursor,
            final int bx,
            final int bz,
            final int minY,
            final int maxY) {
        for (int y = minY; y <= maxY; y++) {
            final BlockState state = level.getBlockState(cursor.set(bx, y, bz));
            if (state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE)) {
                return true;
            }
        }
        return false;
    }

    private static boolean columnHasSnowBlockAboveSea(
            final ServerLevel level,
            final BlockPos.MutableBlockPos cursor,
            final int bx,
            final int bz,
            final int seaY,
            final int maxY) {
        for (int y = seaY + 1; y <= maxY; y++) {
            if (level.getBlockState(cursor.set(bx, y, bz)).is(Blocks.SNOW_BLOCK)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasNearbyFrozenOcean(
            final ServerLevel level,
            final BlockPos.MutableBlockPos cursor,
            final int bx,
            final int bz,
            final int seaY) {
        for (int ox = -RINK_ICEBERG_CORE_SEARCH_RADIUS;
                ox <= RINK_ICEBERG_CORE_SEARCH_RADIUS;
                ox += 2) {
            for (int oz = -RINK_ICEBERG_CORE_SEARCH_RADIUS;
                    oz <= RINK_ICEBERG_CORE_SEARCH_RADIUS;
                    oz += 2) {
                if (isFrozenOcean(level.getBiome(cursor.set(bx + ox, seaY + 1, bz + oz)))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isIcebergMaterial(final BlockState state) {
        return state.is(Blocks.PACKED_ICE)
                || state.is(Blocks.BLUE_ICE)
                || state.is(Blocks.ICE)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.SNOW);
    }

    /**
     * Scans broad biome noise across the Overworld for the largest contiguous Frozen Ocean basins,
     * then hillclimbs actual heightmaps to pick distinct unobstructed flat Frozen Ocean vistas.
     */
    private static List<SceneSite> findHugeFlatFrozenOceans(
            final ServerLevel level,
            final int requiredCount,
            final String seed,
            final List<SceneSite> excludedSites) {
        final int seaLevel = level.getSeaLevel();
        final List<ScoredPos> biomeCandidates = new ArrayList<>();

        for (int x = -OCEAN_SCAN_HALF_EXTENT; x <= OCEAN_SCAN_HALF_EXTENT; x += OCEAN_SCAN_STEP) {
            for (int z = -OCEAN_SCAN_HALF_EXTENT;
                    z <= OCEAN_SCAN_HALF_EXTENT;
                    z += OCEAN_SCAN_STEP) {
                if (!isFrozenOcean(level.getUncachedNoiseBiome(x >> 2, seaLevel >> 2, z >> 2))) {
                    continue;
                }
                final int basinScore = scoreFrozenOceanBasinNoise(level, x, z, seaLevel);
                if (basinScore > 0) {
                    biomeCandidates.add(new ScoredPos(x, z, basinScore));
                }
            }
        }
        require(!biomeCandidates.isEmpty(), "Could not locate any wide Frozen Ocean basin");
        biomeCandidates.sort(Comparator.comparingInt(ScoredPos::score).reversed());

        final List<ScoredPos> distinctBasins = new ArrayList<>();
        final int minSepSq = OCEAN_BASIN_MIN_SEPARATION * OCEAN_BASIN_MIN_SEPARATION;
        for (ScoredPos candidate : biomeCandidates) {
            boolean farEnough = true;
            for (ScoredPos kept : distinctBasins) {
                final long dx = candidate.x() - kept.x();
                final long dz = candidate.z() - kept.z();
                if (dx * dx + dz * dz < minSepSq) {
                    farEnough = false;
                    break;
                }
            }
            if (farEnough) {
                distinctBasins.add(candidate);
                if (distinctBasins.size() >= OCEAN_TOP_BASINS) {
                    break;
                }
            }
        }
        LOGGER.info("Evaluating {} top Frozen Ocean basins on heightmaps", distinctBasins.size());

        final List<ScoredSite> rankedSites = new ArrayList<>();
        for (ScoredPos basin : distinctBasins) {
            ScoredSite bestInBasin = null;
            for (int dx = -OCEAN_FINE_RADIUS; dx <= OCEAN_FINE_RADIUS; dx += OCEAN_FINE_STEP) {
                for (int dz = -OCEAN_FINE_RADIUS; dz <= OCEAN_FINE_RADIUS; dz += OCEAN_FINE_STEP) {
                    final int x = basin.x() + dx;
                    final int z = basin.z() + dz;
                    if (!isFrozenOcean(
                            level.getUncachedNoiseBiome(x >> 2, seaLevel >> 2, z >> 2))) {
                        continue;
                    }
                    final ScoredSite candidate = bestYawAtOceanPoint(level, x, z, seaLevel);
                    if (bestInBasin == null || candidate.score() > bestInBasin.score()) {
                        bestInBasin = candidate;
                    }
                }
            }
            if (bestInBasin != null) {
                final ScoredSite climbed = hillclimbOceanSite(level, bestInBasin, seaLevel);
                LOGGER.info(
                        "Frozen Ocean basin candidate at {} yaw {} score={} skaterZoneObstructions={} nearObstructions={} midObstructions={}",
                        climbed.site().origin(),
                        climbed.site().yaw(),
                        climbed.score(),
                        climbed.skaterZoneObstructions(),
                        climbed.nearObstructions(),
                        climbed.midObstructions());
                if (climbed.skaterZoneObstructions() == 0
                        && climbed.nearObstructions() <= MAX_OCEAN_NEAR_OBSTRUCTIONS
                        && climbed.midObstructions() <= MAX_OCEAN_MID_OBSTRUCTIONS) {
                    rankedSites.add(climbed);
                }
            }
        }
        rankedSites.sort(Comparator.comparingInt(ScoredSite::score).reversed());

        final List<SceneSite> chosen = new ArrayList<>();
        final int minSepSitesSq = SECOND_OCEAN_MIN_DIST * SECOND_OCEAN_MIN_DIST;
        for (ScoredSite candidate : rankedSites) {
            boolean farFromAll = true;
            for (SceneSite excluded : excludedSites) {
                final double dx = excluded.origin().x - candidate.site().origin().x;
                final double dz = excluded.origin().z - candidate.site().origin().z;
                if (dx * dx + dz * dz < minSepSitesSq) {
                    farFromAll = false;
                    break;
                }
            }
            if (!farFromAll) {
                continue;
            }
            for (SceneSite kept : chosen) {
                final double dx = kept.origin().x - candidate.site().origin().x;
                final double dz = kept.origin().z - candidate.site().origin().z;
                if (dx * dx + dz * dz < minSepSitesSq) {
                    farFromAll = false;
                    break;
                }
            }
            if (farFromAll) {
                chosen.add(candidate.site());
                if (chosen.size() >= requiredCount) {
                    break;
                }
            }
        }
        require(
                chosen.size() >= requiredCount,
                "Seed '"
                        + seed
                        + "' yielded only "
                        + chosen.size()
                        + " distinct unobstructed Frozen Ocean site(s) within +/-"
                        + OCEAN_SCAN_HALF_EXTENT
                        + " blocks (required "
                        + requiredCount
                        + ", limits skaterZone==0, near<="
                        + MAX_OCEAN_NEAR_OBSTRUCTIONS
                        + ", mid<="
                        + MAX_OCEAN_MID_OBSTRUCTIONS
                        + ")");
        return chosen;
    }

    private static int scoreFrozenOceanBasinNoise(
            final ServerLevel level, final int cx, final int cz, final int seaLevel) {
        int frozenCount = 0;
        int landPenalty = 0;
        int warmOceanPenalty = 0;
        for (int dx = -OCEAN_BASIN_CHECK_RADIUS;
                dx <= OCEAN_BASIN_CHECK_RADIUS;
                dx += OCEAN_BASIN_CHECK_STEP) {
            for (int dz = -OCEAN_BASIN_CHECK_RADIUS;
                    dz <= OCEAN_BASIN_CHECK_RADIUS;
                    dz += OCEAN_BASIN_CHECK_STEP) {
                final int distSq = dx * dx + dz * dz;
                if (distSq > OCEAN_BASIN_CHECK_RADIUS * OCEAN_BASIN_CHECK_RADIUS) {
                    continue;
                }
                final Holder<Biome> biome =
                        level.getUncachedNoiseBiome((cx + dx) >> 2, seaLevel >> 2, (cz + dz) >> 2);
                if (isFrozenOcean(biome)) {
                    frozenCount++;
                } else if (biome.is(BiomeTags.IS_OCEAN)) {
                    warmOceanPenalty += distSq <= 96 * 96 ? 12 : 4;
                } else {
                    landPenalty += distSq <= 112 * 112 ? 35 : 8;
                }
            }
        }
        return frozenCount * 10 - landPenalty - warmOceanPenalty;
    }

    private static ScoredSite hillclimbOceanSite(
            final ServerLevel level, final ScoredSite start, final int seaLevel) {
        ScoredSite current = start;
        final int[] steps = {OCEAN_HILLCLIMB_STEP_LARGE, OCEAN_HILLCLIMB_STEP_SMALL};
        for (int step : steps) {
            boolean improved = true;
            int iterations = 0;
            while (improved && iterations < OCEAN_HILLCLIMB_MAX_ITERS) {
                improved = false;
                iterations++;
                final int baseX = Mth.floor(current.site().origin().x);
                final int baseZ = Mth.floor(current.site().origin().z);
                for (int dx = -step; dx <= step; dx += step) {
                    for (int dz = -step; dz <= step; dz += step) {
                        if (dx == 0 && dz == 0) {
                            continue;
                        }
                        final int nx = baseX + dx;
                        final int nz = baseZ + dz;
                        if (!isFrozenOcean(
                                level.getUncachedNoiseBiome(nx >> 2, seaLevel >> 2, nz >> 2))) {
                            continue;
                        }
                        final ScoredSite probe = bestYawAtOceanPoint(level, nx, nz, seaLevel);
                        if (probe.score() > current.score()) {
                            current = probe;
                            improved = true;
                        }
                    }
                }
            }
        }
        return current;
    }

    private static ScoredSite bestYawAtOceanPoint(
            final ServerLevel level, final int x, final int z, final int seaLevel) {
        ScoredSite best = null;
        for (float yaw : VISTA_YAWS) {
            final ScoredSite candidate = evaluateFlatOceanVista(level, x, z, seaLevel, yaw);
            if (best == null || candidate.score() > best.score()) {
                best = candidate;
            }
        }
        return best;
    }

    /**
     * Strongly favors a huge flat unobstructed Frozen Ocean sheet across the foreground, midground,
     * and center lane without rewarding central horizon icebergs.
     */
    private static ScoredSite evaluateFlatOceanVista(
            final ServerLevel level,
            final int x,
            final int z,
            final int seaLevel,
            final float yaw) {
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);

        int flatNear = 0;
        int nearObstructions = 0;
        int skaterZoneObstructions = 0;
        int flatMid = 0;
        int midObstructions = 0;
        int centerMidObstructions = 0;
        int nonFrozenPenalty = 0;

        // Dense 2-block check across the foreground skater corridor so no iceberg or narrow
        // pillar blocks any skater or sightline.
        for (int dist = -8; dist <= OCEAN_SKATER_ZONE_MAX_DIST; dist += OCEAN_SKATER_ZONE_STEP) {
            final int maxSide = dist < 8 ? 16 : OCEAN_SKATER_ZONE_HALF_WIDTH;
            for (int side = -maxSide; side <= maxSide; side += OCEAN_SKATER_ZONE_STEP) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                if (loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, sx, sz) > seaLevel) {
                    skaterZoneObstructions++;
                }
            }
        }

        for (int dist = -16; dist <= OCEAN_FLAT_NEAR_MAX_DIST; dist += 8) {
            final int maxSide = dist < 16 ? 24 : OCEAN_FLAT_NEAR_HALF_WIDTH;
            for (int side = -maxSide; side <= maxSide; side += 8) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                final int top = loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, sx, sz);
                final Holder<Biome> biome =
                        level.getUncachedNoiseBiome(sx >> 2, seaLevel >> 2, sz >> 2);
                if (top <= seaLevel) {
                    flatNear++;
                } else {
                    nearObstructions++;
                }
                if (!isFrozenOcean(biome)) {
                    nonFrozenPenalty++;
                }
            }
        }

        for (int dist = OCEAN_FLAT_NEAR_MAX_DIST + 8; dist <= OCEAN_FLAT_MID_MAX_DIST; dist += 12) {
            for (int side = -OCEAN_FLAT_MID_HALF_WIDTH;
                    side <= OCEAN_FLAT_MID_HALF_WIDTH;
                    side += 12) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                final int top = loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, sx, sz);
                if (top <= seaLevel) {
                    flatMid++;
                } else {
                    midObstructions++;
                    if (Math.abs(side) <= OCEAN_CENTER_LANE_HALF_WIDTH) {
                        centerMidObstructions++;
                    }
                }
            }
        }

        final int score =
                flatNear * 14
                        + flatMid * 8
                        - skaterZoneObstructions * 1600
                        - nearObstructions * 360
                        - midObstructions * 55
                        - centerMidObstructions * 120
                        - nonFrozenPenalty * 35;
        return new ScoredSite(
                new SceneSite(new Vec3(x + HALF_BLOCK, seaLevel, z + HALF_BLOCK), yaw),
                score,
                skaterZoneObstructions,
                nearObstructions,
                midObstructions);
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

    private static SceneSite findPlainsSiteForSkatePark(final ServerLevel level) {
        final Pair<BlockPos, Holder<Biome>> hit =
                level.findClosestBiome3d(
                        biome ->
                                biome.is(Biomes.PLAINS)
                                        || biome.is(Biomes.SUNFLOWER_PLAINS)
                                        || biome.is(Biomes.MEADOW),
                        BlockPos.ZERO,
                        LAND_BIOME_SEARCH_RADIUS,
                        LAND_BIOME_STEP_H,
                        LAND_BIOME_STEP_V);
        require(hit != null, "Could not locate a Plains or Meadow biome for the skate park");
        return findFlatLandSite(
                level,
                hit.getFirst(),
                PARK_HALF_WIDTH + 2,
                PARK_BACK_EXTENT + 2,
                PARK_FRONT_EXTENT + 2,
                false);
    }

    private static SceneSite findWarmBiomeSiteForMeleeArena(final ServerLevel level) {
        final Pair<BlockPos, Holder<Biome>> hit =
                level.findClosestBiome3d(
                        biome ->
                                biome.is(Biomes.SAVANNA)
                                        || biome.is(Biomes.DESERT)
                                        || biome.is(Biomes.SAVANNA_PLATEAU),
                        BlockPos.ZERO,
                        LAND_BIOME_SEARCH_RADIUS,
                        LAND_BIOME_STEP_H,
                        LAND_BIOME_STEP_V);
        require(hit != null, "Could not locate a Savanna or Desert biome for the melee arena");
        return findFlatLandSite(
                level,
                hit.getFirst(),
                ARENA_HALF_WIDTH + 2,
                ARENA_BACK_EXTENT + 2,
                ARENA_FRONT_EXTENT + 2,
                true);
    }

    private static SceneSite findFlatLandSite(
            final ServerLevel level,
            final BlockPos anchor,
            final int halfWidth,
            final int backExtent,
            final int frontExtent,
            final boolean warmBiome) {
        final int seaLevel = level.getSeaLevel();
        SceneSite best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int dx = -LAND_SCAN_RADIUS; dx <= LAND_SCAN_RADIUS; dx += LAND_SCAN_STEP) {
            for (int dz = -LAND_SCAN_RADIUS; dz <= LAND_SCAN_RADIUS; dz += LAND_SCAN_STEP) {
                final int x = anchor.getX() + dx;
                final int z = anchor.getZ() + dz;
                final int y = surfaceY(level, x, z);
                if (y < seaLevel + 1 || y > seaLevel + LAND_MAX_ABOVE_SEA) {
                    continue;
                }
                final BlockPos floorPos = new BlockPos(x, y - 1, z);
                if (!level.getFluidState(floorPos).isEmpty()) {
                    continue;
                }
                final Holder<Biome> biome = level.getBiome(new BlockPos(x, y, z));
                if (warmBiome) {
                    if (!(biome.is(Biomes.SAVANNA)
                            || biome.is(Biomes.DESERT)
                            || biome.is(Biomes.SAVANNA_PLATEAU))) {
                        continue;
                    }
                } else {
                    if (!(biome.is(Biomes.PLAINS)
                            || biome.is(Biomes.SUNFLOWER_PLAINS)
                            || biome.is(Biomes.MEADOW))) {
                        continue;
                    }
                }
                for (float yaw : CARDINAL_YAWS) {
                    final int score =
                            scoreLandFootprint(
                                    level, x, y, z, yaw, halfWidth, backExtent, frontExtent);
                    if (score > bestScore) {
                        bestScore = score;
                        best = new SceneSite(new Vec3(x + HALF_BLOCK, y, z + HALF_BLOCK), yaw);
                    }
                }
            }
        }
        require(best != null, "Could not find a suitable flat clearing near " + anchor);
        return best;
    }

    private static int scoreLandFootprint(
            final ServerLevel level,
            final int x,
            final int y,
            final int z,
            final float yaw,
            final int halfWidth,
            final int backExtent,
            final int frontExtent) {
        final Vec3 forward = horizontalForward(yaw);
        final Vec3 right = horizontalRight(yaw);
        int reliefPenalty = 0;
        int waterPenalty = 0;
        for (int f = -backExtent; f <= frontExtent; f += 6) {
            for (int r = -halfWidth; r <= halfWidth; r += 6) {
                final int sx = Mth.floor(x + forward.x * f + right.x * r);
                final int sz = Mth.floor(z + forward.z * f + right.z * r);
                final int sy = surfaceY(level, sx, sz);
                reliefPenalty += Math.abs(sy - y);
                if (!level.getFluidState(new BlockPos(sx, sy - 1, sz)).isEmpty()) {
                    waterPenalty += 40;
                }
            }
        }
        int bgScenery = 0;
        for (int dist = frontExtent + 8; dist <= frontExtent + 64; dist += 10) {
            for (int side = -halfWidth - 16; side <= halfWidth + 16; side += 10) {
                final int sx = Mth.floor(x + forward.x * dist + right.x * side);
                final int sz = Mth.floor(z + forward.z * dist + right.z * side);
                final int topMotion = loadedHeight(level, Heightmap.Types.MOTION_BLOCKING, sx, sz);
                final int topNoLeaves = surfaceY(level, sx, sz);
                if (topMotion > topNoLeaves
                        && level.getBlockState(new BlockPos(sx, topMotion - 1, sz))
                                .is(BlockTags.LEAVES)) {
                    bgScenery += 4;
                }
                if (topNoLeaves >= y + 4 && topNoLeaves <= y + 28) {
                    bgScenery += 5;
                }
            }
        }
        return Math.min(bgScenery, 180) - reliefPenalty * 3 - waterPenalty;
    }

    /**
     * Builds a 55x63 skate park in a Plains/Meadow clearing with a recessed concrete bowl, wooden
     * mini ramp, vert half-pipe, central funbox with grind rails and hubba ledge, angled banks,
     * spine ramp, and perimeter quarter pipes.
     */
    private static void buildLargeSkatePark(final ServerLevel level, final SceneSite park) {
        final int ox = Mth.floor(park.origin().x);
        final int fy = Mth.floor(park.origin().y) - 1;
        final int oz = Mth.floor(park.origin().z);
        final Direction fwd = directionFromCardinalYaw(park.yaw());
        final Direction right = fwd.getClockWise();
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // 1. Main clean concrete & smooth-stone skate deck + smooth grass perimeter blend.
        for (int f = -PARK_BACK_EXTENT - PARK_BLEND_MARGIN;
                f <= PARK_FRONT_EXTENT + PARK_BLEND_MARGIN;
                f++) {
            for (int r = -PARK_HALF_WIDTH - PARK_BLEND_MARGIN;
                    r <= PARK_HALF_WIDTH + PARK_BLEND_MARGIN;
                    r++) {
                final int bx = ox + fwd.getStepX() * f + right.getStepX() * r;
                final int bz = oz + fwd.getStepZ() * f + right.getStepZ() * r;
                final boolean inside =
                        f >= -PARK_BACK_EXTENT
                                && f <= PARK_FRONT_EXTENT
                                && Math.abs(r) <= PARK_HALF_WIDTH;
                if (!inside) {
                    blendPerimeterGrass(level, cursor, bx, fy, bz);
                    continue;
                }
                final boolean border =
                        f == -PARK_BACK_EXTENT
                                || f == PARK_FRONT_EXTENT
                                || Math.abs(r) == PARK_HALF_WIDTH;
                final boolean accentLine = Math.abs(r) == 7 || f == 8 || f == 27 || f == 42;
                final Block floorBlock;
                if (border) {
                    floorBlock = Blocks.POLISHED_ANDESITE;
                } else if (accentLine) {
                    floorBlock = Blocks.CONCRETE.pick(DyeColor.GRAY);
                } else if ((Math.abs(f) + Math.abs(r)) % 8 == 0) {
                    floorBlock = Blocks.SMOOTH_STONE;
                } else {
                    floorBlock = Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY);
                }
                setCourtColumn(level, cursor, bx, fy, bz, floorBlock, PARK_CLEAR_HEIGHT);
            }
        }

        // 2. Recessed Skate Bowl (left midground: f=9..25, r=-21..-7, dug 3 blocks deep).
        buildRecessedBowl(level, ox, fy, oz, fwd, right, 9, 25, -21, -7);

        // 3. Central street funbox, grind rails, and hubba ledge (f=14..24, r=-3..+4).
        buildCentralFunboxAndRails(level, ox, fy, oz, fwd, right);

        // 4. Compact Wooden Mini Ramp (right foreground: open U-profile facing park center).
        buildOpenProfileHalfPipe(
                level,
                ox,
                fy,
                oz,
                fwd,
                right,
                6,
                18,
                10,
                22,
                2,
                Blocks.OAK_PLANKS,
                Blocks.OAK_STAIRS,
                Blocks.OAK_SLAB,
                Blocks.SPRUCE_PLANKS);

        // 5. Tall Full Vert Half-Pipe (right midground/back: open U-profile facing park center).
        buildOpenProfileHalfPipe(
                level,
                ox,
                fy,
                oz,
                fwd,
                right,
                22,
                42,
                10,
                25,
                4,
                Blocks.BIRCH_PLANKS,
                Blocks.BIRCH_STAIRS,
                Blocks.BIRCH_SLAB,
                Blocks.POLISHED_DEEPSLATE);

        // 6. Concrete banks (left-back f=28..38 r=-22..-19, front-right f=2..5 r=12..21) and spine
        // ramp (f=31..38 r=-18..-8).
        buildBanksAndSpine(level, ox, fy, oz, fwd, right);

        // 7. Large Far Wall Quarter Pipe (f=46..54, r=-24..+24, 4 blocks tall with orange coping).
        buildQuarterPipeBack(level, ox, fy, oz, fwd, right, 46, -24, 24);

        // 8. Left Side Quarter Pipe (f=6..42, r=-27..-23).
        buildQuarterPipeLeft(level, ox, fy, oz, fwd, right, 6, 42, -27);

        // 9. Modern park lamp posts and spectator benches.
        placeParkLampPost(level, ox, fy, oz, fwd, right, 2, PARK_HALF_WIDTH);
        placeParkLampPost(level, ox, fy, oz, fwd, right, 18, PARK_HALF_WIDTH);
        placeParkLampPost(level, ox, fy, oz, fwd, right, 41, PARK_HALF_WIDTH);
        placeParkLampPost(level, ox, fy, oz, fwd, right, 2, -PARK_HALF_WIDTH);
        placeParkLampPost(level, ox, fy + 4, oz, fwd, right, PARK_FRONT_EXTENT, -22);
        placeParkLampPost(level, ox, fy + 4, oz, fwd, right, PARK_FRONT_EXTENT, 0);
        placeParkLampPost(level, ox, fy + 4, oz, fwd, right, PARK_FRONT_EXTENT, 22);

        for (int f = -2; f <= 4; f++) {
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    f,
                    PARK_HALF_WIDTH - 1,
                    Blocks.SPRUCE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, right)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
        }
    }

    private static void buildRecessedBowl(
            final ServerLevel level,
            final int ox,
            final int fy,
            final int oz,
            final Direction fwd,
            final Direction right,
            final int fMin,
            final int fMax,
            final int rMin,
            final int rMax) {
        final int bowlFloorY = fy - 3;
        for (int f = fMin; f <= fMax; f++) {
            for (int r = rMin; r <= rMax; r++) {
                final int distF = Math.min(f - fMin, fMax - f);
                final int distR = Math.min(r - rMin, rMax - r);
                final int edgeDist = Math.min(distF, distR);

                // Carve down to bowlFloorY and ensure solid concrete base underneath.
                for (int y = bowlFloorY + 1; y <= fy + 2; y++) {
                    setParkBlock(
                            level, ox, y, oz, fwd, right, f, r, Blocks.AIR.defaultBlockState());
                }
                setParkBlock(
                        level,
                        ox,
                        bowlFloorY - 1,
                        oz,
                        fwd,
                        right,
                        f,
                        r,
                        Blocks.STONE.defaultBlockState());
                setParkBlock(
                        level,
                        ox,
                        bowlFloorY,
                        oz,
                        fwd,
                        right,
                        f,
                        r,
                        Blocks.SMOOTH_QUARTZ.defaultBlockState());

                if (edgeDist == 0) {
                    // Coping rim & cyan tile band at main deck level.
                    setParkBlock(
                            level,
                            ox,
                            bowlFloorY + 1,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.CONCRETE.pick(DyeColor.WHITE).defaultBlockState());
                    setParkBlock(
                            level,
                            ox,
                            bowlFloorY + 2,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.CONCRETE.pick(DyeColor.CYAN).defaultBlockState());
                    setParkBlock(
                            level,
                            ox,
                            fy,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                } else if (edgeDist == 1) {
                    // Steep upper transition wall (stairs facing inward).
                    final Direction wallDir =
                            bowlInwardDir(f, r, fMin, fMax, rMin, rMax, fwd, right);
                    setParkBlock(
                            level,
                            ox,
                            bowlFloorY + 1,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.SMOOTH_QUARTZ.defaultBlockState());
                    setParkBlock(
                            level,
                            ox,
                            bowlFloorY + 2,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.SMOOTH_QUARTZ_STAIRS
                                    .defaultBlockState()
                                    .setValue(StairBlock.FACING, wallDir.getOpposite())
                                    .setValue(StairBlock.HALF, Half.BOTTOM));
                } else if (edgeDist == 2) {
                    // Lower curved transition (stairs + slab toe).
                    final Direction wallDir =
                            bowlInwardDir(f, r, fMin, fMax, rMin, rMax, fwd, right);
                    setParkBlock(
                            level,
                            ox,
                            bowlFloorY + 1,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.SMOOTH_QUARTZ_STAIRS
                                    .defaultBlockState()
                                    .setValue(StairBlock.FACING, wallDir.getOpposite())
                                    .setValue(StairBlock.HALF, Half.BOTTOM));
                } else if (edgeDist == 3) {
                    setParkBlock(
                            level,
                            ox,
                            bowlFloorY + 1,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.SMOOTH_QUARTZ_SLAB
                                    .defaultBlockState()
                                    .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
    }

    private static Direction bowlInwardDir(
            final int f,
            final int r,
            final int fMin,
            final int fMax,
            final int rMin,
            final int rMax,
            final Direction fwd,
            final Direction right) {
        final int dfMin = f - fMin;
        final int dfMax = fMax - f;
        final int drMin = r - rMin;
        final int drMax = rMax - r;
        final int min = Math.min(Math.min(dfMin, dfMax), Math.min(drMin, drMax));
        if (min == dfMin) {
            return fwd;
        }
        if (min == dfMax) {
            return fwd.getOpposite();
        }
        if (min == drMin) {
            return right;
        }
        return right.getOpposite();
    }

    private static void buildCentralFunboxAndRails(
            final ServerLevel level,
            final int ox,
            final int fy,
            final int oz,
            final Direction fwd,
            final Direction right) {
        // Low-profile street funbox (f=14..24, r=-3..+3) so rear spine and quarter pipe stay clear.
        for (int r = -3; r <= 3; r++) {
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    14,
                    r,
                    Blocks.SMOOTH_STONE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    15,
                    r,
                    Blocks.POLISHED_ANDESITE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd)
                            .setValue(StairBlock.HALF, Half.BOTTOM));

            for (int f = 16; f <= 22; f++) {
                final Block topBlock =
                        Math.abs(r) == 3
                                ? Blocks.CONCRETE.pick(DyeColor.ORANGE)
                                : Blocks.SMOOTH_STONE;
                setParkBlock(level, ox, fy + 1, oz, fwd, right, f, r, topBlock.defaultBlockState());
            }

            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    23,
                    r,
                    Blocks.POLISHED_ANDESITE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd.getOpposite())
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    24,
                    r,
                    Blocks.SMOOTH_STONE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }

        // Grind rail along the right side of the funbox tabletop (r=+2, f=16..22).
        for (int f = 16; f <= 22; f++) {
            setParkBlock(level, ox, fy + 2, oz, fwd, right, f, 2, railAlong(fwd));
        }

        // Standalone flatbar street grind rail on the front-left runway (r=-4, f=6..11).
        for (int f = 6; f <= 11; f++) {
            setParkBlock(level, ox, fy + 1, oz, fwd, right, f, -4, railAlong(fwd));
        }

        // Sloped hubba ledge along the right edge of the funbox (r=+4).
        for (int f = 15; f <= 21; f++) {
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    f,
                    4,
                    Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            if (f >= 16 && f <= 20) {
                setParkBlock(
                        level,
                        ox,
                        fy + 2,
                        oz,
                        fwd,
                        right,
                        f,
                        4,
                        Blocks.POLISHED_DEEPSLATE_SLAB
                                .defaultBlockState()
                                .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
    }

    /**
     * Builds a classic U-shaped half-pipe or mini ramp whose opposing curved transitions face each
     * other along {@code fwd}, leaving the entire U-profile open toward the center of the park.
     */
    private static void buildOpenProfileHalfPipe(
            final ServerLevel level,
            final int ox,
            final int fy,
            final int oz,
            final Direction fwd,
            final Direction right,
            final int fMin,
            final int fMax,
            final int rMin,
            final int rMax,
            final int wallHeight,
            final Block deckBlock,
            final Block stairBlock,
            final Block slabBlock,
            final Block sideTrim) {
        final int deckDepth = 2;
        for (int f = fMin; f <= fMax; f++) {
            final int distFront = f - fMin;
            final int distBack = fMax - f;
            for (int r = rMin; r <= rMax; r++) {
                final boolean isSideFace = r == rMin || r == rMax;

                // Front opposing deck + curved transition facing +fwd.
                if (distFront < deckDepth) {
                    for (int dy = 1; dy <= wallHeight; dy++) {
                        final Block b = (dy == wallHeight) ? deckBlock : sideTrim;
                        setParkBlock(
                                level, ox, fy + dy, oz, fwd, right, f, r, b.defaultBlockState());
                    }
                    if (distFront == 0) {
                        setParkBlock(
                                level,
                                ox,
                                fy + wallHeight + 1,
                                oz,
                                fwd,
                                right,
                                f,
                                r,
                                Blocks.IRON_BARS.defaultBlockState());
                    }
                } else if (distFront < deckDepth + wallHeight) {
                    final int step = distFront - deckDepth;
                    final int height = wallHeight - step;
                    for (int dy = 1; dy < height; dy++) {
                        setParkBlock(
                                level,
                                ox,
                                fy + dy,
                                oz,
                                fwd,
                                right,
                                f,
                                r,
                                (isSideFace ? sideTrim : deckBlock).defaultBlockState());
                    }
                    setParkBlock(
                            level,
                            ox,
                            fy + height,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            stairBlock
                                    .defaultBlockState()
                                    .setValue(StairBlock.FACING, fwd.getOpposite())
                                    .setValue(StairBlock.HALF, Half.BOTTOM));
                } else if (distFront == deckDepth + wallHeight) {
                    setParkBlock(
                            level,
                            ox,
                            fy + 1,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            slabBlock
                                    .defaultBlockState()
                                    .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }

                // Back opposing deck + curved transition facing -fwd.
                if (distBack < deckDepth) {
                    for (int dy = 1; dy <= wallHeight; dy++) {
                        final Block b = (dy == wallHeight) ? deckBlock : sideTrim;
                        setParkBlock(
                                level, ox, fy + dy, oz, fwd, right, f, r, b.defaultBlockState());
                    }
                    if (distBack == 0) {
                        setParkBlock(
                                level,
                                ox,
                                fy + wallHeight + 1,
                                oz,
                                fwd,
                                right,
                                f,
                                r,
                                Blocks.IRON_BARS.defaultBlockState());
                    }
                } else if (distBack < deckDepth + wallHeight) {
                    final int step = distBack - deckDepth;
                    final int height = wallHeight - step;
                    for (int dy = 1; dy < height; dy++) {
                        setParkBlock(
                                level,
                                ox,
                                fy + dy,
                                oz,
                                fwd,
                                right,
                                f,
                                r,
                                (isSideFace ? sideTrim : deckBlock).defaultBlockState());
                    }
                    setParkBlock(
                            level,
                            ox,
                            fy + height,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            stairBlock
                                    .defaultBlockState()
                                    .setValue(StairBlock.FACING, fwd)
                                    .setValue(StairBlock.HALF, Half.BOTTOM));
                } else if (distBack == deckDepth + wallHeight) {
                    setParkBlock(
                            level,
                            ox,
                            fy + 1,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            slabBlock
                                    .defaultBlockState()
                                    .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
    }

    private static void buildBanksAndSpine(
            final ServerLevel level,
            final int ox,
            final int fy,
            final int oz,
            final Direction fwd,
            final Direction right) {
        // Angled concrete bank ramp along the left-back side (f=28..38, r=-22..-19) facing +right.
        for (int f = 28; f <= 38; f++) {
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    f,
                    -22,
                    Blocks.POLISHED_ANDESITE.defaultBlockState());
            setParkBlock(
                    level,
                    ox,
                    fy + 2,
                    oz,
                    fwd,
                    right,
                    f,
                    -22,
                    Blocks.CONCRETE.pick(DyeColor.ORANGE).defaultBlockState());
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    f,
                    -21,
                    Blocks.POLISHED_ANDESITE.defaultBlockState());
            setParkBlock(
                    level,
                    ox,
                    fy + 2,
                    oz,
                    fwd,
                    right,
                    f,
                    -21,
                    Blocks.POLISHED_ANDESITE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, right.getOpposite())
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    f,
                    -20,
                    Blocks.POLISHED_ANDESITE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, right.getOpposite())
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    f,
                    -19,
                    Blocks.POLISHED_ANDESITE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }

        // Front-right concrete bank ramp (f=2..5, r=12..21) rising toward the mini ramp deck.
        for (int r = 12; r <= 21; r++) {
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    2,
                    r,
                    Blocks.SMOOTH_STONE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    3,
                    r,
                    Blocks.POLISHED_ANDESITE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    4,
                    r,
                    Blocks.POLISHED_ANDESITE.defaultBlockState());
            setParkBlock(
                    level,
                    ox,
                    fy + 2,
                    oz,
                    fwd,
                    right,
                    4,
                    r,
                    Blocks.POLISHED_ANDESITE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    5,
                    r,
                    Blocks.POLISHED_ANDESITE.defaultBlockState());
            setParkBlock(
                    level,
                    ox,
                    fy + 2,
                    oz,
                    fwd,
                    right,
                    5,
                    r,
                    Blocks.SMOOTH_STONE.defaultBlockState());
        }

        // Double-sided concrete spine transfer ramp at f=31..38, r=-18..-8.
        for (int r = -18; r <= -8; r++) {
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    31,
                    r,
                    Blocks.STONE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    32,
                    r,
                    Blocks.STONE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    33,
                    r,
                    Blocks.SMOOTH_STONE.defaultBlockState());
            setParkBlock(
                    level,
                    ox,
                    fy + 2,
                    oz,
                    fwd,
                    right,
                    33,
                    r,
                    Blocks.STONE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            // Spine coping crest (f=34..35).
            for (int f = 34; f <= 35; f++) {
                setParkBlock(
                        level,
                        ox,
                        fy + 1,
                        oz,
                        fwd,
                        right,
                        f,
                        r,
                        Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                setParkBlock(
                        level,
                        ox,
                        fy + 2,
                        oz,
                        fwd,
                        right,
                        f,
                        r,
                        Blocks.CONCRETE.pick(DyeColor.CYAN).defaultBlockState());
            }
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    36,
                    r,
                    Blocks.SMOOTH_STONE.defaultBlockState());
            setParkBlock(
                    level,
                    ox,
                    fy + 2,
                    oz,
                    fwd,
                    right,
                    36,
                    r,
                    Blocks.STONE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd.getOpposite())
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    37,
                    r,
                    Blocks.STONE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, fwd.getOpposite())
                            .setValue(StairBlock.HALF, Half.BOTTOM));
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    38,
                    r,
                    Blocks.STONE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
    }

    private static void buildQuarterPipeBack(
            final ServerLevel level,
            final int ox,
            final int fy,
            final int oz,
            final Direction fwd,
            final Direction right,
            final int fStart,
            final int rMin,
            final int rMax) {
        for (int r = rMin; r <= rMax; r++) {
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    fStart,
                    r,
                    Blocks.POLISHED_DEEPSLATE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            for (int step = 1; step <= 4; step++) {
                final int f = fStart + step;
                for (int dy = 1; dy < step; dy++) {
                    setParkBlock(
                            level,
                            ox,
                            fy + dy,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                }
                setParkBlock(
                        level,
                        ox,
                        fy + step,
                        oz,
                        fwd,
                        right,
                        f,
                        r,
                        Blocks.POLISHED_DEEPSLATE_STAIRS
                                .defaultBlockState()
                                .setValue(StairBlock.FACING, fwd)
                                .setValue(StairBlock.HALF, Half.BOTTOM));
            }
            for (int f = fStart + 5; f <= PARK_FRONT_EXTENT; f++) {
                for (int dy = 1; dy <= 3; dy++) {
                    setParkBlock(
                            level,
                            ox,
                            fy + dy,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.STONE_BRICKS.defaultBlockState());
                }
                final Block deckBlock =
                        (f == fStart + 5)
                                ? Blocks.CONCRETE.pick(DyeColor.ORANGE)
                                : Blocks.SMOOTH_STONE;
                setParkBlock(
                        level, ox, fy + 4, oz, fwd, right, f, r, deckBlock.defaultBlockState());
            }
            setParkBlock(
                    level,
                    ox,
                    fy + 5,
                    oz,
                    fwd,
                    right,
                    PARK_FRONT_EXTENT,
                    r,
                    Blocks.IRON_BARS.defaultBlockState());
        }
    }

    private static void buildQuarterPipeLeft(
            final ServerLevel level,
            final int ox,
            final int fy,
            final int oz,
            final Direction fwd,
            final Direction right,
            final int fMin,
            final int fMax,
            final int rWall) {
        for (int f = fMin; f <= fMax; f++) {
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    f,
                    rWall + 4,
                    Blocks.POLISHED_DEEPSLATE_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            for (int step = 1; step <= 3; step++) {
                final int r = rWall + 4 - step;
                for (int dy = 1; dy < step; dy++) {
                    setParkBlock(
                            level,
                            ox,
                            fy + dy,
                            oz,
                            fwd,
                            right,
                            f,
                            r,
                            Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                }
                setParkBlock(
                        level,
                        ox,
                        fy + step,
                        oz,
                        fwd,
                        right,
                        f,
                        r,
                        Blocks.POLISHED_DEEPSLATE_STAIRS
                                .defaultBlockState()
                                .setValue(StairBlock.FACING, right.getOpposite())
                                .setValue(StairBlock.HALF, Half.BOTTOM));
            }
            for (int dy = 1; dy <= 2; dy++) {
                setParkBlock(
                        level,
                        ox,
                        fy + dy,
                        oz,
                        fwd,
                        right,
                        f,
                        rWall,
                        Blocks.STONE_BRICKS.defaultBlockState());
            }
            setParkBlock(
                    level,
                    ox,
                    fy + 3,
                    oz,
                    fwd,
                    right,
                    f,
                    rWall,
                    Blocks.CONCRETE.pick(DyeColor.CYAN).defaultBlockState());
            setParkBlock(
                    level,
                    ox,
                    fy + 4,
                    oz,
                    fwd,
                    right,
                    f,
                    rWall,
                    Blocks.IRON_BARS.defaultBlockState());
        }
    }

    private static void placeParkLampPost(
            final ServerLevel level,
            final int ox,
            final int baseY,
            final int oz,
            final Direction fwd,
            final Direction right,
            final int f,
            final int r) {
        setParkBlock(
                level,
                ox,
                baseY + 1,
                oz,
                fwd,
                right,
                f,
                r,
                Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
        setParkBlock(
                level, ox, baseY + 2, oz, fwd, right, f, r, Blocks.IRON_BARS.defaultBlockState());
        setParkBlock(
                level, ox, baseY + 3, oz, fwd, right, f, r, Blocks.IRON_BARS.defaultBlockState());
        setParkBlock(
                level, ox, baseY + 4, oz, fwd, right, f, r, Blocks.LANTERN.defaultBlockState());
    }

    /**
     * Builds a distinct sunlit sandstone and terracotta plaza arena in a Savanna/Desert biome for
     * Shot 5 (closer-proximity melee 1v1s on Roller Skates).
     */
    private static void buildSandstonePlazaArena(final ServerLevel level, final SceneSite arena) {
        final int ox = Mth.floor(arena.origin().x);
        final int fy = Mth.floor(arena.origin().y) - 1;
        final int oz = Mth.floor(arena.origin().z);
        final Direction fwd = directionFromCardinalYaw(arena.yaw());
        final Direction right = fwd.getClockWise();
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int f = -ARENA_BACK_EXTENT; f <= ARENA_FRONT_EXTENT; f++) {
            for (int r = -ARENA_HALF_WIDTH; r <= ARENA_HALF_WIDTH; r++) {
                final int bx = ox + fwd.getStepX() * f + right.getStepX() * r;
                final int bz = oz + fwd.getStepZ() * f + right.getStepZ() * r;
                final boolean border =
                        f == -ARENA_BACK_EXTENT
                                || f == ARENA_FRONT_EXTENT
                                || Math.abs(r) == ARENA_HALF_WIDTH;
                final int centerDist = Math.abs(f - 9) + Math.abs(r);
                final Block floorBlock;
                if (border) {
                    floorBlock = Blocks.CUT_SANDSTONE;
                } else if (centerDist == 12 || centerDist == 13) {
                    floorBlock = Blocks.TERRACOTTA;
                } else if (Math.abs(r) == 6 || f == 9) {
                    floorBlock = Blocks.CUT_SANDSTONE;
                } else if ((Math.abs(f) + Math.abs(r)) % 5 == 0) {
                    floorBlock = Blocks.SANDSTONE;
                } else {
                    floorBlock = Blocks.SMOOTH_SANDSTONE;
                }
                setCourtColumn(level, cursor, bx, fy, bz, floorBlock, ARENA_CLEAR_HEIGHT);
            }
        }

        // Low sandstone walls + open colonnade pillars around the perimeter.
        for (int r = -ARENA_HALF_WIDTH; r <= ARENA_HALF_WIDTH; r++) {
            if (Math.abs(r) > 5) {
                setParkBlock(
                        level,
                        ox,
                        fy + 1,
                        oz,
                        fwd,
                        right,
                        ARENA_FRONT_EXTENT,
                        r,
                        Blocks.SANDSTONE_WALL.defaultBlockState());
            }
        }
        for (int f = -ARENA_BACK_EXTENT + 2; f <= ARENA_FRONT_EXTENT; f++) {
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    f,
                    -ARENA_HALF_WIDTH,
                    Blocks.SANDSTONE_WALL.defaultBlockState());
            setParkBlock(
                    level,
                    ox,
                    fy + 1,
                    oz,
                    fwd,
                    right,
                    f,
                    ARENA_HALF_WIDTH,
                    Blocks.SANDSTONE_WALL.defaultBlockState());
        }

        final int[] pillarFs = {-4, 6, 16, 26, ARENA_FRONT_EXTENT};
        for (int f : pillarFs) {
            buildSandstonePillar(level, ox, fy, oz, fwd, right, f, -ARENA_HALF_WIDTH);
            buildSandstonePillar(level, ox, fy, oz, fwd, right, f, ARENA_HALF_WIDTH);
        }
        buildSandstonePillar(level, ox, fy, oz, fwd, right, ARENA_FRONT_EXTENT, -6);
        buildSandstonePillar(level, ox, fy, oz, fwd, right, ARENA_FRONT_EXTENT, 6);
    }

    private static void buildSandstonePillar(
            final ServerLevel level,
            final int ox,
            final int fy,
            final int oz,
            final Direction fwd,
            final Direction right,
            final int f,
            final int r) {
        setParkBlock(
                level,
                ox,
                fy + 1,
                oz,
                fwd,
                right,
                f,
                r,
                Blocks.CHISELED_SANDSTONE.defaultBlockState());
        setParkBlock(
                level, ox, fy + 2, oz, fwd, right, f, r, Blocks.CUT_SANDSTONE.defaultBlockState());
        setParkBlock(
                level, ox, fy + 3, oz, fwd, right, f, r, Blocks.TERRACOTTA.defaultBlockState());
        setParkBlock(
                level, ox, fy + 4, oz, fwd, right, f, r, Blocks.CUT_SANDSTONE.defaultBlockState());
        setParkBlock(level, ox, fy + 5, oz, fwd, right, f, r, Blocks.LANTERN.defaultBlockState());
    }

    private static void blendPerimeterGrass(
            final ServerLevel level,
            final BlockPos.MutableBlockPos cursor,
            final int x,
            final int floorY,
            final int z) {
        final int sy = surfaceY(level, x, z);
        if (sy > floorY + 2) {
            for (int y = sy + 6; y >= floorY + 2; y--) {
                level.setBlock(
                        cursor.set(x, y, z),
                        Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            level.setBlock(
                    cursor.set(x, floorY + 1, z),
                    Blocks.GRASS_BLOCK.defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        } else if (sy < floorY - 1) {
            for (int y = sy; y < floorY; y++) {
                level.setBlock(
                        cursor.set(x, y, z),
                        Blocks.DIRT.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            level.setBlock(
                    cursor.set(x, floorY, z),
                    Blocks.GRASS_BLOCK.defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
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
        for (int y = floorY - 1; y >= floorY - 6; y--) {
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

    private static void startBotActions(
            final TestDedicatedServerContext server, final List<SkaterPlan> skaters) {
        server.runOnServer(
                minecraftServer -> {
                    final ServerLevel level = minecraftServer.overworld();
                    for (SkaterPlan plan : skaters) {
                        final ServerPlayer bot = plan.bot().player();
                        if (plan.action() == EnumBotAction.DRAW_BOW
                                || plan.action() == EnumBotAction.COUCH_SPEAR) {
                            bot.startUsingItem(InteractionHand.MAIN_HAND);
                        } else if (plan.action() == EnumBotAction.RAISE_SHIELD) {
                            bot.startUsingItem(InteractionHand.OFF_HAND);
                        }
                        syncBotState(level, bot);
                    }
                });
    }

    private static void stopBotActions(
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
                                        nextPos.x - delta.x * 1.6D,
                                        nextPos.y + 0.12D,
                                        nextPos.z - delta.z * 1.6D,
                                        2,
                                        0.14D,
                                        0.04D,
                                        0.14D,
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
        final Vec3 start = origin.add(direction.scale(1.4D));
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
                direction.x, direction.y + 0.04D, direction.z, (float) RANGED_ARROW_SPEED, 0.0F);
        level.addFreshEntity(projectile);
    }

    /**
     * Standard hotbar for Shot 1: sword, axe, bow, pick, food, gapples, roller skates, blocks,
     * water.
     */
    private static void equipViewerCloseup(final ServerPlayer viewer, final ServerLevel level) {
        viewer.getInventory().clearContent();
        viewer.getInventory().setItem(SLOT_ZERO, new ItemStack(ModItems.blueIceSword()));
        viewer.getInventory().setItem(SLOT_ONE, new ItemStack(Items.DIAMOND_AXE));
        viewer.getInventory().setItem(SLOT_TWO, new ItemStack(Items.BOW));
        viewer.getInventory().setItem(SLOT_THREE, new ItemStack(Items.DIAMOND_PICKAXE));
        viewer.getInventory().setItem(SLOT_FOUR, new ItemStack(Items.COOKED_BEEF, STACK_STEAK));
        viewer.getInventory().setItem(SLOT_FIVE, new ItemStack(Items.GOLDEN_APPLE, STACK_GAPPLES));
        viewer.getInventory().setItem(SLOT_SIX, new ItemStack(ModItems.rollerSkates()));
        viewer.getInventory().setItem(SLOT_SEVEN, new ItemStack(Items.PACKED_ICE, STACK_BLOCKS));
        viewer.getInventory().setItem(SLOT_EIGHT, new ItemStack(Items.WATER_BUCKET));
        viewer.getInventory().setItem(SLOT_INV_ARROWS, new ItemStack(Items.ARROW, STACK_ARROWS));
        viewer.getInventory().setSelectedSlot(SLOT_ZERO);

        equipCloseupArmor(
                viewer::setItemSlot, Items.DIAMOND_CHESTPLATE, skateStack(level, EnumSkateKind.ICE, null, true));
        applyPlaythroughVitals(viewer, 20.0F, 0.0F, 20, 27, 0.62F);
    }

    private static void equipBotCloseup(final ServerPlayer bot, final ServerLevel level) {
        bot.getInventory().clearContent();
        equipCloseupArmor(
                bot::setItemSlot, Items.IRON_CHESTPLATE, skateStack(level, EnumSkateKind.ICE, DYE_CRIMSON, false));
        bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.packedIceSword()));
        applyPlaythroughVitals(bot, 20.0F, 0.0F, 20, 15, 0.30F);
    }

    static void equipCloseupArmor(
            final BiConsumer<EquipmentSlot, ItemStack> equip, final Item chest, final ItemStack skates) {
        equip.accept(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        equip.accept(EquipmentSlot.CHEST, new ItemStack(chest));
        equip.accept(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        equip.accept(EquipmentSlot.FEET, skates);
        equip.accept(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
    }

    /**
     * Standard hotbar for Shot 2 with Diamond Spear slotted in slot 2 so viewer skates with spear.
     */
    private static void equipViewerFrozenOcean(final ServerPlayer viewer, final ServerLevel level) {
        viewer.getInventory().clearContent();
        viewer.getInventory().setItem(SLOT_ZERO, new ItemStack(ModItems.blueIceSword()));
        viewer.getInventory().setItem(SLOT_ONE, new ItemStack(Items.DIAMOND_SPEAR));
        viewer.getInventory().setItem(SLOT_TWO, new ItemStack(Items.BOW));
        viewer.getInventory().setItem(SLOT_THREE, new ItemStack(Items.DIAMOND_PICKAXE));
        viewer.getInventory().setItem(SLOT_FOUR, new ItemStack(Items.COOKED_BEEF, STACK_STEAK));
        viewer.getInventory().setItem(SLOT_FIVE, new ItemStack(Items.GOLDEN_APPLE, STACK_GAPPLES));
        viewer.getInventory().setItem(SLOT_SIX, new ItemStack(Items.LAVA_BUCKET));
        viewer.getInventory().setItem(SLOT_SEVEN, new ItemStack(Items.PACKED_ICE, STACK_BLOCKS));
        viewer.getInventory().setItem(SLOT_EIGHT, new ItemStack(Items.WATER_BUCKET));
        viewer.getInventory().setItem(SLOT_INV_ARROWS, new ItemStack(Items.ARROW, STACK_ARROWS));
        viewer.getInventory().setSelectedSlot(SLOT_ONE);

        viewer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        viewer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        viewer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        viewer.setItemSlot(EquipmentSlot.FEET, skateStack(level, EnumSkateKind.ICE, null, true));
        viewer.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        applyPlaythroughVitals(viewer, 18.0F, 0.0F, 18, 14, 0.35F);
    }

    /** Casual non-combat hotbar and zero combat armor for Shot 3 skate park. */
    private static void equipViewerSkateParkCasual(
            final ServerPlayer viewer, final ServerLevel level) {
        viewer.getInventory().clearContent();
        viewer.getInventory().setItem(SLOT_FOUR, new ItemStack(Items.BREAD, STACK_BREAD));
        viewer.getInventory().setItem(SLOT_FIVE, new ItemStack(ModItems.iceSkates()));
        viewer.getInventory().setItem(SLOT_SIX, new ItemStack(Items.TORCH, STACK_TORCHES));
        viewer.getInventory().setItem(SLOT_SEVEN, new ItemStack(Items.SMOOTH_STONE, STACK_BLOCKS));
        viewer.getInventory().setItem(SLOT_EIGHT, new ItemStack(Items.WATER_BUCKET));
        viewer.getInventory().setSelectedSlot(SLOT_ZERO);

        viewer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        viewer.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        viewer.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        viewer.setItemSlot(
                EquipmentSlot.FEET, skateStack(level, EnumSkateKind.ROLLER, DYE_EMERALD, false));
        viewer.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        applyPlaythroughVitals(viewer, 20.0F, 0.0F, 19, 8, 0.78F);
    }

    /** Standard hotbar for Shot 4 ranged ice combat (bow selected, golden hearts active). */
    private static void equipViewerIceRanged(final ServerPlayer viewer, final ServerLevel level) {
        viewer.getInventory().clearContent();
        viewer.getInventory().setItem(SLOT_ZERO, new ItemStack(ModItems.blueIceSword()));
        viewer.getInventory().setItem(SLOT_ONE, new ItemStack(Items.DIAMOND_AXE));
        viewer.getInventory().setItem(SLOT_TWO, new ItemStack(Items.BOW));
        viewer.getInventory().setItem(SLOT_THREE, new ItemStack(Items.ENDER_PEARL, STACK_PEARLS));
        viewer.getInventory()
                .setItem(SLOT_FOUR, new ItemStack(Items.COOKED_PORKCHOP, STACK_PORKCHOP));
        viewer.getInventory().setItem(SLOT_FIVE, new ItemStack(Items.GOLDEN_APPLE, STACK_GAPPLES));
        viewer.getInventory().setItem(SLOT_SIX, new ItemStack(Items.LAVA_BUCKET));
        viewer.getInventory().setItem(SLOT_SEVEN, new ItemStack(Items.COBBLESTONE, STACK_BLOCKS));
        viewer.getInventory().setItem(SLOT_EIGHT, new ItemStack(Items.WATER_BUCKET));
        viewer.getInventory().setItem(SLOT_INV_ARROWS, new ItemStack(Items.ARROW, STACK_ARROWS));
        viewer.getInventory().setSelectedSlot(SLOT_TWO);

        viewer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        viewer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        viewer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        viewer.setItemSlot(EquipmentSlot.FEET, skateStack(level, EnumSkateKind.ICE, null, false));
        viewer.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        applyPlaythroughVitals(viewer, 14.0F, 4.0F, 17, 31, 0.48F);
    }

    /** Standard hotbar for Shot 5 roller-skating melee 1v1s (sword + shield). */
    private static void equipViewerRollerMelee(final ServerPlayer viewer, final ServerLevel level) {
        viewer.getInventory().clearContent();
        viewer.getInventory().setItem(SLOT_ZERO, new ItemStack(ModItems.blueIceSword()));
        viewer.getInventory().setItem(SLOT_ONE, new ItemStack(Items.DIAMOND_AXE));
        viewer.getInventory().setItem(SLOT_TWO, new ItemStack(Items.BOW));
        viewer.getInventory().setItem(SLOT_THREE, new ItemStack(Items.DIAMOND_PICKAXE));
        viewer.getInventory().setItem(SLOT_FOUR, new ItemStack(Items.COOKED_BEEF, STACK_STEAK));
        viewer.getInventory().setItem(SLOT_FIVE, new ItemStack(Items.GOLDEN_APPLE, STACK_GAPPLES));
        viewer.getInventory().setItem(SLOT_SIX, new ItemStack(Items.LAVA_BUCKET));
        viewer.getInventory().setItem(SLOT_SEVEN, new ItemStack(Items.OAK_PLANKS, STACK_BLOCKS));
        viewer.getInventory().setItem(SLOT_EIGHT, new ItemStack(Items.WATER_BUCKET));
        viewer.getInventory().setItem(SLOT_INV_ARROWS, new ItemStack(Items.ARROW, STACK_ARROWS));
        viewer.getInventory().setSelectedSlot(SLOT_ZERO);

        viewer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        viewer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        viewer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        viewer.setItemSlot(
                EquipmentSlot.FEET, skateStack(level, EnumSkateKind.ROLLER, null, false));
        viewer.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        applyPlaythroughVitals(viewer, 15.0F, 2.0F, 16, 19, 0.85F);
    }

    private static void equipBotSkater(
            final ServerPlayer bot, final ServerLevel level, final SkaterPlan plan) {
        bot.getInventory().clearContent();
        switch (plan.armor()) {
            case CASUAL_NONE -> {
                bot.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                bot.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                bot.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            }
            case FULL_IRON -> {
                bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                bot.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            }
            case MIXED_DIAMOND_CHEST -> {
                bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                bot.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            }
            case MIXED_IRON_DIAMOND -> {
                bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                bot.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            }
            case FULL_DIAMOND -> {
                bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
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
            case DIAMOND_SPEAR_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SPEAR));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case DIAMOND_SPEAR_NO_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SPEAR));
                bot.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case IRON_SPEAR_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SPEAR));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case IRON_SPEAR_NO_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SPEAR));
                bot.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case BOW_SHIELD -> {
                bot.getInventory()
                        .setItem(SLOT_INV_ARROWS, new ItemStack(Items.ARROW, STACK_ARROWS));
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case BOW_NO_SHIELD -> {
                bot.getInventory()
                        .setItem(SLOT_INV_ARROWS, new ItemStack(Items.ARROW, STACK_ARROWS));
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                bot.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case AXE_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case AXE_NO_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
                bot.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case DIAMOND_SWORD_NO_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
                bot.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case PACKED_ICE_SWORD_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.packedIceSword()));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case PACKED_ICE_SWORD_NO_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.packedIceSword()));
                bot.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case BLUE_ICE_SWORD_SHIELD -> {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.blueIceSword()));
                bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
        }
        applyPlaythroughVitals(bot, 20.0F, 0.0F, 20, 12, 0.40F);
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

    private static void applyPlaythroughVitals(
            final ServerPlayer player,
            final float health,
            final float absorption,
            final int foodLevel,
            final int xpLevel,
            final float xpProgress) {
        player.removeAllEffects();
        player.setArrowCount(0);
        player.setStingerCount(0);
        player.setHealth(health);
        // LivingEntity.setAbsorptionAmount clamps to Attributes.MAX_ABSORPTION
        // (LivingEntity.java:3400).
        player.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(absorption);
        player.setAbsorptionAmount(absorption);
        player.getFoodData().setFoodLevel(foodLevel);
        player.setExperienceLevels(xpLevel);
        player.setExperiencePoints(Mth.floor(xpProgress * player.getXpNeededForNextLevel()));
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
        teleportPlayer(bot, anchor.add(0.0D, PARK_BOT_OFFSET_Y, PARK_BOT_OFFSET_Z), 0.0F, 0.0F);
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
            final ClientGameTestContext context, final Path outputDir, final EnumGalleryShot shot) {
        context.runOnClient(
                client -> {
                    require(client.level.getOverworldClockTime() == shot.ticks,
                            shot.filename + ": client clock does not match the shot");
                    final float light = client.level.environmentAttributes()
                            .getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, client.player.position());
                    require(light == EnvironmentAttributes.SKY_LIGHT_FACTOR.defaultValue(),
                            shot.filename + ": dim skylight at tick " + shot.ticks);
                    if (shot == EnumGalleryShot.CLOSEUP) {
                        for (final AbstractClientPlayer skater : client.level.players()) {
                            require(!skater.isHolding(Items.SHIELD),
                                    shot.filename + ": shield on " + skater.getScoreboardName());
                        }
                    }
                });
        context.takeScreenshot(
                TestScreenshotOptions.of(shot.filename)
                        .disableCounterPrefix()
                        .withSize(SCREENSHOT_WIDTH, SCREENSHOT_HEIGHT)
                        .withDestinationDir(outputDir));
    }

    private static boolean isFrozenOcean(final Holder<Biome> biome) {
        return biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN);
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

    private static float pitchTowards(final Vec3 from, final Vec3 to) {
        final Vec3 delta = to.subtract(from);
        final double horizontal = Math.hypot(delta.x, delta.z);
        return (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
    }

    private static float wrapDegrees(final float yaw) {
        return Mth.wrapDegrees(yaw);
    }

    private static int allModelPartsMask() {
        int mask = 0;
        for (PlayerModelPart part : PlayerModelPart.values()) {
            mask |= part.getMask();
        }
        return mask;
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
        COUCH_SPEAR,
        RAISE_SHIELD,
        SWING_MELEE
    }

    private enum EnumArmorKit {
        CASUAL_NONE,
        FULL_IRON,
        MIXED_DIAMOND_CHEST,
        MIXED_IRON_DIAMOND,
        FULL_DIAMOND
    }

    private enum EnumWeaponKit {
        EMPTY_CASUAL,
        DIAMOND_SPEAR_SHIELD,
        DIAMOND_SPEAR_NO_SHIELD,
        IRON_SPEAR_SHIELD,
        IRON_SPEAR_NO_SHIELD,
        BOW_SHIELD,
        BOW_NO_SHIELD,
        AXE_SHIELD,
        AXE_NO_SHIELD,
        DIAMOND_SWORD_NO_SHIELD,
        PACKED_ICE_SWORD_SHIELD,
        PACKED_ICE_SWORD_NO_SHIELD,
        BLUE_ICE_SWORD_SHIELD
    }

    private enum EnumArrowStyle {
        CRIT,
        SPECTRAL
    }

    private record RosterPlayer(
            String name, UUID uuid, String texturesValue, String texturesSignature) {}

    private record GalleryRoster(RosterPlayer viewer, List<RosterPlayer> bots) {}

    private record ScoredPos(int x, int z, int score) {}

    private record SceneSite(Vec3 origin, float yaw) {}

    private record ScoredSite(
            SceneSite site,
            int score,
            int skaterZoneObstructions,
            int nearObstructions,
            int midObstructions) {}

    private record GallerySites(
            SceneSite oceanCloseup,
            SceneSite oceanSkating,
            SceneSite oceanCombat,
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
     * A real tracked {@link ServerPlayer} backed by an in-memory Netty channel carrying a verified
     * Mojang GameProfile and full outer skin layers enabled.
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
                final MinecraftServer server,
                final ServerLevel level,
                final RosterPlayer rosterPlayer) {
            final GameProfile profile = buildProfile(rosterPlayer, rosterPlayer.uuid());
            final ClientInformation clientInfo =
                    new ClientInformation(
                            "en_us",
                            2,
                            ChatVisiblity.FULL,
                            true,
                            allModelPartsMask(),
                            Player.DEFAULT_MAIN_HAND,
                            false,
                            true,
                            ParticleStatus.ALL);
            final ServerPlayer player = new ServerPlayer(server, level, profile, clientInfo);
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
            boolean placed = false;
            try {
                server.getPlayerList()
                        .placeNewPlayer(
                                connection,
                                player,
                                CommonListenerCookie.createInitial(profile, false));
                placed = true;
                player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
                player.setGameMode(GameType.SURVIVAL);
                return new GalleryBot(server, player, channel);
            } catch (RuntimeException failure) {
                if (placed) {
                    try {
                        server.getPlayerList().remove(player);
                    } catch (RuntimeException cleanup) {
                        failure.addSuppressed(cleanup);
                    }
                }
                try {
                    channel.close();
                } catch (RuntimeException cleanup) {
                    failure.addSuppressed(cleanup);
                }
                throw failure;
            }
        }

        private ServerPlayer player() {
            return this.player;
        }

        @Override
        public void close() {
            RuntimeException primary = null;
            try {
                this.player.stopUsingItem();
                this.server.getPlayerList().remove(this.player);
            } catch (RuntimeException failure) {
                primary = failure;
            } finally {
                try {
                    this.channel.close();
                } catch (RuntimeException cleanup) {
                    if (primary == null) {
                        primary = cleanup;
                    } else {
                        primary.addSuppressed(cleanup);
                    }
                }
            }
            if (primary != null) {
                throw primary;
            }
        }
    }
}
