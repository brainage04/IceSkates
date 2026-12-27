package io.github.brainage04.ice_skates;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.ice_skates.stats.ModStats;
import io.github.brainage04.ice_skates.util.PlayerUtils;
import io.github.brainage04.minecraftmodconventions.ClientGameTestAdvancements;
import io.github.brainage04.minecraftmodconventions.ClientGameTestCrafting;
import io.github.brainage04.minecraftmodconventions.ClientGameTestMouse;
import io.github.brainage04.minecraftmodconventions.ClientGameTestPlayerActions;
import io.github.brainage04.minecraftmodconventions.ClientGameTestRecorder;
import io.github.brainage04.minecraftmodconventions.ClientGameTestServers;
import io.github.brainage04.minecraftmodconventions.ClientGameTestStages;
import io.github.brainage04.minecraftmodconventions.ClientGameTestWaits;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.SharedConstants;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The film of Ice Skates' showcase. The same run is filmed in leather boots and then in skates, on
 * ice, on blue ice and on a road. Then the player crafts, dyes, washes, enchants and trims skates,
 * hits a wither skeleton with an iron sword and with each ice sword, and fights on skates with a
 * sword, a bow and a spear. Every advancement of the mod is earned on the way, and a line over the
 * hotbar shows the speed or the damage that a caption states.
 *
 * <p>Everything stands on five strips of one platform, built before the client joins. Server-side
 * calls only build it, put the player and its items in position before a stage's caption, and
 * assert what the camera cannot prove.
 */
@SuppressWarnings("UnstableApiUsage") // Fabric marks its client GameTest API experimental
public final class IceSkatesShowcase {
    private static final Logger LOGGER = LoggerFactory.getLogger("IceSkatesShowcase");

    private static final int FLOOR_Y = 100;
    private static final int STAND_Y = FLOOR_Y + 1;

    private static final int LOADED_DISTANCE = 32;

    /**
     * How far the client draws them. The next scene's view is then already loaded when the player
     * gets there: a run ends up to eleven chunks from the next start.
     */
    private static final int RENDER_DISTANCE = 19;

    private static final float NORTH = 180.0F;
    private static final float RUN_PITCH = 18.0F;

    /** Every strip is a runway to the north, with room for a workshop behind its start. */
    private static final int STRIP_NEAR_Z = 56;

    private static final int STRIP_HALF_WIDTH = 8;
    private static final int LANE_HALF_WIDTH = 3;
    private static final int LANE_NEAR_Z = 4;
    private static final int STRIPE_LENGTH = 4;

    private static final int FIGHT_X = -24;
    private static final int ICE_X = 0;
    private static final int BLUE_ICE_X = 24;
    private static final int JUMP_X = 48;
    private static final int ROAD_X = 72;

    /** What the skates of each lane are trimmed with. */
    private static final Map<Integer, ResourceKey<TrimMaterial>> RUN_TRIMS =
            Map.of(
                    ICE_X, TrimMaterials.REDSTONE,
                    BLUE_ICE_X, TrimMaterials.GOLD,
                    JUMP_X, TrimMaterials.AMETHYST,
                    ROAD_X, TrimMaterials.DIAMOND);

    private static final int FIGHT_FAR_Z = -24;
    private static final int ICE_FAR_Z = -160;
    private static final int PACKED_ICE_FROM_Z = -48;
    private static final int BLUE_ICE_FAR_Z = -256;
    private static final int JUMP_FAR_Z = -120;
    private static final int ROAD_FAR_Z = -72;

    /** The gap the skater jumps, and where the ice behind it ends. */
    private static final int GAP_NEAR_Z = -57;

    private static final int GAP_LENGTH = 8;
    private static final int GAP_FAR_Z = GAP_NEAR_Z - GAP_LENGTH;
    private static final int JUMP_ICE_END_Z = -90;
    private static final double TAKE_OFF_Z = GAP_NEAR_Z + 7.0D;

    private static final List<Block> ROAD =
            List.of(
                    Blocks.GRASS_BLOCK,
                    Blocks.STONE_BRICKS,
                    Blocks.OAK_PLANKS,
                    Blocks.SMOOTH_SANDSTONE);

    private static final int ROAD_PIECE_LENGTH = 6;

    private static final double RUN_Z = 0.5D;
    private static final int ICE_RUN_TICKS = 25;
    private static final int BLUE_ICE_RUN_TICKS = 2;
    private static final int BOOTS_RUN_TICKS = 10;
    private static final int ROAD_RUN_TICKS = 20;
    private static final String JUMP = "jump";
    private static final String RESISTANCE = "road.resistance";
    private static final int STOPPED_TICKS = 4;
    private static final int BOARDING_TICKS = 10;
    private static final double STOPPED_SPEED = 0.001D;
    private static final double BOAT_SPEED_TOLERANCE = 0.05D;

    /** Every run is at its full speed before its stage starts. */
    private static final int ROAD_RUN_UP_TICKS = 20;

    private static final int BOOTS_ON_ICE_RUN_UP_TICKS = 60;

    private static final int SKATE_RUN_UP_TICKS = 2;
    private static final int RUN_TIMEOUT_TICKS = 200;

    private static final String ICE_SPEED = "40.0";
    private static final String BLUE_ICE_SPEED = "72.7";
    private static final String ROLLER_SPEED = "10.7";
    private static final String OFF_ICE_SPEED = "2.0";

    /** Three quarters of the way to the next lost half drumstick, as after a short walk. */
    private static final float WALKED_EXHAUSTION = 3.0F;

    private static final int FULL_FOOD = 20;

    /** Where a workshop's block stands beside its strip's centre, and the player in front of it. */
    private static final int WORKSHOP_Z = 45;

    private static final int WORKSHOP_SIDE = 2;
    private static final double WORKSHOP_STAND_Z = WORKSHOP_Z + 1.3D;
    private static final int SHELF_RING = 2;

    /** Out of the reach in which a player picks up items. */
    private static final double IRON_DISTANCE = 2.5D;

    private static final double IRON_WALK_REACH = 0.3D;

    /** Longer than the walk and the few ticks the player takes to stop. */
    private static final int IRON_LOOK_TICKS = 24;

    private static final float AIMED_DEGREES = 0.01F;

    private static final int PRODUCT_SLOT = 0;
    private static final int ENCHANTMENT_OPTION = 2;
    private static final int ENCHANTMENT_OPTION_X = 114;
    private static final int ENCHANTMENT_OPTION_Y = 23;
    private static final int ENCHANTMENT_OPTION_HEIGHT = 19;
    private static final int ENCHANTING_LEVELS = 30;
    private static final int ENCHANTING_LAPIS = 3;
    private static final int SMITHING_RESULT_SLOT = 3;
    private static final int SCREEN_WIDTH = 176;
    private static final int SCREEN_HEIGHT = 166;
    private static final int SLOT_CENTRE = 8;

    /** This look down keeps the crosshair on a skeleton from its first step into reach. */
    private static final float FIGHT_PITCH = 20.0F;

    private static final double FIGHT_Z = 8.5D;
    private static final double SKELETON_DISTANCE = 2.6D;
    private static final int SWORD_HITS = 2;

    /** Enough for every hit to show its whole damage. */
    private static final float SKELETON_HEALTH = 60.0F;

    private static final double SWORD_TARGET_DISTANCE = 11.0D;
    private static final double BOW_TARGET_DISTANCE = 118.0D;
    private static final double SPEAR_TARGET_DISTANCE = 98.0D;
    private static final float SPEAR_TARGET_HEALTH = 100.0F;
    private static final int SPEAR_DAMAGE = 40;
    private static final int BOW_DRAW_TICKS = 21;
    private static final double BOW_SHOT_DISTANCE = 30.0D;
    private static final int POWER_LEVEL = 5;
    private static final int SHARPNESS_LEVEL = 5;
    private static final int FIGHT_TIMEOUT_TICKS = 200;

    private static final int WIDE_TURN_TICKS = 26;
    private static final int LOOK_TICKS = 8;
    private static final int MENU_OPEN_TICKS = 2;
    private static final int SHOWN_TICKS = 10;
    private static final int RESULT_TICKS = 2;
    private static final int HOLD_AFTER_END_TICKS = 6;
    private static final int LOADED_IDLE_TICKS = 15;
    private static final float LOOK_AROUND_PITCH = 10.0F;
    private static final int SPAWN_AREA_RADIUS = 128;
    private static final int MOVED_IDLE_TICKS = 2;
    private static final int LOAD_TIMEOUT_TICKS = 2400;
    private static final int ACTION_TIMEOUT_TICKS = 100;

    private static final AABB PLATFORM =
            new AABB(
                    FIGHT_X - STRIP_HALF_WIDTH,
                    FLOOR_Y - 60,
                    BLUE_ICE_FAR_Z,
                    ROAD_X + STRIP_HALF_WIDTH,
                    FLOOR_Y + 20,
                    STRIP_NEAR_Z);

    private IceSkatesShowcase() {}

    public static Properties serverProperties() {
        final Properties serverProperties = ClientGameTestServers.flatServerProperties();
        serverProperties.setProperty("view-distance", Integer.toString(LOADED_DISTANCE));
        // Without a graphics card one frame of this view can take longer than the watchdog waits.
        serverProperties.setProperty("max-tick-time", "-1");
        return serverProperties;
    }

