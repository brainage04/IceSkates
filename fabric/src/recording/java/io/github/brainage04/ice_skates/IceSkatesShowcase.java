package io.github.brainage04.ice_skates;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.minecraftmodconventions.ClientGameTestCrafting;
import io.github.brainage04.minecraftmodconventions.ClientGameTestMouse;
import io.github.brainage04.minecraftmodconventions.ClientGameTestPlayerActions;
import io.github.brainage04.minecraftmodconventions.ClientGameTestRecorder;
import io.github.brainage04.minecraftmodconventions.ClientGameTestServers;
import io.github.brainage04.minecraftmodconventions.ClientGameTestStages;
import io.github.brainage04.minecraftmodconventions.ClientGameTestWaits;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.function.DoublePredicate;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.SharedConstants;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The film of Ice Skates' showcase. The same run is filmed in leather boots and then in skates, on
 * ice, on blue ice and on a road. Then the player crafts, dyes, washes, enchants and trims skates,
 * fights a wither skeleton with an iron sword and with each ice sword, and hits a husk while skating.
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

    /** From any place in the film the whole platform stays loaded, so no scene loads it again. */
    private static final int RENDER_DISTANCE = 32;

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

    private static final int FIGHT_FAR_Z = -24;
    private static final int ICE_FAR_Z = -160;
    private static final int PACKED_ICE_FROM_Z = -48;
    private static final int BLUE_ICE_FAR_Z = -320;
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
    private static final int BOOTS_RUN_TICKS = 50;
    private static final int ICE_RUN_TICKS = 90;
    private static final int BLUE_ICE_RUN_TICKS = 130;
    private static final int ROAD_RUN_TICKS = 70;
    private static final int STOPPING_TICKS = 25;
    private static final int SPEED_WINDOW_TICKS = 10;
    private static final int RUN_TIMEOUT_TICKS = 200;

    /** A sprint is 5.6 blocks/s on stone, and no faster than 5.8 on any ice. */
    private static final double SPRINT_LIMIT = 6.5D;

    /** Walking is 4.3 blocks/s on stone. */
    private static final double WALK_LIMIT = 5.0D;

    /** The least speed, in blocks/s, that each run must reach before its stage ends. */
    private static final double ICE_SPEED = 32.0D;

    private static final double BLUE_ICE_SPEED = 53.0D;
    private static final double JUMP_SPEED = 24.0D;
    private static final double ROAD_SPEED = 10.67D;
    private static final double SPEED_TOLERANCE = 0.5D;
    private static final double OFF_ICE_SPEED = 2.5D;

    /** Three quarters of the way to the next lost half drumstick, as after a short walk. */
    private static final float WALKED_EXHAUSTION = 3.0F;

    private static final int FULL_FOOD = 20;

    /** Where a workshop's block stands beside its strip's centre, and the player in front of it. */
    private static final int WORKSHOP_Z = 45;

    private static final int WORKSHOP_SIDE = 2;
    private static final double WORKSHOP_STAND_Z = WORKSHOP_Z + 1.3D;
    private static final int SHELF_RING = 2;

    private static final int PRODUCT_SLOT = 0;
    private static final int GRID_WIDTH = 3;
    private static final int FIRST_INVENTORY_MENU_SLOT = 10;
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

    /** Looking up a little puts the front camera above the player, looking down at the skates. */
    private static final float SHOW_PITCH = -12.0F;

    /** This look down keeps the crosshair on a skeleton from its first step into reach. */
    private static final float FIGHT_PITCH = 20.0F;

    private static final double FIGHT_Z = 8.5D;
    private static final double SKELETON_DISTANCE = 4.5D;
    private static final int KNOCKBACK_LEVEL = 2;
    private static final double HUSK_DISTANCE = 11.0D;
    private static final int FIGHT_TIMEOUT_TICKS = 200;

    private static final int WIDE_TURN_TICKS = 26;
    private static final int BEFORE_TICKS = 6;
    private static final int SMOKE_TICKS = 40;
    private static final int WAKING_TICKS = 18;
    private static final int LOOK_TICKS = 8;
    private static final int SHOWN_TICKS = 16;
    private static final int HOLD_AFTER_END_TICKS = 6;
    private static final int LOADED_IDLE_TICKS = 15;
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
        serverProperties.setProperty("view-distance", Integer.toString(RENDER_DISTANCE));
        return serverProperties;
    }

    /** Builds everything the film shows, before the client joins. */
    public static void buildStage(final MinecraftServer server) {
        final ServerLevel level = server.overworld();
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
                    final ItemStack stack = new ItemStack(ModItems.iceSkates());
                    stack.set(
                            DataComponents.TRIM,
                            new ArmorTrim(
                                    player.registryAccess()
                                            .lookupOrThrow(Registries.TRIM_MATERIAL)
                                            .getOrThrow(TrimMaterials.COPPER),
                                    player.registryAccess()
                                            .lookupOrThrow(Registries.TRIM_PATTERN)
                                            .getOrThrow(TrimPatterns.COAST)));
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

    /** Films the stages, in order. */
    public static void film(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        ClientGameTestStages.allowSettingForTake(
                context, "renderDistance", "Keep every strip loaded from the first scene on");
        ClientGameTestStages.allowSettingForTake(
                context, "cameraType", "Show the skates on the player's feet");
        context.runOnClient(
                client -> {
                    client.options.renderDistance().set(RENDER_DISTANCE);
                    // The server only sends chunks out to the render distance the client last told
                    // it.
                    client.options.broadcastOptions();
                });
        // Granted here, no scene stops for the experience of an advancement.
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

        bootsRun(
                context,
                server,
                ICE_X,
                "ice.off",
                "Leather boots on ice",
                "Vanilla behavior (sprinting is 5.4 blocks/s)");
        run(
                context,
                server,
                ICE_X,
                ModItems.iceSkates(),
                ICE_RUN_TICKS,
                "ice.on",
                "Ice Skates on ice",
                "Up to 40 blocks/s on ice and packed ice",
                speed -> speed > ICE_SPEED);
        bootsRun(
                context,
                server,
                BLUE_ICE_X,
                "blue_ice.off",
                "Leather boots on blue ice",
                "Vanilla behavior (sprinting is 5.7 blocks/s)");
        run(
                context,
                server,
                BLUE_ICE_X,
                ModItems.iceSkates(),
                BLUE_ICE_RUN_TICKS,
                "blue_ice.on",
                "Ice Skates on blue ice",
                "Up to 73 blocks/s",
                speed -> speed > BLUE_ICE_SPEED);
        jumpAndStop(context, server);
        bootsRun(
                context,
                server,
                ROAD_X,
                "road.off",
                "Leather boots on a road",
                "Vanilla behavior (sprinting is 5.6 blocks/s and costs hunger)");
        checkFood(server, FULL_FOOD - 1);
        run(
                context,
                server,
                ROAD_X,
                ModItems.rollerSkates(),
                ROAD_RUN_TICKS,
                "road.on",
                "Roller Skates on a road",
                "10.7 blocks/s on any block, and skating costs no hunger",
                speed -> Math.abs(speed - ROAD_SPEED) < SPEED_TOLERANCE);
        checkFood(server, FULL_FOOD);

        craftIceSkates(context, server);
        craftRollerSkates(context, server);
        dyeAndWash(context, server);
        enchant(context, server);
        trim(context, server);
        craftSword(context, server);

        fightSkeleton(
                context,
                server,
                Items.IRON_SWORD,
                4,
                "sword.iron",
                "Iron Sword",
                "Vanilla behavior (6 attack damage)");
        fightSkeleton(
                context,
                server,
                ModItems.iceSword(),
                2,
                "sword.ice",
                "Ice Sword",
                "10 attack damage, and it breaks after 2 hits");
        fightSkeleton(
                context,
                server,
                ModItems.packedIceSword(),
                2,
                "sword.packed_ice",
                "Packed Ice Sword",
                "12 attack damage, 18 durability");
        fightSkeleton(
                context,
                server,
                ModItems.blueIceSword(),
                1,
                "sword.blue_ice",
                "Blue Ice Sword",
                "14 attack damage, 162 durability: a critical hit takes 21");
        hitWhileSkating(context, server);
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
    }

    /** The run the skates are compared with: the same start, keys and camera, in leather boots. */
    private static void bootsRun(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int laneX,
            final String id,
            final String title,
            final String subtitle) {
        final int ticks = laneX == ROAD_X ? ROAD_RUN_TICKS : BOOTS_RUN_TICKS;
        run(
                context,
                server,
                laneX,
                Items.LEATHER_BOOTS,
                ticks,
                id,
                title,
                subtitle,
                speed -> speed > WALK_LIMIT && speed < SPRINT_LIMIT);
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
            final DoublePredicate expectedSpeed) {
        startRun(context, server, laneX, boots, id, title, subtitle);
        final TestInput input = context.getInput();
        holdSprint(input);
        try {
            context.waitTicks(ticks - SPEED_WINDOW_TICKS);
            checkSpeed(id, speed(context, server), expectedSpeed);
        } finally {
            releaseSprint(input);
        }
        endStage(context, id);
    }

    /** One run on ice skates: over a gap at full speed, and onto the floor, which stops them. */
    private static void jumpAndStop(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "jump";
        startRun(
                context,
                server,
                JUMP_X,
                ModItems.iceSkates(),
                id,
                "Ice Skates: jump and stop",
                "Jumps keep your speed, most other blocks slow you to 2 blocks/s");
        final TestInput input = context.getInput();
        holdSprint(input);
        try {
            context.waitFor(client -> client.player.getZ() < TAKE_OFF_Z, RUN_TIMEOUT_TICKS);
            input.holdKeyFor(
                    options -> options.keyJump, ClientGameTestPlayerActions.VISIBLE_PRESS_TICKS);
            context.waitFor(client -> client.player.getZ() < GAP_FAR_Z, RUN_TIMEOUT_TICKS);
            context.waitFor(client -> client.player.onGround(), RUN_TIMEOUT_TICKS);
            context.runOnClient(
                    client -> {
                        final Vec3 landed = client.player.position();
                        check(
                                landed.y > STAND_Y - 0.1D && landed.z > JUMP_ICE_END_Z,
                                "The skater must land on the ice behind the gap, landed at "
                                        + landed);
                        checkSpeed(
                                id,
                                client.player.getDeltaMovement().horizontalDistance()
                                        * SharedConstants.TICKS_PER_SECOND,
                                speed -> speed > JUMP_SPEED);
                    });
            context.waitFor(client -> client.player.getZ() < JUMP_ICE_END_Z, RUN_TIMEOUT_TICKS);
            context.waitTicks(STOPPING_TICKS - SPEED_WINDOW_TICKS);
            checkSpeed(id, speed(context, server), speed -> speed > 0.0D && speed < OFF_ICE_SPEED);
        } finally {
            releaseSprint(input);
        }
        endStage(context, id);
    }

    private static void startRun(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int laneX,
            final Item boots,
            final String id,
            final String title,
            final String subtitle) {
        server.runOnServer(minecraftServer -> prepareRun(minecraftServer, laneX, boots));
        arrive(context, runStart(laneX), CameraType.THIRD_PERSON_BACK, RUN_PITCH);
        context.waitFor(
                client -> client.player.getItemBySlot(EquipmentSlot.FEET).is(boots),
                LOAD_TIMEOUT_TICKS);
        startStage(context, id, title, subtitle);
    }

    private static void prepareRun(
            final MinecraftServer server, final int laneX, final Item boots) {
        final ServerPlayer player = player(server);
        reset(player);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
        teleport(player, runStart(laneX), RUN_PITCH);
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
                "3 sticks and 3 iron ingots per blade, and leather boots or 4 leather",
                new ItemStack(Items.STICK, 6),
                new ItemStack(Items.IRON_INGOT, 6),
                new ItemStack(Items.LEATHER_BOOTS));
        spread(context, Items.STICK, List.of(1, 2, 3));
        spread(context, Items.IRON_INGOT, List.of(6, 5, 4));
        takeAll(context, ModItems.iceSkateBlades(), 2);
        place(context, Items.LEATHER_BOOTS, List.of(2));
        place(context, ModItems.iceSkateBlades(), List.of(4, 6));
        takeAndClose(context, ModItems.iceSkates());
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
                "4 leather, 4 iron ingots and a stick per wheel, and leather boots or 4 leather",
                new ItemStack(Items.STICK, 2),
                new ItemStack(Items.IRON_INGOT, 8),
                new ItemStack(Items.LEATHER, 8),
                new ItemStack(Items.LEATHER, 4));
        ClientGameTestCrafting.clickSlot(
                context, menuSlotOf(context, Items.STICK), InputConstants.MOUSE_BUTTON_LEFT);
        ClientGameTestCrafting.clickSlot(context, 5, InputConstants.MOUSE_BUTTON_LEFT);
        spread(context, Items.IRON_INGOT, List.of(2, 4, 8, 6));
        spread(context, Items.LEATHER, List.of(3, 1, 7, 9));
        takeAll(context, ModItems.rollerSkateWheels(), 2);
        place(context, Items.LEATHER, List.of(1, 4, 6, 3));
        place(context, ModItems.rollerSkateWheels(), List.of(7, 9));
        takeAndClose(context, ModItems.rollerSkates());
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
                "Any dye in a crafting table, water in a cauldron",
                new ItemStack(ModItems.iceSkates()),
                new ItemStack(Items.DYE.red()));
        place(context, ModItems.iceSkates(), List.of(4));
        place(context, Items.DYE.red(), List.of(5));
        takeAndClose(context, ModItems.iceSkates());
        context.runOnClient(
                client ->
                        check(
                                client.player.getMainHandItem().has(DataComponents.DYED_COLOR),
                                "The skates must be dyed"));
        rest(context, SHOWN_TICKS);
        ClientGameTestPlayerActions.turnTowards(context, top(cauldron()), WIDE_TURN_TICKS);
        ClientGameTestPlayerActions.requireLookingAtBlock(context, cauldron());
        ClientGameTestPlayerActions.click(context, options -> options.keyUse);
        context.waitFor(
                client ->
                        client.player.getMainHandItem().is(ModItems.iceSkates())
                                && !client.player.getMainHandItem().has(DataComponents.DYED_COLOR),
                ACTION_TIMEOUT_TICKS);
        rest(context, SHOWN_TICKS);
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
                "Every enchantment for boots fits",
                new ItemStack(ModItems.iceSkates()),
                new ItemStack(Items.LAPIS_LAZULI, ENCHANTING_LAPIS));
        move(context, ModItems.iceSkates(), 0);
        move(context, Items.LAPIS_LAZULI, 1);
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
        ClientGameTestMouse.click(
                context, slotCentre(context, PRODUCT_SLOT), InputConstants.MOUSE_BUTTON_LEFT);
        close(context, ModItems.iceSkates());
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
                "Every armor trim fits, and skates protect like iron boots",
                new ItemStack(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE),
                new ItemStack(ModItems.iceSkates()),
                copper);
        move(context, Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, 0);
        move(context, ModItems.iceSkates(), 1);
        move(context, Items.COPPER_INGOT, 2);
        waitForSlot(context, SMITHING_RESULT_SLOT, ModItems.iceSkates());
        rest(context, LOOK_TICKS);
        ClientGameTestCrafting.clickSlot(
                context, SMITHING_RESULT_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        close(context, ModItems.iceSkates());
        final Vec3 stand = workshopStand(ROAD_X);
        ClientGameTestPlayerActions.turnTowards(
                context, stand.add(0.0D, 2.7D, -5.0D), WIDE_TURN_TICKS);
        ClientGameTestPlayerActions.click(context, options -> options.keyUse);
        context.waitFor(
                client -> client.player.getItemBySlot(EquipmentSlot.FEET).has(DataComponents.TRIM),
                ACTION_TIMEOUT_TICKS);
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        rest(context, 2 * SHOWN_TICKS);
        endStage(context, id);
    }

    private static void craftSword(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "craft.sword";
        openCraftingTable(
                context,
                server,
                ICE_X,
                id,
                "Craft an ice sword",
                "A stick and 2 ice, packed ice or blue ice",
                new ItemStack(Items.BLUE_ICE, 2),
                new ItemStack(Items.STICK));
        place(context, Items.BLUE_ICE, List.of(2, 5));
        place(context, Items.STICK, List.of(8));
        takeAndClose(context, ModItems.blueIceSword());
        endStage(context, id);
    }

    /** The player kills the same skeleton with {@code hits} fully charged hits. */
    private static void fightSkeleton(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final Item sword,
            final int hits,
            final String id,
            final String title,
            final String subtitle) {
        final Vec3 stand = new Vec3(FIGHT_X + 0.5D, STAND_Y, FIGHT_Z);
        final int skeletonId =
                server.computeOnServer(
                        minecraftServer -> {
                            final ServerPlayer player = player(minecraftServer);
                            reset(player);
                            player.getInventory().setItem(PRODUCT_SLOT, new ItemStack(sword));
                            teleport(player, stand, FIGHT_PITCH);
                            return spawn(
                                    player.level(),
                                    EntityTypes.WITHER_SKELETON,
                                    stand.add(0.0D, 0.0D, -SKELETON_DISTANCE));
                        });
        arrive(context, stand, CameraType.FIRST_PERSON, FIGHT_PITCH);
        context.waitFor(
                client ->
                        client.level.getEntity(skeletonId) != null
                                && client.player.getMainHandItem().is(sword)
                                && isCharged(client),
                LOAD_TIMEOUT_TICKS);
        // The last skeleton's smoke clears, and this one wakes up, before the cut.
        context.waitTicks(SMOKE_TICKS);
        server.runOnServer(minecraftServer -> wake(minecraftServer, skeletonId));
        context.waitTicks(WAKING_TICKS);
        startStage(context, id, title, subtitle);
        for (int hit = 1; hit <= hits; hit++) {
            context.waitFor(
                    client -> isInReach(client, skeletonId) && isCharged(client),
                    FIGHT_TIMEOUT_TICKS);
            if (hits == 1) {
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
            ClientGameTestPlayerActions.attackEntity(context, skeletonId);
            final int landed = hit;
            ClientGameTestWaits.waitForServer(
                    context,
                    server,
                    minecraftServer -> {
                        final Entity skeleton = minecraftServer.overworld().getEntity(skeletonId);
                        final boolean dead = skeleton == null || !((Mob) skeleton).isAlive();
                        check(
                                !dead || landed == hits,
                                title + " killed the skeleton with hit " + landed);
                        return landed == hits
                                ? dead
                                : ((Mob) skeleton).getHealth()
                                        < ((Mob) skeleton).getMaxHealth()
                                                * (hits - landed + 0.5F)
                                                / hits;
                    },
                    ACTION_TIMEOUT_TICKS,
                    title + " needs " + hits + " hits, and hit " + hit + " lands");
        }
        rest(context, SHOWN_TICKS);
        server.runOnServer(
                minecraftServer ->
                        check(
                                player(minecraftServer).getMainHandItem().isEmpty()
                                        == (sword == ModItems.iceSword()),
                                "Only the Ice Sword breaks in this fight, held "
                                        + player(minecraftServer).getMainHandItem()));
        endStage(context, id);
    }

    /** The skater hits a husk in passing, which earns an advancement of the mod. */
    private static void hitWhileSkating(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final String id = "advancement";
        final int huskId =
                server.computeOnServer(
                        minecraftServer -> {
                            prepareRun(minecraftServer, ICE_X, ModItems.iceSkates());
                            final ServerPlayer player = player(minecraftServer);
                            final ItemStack sword = new ItemStack(ModItems.blueIceSword());
                            // Without it the skater runs into the husk it has just hit.
                            sword.enchant(
                                    player.registryAccess()
                                            .lookupOrThrow(Registries.ENCHANTMENT)
                                            .getOrThrow(Enchantments.KNOCKBACK),
                                    KNOCKBACK_LEVEL);
                            player.getInventory().setItem(PRODUCT_SLOT, sword);
                            command(
                                    minecraftServer,
                                    "advancement revoke @a only ice_skates:skate_and_run");
                            player.getAdvancements()
                                    .setSelectedTab(advancement(minecraftServer, "root"));
                            return spawn(
                                    player.level(),
                                    EntityTypes.HUSK,
                                    runStart(ICE_X).add(0.0D, 0.0D, -HUSK_DISTANCE));
                        });
        arrive(context, runStart(ICE_X), CameraType.FIRST_PERSON, 0.0F);
        context.waitFor(
                client ->
                        client.level.getEntity(huskId) != null
                                && client.player
                                        .getItemBySlot(EquipmentSlot.FEET)
                                        .is(ModItems.iceSkates())
                                && isCharged(client),
                LOAD_TIMEOUT_TICKS);
        // A mob without its AI takes no knockback.
        server.runOnServer(minecraftServer -> wake(minecraftServer, huskId));
        startStage(
                context, id, "Fight on skates", "Hits and kills while skating earn advancements");
        final TestInput input = context.getInput();
        holdSprint(input);
        try {
            context.waitFor(client -> isInReach(client, huskId), RUN_TIMEOUT_TICKS);
            ClientGameTestPlayerActions.attackEntity(context, huskId);
            ClientGameTestWaits.waitForServer(
                    context,
                    server,
                    minecraftServer -> {
                        final Mob husk = (Mob) minecraftServer.overworld().getEntity(huskId);
                        return husk != null && husk.getHealth() < husk.getMaxHealth();
                    },
                    ACTION_TIMEOUT_TICKS,
                    "the hit lands");
        } finally {
            releaseSprint(input);
        }
        context.waitTicks(SHOWN_TICKS);
        context.getInput().pressKey(options -> options.keyAdvancements);
        context.waitForScreen(AdvancementsScreen.class);
        rest(context, 2 * SHOWN_TICKS);
        server.runOnServer(
                minecraftServer ->
                        check(
                                player(minecraftServer)
                                        .getAdvancements()
                                        .getOrStartProgress(
                                                advancement(minecraftServer, "skate_and_run"))
                                        .isDone(),
                                "The hit must earn Skate and Run"));
        endStage(context, id);
        context.setScreen(() -> null);
    }

    private static AdvancementHolder advancement(final MinecraftServer server, final String name) {
        return server.getAdvancements()
                .get(Identifier.fromNamespaceAndPath("ice_skates", name));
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
        mob.setPersistenceRequired();
        check(level.addFreshEntity(mob), "Failed to spawn " + type);
        return mob.getId();
    }

    private static void wake(final MinecraftServer server, final int mobId) {
        final Mob mob = (Mob) server.overworld().getEntity(mobId);
        mob.setNoAi(false);
        mob.setTarget(player(server));
    }

    private static void openCraftingTable(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int stripX,
            final String id,
            final String title,
            final String subtitle,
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
                stock);
    }

    /** Starts a stage in front of a workshop block, and right clicks that block. */
    private static void openWorkshop(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int stripX,
            final BlockPos block,
            final Class<? extends Screen> screen,
            final String id,
            final String title,
            final String subtitle,
            final ItemStack... stock) {
        final Vec3 stand = workshopStand(stripX);
        server.runOnServer(
                minecraftServer -> {
                    final ServerPlayer player = player(minecraftServer);
                    reset(player);
                    if (screen == EnchantmentScreen.class) {
                        player.setExperienceLevels(ENCHANTING_LEVELS);
                    }
                    int slot = Inventory.getSelectionSize();
                    for (final ItemStack stack : stock) {
                        player.getInventory().setItem(slot++, stack);
                    }
                    teleport(player, stand, 0.0F);
                });
        arrive(context, stand, CameraType.FIRST_PERSON, 0.0F);
        ClientGameTestPlayerActions.lookAt(context, top(block));
        startStage(context, id, title, subtitle);
        rest(context, BEFORE_TICKS);
        ClientGameTestPlayerActions.requireLookingAtBlock(context, block);
        ClientGameTestPlayerActions.click(context, options -> options.keyUse);
        context.waitForScreen(screen);
        context.waitFor(
                client -> menuSlotOf(client, stock[stock.length - 1].getItem()) >= 0,
                ACTION_TIMEOUT_TICKS);
    }

    /** Puts one item of a stack in each of these grid slots, by a right-click drag. */
    private static void place(
            final ClientGameTestContext context, final Item item, final List<Integer> cells) {
        ClientGameTestCrafting.fillGrid(context, List.of(cells), menuSlotOf(context, item));
    }

    /** Splits a whole stack evenly over these grid slots, by a left-click drag along them. */
    private static void spread(
            final ClientGameTestContext context, final Item item, final List<Integer> cells) {
        ClientGameTestCrafting.clickSlot(
                context, menuSlotOf(context, item), InputConstants.MOUSE_BUTTON_LEFT);
        final List<Vec2> path = cells.stream().map(cell -> slotCentre(context, cell)).toList();
        ClientGameTestMouse.glideTo(context, path.getFirst());
        ClientGameTestMouse.drag(context, path, InputConstants.MOUSE_BUTTON_LEFT);
    }

    /** Clicks the crafted item until the grid is empty, and puts the stack in the inventory. */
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
        ClientGameTestCrafting.clickSlot(
                context, FIRST_INVENTORY_MENU_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        waitForSlot(context, FIRST_INVENTORY_MENU_SLOT, item);
    }

    private static void takeAndClose(final ClientGameTestContext context, final Item item) {
        waitForSlot(context, 0, item);
        rest(context, LOOK_TICKS);
        ClientGameTestCrafting.takeResult(context);
        close(context, item);
    }

    /** Closes the screen, which puts the item on the cursor into the first free slot. */
    private static void close(final ClientGameTestContext context, final Item carried) {
        context.waitFor(
                client -> client.player.containerMenu.getCarried().is(carried),
                ACTION_TIMEOUT_TICKS);
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(
                client ->
                        client.gui.screen() == null && client.player.getMainHandItem().is(carried),
                ACTION_TIMEOUT_TICKS);
    }

    private static void waitForSlot(
            final ClientGameTestContext context, final int slot, final Item item) {
        context.waitFor(
                client -> client.player.containerMenu.getSlot(slot).getItem().is(item),
                ACTION_TIMEOUT_TICKS);
    }

    /** Moves a whole stack from the inventory to a slot of the open menu, with two clicks. */
    private static void move(final ClientGameTestContext context, final Item item, final int slot) {
        ClientGameTestCrafting.clickSlot(
                context, menuSlotOf(context, item), InputConstants.MOUSE_BUTTON_LEFT);
        ClientGameTestCrafting.clickSlot(context, slot, InputConstants.MOUSE_BUTTON_LEFT);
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

    /** The player's speed on the server in blocks/s, measured over the next few ticks. */
    private static double speed(
            final ClientGameTestContext context, final TestDedicatedServerContext server) {
        final double from = context.computeOnClient(client -> client.player.getZ());
        context.waitTicks(SPEED_WINDOW_TICKS);
        final double to = context.computeOnClient(client -> client.player.getZ());
        server.runOnServer(
                minecraftServer ->
                        check(
                                Math.abs(player(minecraftServer).getZ() - to) < 5.0D,
                                "The server must agree with where the client skates"));
        return (from - to) * SharedConstants.TICKS_PER_SECOND / SPEED_WINDOW_TICKS;
    }

    private static void checkSpeed(
            final String id, final double speed, final DoublePredicate expected) {
        LOGGER.info("{}: {} blocks/s", id, speed);
        check(expected.test(speed), id + " ran at " + speed + " blocks/s");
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