    /** Builds everything the film shows, before the client joins. */
    public static void buildStage(final MinecraftServer server) {
        final ServerLevel level = server.overworld();
        removeGround(level);
        strip(level, FIGHT_X, FIGHT_FAR_Z);
        strip(level, ICE_X, ICE_FAR_Z);
        strip(level, BLUE_ICE_X, BLUE_ICE_FAR_Z);
        strip(level, JUMP_X, JUMP_FAR_Z);
        strip(level, ROAD_X, ROAD_FAR_Z);
        lane(level, ICE_X, LANE_NEAR_Z, PACKED_ICE_FROM_Z + 1, Blocks.ICE);
        lane(level, ICE_X, PACKED_ICE_FROM_Z, ICE_FAR_Z, Blocks.PACKED_ICE);
        lane(level, BLUE_ICE_X, LANE_NEAR_Z, BLUE_ICE_FAR_Z, Blocks.BLUE_ICE);
        lane(level, JUMP_X, LANE_NEAR_Z, JUMP_ICE_END_Z, Blocks.ICE);
        fill(level, JUMP_X, STRIP_HALF_WIDTH, GAP_NEAR_Z, GAP_FAR_Z + 1, Blocks.AIR);
        int piece = 0;
        for (int z = LANE_NEAR_Z; z >= ROAD_FAR_Z; z -= ROAD_PIECE_LENGTH) {
            lane(
                    level,
                    ROAD_X,
                    z,
                    Math.max(z - ROAD_PIECE_LENGTH + 1, ROAD_FAR_Z),
                    ROAD.get(piece++ % ROAD.size()));
        }

        level.setBlockAndUpdate(workshop(ICE_X), Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(workshop(BLUE_ICE_X), Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(cauldron(), fullCauldron());
        level.setBlockAndUpdate(enchantingTable(), Blocks.ENCHANTING_TABLE.defaultBlockState());
        for (int x = -SHELF_RING; x <= SHELF_RING; x++) {
            for (int z = -SHELF_RING; z < SHELF_RING; z++) {
                if (Math.abs(x) == SHELF_RING || z == -SHELF_RING) {
                    final BlockPos shelf = enchantingTable().offset(x, 0, z);
                    level.setBlockAndUpdate(shelf, Blocks.BOOKSHELF.defaultBlockState());
                    level.setBlockAndUpdate(shelf.above(), Blocks.BOOKSHELF.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(workshop(ROAD_X), Blocks.SMITHING_TABLE.defaultBlockState());

        // film-setting: the whole film is at one time of day
        command(server, "gamerule advance_time false");
        // film-setting: the whole film has one weather
        command(server, "gamerule advance_weather false");
        command(server, "gamerule spawn_mobs false");
        // Peaceful would keep the hunger bar full and take the skeletons away.
        command(server, "difficulty easy");
        // film-setting: the whole film has one weather
        command(server, "weather clear");
        // film-setting: the whole film is at one time of day
        command(server, "time set noon");
    }

    /** Puts trimmed skates on the player and in its hand, for the checks before the film. */
    public static void wearTrimmedSkates(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer player = player(minecraftServer);
                    final ItemStack stack =
                            trimmed(player, ModItems.iceSkates(), TrimMaterials.COPPER);
                    player.getInventory().clearContent();
                    player.getInventory().setItem(PRODUCT_SLOT, stack.copy());
                    player.getInventory().setSelectedSlot(PRODUCT_SLOT);
                    player.setItemSlot(EquipmentSlot.FEET, stack);
                });
        context.waitFor(
                client ->
                        client.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.iceSkates())
                                && client.player.getMainHandItem().is(ModItems.iceSkates()),
                LOAD_TIMEOUT_TICKS);
    }

    public static void film(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        ClientTickEvents.END_CLIENT_TICK.register(Speedometer::onClientTick);
        ClientGameTestStages.allowSettingForTake(
                context,
                "renderDistance",
                "Keep the whole view of every scene loaded from the first one on");
        ClientGameTestStages.allowSettingForTake(
                context, "cameraType", "Show the skates on the player's feet");
        context.runOnClient(
                client -> {
                    client.options.renderDistance().set(LOADED_DISTANCE);
                    // The server only sends chunks out to the render distance the client last told
                    // it.
                    client.options.broadcastOptions();
                });
        // Each of the mod's own is taken back before the scene that earns it.
        server.runOnServer(
                minecraftServer -> {
                    command(minecraftServer, "advancement grant @a everything");
                    prepareRun(minecraftServer, ICE_X, Items.LEATHER_BOOTS);
                });
        ClientGameTestWaits.waitForRegionLoaded(
                context,
                SectionPos.blockToSectionCoord(FIGHT_X - STRIP_HALF_WIDTH),
                SectionPos.blockToSectionCoord(BLUE_ICE_FAR_Z),
                SectionPos.blockToSectionCoord(ROAD_X + STRIP_HALF_WIDTH),
                SectionPos.blockToSectionCoord(STRIP_NEAR_Z),
                LOAD_TIMEOUT_TICKS);
        ClientGameTestWaits.waitForWholeView(context, LOADED_IDLE_TICKS, LOAD_TIMEOUT_TICKS);
        // Not broadcast, so the server keeps sending the larger area.
        context.runOnClient(client -> client.options.renderDistance().set(RENDER_DISTANCE));
        buildWholeView(context);

        run(
                context,
                server,
                ICE_X,
                Items.LEATHER_BOOTS,
                BOOTS_RUN_TICKS,
                "ice.off",
                "Leather boots on ice",
                "Vanilla behavior (sprinting)",
                "5.4");
        run(
                context,
                server,
                ICE_X,
                ModItems.iceSkates(),
                ICE_RUN_TICKS,
                "ice.on",
                "Ice Skates on ice and packed ice",
                "The same top speed on both",
                ICE_SPEED);
        showDistance(context);
        run(
                context,
                server,
                BLUE_ICE_X,
                Items.LEATHER_BOOTS,
                BOOTS_RUN_TICKS,
                "blue_ice.off",
                "Leather boots on blue ice",
                "Vanilla behavior (sprinting)",
                "5.7");
        run(
                context,
                server,
                BLUE_ICE_X,
                ModItems.iceSkates(),
                BLUE_ICE_RUN_TICKS,
                "blue_ice.on",
                "Ice Skates on blue ice",
                "Their highest top speed",
                BLUE_ICE_SPEED);
        jumpAndStop(context, server);
        run(
                context,
                server,
                ROAD_X,
                Items.LEATHER_BOOTS,
                ROAD_RUN_TICKS,
                "road.off",
                "Leather boots on a road",
                "Vanilla behavior (sprinting costs hunger)",
                "5.6");
        checkFood(server, FULL_FOOD - 1);
        run(
                context,
                server,
                ROAD_X,
                ModItems.rollerSkates(),
                ROAD_RUN_TICKS,
                "road.on",
                "Roller Skates on a road",
                "The same speed on every block, and no hunger",
                ROLLER_SPEED);
        checkFood(server, FULL_FOOD);
        skateWithExtraResistance(context, server);

        openIglooChest(context, server);
        craftIceSkates(context, server);
        craftRollerSkates(context, server);
        dyeAndWash(context, server);
        enchant(context, server);
        trim(context, server);
        craftSword(context, server);

        hitSkeleton(
                context,
                server,
                Items.IRON_SWORD,
                "sword.iron",
                "Iron Sword",
                "Vanilla behavior",
                List.of(6, 6));
        hitSkeleton(
                context,
                server,
                ModItems.iceSword(),
                "sword.ice",
                "Ice Sword",
                "More damage than iron, but it soon breaks",
                List.of(10, 10));
        hitSkeleton(
                context,
                server,
                ModItems.packedIceSword(),
                "sword.packed_ice",
                "Packed Ice Sword",
                "More damage, and it lasts longer",
                List.of(12, 12));
        hitSkeleton(
                context,
                server,
                ModItems.blueIceSword(),
                "sword.blue_ice",
                "Blue Ice Sword",
                "Most damage, and the longest-lasting ice sword",
                List.of(14, 21));
        fightWithSword(context, server);
        fightWithBow(context, server);
        fightWithSpear(context, server);

        final Vec3 stand = runStart(ROAD_X);
        server.runOnServer(minecraftServer -> teleport(player(minecraftServer), stand, RUN_PITCH));
        arrive(context, stand, CameraType.FIRST_PERSON, RUN_PITCH);
        startStage(context, "advancements", "Ice Skates advancements", "From iron to spear combat");
        ClientGameTestStages.allowNewStart(context, "Stop on the road before opening advancements");
        ClientGameTestAdvancements.show(context, IceSkatesCommon.MOD_ID);
        endStage(context, "advancements");
    }

    /** Leaves only air around the platform, so that no part of the view loads during a scene. */
    private static void removeGround(final ServerLevel level) {
        final FlatLevelGeneratorSettings settings =
                ((FlatLevelSource) level.getChunkSource().getGenerator()).settings();
        final int height = settings.getLayers().size();
        settings.getLayers().clear();
        // The chunks around the spawn point exist already.
        for (final BlockPos pos :
                BlockPos.betweenClosed(
                        -SPAWN_AREA_RADIUS,
                        level.getMinY(),
                        -SPAWN_AREA_RADIUS,
                        SPAWN_AREA_RADIUS,
                        level.getMinY() + height - 1,
                        SPAWN_AREA_RADIUS)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Only what the camera sees is built, so it looks all around before the first scene. */
    private static void buildWholeView(final ClientGameTestContext context) {
        for (final Direction side : Direction.Plane.HORIZONTAL) {
            context.runOnClient(
                    client -> {
                        client.player.setYRot(side.toYRot());
                        client.player.setXRot(LOOK_AROUND_PITCH);
                    });
            context.waitTick();
            ClientGameTestWaits.waitForRenderSettled(
                    context, LOADED_IDLE_TICKS, LOAD_TIMEOUT_TICKS);
        }
    }

    private static void run(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int laneX,
            final Item boots,
            final int ticks,
            final String id,
            final String title,
            final String subtitle,
            final String expectedSpeed) {
        final Speedometer speedometer =
                startRun(context, server, laneX, boots, id, title, subtitle);
        try {
            speedometer.run(ticks);
            endStage(context, id);
            speedometer.checkEveryReading(expectedSpeed);
        } finally {
            speedometer.close();
            releaseSprint(context.getInput());
        }
    }

    /** One run on ice skates: over a gap at full speed, and onto the floor, which stops them. */
    private static void jumpAndStop(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = JUMP;
        final Speedometer speedometer =
                startRun(
                        context,
                        server,
                        JUMP_X,
                        ModItems.iceSkates(),
                        id,
                        "Ice Skates: jump and slow down",
                        "Jumps keep your speed, most blocks slow you");
        final TestInput input = context.getInput();
        try {
            speedometer.tickUntil(client -> client.player.getZ() < TAKE_OFF_Z);
            input.holdKey(options -> options.keyJump);
            speedometer.tick();
            speedometer.tick();
            input.releaseKey(options -> options.keyJump);
            speedometer.tickUntil(client -> client.player.getZ() < GAP_FAR_Z);
            speedometer.tickUntil(client -> client.player.onGround());
            context.runOnClient(
                    client -> {
                        final Vec3 landed = client.player.position();
                        check(
                                landed.y > STAND_Y - 0.1D && landed.z > JUMP_ICE_END_Z,
                                "The skater must land on the ice behind the gap, landed at "
                                        + landed);
                    });
            check(
                    speedometer.tick().equals(ICE_SPEED),
                    "The jump must keep the speed, landed at " + speedometer.speed);
            for (int tick = 0;
                    tick < RUN_TIMEOUT_TICKS && !speedometer.tick().equals(OFF_ICE_SPEED);
                    tick++) {}
            speedometer.forgetReadings();
            speedometer.run(STOPPED_TICKS);
            endStage(context, id);
            speedometer.checkEveryReading(OFF_ICE_SPEED);
        } finally {
            speedometer.close();
            releaseSprint(input);
        }
    }

    private static Speedometer startRun(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int laneX,
            final Item boots,
            final String id,
            final String title,
            final String subtitle) {
        server.runOnServer(minecraftServer -> prepareRun(minecraftServer, laneX, boots));
        arrive(context, runStart(laneX), CameraType.THIRD_PERSON_BACK, RUN_PITCH);
        return startAtFullSpeed(context, boots, id, title, subtitle);
    }

    /** The camera starts once the player sprints or skates as fast as it can. */
    private static Speedometer startAtFullSpeed(
            final ClientGameTestContext context,
            final Item boots,
            final String id,
            final String title,
            final String subtitle) {
        context.waitFor(
                client -> client.player.getItemBySlot(EquipmentSlot.FEET).is(boots),
                LOAD_TIMEOUT_TICKS);
        final Speedometer speedometer = new Speedometer(context);
        if (id.equals(JUMP)) {
            // The push of a jump out of a sprint would add to the speed the scene is about.
            context.getInput().holdKey(options -> options.keyUp);
        } else {
            holdSprint(context.getInput());
        }
        final boolean skates = boots != Items.LEATHER_BOOTS;
        if (id.equals(RESISTANCE)) {
            speedometer.run(ROAD_RUN_UP_TICKS);
        } else if (skates) {
            context.runOnClient(client -> skateAtFullSpeed(client.player));
        }
        final int runUp =
                skates
                        ? SKATE_RUN_UP_TICKS
                        : id.equals("road.off") ? ROAD_RUN_UP_TICKS : BOOTS_ON_ICE_RUN_UP_TICKS;
        for (int tick = 0; tick < runUp; tick++) {
            speedometer.tick();
        }
        speedometer.forgetReadings();
        startStage(context, id, title, subtitle);
        ClientGameTestStages.allowNewStart(context, "Start at speed on the lane for this run");
        ClientGameTestStages.allowWalk(context, "Keep moving at top speed for the measurement");
        return speedometer;
    }

    /** Skips the run-up: at this speed the push of a tick is what its friction takes away. */
    private static void skateAtFullSpeed(final Player player) {
        final float friction =
                PlayerUtils.isWearingRollerSkates(player)
                        ? PlayerUtils.ROLLER_SKATE_FRICTION
                        : frictionBelow(player);
        moveNorth(player, topSpeed(friction));
    }

    private static float frictionBelow(final Entity entity) {
        return entity.level()
                .getBlockState(entity.getBlockPosBelowThatAffectsMyMovement())
                .getBlock()
                .getFriction();
    }

    private static double topSpeed(final float friction) {
        return PlayerUtils.SKATE_ACCELERATION / (1.0D - friction);
    }

    private static void moveNorth(final Entity entity, final double speed) {
        entity.setDeltaMovement(0.0D, entity.getDeltaMovement().y, -speed);
    }

    /** From rest on ice and over its end, skates run straight, and stop once the key is up. */
    public static void checkRunsFromRest(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        checkRunFromRest(context, server, ModItems.iceSkates(), JUMP_ICE_END_Z + 10.0D);
        checkRunFromRest(context, server, ModItems.rollerSkates(), JUMP_ICE_END_Z + 2.0D);
    }

    private static void checkRunFromRest(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final Item skates,
            final double startZ) {
        final Vec3 start = new Vec3(JUMP_X + 0.5D, STAND_Y, startZ);
        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer player = player(minecraftServer);
                    reset(player);
                    player.setItemSlot(EquipmentSlot.FEET, new ItemStack(skates));
                    teleport(player, start, 0.0F);
                });
        context.waitFor(
                client ->
                        client.player.position().distanceTo(start) < 0.01D
                                && client.player.getItemBySlot(EquipmentSlot.FEET).is(skates),
                LOAD_TIMEOUT_TICKS);
        context.getInput().holdKey(options -> options.keyUp);
        try {
            context.waitFor(
                    client -> client.player.getZ() < JUMP_ICE_END_Z - 2.0D, RUN_TIMEOUT_TICKS);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
        context.waitFor(
                client -> client.player.getDeltaMovement().horizontalDistance() < STOPPED_SPEED,
                RUN_TIMEOUT_TICKS);
        context.waitTicks(BOARDING_TICKS);
        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer player = player(minecraftServer);
                    LOGGER.info("{} stopped at {}", skates, player.position());
                    check(
                            Math.abs(player.getX() - start.x) < 0.5D
                                    && player.getZ() < JUMP_ICE_END_Z
                                    && player.getZ() > JUMP_FAR_Z
                                    && player.onGround(),
                            skates
                                    + " must stop on the floor behind the ice, stopped at "
                                    + player.position());
                });
    }

    /**
     * Skates and a boat settle at the same speed on each kind of ice. Each tick multiplies the
     * speed by the friction and adds the push, so only one speed stays as it is, and both must keep
     * it.
     */
    public static void checkSkatesMatchBoat(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        checkSkatesMatchBoat(context, server, ICE_X, RUN_Z, Blocks.ICE);
        checkSkatesMatchBoat(
                context, server, ICE_X, PACKED_ICE_FROM_Z - LANE_HALF_WIDTH, Blocks.PACKED_ICE);
        checkSkatesMatchBoat(context, server, BLUE_ICE_X, RUN_Z, Blocks.BLUE_ICE);
    }

    private static void checkSkatesMatchBoat(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int laneX,
            final double z,
            final Block ice) {
        final Vec3 start = new Vec3(laneX + 0.5D, STAND_Y, z);
        final double expected = topSpeed(ice.getFriction()) * SharedConstants.TICKS_PER_SECOND;
        for (final boolean rides : new boolean[] {false, true}) {
            server.runOnServer(
                    minecraftServer -> {
                        final ServerPlayer player = player(minecraftServer);
                        reset(player);
                        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.iceSkates()));
                        teleport(player, start, 0.0F);
                        if (rides) {
                            final Entity boat =
                                    EntityTypes.OAK_BOAT.create(
                                            player.level(), EntitySpawnReason.COMMAND);
                            boat.setPos(start);
                            boat.setYRot(NORTH);
                            player.level().addFreshEntity(boat);
                            check(player.startRiding(boat), "The player must board the boat");
                        }
                    });
            context.waitFor(
                    client ->
                            client.player.isPassenger() == rides
                                    && Math.abs(client.player.getZ() - z) < 1.0D
                                    && client.player.getRootVehicle().getBlockStateOn().is(ice),
                    LOAD_TIMEOUT_TICKS);
            context.waitTicks(BOARDING_TICKS);
            context.getInput().holdKey(options -> options.keyUp);
            try {
                // A boat reads the key a tick late.
                context.waitTicks(BOARDING_TICKS);
                context.runOnClient(
                        client ->
                                moveNorth(
                                        client.player.getRootVehicle(),
                                        topSpeed(ice.getFriction())));
                context.waitTicks(1);
                final double from =
                        context.computeOnClient(client -> client.player.getRootVehicle().getZ());
                context.waitTicks(SharedConstants.TICKS_PER_SECOND);
                final double to =
                        context.computeOnClient(client -> client.player.getRootVehicle().getZ());
                LOGGER.info(
                        "{} on {}: {} blocks/s, expected {}",
                        rides ? "Boat" : "Ice Skates",
                        ice,
                        from - to,
                        expected);
                check(
                        Math.abs(from - to - expected) < BOAT_SPEED_TOLERANCE,
                        (rides ? "A boat" : "Skates")
                                + " must keep "
                                + expected
                                + " blocks/s on "
                                + ice
                                + ", ran at "
                                + (from - to));
            } finally {
                context.getInput().releaseKey(options -> options.keyUp);
            }
            server.runOnServer(minecraftServer -> player(minecraftServer).stopRiding());
            context.waitFor(client -> !client.player.isPassenger(), LOAD_TIMEOUT_TICKS);
        }
    }

    /**
     * Writes the player's speed over the last tick, and the block it is on, over the hotbar. It
     * measures every client tick, because the recorder holds a scene's first and last second.
     */
    private static final class Speedometer implements AutoCloseable {
        /** The one whose run the client shows. Only the client thread uses it. */
        private static Speedometer running;

        private final ClientGameTestContext context;
        private final Set<String> readings = new HashSet<>();
        private volatile String speed = "";
        private volatile String result = "";
        private double lastZ;
        private boolean hidden;

        private Speedometer(final ClientGameTestContext context) {
            this.context = context;
            context.runOnClient(
                    client -> {
                        this.lastZ = client.player.getZ();
                        running = this;
                    });
        }

        private static void onClientTick(final Minecraft client) {
            if (running != null && client.player != null) {
                running.measure(client);
            }
        }

        private void measure(final Minecraft client) {
            final Player player = client.player;
            this.speed =
                    String.format(
                            Locale.ROOT,
                            "%.1f",
                            (this.lastZ - player.getZ()) * SharedConstants.TICKS_PER_SECOND);
            this.lastZ = player.getZ();
            this.readings.add(this.speed);
            if (this.hidden) {
                return;
            }
            final String surface =
                    player.onGround()
                            ? player.level()
                                    .getBlockState(player.getBlockPosBelowThatAffectsMyMovement())
                                    .getBlock()
                                    .getName()
                                    .getString()
                            : "In the air";
            client.gui.hud.setOverlayMessage(
                    Component.literal(
                            this.result.isEmpty()
                                    ? surface + ": " + this.speed + " blocks/s"
                                    : this.speed + " blocks/s, " + this.result),
                    false);
        }

        private void hide() {
            this.context.runOnClient(
                    client -> {
                        this.hidden = true;
                        client.gui.hud.setOverlayMessage(Component.empty(), false);
                    });
        }

        private String tick() {
            this.context.waitTick();
            return this.speed;
        }

        private void run(final int ticks) {
            for (int tick = 0; tick < ticks; tick++) {
                this.tick();
            }
        }

        private void forgetReadings() {
            this.context.runOnClient(_ -> this.readings.clear());
        }

        private void checkEveryReading(final String expected) {
            this.context.runOnClient(
                    _ ->
                            check(
                                    this.readings.equals(Set.of(expected)),
                                    "Every tick must run at "
                                            + expected
                                            + " blocks/s, ran at "
                                            + this.readings));
        }

        private void tickUntil(final Predicate<Minecraft> condition) {
            for (int tick = 0; tick < RUN_TIMEOUT_TICKS; tick++) {
                if (this.context.computeOnClient(condition::test)) {
                    return;
                }
                this.tick();
            }
            throw new AssertionError("The run did not get there");
        }

        @Override
        public void close() {
            this.context.runOnClient(_ -> running = null);
        }
    }

    private static void prepareRun(
            final MinecraftServer server, final int laneX, final Item boots) {
        final ServerPlayer player = player(server);
        reset(player);
        player.setItemSlot(
                EquipmentSlot.FEET,
                boots == Items.LEATHER_BOOTS
                        ? new ItemStack(boots)
                        : trimmed(player, boots, RUN_TRIMS.get(laneX)));
        teleport(player, runStart(laneX), RUN_PITCH);
    }

    private static void showDistance(final ClientGameTestContext context) {
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(PauseScreen.class);
        context.clickScreenButton("gui.stats");
        context.waitForScreen(StatsScreen.class);
        context.waitFor(
                client ->
                        client.player.getStats().getValue(ModStats.skateOneCm()) > 0
                                && client.gui.screen().children().stream()
                                        .anyMatch(ObjectSelectionList.class::isInstance),
                LOAD_TIMEOUT_TICKS);
        ClientGameTestMouse.glideTo(
                context,
                context.computeOnClient(
                        client ->
                                new Vec2(
                                        client.gui.screen().width / 2F,
                                        client.gui.screen().height / 2F)));
        final String id = "distance";
        startStage(context, id, "Distance Skated", "Only ice skates count");
        for (int tick = 0; tick < ACTION_TIMEOUT_TICKS; tick++) {
            if (context.computeOnClient(IceSkatesShowcase::distanceVisible)) {
                break;
            }
            context.getInput().scroll(-2);
            context.waitTick();
        }
        check(
                context.computeOnClient(IceSkatesShowcase::distanceVisible),
                "Missing skating distance");
        rest(context, LOOK_TICKS);
        endStage(context, id);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(PauseScreen.class);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(client -> client.gui.screen() == null, ACTION_TIMEOUT_TICKS);
    }

    private static boolean distanceVisible(final Minecraft client) {
        final int distance = client.player.getStats().getValue(ModStats.skateOneCm());
        final String row =
                Component.translatable("stat.ice_skates.skate_one_cm").getString()
                        + " "
                        + ModStats.skateOneCm().format(distance);
        for (final GuiEventListener widget : client.gui.screen().children()) {
            if (widget instanceof ObjectSelectionList<?> list) {
                for (final ObjectSelectionList.Entry<?> entry : list.children()) {
                    if (entry.getY() >= list.getY()
                            && entry.getY() < list.getY() + list.getHeight() / 2
                            && entry.getNarration().getString().contains(row)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static final int CHEST_SEED_LIMIT = 100;

    private static void openIglooChest(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final BlockPos pos = workshop(ICE_X).east(WORKSHOP_SIDE * 2);
        final Vec3 stand = workshopStand(ICE_X);
        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer player = player(minecraftServer);
                    reset(player);
                    teleport(player, stand, 0.0F);
                    final ServerLevel level = player.level();
                    level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
                    final ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(pos);
                    for (int seed = 1; seed <= CHEST_SEED_LIMIT; seed++) {
                        chest.clearContent();
                        chest.setLootTable(BuiltInLootTables.IGLOO_CHEST, seed);
                        if (chest.countItem(ModItems.iceSkateBlades()) == 2) {
                            return;
                        }
                    }
                    throw new AssertionError("No igloo chest held a pair of blades");
                });
        arrive(context, stand, CameraType.FIRST_PERSON, 0.0F);
        ClientGameTestPlayerActions.lookAt(context, top(pos));
        final String id = "igloo";
        startStage(
                context,
                id,
                "Ice Skate Blades",
                "In one in ten igloo and snowy village house chests");
        ClientGameTestStages.allowNewStart(context, "Face the igloo chest");
        ClientGameTestPlayerActions.requireLookingAtBlock(context, pos);
        ClientGameTestPlayerActions.click(context, options -> options.keyUse);
        context.waitForScreen(ContainerScreen.class);
        context.waitFor(client -> bladeSlot(client) >= 0, ACTION_TIMEOUT_TICKS);
        ClientGameTestMouse.glideTo(
                context,
                slotCentre(context, context.computeOnClient(IceSkatesShowcase::bladeSlot)));
        rest(context, LOOK_TICKS);
        endStage(context, id);
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(client -> client.gui.screen() == null, ACTION_TIMEOUT_TICKS);
    }

    private static int bladeSlot(final Minecraft client) {
        for (final Slot slot : client.player.containerMenu.slots) {
            if (slot.container != client.player.getInventory()
                    && slot.getItem().is(ModItems.iceSkateBlades())) {
                return slot.index;
            }
        }
        return -1;
    }

    private static void skateWithExtraResistance(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        setResistance(context, server, 2);
        try {
            run(
                    context,
                    server,
                    ROAD_X,
                    ModItems.rollerSkates(),
                    ROAD_RUN_TICKS,
                    RESISTANCE,
                    "Roller Skates on the same road",
                    "Double friction and air drag",
                    "3.5");
        } finally {
            setResistance(context, server, 1);
        }
    }

    private static void setResistance(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int value) {
        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer player = player(minecraftServer);
                    player.getAttribute(Attributes.FRICTION_MODIFIER).setBaseValue(value);
                    player.getAttribute(Attributes.AIR_DRAG_MODIFIER).setBaseValue(value);
                });
        context.waitFor(
                client ->
                        client.player.getAttributeValue(Attributes.FRICTION_MODIFIER) == value
                                && client.player.getAttributeValue(Attributes.AIR_DRAG_MODIFIER)
                                        == value,
                LOAD_TIMEOUT_TICKS);
    }

    private static void craftIceSkates(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "craft.ice_skates";
        openCraftingTable(
                context,
                server,
                ICE_X,
                id,
                "Craft Ice Skates",
                "Sticks, iron ingots and leather boots",
                List.of("root", "ice_skate_blades", "ice_skates"),
                List.of(new ItemStack(Items.LEATHER_BOOTS)),
                new ItemStack(Items.STICK, 6));
        spread(context, Items.STICK, List.of(3, 2, 1));
        spread(context, Items.IRON_INGOT, List.of(4, 5, 6));
        takeAll(context, ModItems.iceSkateBlades(), 2);
        checkEarned(context, server, List.of("ice_skate_blades"));
        putCarried(context, List.of(6, 4));
        putByKey(context, Items.LEATHER_BOOTS, 2);
        takeAndClose(context, ModItems.iceSkates());
        rest(context, RESULT_TICKS);
        checkEarned(context, server, List.of("ice_skates"));
        endStage(context, id);
    }

    private static void craftRollerSkates(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "craft.roller_skates";
        openCraftingTable(
                context,
                server,
                ICE_X,
                id,
                "Craft Roller Skates",
                "Leather, iron ingots and sticks",
                List.of("roller_skate_wheels", "roller_skates"),
                List.of(new ItemStack(Items.STICK, 2)),
                new ItemStack(Items.LEATHER, 8),
                new ItemStack(Items.LEATHER, 4),
                new ItemStack(Items.IRON_INGOT, 8));
        putByKey(context, Items.STICK, 5);
        spread(context, Items.IRON_INGOT, List.of(8, 4, 2, 6));
        spread(context, Items.LEATHER, List.of(7, 1, 3, 9));
        takeAll(context, ModItems.rollerSkateWheels(), 2);
        checkEarned(context, server, List.of("roller_skate_wheels"));
        putCarried(context, List.of(9, 7));
        spreadUpAndOver(context, Items.LEATHER);
        takeAndClose(context, ModItems.rollerSkates());
        rest(context, RESULT_TICKS);
        checkEarned(context, server, List.of("roller_skates"));
        endStage(context, id);
    }

    private static void dyeAndWash(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "dye";
        server.runOnServer(
                minecraftServer ->
                        minecraftServer.overworld().setBlockAndUpdate(cauldron(), fullCauldron()));
        openCraftingTable(
                context,
                server,
                BLUE_ICE_X,
                id,
                "Dye skates, or wash them",
                "Dye in a crafting table, water in a cauldron",
                List.of("skate_in_style"),
                List.of(new ItemStack(ModItems.iceSkates()), new ItemStack(Items.DYE.red())));
        putByKey(context, ModItems.iceSkates(), 5);
        putByKey(context, Items.DYE.red(), 6);
        takeAndClose(context, ModItems.iceSkates());
        context.runOnClient(
                client ->
                        check(
                                client.player.getMainHandItem().has(DataComponents.DYED_COLOR),
                                "The skates must be dyed"));
        checkEarned(context, server, List.of("skate_in_style"));
        rest(context, SHOWN_TICKS);
        ClientGameTestStages.allowTurn(context, "Face the cauldron to wash the dyed skates");
        ClientGameTestPlayerActions.turnTowards(context, top(cauldron()), WIDE_TURN_TICKS);
        ClientGameTestPlayerActions.requireLookingAtBlock(context, cauldron());
        ClientGameTestPlayerActions.click(context, options -> options.keyUse);
        context.waitFor(
                client ->
                        client.player.getMainHandItem().is(ModItems.iceSkates())
                                && !client.player.getMainHandItem().has(DataComponents.DYED_COLOR),
                ACTION_TIMEOUT_TICKS);
        rest(context, RESULT_TICKS);
        endStage(context, id);
    }

    private static void enchant(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "enchant";
        openWorkshop(
                context,
                server,
                JUMP_X,
                enchantingTable(),
                EnchantmentScreen.class,
                id,
                "Enchant skates",
                "In an enchanting table, like any boots",
                List.of(),
                List.of(
                        new ItemStack(ModItems.iceSkates()),
                        new ItemStack(Items.LAPIS_LAZULI, ENCHANTING_LAPIS)));
        putByKey(context, ModItems.iceSkates(), 0);
        putByKey(context, Items.LAPIS_LAZULI, 1);
        context.waitFor(
                client ->
                        ((EnchantmentMenu) client.player.containerMenu).costs[ENCHANTMENT_OPTION]
                                > 0,
                ACTION_TIMEOUT_TICKS);
        final Vec2 corner = screenCorner(context);
        ClientGameTestMouse.click(
                context,
                new Vec2(
                        corner.x + ENCHANTMENT_OPTION_X,
                        corner.y
                                + ENCHANTMENT_OPTION_Y
                                + ENCHANTMENT_OPTION * ENCHANTMENT_OPTION_HEIGHT),
                InputConstants.MOUSE_BUTTON_LEFT);
        context.waitFor(
                client -> client.player.containerMenu.getSlot(PRODUCT_SLOT).getItem().isEnchanted(),
                ACTION_TIMEOUT_TICKS);
        ClientGameTestMouse.glideTo(context, slotCentre(context, PRODUCT_SLOT));
        rest(context, SHOWN_TICKS);
        // The table gives the skates back when it closes.
        close(context, ModItems.iceSkates());
        rest(context, RESULT_TICKS);
        endStage(context, id);
    }

    private static void trim(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "trim";
        // The client and the server share the game's items here, and joining bound the ingot to the
        // client's trim materials, which the server cannot send.
        final ItemStack copper =
                server.computeOnServer(
                        minecraftServer -> {
                            final ItemStack ingot = new ItemStack(Items.COPPER_INGOT);
                            ingot.set(
                                    DataComponents.PROVIDES_TRIM_MATERIAL,
                                    minecraftServer
                                            .registryAccess()
                                            .lookupOrThrow(Registries.TRIM_MATERIAL)
                                            .getOrThrow(TrimMaterials.COPPER));
                            return ingot;
                        });
        openWorkshop(
                context,
                server,
                ROAD_X,
                workshop(ROAD_X),
                SmithingScreen.class,
                id,
                "Trim skates",
                "The trim's metal colors the blades too",
                List.of(),
                List.of(
                        new ItemStack(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE),
                        new ItemStack(ModItems.iceSkates()),
                        copper));
        putByKey(context, Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, 0);
        putByKey(context, ModItems.iceSkates(), 1);
        putByKey(context, Items.COPPER_INGOT, 2);
        waitForSlot(context, SMITHING_RESULT_SLOT, ModItems.iceSkates());
        rest(context, LOOK_TICKS);
        ClientGameTestCrafting.clickSlot(
                context, SMITHING_RESULT_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        closeCarrying(context, ModItems.iceSkates());
        rest(context, RESULT_TICKS);
        endStage(context, id);

        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        ClientGameTestPlayerActions.turnTowards(
                context, workshopStand(ROAD_X).add(0.0D, 2.7D, -5.0D), WIDE_TURN_TICKS);
        ClientGameTestWaits.waitForRenderSettled(context, MOVED_IDLE_TICKS, LOAD_TIMEOUT_TICKS);
        final String worn = "trim.worn";
        startStage(context, worn, "Wear trimmed skates", "The trim shows on the boots and blades");
        ClientGameTestStages.allowNewStart(context, "Show the worn trim instead of the table");
        ClientGameTestPlayerActions.click(context, options -> options.keyUse);
        context.waitFor(
                client -> client.player.getItemBySlot(EquipmentSlot.FEET).has(DataComponents.TRIM),
                ACTION_TIMEOUT_TICKS);
        rest(context, RESULT_TICKS);
        endStage(context, worn);
    }

    private static void craftSword(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "craft.sword";
        openCraftingTable(
                context,
                server,
                ICE_X,
                id,
                "Craft a Blue Ice Sword",
                "Blue ice and a stick",
                List.of(),
                List.of(new ItemStack(Items.STICK)),
                new ItemStack(Items.BLUE_ICE, 2));
        putByKey(context, Items.STICK, 8);
        spread(context, Items.BLUE_ICE, List.of(5, 2));
        takeAndClose(context, ModItems.blueIceSword());
        rest(context, RESULT_TICKS);
        endStage(context, id);
    }

    /** Two fully charged hits on a skeleton that holds still. A critical hit is one in a fall. */
    private static void hitSkeleton(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final Item sword,
            final String id,
            final String title,
            final String subtitle,
            final List<Integer> expectedDamage) {
        final Vec3 stand = new Vec3(FIGHT_X + 0.5D, STAND_Y, FIGHT_Z);
        final int skeletonId =
                server.computeOnServer(
                        minecraftServer -> {
                            final ServerPlayer player = player(minecraftServer);
                            reset(player);
                            player.getInventory().setItem(PRODUCT_SLOT, new ItemStack(sword));
                            teleport(player, stand, FIGHT_PITCH);
                            final int spawned =
                                    spawn(
                                            player.level(),
                                            EntityTypes.WITHER_SKELETON,
                                            stand.add(0.0D, 0.0D, -SKELETON_DISTANCE));
                            final Mob skeleton = (Mob) player.level().getEntity(spawned);
                            skeleton.getAttribute(Attributes.MAX_HEALTH)
                                    .setBaseValue(SKELETON_HEALTH);
                            skeleton.setHealth(SKELETON_HEALTH);
                            return spawned;
                        });
        arrive(context, stand, CameraType.FIRST_PERSON, FIGHT_PITCH);
        context.waitFor(
                client ->
                        client.player.getMainHandItem().is(sword)
                                && isInReach(client, skeletonId)
                                && isCharged(client),
                LOAD_TIMEOUT_TICKS);
        startStage(context, id, title, subtitle);
        ClientGameTestStages.allowNewStart(context, "Compare sword damage within melee reach");
        for (int hit = 1; hit <= SWORD_HITS; hit++) {
            final int expected = expectedDamage.get(hit - 1);
            context.waitFor(
                    client -> isInReach(client, skeletonId) && isCharged(client),
                    FIGHT_TIMEOUT_TICKS);
            if (hit == SWORD_HITS && expected > expectedDamage.getFirst()) {
                context.getInput()
                        .holdKeyFor(
                                options -> options.keyJump,
                                ClientGameTestPlayerActions.VISIBLE_PRESS_TICKS);
                context.waitFor(
                        client ->
                                client.player.fallDistance > 0.0F
                                        && !client.player.onGround()
                                        && isInReach(client, skeletonId),
                        FIGHT_TIMEOUT_TICKS);
            }
            final float before = health(server, skeletonId);
            ClientGameTestPlayerActions.attackEntity(context, skeletonId);
            ClientGameTestWaits.waitForServer(
                    context,
                    server,
                    minecraftServer -> health(minecraftServer, skeletonId) < before,
                    ACTION_TIMEOUT_TICKS,
                    title + " lands hit " + hit);
            server.runOnServer(
                    minecraftServer -> {
                        final int damage = Math.round(before - health(minecraftServer, skeletonId));
                        final ServerPlayer player = player(minecraftServer);
                        final ItemStack held = player.getMainHandItem();
                        final int durability = new ItemStack(sword).getMaxDamage();
                        player.sendOverlayMessage(
                                Component.literal(
                                        "%d damage, durability %d/%d"
                                                .formatted(
                                                        damage,
                                                        held.isEmpty()
                                                                ? 0
                                                                : durability
                                                                        - held.getDamageValue(),
                                                        durability)));
                        check(
                                damage == expected,
                                title + " must take " + expected + " health, took " + damage);
                    });
        }
        rest(context, RESULT_TICKS);
        server.runOnServer(
                minecraftServer ->
                        check(
                                player(minecraftServer).getMainHandItem().isEmpty()
                                        == (sword == ModItems.iceSword()),
                                "Only the Ice Sword breaks in this fight, held "
                                        + player(minecraftServer).getMainHandItem()));
        endStage(context, id);
    }

    private static float health(final TestDedicatedServerContext server, final int mobId) {
        return server.computeOnServer(minecraftServer -> health(minecraftServer, mobId));
    }

    private static float health(final MinecraftServer server, final int mobId) {
        return server.overworld().getEntity(mobId) instanceof Mob mob ? mob.getHealth() : 0.0F;
    }

    private static void fightWithSword(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "fight.sword";
        final List<String> earned = List.of("skate_and_run", "skate_and_run_2");
        final int spiderId =
                prepareFight(
                        context,
                        server,
                        EntityTypes.SPIDER,
                        SWORD_TARGET_DISTANCE,
                        FIGHT_PITCH,
                        earned,
                        player ->
                                enchanted(
                                        player,
                                        ModItems.blueIceSword(),
                                        Enchantments.SHARPNESS,
                                        SHARPNESS_LEVEL));
        startStage(
                context,
                id,
                "Fight on skates: sword",
                "The first hit and first kill earn advancements");
        ClientGameTestStages.allowNewStart(context, "Start on the ice facing the spider");
        ClientGameTestStages.allowWalk(context, "Skate into sword range of the spider");
        final Speedometer speedometer = new Speedometer(context);
        holdSprint(context.getInput());
        try {
            speedometer.tickUntil(client -> isInReach(client, spiderId));
            ClientGameTestPlayerActions.attackEntity(context, spiderId);
            // The two advancements take three lines of chat, up to where the speed stands.
            speedometer.hide();
            awaitEarned(context, server, speedometer, earned);
            endStage(context, id);
        } finally {
            speedometer.close();
            releaseSprint(context.getInput());
        }
    }

    private static void fightWithBow(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "fight.bow";
        final List<String> earned = List.of("skate_by_shooting", "skate_by_shooting_2");
        prepareFight(
                context,
                server,
                EntityTypes.HUSK,
                BOW_TARGET_DISTANCE,
                0.0F,
                earned,
                player -> enchanted(player, Items.BOW, Enchantments.POWER, POWER_LEVEL));
        final Speedometer speedometer =
                startAtFullSpeed(
                        context,
                        ModItems.iceSkates(),
                        id,
                        "Fight on skates: bow",
                        "The first hit and first kill earn advancements");
        final TestInput input = context.getInput();
        try {
            input.holdKey(options -> options.keyUse);
            speedometer.run(BOW_DRAW_TICKS);
            speedometer.tickUntil(
                    client ->
                            client.player.getZ() < RUN_Z - BOW_TARGET_DISTANCE + BOW_SHOT_DISTANCE);
            input.releaseKey(options -> options.keyUse);
            speedometer.hide();
            awaitEarned(context, server, speedometer, earned);
            endStage(context, id);
        } finally {
            speedometer.close();
            input.releaseKey(options -> options.keyUse);
            releaseSprint(input);
        }
    }

    private static void fightWithSpear(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "fight.spear";
        final List<String> earned = List.of("impaled_while_skating");
        final int huskId =
                prepareFight(
                        context,
                        server,
                        EntityTypes.HUSK,
                        SPEAR_TARGET_DISTANCE,
                        0.0F,
                        earned,
                        player -> {
                            // Bound to the client's damage types, as the ingot in trim() is.
                            final ItemStack spear = new ItemStack(Items.NETHERITE_SPEAR);
                            spear.set(
                                    DataComponents.DAMAGE_TYPE,
                                    player.registryAccess()
                                            .lookupOrThrow(Registries.DAMAGE_TYPE)
                                            .getOrThrow(DamageTypes.SPEAR));
                            return spear;
                        });
        // It has more health than the spear takes, so the whole damage shows.
        server.runOnServer(
                minecraftServer -> {
                    final Mob husk = (Mob) minecraftServer.overworld().getEntity(huskId);
                    husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(SPEAR_TARGET_HEALTH);
                    husk.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
                    husk.setHealth(SPEAR_TARGET_HEALTH);
                });
        final Speedometer speedometer =
                startAtFullSpeed(
                        context,
                        ModItems.iceSkates(),
                        id,
                        "Fight on skates: spear",
                        "A very hard hit with a spear earns an advancement");
        final TestInput input = context.getInput();
        try {
            input.holdKey(options -> options.keyUse);
            for (int tick = 0;
                    tick < RUN_TIMEOUT_TICKS && health(server, huskId) == SPEAR_TARGET_HEALTH;
                    tick++) {
                speedometer.tick();
            }
            final int damage = Math.round(SPEAR_TARGET_HEALTH - health(server, huskId));
            check(damage >= SPEAR_DAMAGE, "The spear must take 40 health, took " + damage);
            speedometer.result = damage + " damage";
            awaitEarned(context, server, speedometer, earned);
            endStage(context, id);
        } finally {
            speedometer.close();
            input.releaseKey(options -> options.keyUse);
            releaseSprint(input);
        }
    }

    private static int prepareFight(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final EntityType<? extends Mob> target,
            final double distance,
            final float pitch,
            final List<String> earned,
            final Function<ServerPlayer, ItemStack> weapon) {
        final int targetId =
                server.computeOnServer(
                        minecraftServer -> {
                            prepareRun(minecraftServer, ICE_X, ModItems.iceSkates());
                            final ServerPlayer player = player(minecraftServer);
                            player.getInventory().setItem(PRODUCT_SLOT, weapon.apply(player));
                            player.getInventory()
                                    .setItem(
                                            Inventory.getSelectionSize(),
                                            new ItemStack(Items.ARROW));
                            earned.forEach(name -> takeBack(minecraftServer, name));
                            return spawn(
                                    player.level(),
                                    target,
                                    runStart(ICE_X).add(0.0D, 0.0D, -distance));
                        });
        arrive(context, runStart(ICE_X), CameraType.FIRST_PERSON, pitch);
        context.waitFor(
                client ->
                        client.level.getEntity(targetId) != null
                                && client.player
                                        .getItemBySlot(EquipmentSlot.FEET)
                                        .is(ModItems.iceSkates())
                                && isCharged(client),
                LOAD_TIMEOUT_TICKS);
        // The last target's smoke can outlive the cut.
        context.runOnClient(client -> client.particleEngine.clearParticles());
        return targetId;
    }

    private static void awaitEarned(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final Speedometer speedometer,
            final List<String> names) {
        for (int tick = 0;
                tick < ACTION_TIMEOUT_TICKS
                        && !server.computeOnServer(
                                minecraftServer ->
                                        names.stream()
                                                .allMatch(name -> isEarned(minecraftServer, name)));
                tick++) {
            speedometer.tick();
        }
        checkEarned(context, server, names);
        speedometer.run(RESULT_TICKS);
    }

    /** Iron on the ground a few steps in front of a player who stands back from the workshop. */
    private static void dropIron(final ServerLevel level, final Vec3 at) {
        final ItemEntity iron =
                new ItemEntity(
                        level,
                        at.x,
                        at.y,
                        at.z,
                        new ItemStack(Items.IRON_INGOT, 6),
                        0.0D,
                        0.0D,
                        0.0D);
        iron.setNoPickUpDelay();
        level.addFreshEntity(iron);
    }

    /** The player walks over the iron, which earns the first advancement. */
    private static void pickUpIron(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final Vec3 iron,
            final Vec3 next) {
        final Vec3 aim = next.subtract(iron.add(0.0D, eyeHeight(context), 0.0D));
        final float pitch = (float) -Math.toDegrees(Math.atan2(aim.y, aim.horizontalDistance()));
        context.getInput().holdKey(options -> options.keyUp);
        try {
            // One turn from the iron to the block, which lasts until the player stands still.
            ClientGameTestPlayerActions.startPitchTurn(context, pitch, IRON_LOOK_TICKS);
            context.waitFor(
                    client ->
                            client.player.position().subtract(iron).horizontalDistance()
                                    <= IRON_WALK_REACH,
                    ACTION_TIMEOUT_TICKS);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
        context.waitFor(
                client -> Math.abs(client.player.getXRot() - pitch) < AIMED_DEGREES,
                ACTION_TIMEOUT_TICKS);
        context.waitFor(
                client -> client.player.getInventory().contains(new ItemStack(Items.IRON_INGOT)),
                ACTION_TIMEOUT_TICKS);
        checkEarned(context, server, List.of("root"));
    }

    private static void takeBack(final MinecraftServer server, final String name) {
        command(server, "advancement revoke @a only ice_skates:" + name);
        check(!isEarned(server, name), name + " must be earned again");
    }

    private static boolean isEarned(final MinecraftServer server, final String name) {
        return player(server)
                .getAdvancements()
                .getOrStartProgress(advancement(server, name))
                .isDone();
    }

    /** The recorder checks that the chat announces them. */
    private static void checkEarned(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final List<String> names) {
        for (final String name : names) {
            ClientGameTestWaits.waitForServer(
                    context,
                    server,
                    minecraftServer -> isEarned(minecraftServer, name),
                    ACTION_TIMEOUT_TICKS,
                    "the film earns " + name);
        }
    }

    private static ItemStack trimmed(
            final ServerPlayer player, final Item item, final ResourceKey<TrimMaterial> material) {
        final ItemStack stack = new ItemStack(item);
        stack.set(
                DataComponents.TRIM,
                new ArmorTrim(
                        player.registryAccess()
                                .lookupOrThrow(Registries.TRIM_MATERIAL)
                                .getOrThrow(material),
                        player.registryAccess()
                                .lookupOrThrow(Registries.TRIM_PATTERN)
                                .getOrThrow(TrimPatterns.COAST)));
        return stack;
    }

    private static ItemStack enchanted(
            final ServerPlayer player,
            final Item item,
            final ResourceKey<Enchantment> enchantment,
            final int level) {
        final ItemStack stack = new ItemStack(item);
        stack.enchant(
                player.registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(enchantment),
                level);
        return stack;
    }

    private static AdvancementHolder advancement(final MinecraftServer server, final String name) {
        return server.getAdvancements().get(Identifier.fromNamespaceAndPath("ice_skates", name));
    }

    private static boolean isInReach(final Minecraft client, final int entityId) {
        return client.hitResult instanceof EntityHitResult hit
                && hit.getEntity().getId() == entityId;
    }

    private static boolean isCharged(final Minecraft client) {
        return client.player.getAttackStrengthScale(0.0F) >= 1.0F;
    }

    private static int spawn(
            final ServerLevel level, final EntityType<? extends Mob> type, final Vec3 at) {
        final Mob mob = type.create(level, EntitySpawnReason.COMMAND);
        check(mob != null, "Failed to create " + type);
        mob.setPos(at);
        mob.setYRot(0.0F);
        mob.setYBodyRot(0.0F);
        mob.setYHeadRot(0.0F);
        mob.setNoAi(true);
        mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        mob.setPersistenceRequired();
        check(level.addFreshEntity(mob), "Failed to spawn " + type);
        return mob.getId();
    }

    private static void openCraftingTable(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int stripX,
            final String id,
            final String title,
            final String subtitle,
            final List<String> earned,
            final List<ItemStack> hotbar,
            final ItemStack... stock) {
        openWorkshop(
                context,
                server,
                stripX,
                workshop(stripX),
                CraftingScreen.class,
                id,
                title,
                subtitle,
                earned,
                hotbar,
                stock);
    }

    private static void openWorkshop(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int stripX,
            final BlockPos block,
            final Class<? extends Screen> screen,
            final String id,
            final String title,
            final String subtitle,
            final List<String> earned,
            final List<ItemStack> hotbar,
            final ItemStack... stock) {
        final Vec3 workplace = workshopStand(stripX);
        final boolean walksOverIron = earned.contains("root");
        // On the line through the workplace to the block, so the walk ends in front of it.
        final Vec3 stand =
                walksOverIron
                        ? workplace.add(
                                workplace
                                        .subtract(top(block))
                                        .horizontal()
                                        .normalize()
                                        .scale(IRON_DISTANCE))
                        : workplace;
        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer player = player(minecraftServer);
                    reset(player);
                    if (walksOverIron) {
                        dropIron(player.level(), workplace);
                    }
                    if (screen == EnchantmentScreen.class) {
                        player.setExperienceLevels(ENCHANTING_LEVELS);
                    }
                    for (int key = 0; key < hotbar.size(); key++) {
                        player.getInventory().setItem(key, hotbar.get(key));
                    }
                    int slot = Inventory.getSelectionSize();
                    for (final ItemStack stack : stock) {
                        player.getInventory().setItem(slot++, stack);
                    }
                    earned.forEach(name -> takeBack(minecraftServer, name));
                    teleport(player, stand, 0.0F);
                });
        arrive(context, stand, CameraType.FIRST_PERSON, 0.0F);
        ClientGameTestPlayerActions.lookAt(context, walksOverIron ? workplace : top(block));
        startStage(context, id, title, subtitle);
        ClientGameTestStages.allowNewStart(context, "Face the workstation for this recipe");
        if (walksOverIron) {
            ClientGameTestStages.allowWalk(context, "Pick up the iron for the first advancement");
            ClientGameTestStages.allowTurn(context, "Look up from the iron to the crafting table");
            pickUpIron(context, server, workplace, top(block));
        }
        ClientGameTestPlayerActions.requireLookingAtBlock(context, block);
        ClientGameTestPlayerActions.click(context, options -> options.keyUse);
        context.waitForScreen(screen);
        context.waitFor(
                client -> menuSlotOf(client, hotbar.getLast().getItem()) >= 0,
                ACTION_TIMEOUT_TICKS);
        // The cursor shows at rest before it glides, so its start is never cut off.
        rest(context, MENU_OPEN_TICKS);
    }

    /**
     * Puts a whole stack from the hotbar into a menu's slot: the cursor on the slot, then its key.
     */
    private static void putByKey(
            final ClientGameTestContext context, final Item item, final int slot) {
        final int key =
                context.computeOnClient(
                        client -> {
                            final Inventory inventory = client.player.getInventory();
                            for (int index = 0; index < Inventory.getSelectionSize(); index++) {
                                if (inventory.getItem(index).is(item)) {
                                    return index;
                                }
                            }
                            throw new AssertionError("The hotbar holds no " + item);
                        });
        ClientGameTestMouse.glideTo(context, slotCentre(context, slot));
        // The screen finds the slot under the cursor as it draws a frame.
        context.waitTick();
        ClientGameTestPlayerActions.click(context, options -> options.keyHotbarSlots[key]);
        waitForSlot(context, slot, item);
    }

    /** Puts one of the items on the cursor in each of these grid slots. */
    private static void putCarried(final ClientGameTestContext context, final List<Integer> cells) {
        for (final int cell : cells) {
            ClientGameTestCrafting.clickSlot(context, cell, InputConstants.MOUSE_BUTTON_RIGHT);
        }
    }

    /**
     * Splits a stack over both outer columns above the wheels in one drag. It passes over the grid,
     * because the middle column has to stay empty.
     */
    private static void spreadUpAndOver(final ClientGameTestContext context, final Item item) {
        final Vec2 left = slotCentre(context, 1);
        final Vec2 right = slotCentre(context, 3);
        spreadAlong(
                context,
                item,
                List.of(
                        slotCentre(context, 4),
                        left,
                        new Vec2(left.x, left.y - AbstractContainerMenu.SLOT_SIZE),
                        new Vec2(right.x, right.y - AbstractContainerMenu.SLOT_SIZE),
                        right,
                        slotCentre(context, 6)));
    }

    /** Splits a whole stack evenly over these grid slots, by a left-click drag along them. */
    private static void spread(
            final ClientGameTestContext context, final Item item, final List<Integer> cells) {
        spreadAlong(context, item, cells.stream().map(cell -> slotCentre(context, cell)).toList());
    }

    private static void spreadAlong(
            final ClientGameTestContext context, final Item item, final List<Vec2> path) {
        ClientGameTestCrafting.clickSlot(
                context, menuSlotOf(context, item), InputConstants.MOUSE_BUTTON_LEFT);
        ClientGameTestMouse.glideTo(context, path.getFirst());
        ClientGameTestMouse.drag(context, path, InputConstants.MOUSE_BUTTON_LEFT);
    }

    /** Clicks the crafted item until the grid is empty, and keeps the stack on the cursor. */
    private static void takeAll(
            final ClientGameTestContext context, final Item item, final int count) {
        for (int taken = 1; taken <= count; taken++) {
            final int carried = taken;
            waitForSlot(context, 0, item);
            ClientGameTestCrafting.takeResult(context);
            context.waitFor(
                    client -> client.player.containerMenu.getCarried().getCount() == carried,
                    ACTION_TIMEOUT_TICKS);
        }
    }

    private static void takeAndClose(final ClientGameTestContext context, final Item item) {
        waitForSlot(context, 0, item);
        rest(context, LOOK_TICKS);
        ClientGameTestCrafting.takeResult(context);
        closeCarrying(context, item);
    }

    /** Closes the screen, which puts the item on the cursor into the first free slot. */
    private static void closeCarrying(final ClientGameTestContext context, final Item carried) {
        context.waitFor(
                client -> client.player.containerMenu.getCarried().is(carried),
                ACTION_TIMEOUT_TICKS);
        close(context, carried);
    }

    /** Closes the screen, after which the player holds the item. */
    private static void close(final ClientGameTestContext context, final Item held) {
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(
                client -> client.gui.screen() == null && client.player.getMainHandItem().is(held),
                ACTION_TIMEOUT_TICKS);
    }

    private static void waitForSlot(
            final ClientGameTestContext context, final int slot, final Item item) {
        context.waitFor(
                client -> client.player.containerMenu.getSlot(slot).getItem().is(item),
                ACTION_TIMEOUT_TICKS);
    }

    private static int menuSlotOf(final ClientGameTestContext context, final Item item) {
        final int slot = context.computeOnClient(client -> menuSlotOf(client, item));
        check(slot >= 0, "The open menu holds no " + item);
        return slot;
    }

    /** The player's own slot that holds the item, or -1. */
    private static int menuSlotOf(final Minecraft client, final Item item) {
        for (final Slot slot : client.player.containerMenu.slots) {
            if (slot.container == client.player.getInventory() && slot.getItem().is(item)) {
                return slot.index;
            }
        }
        return -1;
    }

    private static Vec2 slotCentre(final ClientGameTestContext context, final int index) {
        final Vec2 corner = screenCorner(context);
        return context.computeOnClient(
                client -> {
                    final Slot slot = client.player.containerMenu.getSlot(index);
                    return new Vec2(
                            corner.x + slot.x + SLOT_CENTRE, corner.y + slot.y + SLOT_CENTRE);
                });
    }

    private static Vec2 screenCorner(final ClientGameTestContext context) {
        return context.computeOnClient(
                client ->
                        new Vec2(
                                (client.getWindow().getGuiScaledWidth() - SCREEN_WIDTH) / 2,
                                (client.getWindow().getGuiScaledHeight() - SCREEN_HEIGHT) / 2));
    }

    private static void holdSprint(final TestInput input) {
        input.holdKey(options -> options.keySprint);
        input.holdKey(options -> options.keyUp);
    }

    private static void releaseSprint(final TestInput input) {
        input.releaseKey(options -> options.keyUp);
        input.releaseKey(options -> options.keySprint);
    }

    private static void checkFood(final TestDedicatedServerContext server, final int food) {
        server.runOnServer(
                minecraftServer -> {
                    final int left = player(minecraftServer).getFoodData().getFoodLevel();
                    check(left == food, "The run must leave " + food + " food, left " + left);
                });
    }

    /** Waits until the client stands where the server put it, with the scene loaded and drawn. */
    private static void arrive(
            final ClientGameTestContext context,
            final Vec3 stand,
            final CameraType camera,
            final float pitch) {
        context.waitFor(
                client -> client.player.position().distanceTo(stand) < 0.01D, LOAD_TIMEOUT_TICKS);
        context.runOnClient(
                client -> {
                    client.options.setCameraType(camera);
                    client.player.setYBodyRot(NORTH);
                    client.player.yBodyRotO = NORTH;
                    client.gui.hud.getChat().clearMessages(false);
                    client.gui.hud.setOverlayMessage(Component.empty(), false);
                    client.player.getInventory().setSelectedSlot(PRODUCT_SLOT);
                });
        ClientGameTestPlayerActions.lookAt(
                context,
                stand.add(0.0D, eyeHeight(context), 0.0D)
                        .add(Vec3.directionFromRotation(pitch, NORTH)));
        ClientGameTestWaits.waitForRenderSettled(context, MOVED_IDLE_TICKS, LOAD_TIMEOUT_TICKS);
    }

    private static double eyeHeight(final ClientGameTestContext context) {
        return context.computeOnClient(client -> (double) client.player.getEyeHeight());
    }

    private static void startStage(
            final ClientGameTestContext context,
            final String id,
            final String title,
            final String subtitle) {
        ClientGameTestStages.markStage(stageId(id));
        ClientGameTestRecorder.showStep(context, stageId(id), title, subtitle);
    }

    private static void endStage(final ClientGameTestContext context, final String id) {
        ClientGameTestStages.endStage(context, stageId(id), HOLD_AFTER_END_TICKS);
    }

    private static String stageId(final String id) {
        return "ice_skates." + id;
    }

    /** A pause the film means: the picture may stand still while the viewer takes it in. */
    private static void rest(final ClientGameTestContext context, final int ticks) {
        ClientGameTestStages.hold(context, ticks);
    }

    private static Vec3 runStart(final int laneX) {
        return new Vec3(laneX + 0.5D, STAND_Y, RUN_Z);
    }

    private static BlockPos workshop(final int stripX) {
        return new BlockPos(stripX - WORKSHOP_SIDE, STAND_Y, WORKSHOP_Z);
    }

    private static Vec3 workshopStand(final int stripX) {
        return new Vec3(stripX + 0.5D, STAND_Y, WORKSHOP_STAND_Z);
    }

    private static BlockPos cauldron() {
        return new BlockPos(BLUE_ICE_X + WORKSHOP_SIDE, STAND_Y, WORKSHOP_Z);
    }

    private static BlockPos enchantingTable() {
        return new BlockPos(JUMP_X, STAND_Y, WORKSHOP_Z - 1);
    }

    private static Vec3 top(final BlockPos block) {
        return Vec3.atCenterOf(block).add(0.0D, 0.2D, 0.0D);
    }

    private static BlockState fullCauldron() {
        return Blocks.WATER_CAULDRON
                .defaultBlockState()
                .setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL);
    }

    /** A strip striped in quartz and black concrete, which shows the speed at a glance. */
    private static void strip(final ServerLevel level, final int x, final int farZ) {
        for (int z = STRIP_NEAR_Z; z >= farZ; z--) {
            final Block stripe =
                    Math.floorDiv(z, STRIPE_LENGTH) % 2 == 0
                            ? Blocks.SMOOTH_QUARTZ
                            : Blocks.CONCRETE.black();
            fill(level, x, STRIP_HALF_WIDTH, z, z, stripe);
        }
    }

    private static void lane(
            final ServerLevel level,
            final int x,
            final int nearZ,
            final int farZ,
            final Block block) {
        fill(level, x, LANE_HALF_WIDTH, nearZ, farZ, block);
    }

    private static void fill(
            final ServerLevel level,
            final int x,
            final int halfWidth,
            final int nearZ,
            final int farZ,
            final Block block) {
        for (final BlockPos pos :
                BlockPos.betweenClosed(
                        x - halfWidth, FLOOR_Y, farZ, x + halfWidth, FLOOR_Y, nearZ)) {
            level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static void reset(final ServerPlayer player) {
        final ServerLevel level = player.level();
        final Predicate<Entity> leftover =
                entity ->
                        entity instanceof Mob
                                || entity instanceof AbstractBoat
                                || entity instanceof ItemEntity
                                || entity instanceof ExperienceOrb;
        level.getEntities(player, PLATFORM, leftover).forEach(Entity::discard);
        player.getInventory().clearContent();
        player.getInventory().setSelectedSlot(PRODUCT_SLOT);
        player.setGameMode(GameType.SURVIVAL);
        player.setHealth(player.getMaxHealth());
        player.setExperienceLevels(0);
        player.setExperiencePoints(0);
        player.removeAllEffects();
        final CompoundTag food = new CompoundTag();
        food.putInt("foodLevel", FULL_FOOD);
        food.putFloat("foodExhaustionLevel", WALKED_EXHAUSTION);
        food.putFloat("foodSaturationLevel", 0.0F);
        player.getFoodData()
                .readAdditionalSaveData(
                        TagValueInput.create(
                                ProblemReporter.DISCARDING, player.registryAccess(), food));
    }

    private static void teleport(final ServerPlayer player, final Vec3 stand, final float pitch) {
        player.teleportTo(player.level(), stand.x, stand.y, stand.z, Set.of(), NORTH, pitch, true);
    }

    private static ServerPlayer player(final MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void command(final MinecraftServer server, final String command) {
        final CommandSourceStack source =
                server.createCommandSourceStack()
                        .withPermission(PermissionSet.ALL_PERMISSIONS)
                        .withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, command);
    }

    private static void check(final boolean condition, final String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
