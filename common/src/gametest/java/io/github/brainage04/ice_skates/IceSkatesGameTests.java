package io.github.brainage04.ice_skates;

import com.mojang.logging.LogUtils;
import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.ice_skates.util.PlayerUtils;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public final class IceSkatesGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Horizontal speed of the skater when it jumps, small enough to stay over the 3x3 floor. */
    private static final double TAKE_OFF_SPEED = 0.1;

    /** The most ticks one jump is followed; a jump lands after about twelve. */
    private static final int MAX_JUMP_TICKS = 20;

    /**
     * Ticks of the thrust phase: the throttle carries the skater fast, so it stops before the
     * test's walls.
     */
    private static final int THRUST_TICKS = 8;

    /** Airborne ticks a jump must give the checks, so a landing cannot hide a missing one. */
    private static final int MIN_AIRBORNE_TICKS = 6;

    private static final double SPEED_TOLERANCE = 1.0E-4;

    private static final BlockPos GROUND_CELL = new BlockPos(2, 2, 2);
    private static final BlockPos LADDER_CELL = GROUND_CELL.south();

    private static final BiConsumer<GameTestHelper, Player> GROUND_LADDER =
            (context, player) -> {
                context.setBlock(GROUND_CELL, Blocks.LADDER);
                player.setJumping(true);
            };

    private static final BiConsumer<GameTestHelper, Player> ARRIVE =
            (context, player) -> {
                context.setBlock(LADDER_CELL.south(), Blocks.STONE);
                context.setBlock(LADDER_CELL, Blocks.LADDER);
                player.setDeltaMovement(new Vec3(0, 0, 2));
            };

    /** A cell above the 3x3 floor, where the yield test puts the skater in the air. */
    private static final BlockPos AIR_CELL = new BlockPos(2, 3, 2);

    /**
     * A ceiling the skater in the air cell hits head first when it rises at the fall test's speed.
     */
    private static final BlockPos CEILING_CELL = new BlockPos(2, 5, 2);

    private static final int LEVITATION_TICKS = 100;

    /** `FoodData.tick` heals a player with saturation every ten ticks. */
    private static final int SATURATED_HEALING_TICKS = 10;

    /** Upward speed and tick count of the fall test: the player stays clear of the floor. */
    private static final double FALL_START_SPEED = 0.3;

    private static final int FALL_TICKS = 4;

    /** Vanilla's vertical drag on a falling player, {@code LivingEntity.getAirDrag}. */
    private static final double VERTICAL_AIR_DRAG = 0.98;

    private static final int OPENED_CHESTS = 1000;
    private static final int MIN_CHESTS_WITH_BLADES = 70;
    private static final int MAX_CHESTS_WITH_BLADES = 130;
    private static final double COAST_SPEED = 0.2;

    private IceSkatesGameTests() {}

    public static void skatesAndSwordsAreRegisteredWithDyeRecipes(final GameTestHelper context) {
        requireItem(ModItems.iceSkates(), "ice skates");
        requireItem(ModItems.rollerSkates(), "roller skates");
        requireItem(ModItems.iceSword(), "ice sword");
        requireItem(ModItems.packedIceSword(), "packed ice sword");
        requireItem(ModItems.blueIceSword(), "blue ice sword");
        verifyItemData(context, ModItems.iceSkates(), "ice_skates_dyed");
        verifyItemData(context, ModItems.rollerSkates(), "roller_skates_dyed");

        final ServerPlayer player = newPlayer(context, ModItems.iceSkates());
        verifySkatingMovement(player);
        context.succeed();
    }

    public static void skatingControlsAndFriction(final GameTestHelper context) {
        final ServerPlayer player = (ServerPlayer) context.makeMockServerPlayer(GameType.CREATIVE);
        context.runBeforeTestEnd(player::discard);
        player.setNoGravity(true);
        for (Item skates : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(skates));
            resetPlayer(context, player, Blocks.STONE);
            player.travel(new Vec3(0, 0, 1));
            final Vec3 forward = player.getDeltaMovement();
            context.assertTrue(
                    forward.z > 0 && Math.abs(forward.x) < 0.00001, "Forward follows player yaw");

            resetPlayer(context, player, Blocks.STONE);
            player.travel(new Vec3(1, 0, 1));
            context.assertTrue(
                    Math.abs(
                                    player.getDeltaMovement().horizontalDistance()
                                            - forward.horizontalDistance())
                            < 0.00001,
                    "Diagonal input must not skate faster");

            resetPlayer(context, player, Blocks.STONE);
            player.setYRot(90);
            player.travel(new Vec3(0, 0, 1));
            context.assertTrue(
                    player.getDeltaMovement().x < 0
                            && Math.abs(player.getDeltaMovement().z) < 0.00001,
                    "Forward rotates with player yaw");

            resetPlayer(context, player, Blocks.STONE);
            player.travel(new Vec3(0, 0, -1));
            context.assertTrue(player.getDeltaMovement().z < 0, "Backward input reverses movement");

            final double stone = coast(context, player, Blocks.STONE);
            final double ice = coast(context, player, Blocks.ICE);
            final double blueIce = coast(context, player, Blocks.BLUE_ICE);
            if (skates == ModItems.iceSkates()) {
                context.assertTrue(
                        stone < ice && ice < blueIce,
                        "Ice skates preserve surface friction differences");
            } else {
                context.assertTrue(
                        Math.abs(stone - ice) < 0.00001 && Math.abs(ice - blueIce) < 0.00001,
                        "Roller skates use the same friction across surfaces");
            }
        }
        context.succeed();
    }

    /**
     * A skater that leaves the ground by a jump keeps its skating physics in the air: the speed
     * decays by the friction of the surface it left, and the throttle adds the skating
     * acceleration. Each line of the log is one tick of the jump: the speed, whether the player
     * stood on the ground when the tick began, and the vertical speed.
     */
    public static void skatersKeepSkatingPhysicsInTheAir(final GameTestHelper context) {
        final ServerPlayer player = (ServerPlayer) context.makeMockServerPlayer(GameType.SURVIVAL);
        context.runBeforeTestEnd(player::discard);
        for (Skate skate :
                List.of(
                        new Skate(ModItems.iceSkates(), Blocks.BLUE_ICE),
                        new Skate(ModItems.rollerSkates(), Blocks.STONE))) {
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(skate.item()));
            final float friction =
                    skate.item() == ModItems.iceSkates()
                            ? skate.surface().getFriction()
                            : PlayerUtils.ROLLER_SKATE_FRICTION;

            final List<Tick> coast = jump(context, player, skate, Vec3.ZERO, MAX_JUMP_TICKS);
            logJump(skate, "coast", coast);
            final List<Tick> airborne = airborneTicks(coast);
            context.assertTrue(
                    airborne.size() >= MIN_AIRBORNE_TICKS,
                    skate.name() + " jump must give " + MIN_AIRBORNE_TICKS + " airborne ticks");
            for (Tick tick : airborne) {
                context.assertTrue(
                        Math.abs(tick.speed() - tick.before() * friction) < SPEED_TOLERANCE,
                        skate.name()
                                + " must keep friction "
                                + friction
                                + " in the air, speed went "
                                + tick.before()
                                + " to "
                                + tick.speed());
            }

            final List<Tick> thrust = jump(context, player, skate, new Vec3(0, 0, 1), THRUST_TICKS);
            logJump(skate, "thrust", thrust);
            for (Tick tick : airborneTicks(thrust)) {
                context.assertTrue(
                        Math.abs(
                                        tick.speed()
                                                - (tick.before() * friction
                                                        + PlayerUtils.SKATE_ACCELERATION))
                                < SPEED_TOLERANCE,
                        skate.name()
                                + " must add the skating acceleration in the air, speed went "
                                + tick.before()
                                + " to "
                                + tick.speed());
            }

            Tick previous = null;
            for (Tick tick : coast) {
                if (previous != null && !tick.onGroundBefore() && !tick.onGroundAfter()) {
                    final double gravity = player.getGravity();
                    context.assertTrue(
                            Math.abs(
                                            tick.vertical()
                                                    - (previous.vertical() - gravity)
                                                            * VERTICAL_AIR_DRAG)
                                    < SPEED_TOLERANCE,
                            skate.name() + " must fall by vanilla's gravity and air drag");
                }
                previous = tick;
            }
            final double launch = coast(context, player, skate.surface());
            player.setOnGround(false);
            player.getAttribute(Attributes.AIR_DRAG_MODIFIER).setBaseValue(2);
            player.travel(Vec3.ZERO);
            final double expected = launch * friction * LivingEntity.BASE_HORIZONTAL_AIR_DRAG;
            context.assertTrue(
                    Math.abs(player.getDeltaMovement().x - expected) < SPEED_TOLERANCE,
                    skate.name() + " must respond to a change in air drag after takeoff");
            player.getAttribute(Attributes.AIR_DRAG_MODIFIER).setBaseValue(1);
        }
        context.succeed();
    }

    /**
     * A skater that left the ground skating moves as the same player in ordinary boots would once
     * something else takes over the movement in the air: creative flight, gliding, a ladder,
     * levitation and a mount.
     */
    public static void skatingYieldsToOtherMovementInTheAir(final GameTestHelper context) {
        record Takeover(String name, Consumer<Player> apply) {}
        final List<Takeover> takeovers =
                List.of(
                        new Takeover(
                                "Creative flight", player -> player.getAbilities().flying = true),
                        new Takeover("Gliding", Player::startFallFlying),
                        new Takeover(
                                "A ladder", player -> context.setBlock(AIR_CELL, Blocks.LADDER)),
                        new Takeover(
                                "Levitation",
                                player ->
                                        player.addEffect(
                                                new MobEffectInstance(
                                                        MobEffects.LEVITATION, LEVITATION_TICKS))),
                        new Takeover(
                                "A mount",
                                player -> {
                                    final Entity pig =
                                            context.spawn(
                                                    EntityTypes.PIG,
                                                    new BlockPos(
                                                            AIR_CELL.getX(), 1, AIR_CELL.getZ()));
                                    player.startRiding(pig, true, false);
                                }));
        final List<String> differing = new ArrayList<>();
        for (Takeover takeover : takeovers) {
            final Vec3 skating = airTravel(context, ModItems.iceSkates(), takeover.apply());
            final Vec3 boots = airTravel(context, Items.IRON_BOOTS, takeover.apply());
            LOGGER.info("IceSkatesAir {} skates {} boots {}", takeover.name(), skating, boots);
            if (skating.distanceTo(boots) >= SPEED_TOLERANCE) {
                differing.add(takeover.name());
            }
            context.setBlock(AIR_CELL, Blocks.AIR);
        }
        context.assertTrue(
                differing.isEmpty(),
                "Skates must yield to the takeover, but did not for " + differing);
        context.succeed();
    }

    /**
     * A skater standing on ice moves as the same player in ordinary boots would when it climbs a
     * ladder, levitates or flies creatively.
     */
    public static void skatingYieldsToOtherMovementOnTheGround(final GameTestHelper context) {
        final Vec3 flying =
                assertGroundTravelMatchesBoots(
                        context,
                        "creative flight",
                        (test, player) -> player.getAbilities().flying = true);
        final Vec3 climbing = assertGroundTravelMatchesBoots(context, "a ladder", GROUND_LADDER);
        context.setBlock(GROUND_CELL, Blocks.AIR);
        final Vec3 levitating =
                assertGroundTravelMatchesBoots(
                        context,
                        "levitation",
                        (test, player) ->
                                player.addEffect(
                                        new MobEffectInstance(
                                                MobEffects.LEVITATION, LEVITATION_TICKS)));
        final Vec3 arriving =
                assertGroundTravelMatchesBoots(context, "arriving at a ladder", ARRIVE);
        context.setBlock(LADDER_CELL, Blocks.AIR);
        context.setBlock(LADDER_CELL.south(), Blocks.AIR);
        context.assertTrue(flying.horizontalDistance() > 0, "A flying skater must move");
        context.assertTrue(climbing.y > 0, "A jumping skater must climb a ladder");
        context.assertTrue(arriving.y > 0, "A skater must climb a ladder it skates into");
        context.assertTrue(levitating.y > 0, "A levitating skater must rise");
        context.succeed();
    }

    private static Vec3 assertGroundTravelMatchesBoots(
            final GameTestHelper context,
            final String name,
            final BiConsumer<GameTestHelper, Player> takeover) {
        final Vec3 skating = groundTravel(context, ModItems.iceSkates(), takeover);
        final Vec3 rolling = groundTravel(context, ModItems.rollerSkates(), takeover);
        final Vec3 boots = groundTravel(context, Items.IRON_BOOTS, takeover);
        LOGGER.info("IceSkatesGround {} ice {} roller {} boots {}", name, skating, rolling, boots);
        context.assertTrue(
                skating.distanceTo(boots) < SPEED_TOLERANCE,
                "Ice skates must yield to " + name + " on the ground");
        context.assertTrue(
                rolling.distanceTo(boots) < SPEED_TOLERANCE,
                "Roller skates must yield to " + name + " on the ground");
        return skating;
    }

    private static Vec3 groundTravel(
            final GameTestHelper context,
            final Item boots,
            final BiConsumer<GameTestHelper, Player> takeover) {
        final Player player = context.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
        resetPlayer(context, player, Blocks.BLUE_ICE);
        player.setDeltaMovement(new Vec3(0, 0, TAKE_OFF_SPEED));
        takeover.accept(context, player);
        player.travel(Vec3.ZERO);
        return player.getDeltaMovement();
    }

    /**
     * A skater's rise and fall is the same player's in ordinary boots: vanilla moves first and
     * applies gravity and the vertical air drag after, so a jump keeps its height and its landing
     * tick. Each entry is the player's height and vertical speed after one tick in the air.
     */
    public static void skatersFallAsVanillaDoes(final GameTestHelper context) {
        assertFallMatchesBoots(context, "open air", player -> {});
        context.setBlock(CEILING_CELL, Blocks.STONE);
        assertFallMatchesBoots(
                context,
                "a ceiling with slow falling",
                player ->
                        player.addEffect(
                                new MobEffectInstance(MobEffects.SLOW_FALLING, LEVITATION_TICKS)));
        context.setBlock(CEILING_CELL, Blocks.AIR);

        final List<Double> boots = jumpHeights(context, Items.IRON_BOOTS);
        for (Item skates : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
            final List<Double> skating = jumpHeights(context, skates);
            LOGGER.info("IceSkatesJump {} skates {} boots {}", skates, skating, boots);
            for (int i = 0; i < boots.size(); i++) {
                context.assertTrue(
                        Math.abs(skating.get(i) - boots.get(i)) < SPEED_TOLERANCE,
                        "Tick " + i + " of a jump in " + skates + " must match ordinary boots");
            }
        }
        context.succeed();
    }

    private static List<Double> jumpHeights(final GameTestHelper context, final Item boots) {
        final Player player = context.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
        resetPlayer(context, player, Blocks.BLUE_ICE);
        player.jumpFromGround();
        final List<Double> heights = new ArrayList<>();
        for (int i = 0; i < FALL_TICKS; i++) {
            player.travel(Vec3.ZERO);
            heights.add(player.getY());
        }
        return heights;
    }

    private static void assertFallMatchesBoots(
            final GameTestHelper context, final String name, final Consumer<Player> setup) {
        final List<Vec3> skating = fall(context, ModItems.iceSkates(), setup);
        final List<Vec3> boots = fall(context, Items.IRON_BOOTS, setup);
        LOGGER.info("IceSkatesAir fall {} skates {} boots {}", name, skating, boots);
        for (int i = 0; i < skating.size(); i++) {
            context.assertTrue(
                    skating.get(i).distanceTo(boots.get(i)) < SPEED_TOLERANCE,
                    "Tick " + i + " of the fall in " + name + " must match ordinary boots");
        }
    }

    private static List<Vec3> fall(
            final GameTestHelper context, final Item boots, final Consumer<Player> setup) {
        final Player player = playerInAir(context, boots);
        setup.accept(player);
        player.setDeltaMovement(new Vec3(0, FALL_START_SPEED, TAKE_OFF_SPEED));
        final List<Vec3> ticks = new ArrayList<>();
        for (int i = 0; i < FALL_TICKS; i++) {
            player.travel(Vec3.ZERO);
            ticks.add(new Vec3(player.getY(), player.getDeltaMovement().y, 0));
        }
        return ticks;
    }

    /**
     * One tick in the air after one skating tick on blue ice, with the takeover applied, in the
     * given boots.
     */
    private static Vec3 airTravel(
            final GameTestHelper context, final Item boots, final Consumer<Player> takeover) {
        final Player player = playerInAir(context, boots);
        takeover.accept(player);
        player.travel(Vec3.ZERO);
        return player.getDeltaMovement();
    }

    /** A player in the given boots who skated one tick on blue ice and is now above it. */
    private static Player playerInAir(final GameTestHelper context, final Item boots) {
        final Player player = context.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
        resetPlayer(context, player, Blocks.BLUE_ICE);
        player.setDeltaMovement(new Vec3(0, 0, TAKE_OFF_SPEED));
        player.travel(Vec3.ZERO);

        player.setPos(context.absoluteVec(Vec3.atBottomCenterOf(AIR_CELL)));
        player.setOnGround(false);
        player.setDeltaMovement(new Vec3(0, 0, TAKE_OFF_SPEED));
        return player;
    }

    private record Skate(Item item, Block surface) {
        String name() {
            return this.item == ModItems.iceSkates() ? "Ice skates" : "Roller skates";
        }
    }

    private record Tick(
            boolean onGroundBefore,
            boolean onGroundAfter,
            double before,
            double speed,
            double vertical) {}

    private static List<Tick> jump(
            final GameTestHelper context,
            final ServerPlayer player,
            final Skate skate,
            final Vec3 input,
            final int maxTicks) {
        resetPlayer(context, player, skate.surface());
        player.setDeltaMovement(new Vec3(0, 0, TAKE_OFF_SPEED));
        player.jumpFromGround();
        final List<Tick> ticks = new ArrayList<>();
        for (int i = 0; i < maxTicks; i++) {
            final boolean onGround = player.onGround();
            final double before = player.getDeltaMovement().horizontalDistance();
            player.travel(input);
            final Vec3 after = player.getDeltaMovement();
            ticks.add(
                    new Tick(
                            onGround,
                            player.onGround(),
                            before,
                            after.horizontalDistance(),
                            after.y));
            if (player.onGround() && i > 0) {
                break;
            }
        }
        return ticks;
    }

    private static List<Tick> airborneTicks(final List<Tick> ticks) {
        return ticks.stream().filter(tick -> !tick.onGroundBefore()).toList();
    }

    private static void logJump(final Skate skate, final String label, final List<Tick> ticks) {
        for (int i = 0; i < ticks.size(); i++) {
            final Tick tick = ticks.get(i);
            LOGGER.info(
                    "IceSkatesAir {} {} tick {}: onGround={} speed {} -> {} ({}x) vertical {}",
                    skate.name(),
                    label,
                    i,
                    tick.onGroundBefore(),
                    tick.before(),
                    tick.speed(),
                    tick.before() == 0 ? 0 : tick.speed() / tick.before(),
                    tick.vertical());
        }
    }

    public static void exhaustionFollowsSkatingState(final GameTestHelper context) {
        verifyExhaustionCauses(context, Items.IRON_BOOTS, true);
        for (Item skates : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
            verifyExhaustionCauses(context, skates, false);

            final ServerPlayer hungry = newPlayer(context, skates);
            final FoodData food = hungry.getFoodData();
            food.setFoodLevel(20);
            food.setSaturation(0);
            food.addExhaustion(5);
            food.tick(hungry);
            context.assertTrue(
                    food.getFoodLevel() == 19, skates + " must not stop saved-up exhaustion");

            final ServerPlayer airborne = newPlayer(context, skates);
            airborne.setOnGround(false);
            verifyNormalExhaustion(context, airborne, "Airborne skates");

            final ServerPlayer powderSnow = newPlayer(context, skates);
            powderSnow.setIsInPowderSnow(true);
            verifyNormalExhaustion(context, powderSnow, "Powder snow");

            final ServerPlayer swimming = newPlayer(context, skates);
            resetPlayer(context, swimming, Blocks.STONE);
            context.setBlock(new BlockPos(2, 2, 2), Blocks.WATER);
            swimming.baseTick();
            swimming.setOnGround(true);
            context.assertTrue(swimming.isInLiquid(), "Liquid setup must put the player in water");
            verifyNormalExhaustion(context, swimming, "Water");
            context.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);

            verifyJumpsWithoutSkatingPhysics(context, skates, false);
        }
        verifyJumpsWithoutSkatingPhysics(context, Items.IRON_BOOTS, true);
        verifyNormalExhaustion(context, newPlayer(context, Items.IRON_BOOTS), "Ordinary boots");
        context.succeed();
    }

    public static void swordsAndRecipesJoinVanillaSystems(final GameTestHelper context) {
        for (Item sword :
                List.of(ModItems.iceSword(), ModItems.packedIceSword(), ModItems.blueIceSword())) {
            final ItemStack stack = new ItemStack(sword);
            context.assertTrue(stack.is(ItemTags.SWORDS), sword + " must be a vanilla sword");
            context.assertTrue(
                    stack.is(ItemTags.SHARP_WEAPON_ENCHANTABLE), sword + " must accept Sharpness");
        }

        final MinecraftServer server = context.getLevel().getServer();
        final Set<ResourceKey<Recipe<?>>> taught = new HashSet<>();
        server.getAdvancements()
                .getAllAdvancements()
                .forEach(advancement -> taught.addAll(advancement.value().rewards().recipes()));
        final List<String> untaught =
                server.getRecipeManager().getRecipes().stream()
                        .filter(recipe -> !recipe.value().isSpecial())
                        .map(RecipeHolder::id)
                        .filter(id -> id.identifier().getNamespace().equals(IceSkatesCommon.MOD_ID))
                        .filter(id -> !taught.contains(id))
                        .map(id -> id.identifier().getPath())
                        .toList();
        context.assertTrue(
                untaught.isEmpty(), "The recipe book must teach every recipe, but not " + untaught);
        context.succeed();
    }

    public static void onlySkatingCountsAsDistanceSkated(final GameTestHelper context) {
        final Identifier skating =
                BuiltInRegistries.CUSTOM_STAT.getValue(IceSkatesCommon.id("skate_one_cm"));
        context.assertTrue(skating != null, "The skating statistic is missing");
        final ServerPlayer player = newPlayer(context, ModItems.iceSkates());
        resetPlayer(context, player, Blocks.BLUE_ICE);
        player.checkMovementStatistics(0, 0, 1);
        context.assertTrue(
                player.getStats().getValue(Stats.CUSTOM, skating) == 100,
                "One block on ice skates must count as 100 centimetres skated");
        player.getAbilities().flying = true;
        player.checkMovementStatistics(0, 0, 1);
        player.getAbilities().flying = false;
        player.setOnGround(false);
        player.checkMovementStatistics(0, 0, 1);
        player.setOnGround(true);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.rollerSkates()));
        player.checkMovementStatistics(0, 0, 1);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        player.checkMovementStatistics(0, 0, 1);
        context.assertTrue(
                player.getStats().getValue(Stats.CUSTOM, skating) == 100,
                "Air travel, creative flight, roller skating and walking must not count as distance"
                        + " skated");
        context.succeed();
    }

    public static void snowyChestsHoldSkateBlades(final GameTestHelper context) {
        final ServerLevel level = context.getLevel();
        final LootParams params =
                new LootParams.Builder(level)
                        .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                        .create(LootContextParamSets.CHEST);
        for (final ResourceKey<LootTable> key :
                List.of(
                        BuiltInLootTables.IGLOO_CHEST,
                        BuiltInLootTables.VILLAGE_SNOWY_HOUSE,
                        BuiltInLootTables.VILLAGE_PLAINS_HOUSE)) {
            final LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
            int chestsWithBlades = 0;
            for (int seed = 1; seed <= OPENED_CHESTS; seed++) {
                int blades = 0;
                for (final ItemStack stack : table.getRandomItems(params, seed)) {
                    if (stack.is(ModItems.iceSkateBlades())) {
                        blades += stack.getCount();
                    }
                }
                if (blades != 0) {
                    context.assertTrue(blades == 2, "A chest must hold a pair of blades");
                    chestsWithBlades++;
                }
            }
            context.assertTrue(
                    key.equals(BuiltInLootTables.VILLAGE_PLAINS_HOUSE)
                            ? chestsWithBlades == 0
                            : chestsWithBlades >= MIN_CHESTS_WITH_BLADES
                                    && chestsWithBlades <= MAX_CHESTS_WITH_BLADES,
                    key.identifier() + " held blades in " + chestsWithBlades + " chests");
        }
        context.succeed();
    }

    public static void skatesFollowTheFrictionAttributes(final GameTestHelper context) {
        final float airDrag = LivingEntity.BASE_HORIZONTAL_AIR_DRAG;
        for (final Item skates : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
            final ServerPlayer player = newPlayer(context, skates);
            final float own =
                    skates == ModItems.iceSkates()
                            ? Blocks.STONE.getFriction()
                            : PlayerUtils.ROLLER_SKATE_FRICTION;
            verifyCoastShare(context, player, 1, 1, own);
            verifyCoastShare(context, player, 2, 1, 1 - (1 - own) * 2);
            verifyCoastShare(context, player, 0, 1, Math.max(own, airDrag));
            verifyCoastShare(context, player, 0, 2, Math.max(own * airDrag, 1 - (1 - airDrag) * 2));
            verifyCoastShare(context, player, 0.5, 20, 0);
            verifyCoastShare(context, player, 1, 2, own * airDrag);
            verifyCoastShare(context, player, 0, 0, 1);
        }
        context.succeed();
    }

    /** The share of its speed that a skater on stone keeps in a tick with these modifiers. */
    private static void verifyCoastShare(
            final GameTestHelper context,
            final ServerPlayer player,
            final double frictionModifier,
            final int airDragModifier,
            final float share) {
        player.getAttribute(Attributes.FRICTION_MODIFIER).setBaseValue(frictionModifier);
        player.getAttribute(Attributes.AIR_DRAG_MODIFIER).setBaseValue(airDragModifier);
        final double kept = coast(context, player, Blocks.STONE) / COAST_SPEED;
        context.assertTrue(
                Math.abs(kept - share) < SPEED_TOLERANCE,
                "With friction "
                        + frictionModifier
                        + " and air drag "
                        + airDragModifier
                        + " a skater must keep "
                        + share
                        + " of its speed, not "
                        + kept);
    }

    public static void skatesCanBeDyedAndWashed(final GameTestHelper context) {
        final ServerPlayer player = (ServerPlayer) context.makeMockServerPlayer(GameType.CREATIVE);
        context.runBeforeTestEnd(player::discard);
        for (Item skates : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
            final ItemStack undyed = new ItemStack(skates);
            final CraftingInput input =
                    CraftingInput.of(2, 1, List.of(undyed, new ItemStack(Items.DYE.red())));
            final ItemStack dyed =
                    context.getLevel()
                            .getServer()
                            .getRecipeManager()
                            .getRecipeFor(RecipeType.CRAFTING, input, context.getLevel())
                            .orElseThrow()
                            .value()
                            .assemble(input);
            context.assertTrue(
                    dyed.is(skates) && dyed.has(DataComponents.DYED_COLOR),
                    "Dye recipe must color the skates");
            context.assertFalse(
                    undyed.has(DataComponents.DYED_COLOR),
                    "Dye crafting must not mutate its input");
            player.setItemInHand(InteractionHand.MAIN_HAND, dyed);
            final BlockPos cauldron = new BlockPos(1, 1, 1);
            context.setBlock(cauldron, Blocks.WATER_CAULDRON);
            context.useBlock(cauldron, player);
            context.assertFalse(
                    player.getMainHandItem().has(DataComponents.DYED_COLOR),
                    "Water cauldron must wash skate dye");
        }
        context.succeed();
    }

    public static void dyeingEitherSkatesEarnsSkateInStyle(final GameTestHelper context) {
        for (final Item skates : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
            final ItemStack dyed =
                    verifyCraftingEarns(
                            context,
                            "skate_in_style",
                            List.of(new ItemStack(skates), new ItemStack(Items.DYE.red())));
            context.assertTrue(
                    dyed.is(skates) && dyed.has(DataComponents.DYED_COLOR),
                    "The table must give dyed " + skates);
        }
        context.succeed();
    }

    public static void craftedPartsEarnTheirAdvancementOnTheCursor(final GameTestHelper context) {
        final ItemStack stick = new ItemStack(Items.STICK);
        final ItemStack iron = new ItemStack(Items.IRON_INGOT);
        final ItemStack leather = new ItemStack(Items.LEATHER);
        context.assertTrue(
                verifyCraftingEarns(
                                context,
                                "ice_skate_blades",
                                List.of(stick, stick, stick, iron, iron, iron))
                        .is(ModItems.iceSkateBlades()),
                "The table must give blades");
        context.assertTrue(
                verifyCraftingEarns(
                                context,
                                "roller_skate_wheels",
                                List.of(
                                        leather, iron, leather, iron, stick, iron, leather, iron,
                                        leather))
                        .is(ModItems.rollerSkateWheels()),
                "The table must give wheels");
        verifyReceivingEarns(context, "ice_skate_blades", ModItems.iceSkateBlades());
        verifyReceivingEarns(context, "roller_skate_wheels", ModItems.rollerSkateWheels());
        context.succeed();
    }

    private static void verifyReceivingEarns(
            final GameTestHelper context, final String path, final Item part) {
        final ServerLevel level = context.getLevel();
        final AdvancementHolder advancement =
                level.getServer().getAdvancements().get(IceSkatesCommon.id(path));
        final ServerPlayer player = newPlayer(context, Items.IRON_BOOTS);
        join(level, player);
        try {
            for (final String criterion : advancement.value().criteria().keySet()) {
                player.getAdvancements().revoke(advancement, criterion);
            }
            player.getInventory().add(new ItemStack(part));
            player.inventoryMenu.broadcastChanges();
            context.assertTrue(
                    player.getAdvancements().getOrStartProgress(advancement).isDone(),
                    "Having the part must earn " + path);
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    /** Takes the result of this grid onto the cursor, which must earn the advancement. */
    private static ItemStack verifyCraftingEarns(
            final GameTestHelper context, final String path, final List<ItemStack> grid) {
        final ServerLevel level = context.getLevel();
        final AdvancementHolder advancement =
                level.getServer().getAdvancements().get(IceSkatesCommon.id(path));
        if (advancement == null) {
            throw new AssertionError("Missing advancement " + path);
        }
        final ServerPlayer player = newPlayer(context, Items.IRON_BOOTS);
        join(level, player);
        try {
            for (final String criterion : advancement.value().criteria().keySet()) {
                player.getAdvancements().revoke(advancement, criterion);
            }
            final CraftingMenu menu =
                    new CraftingMenu(
                            1,
                            player.getInventory(),
                            ContainerLevelAccess.create(level, player.blockPosition()));
            for (int cell = 0; cell < grid.size(); cell++) {
                menu.getSlot(cell + 1).set(grid.get(cell).copy());
            }
            context.assertFalse(
                    player.getAdvancements().getOrStartProgress(advancement).isDone(),
                    "Only taking the result may earn " + path);
            menu.clicked(CraftingMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
            context.assertTrue(
                    player.getAdvancements().getOrStartProgress(advancement).isDone(),
                    "Taking the result must earn " + path);
            return menu.getCarried();
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    public static void combatAdvancementsSeparateMeleeAndArrows(final GameTestHelper context) {
        final var target = context.spawn(EntityTypes.PIG, new BlockPos(1, 2, 1));
        final var arrow = context.spawn(EntityTypes.ARROW, new BlockPos(1, 3, 1));
        context.runBeforeTestEnd(target::discard);
        context.runBeforeTestEnd(arrow::discard);
        final List<String> paths =
                List.of(
                        "skate_and_run",
                        "skate_and_run_2",
                        "skate_by_shooting",
                        "skate_by_shooting_2");
        for (Item boots :
                List.of(ModItems.iceSkates(), ModItems.rollerSkates(), Items.IRON_BOOTS)) {
            for (boolean projectile : List.of(false, true)) {
                final ServerPlayer player = newPlayer(context, boots);
                for (String path : paths) {
                    final var advancement =
                            context.getLevel()
                                    .getServer()
                                    .getAdvancements()
                                    .get(IceSkatesCommon.id(path));
                    if (advancement == null) {
                        throw new AssertionError("Missing advancement " + path);
                    }
                    for (String criterion : advancement.value().criteria().keySet()) {
                        player.getAdvancements().revoke(advancement, criterion);
                    }
                }
                final var source =
                        projectile
                                ? player.damageSources().arrow(arrow, player)
                                : player.damageSources().playerAttack(player);
                CriteriaTriggers.PLAYER_HURT_ENTITY.trigger(player, target, source, 4, 4, false);
                CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(player, target, source);
                final boolean wearingSkates = boots != Items.IRON_BOOTS;
                for (String path : paths) {
                    final var advancement =
                            context.getLevel()
                                    .getServer()
                                    .getAdvancements()
                                    .get(IceSkatesCommon.id(path));
                    final boolean expected =
                            wearingSkates && projectile == path.startsWith("skate_by_shooting");
                    context.assertTrue(
                            player.getAdvancements().getOrStartProgress(advancement).isDone()
                                    == expected,
                            path
                                    + " awarded for wrong attack or footwear: projectile="
                                    + projectile
                                    + ", boots="
                                    + boots);
                }
            }
        }
        context.succeed();
    }

    /** Gives a mock player a connection, which the caller has to remove from the player list. */
    private static void join(final ServerLevel level, final ServerPlayer player) {
        final Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer()
                .getPlayerList()
                .placeNewPlayer(
                        connection,
                        player,
                        CommonListenerCookie.createInitial(player.getGameProfile(), false));
    }

    private static ServerPlayer newPlayer(final GameTestHelper context, final Item boots) {
        final ServerPlayer player = (ServerPlayer) context.makeMockServerPlayer(GameType.SURVIVAL);
        context.runBeforeTestEnd(player::discard);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
        player.setOnGround(true);
        return player;
    }

    private static void verifyJumpsWithoutSkatingPhysics(
            final GameTestHelper context, final Item boots, final boolean jumpingExhausts) {
        final ServerPlayer climber = newPlayer(context, boots);
        resetPlayer(context, climber, Blocks.STONE);
        context.setBlock(GROUND_CELL, Blocks.LADDER);
        context.assertTrue(climber.onClimbable(), "Setup must put the player at a ladder");
        context.assertTrue(
                exhausts(climber, ServerPlayer::jumpFromGround) == jumpingExhausts,
                "Jumping off the ground at a ladder in " + boots);
        context.setBlock(GROUND_CELL, Blocks.AIR);

        final ServerPlayer levitating = newPlayer(context, boots);
        // addEffect needs a connection, which this mock player lacks.
        levitating
                .getActiveEffectsMap()
                .put(
                        MobEffects.LEVITATION,
                        new MobEffectInstance(MobEffects.LEVITATION, LEVITATION_TICKS));
        context.assertTrue(
                exhausts(levitating, ServerPlayer::jumpFromGround) == jumpingExhausts,
                "Jumping off the ground with Levitation in " + boots);
    }

    private static void verifyNormalExhaustion(
            final GameTestHelper context, final ServerPlayer player, final String state) {
        context.assertFalse(PlayerUtils.canSkate(player), state + " must disengage skating");
        context.assertTrue(
                exhausts(player, ServerPlayer::jumpFromGround),
                state + " must retain normal exhaustion");
    }

    private static void verifyExhaustionCauses(
            final GameTestHelper context, final Item boots, final boolean movementExhausts) {
        final ServerLevel level = context.getLevel();
        final ServerPlayer player = newPlayer(context, boots);
        // Damage needs a player with a connection whose client has loaded.
        join(level, player);
        try {
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            resetPlayer(context, player, Blocks.BLUE_ICE);
            player.setSprinting(true);

            record Cause(String name, boolean movement, Consumer<ServerPlayer> apply) {}
            final List<Cause> causes =
                    List.of(
                            new Cause(
                                    "Sprinting",
                                    true,
                                    runner -> runner.checkMovementStatistics(1, 0, 0)),
                            new Cause("Jumping", true, ServerPlayer::jumpFromGround),
                            new Cause(
                                    "Fighting",
                                    false,
                                    fighter ->
                                            fighter.attack(
                                                    context.spawn(EntityTypes.COW, AIR_CELL))),
                            new Cause(
                                    "Mining",
                                    false,
                                    miner ->
                                            Blocks.GLASS.playerDestroy(
                                                    level,
                                                    miner,
                                                    miner.blockPosition(),
                                                    Blocks.GLASS.defaultBlockState(),
                                                    null,
                                                    ItemStack.EMPTY)),
                            new Cause(
                                    "Damage",
                                    false,
                                    victim ->
                                            victim.hurtServer(
                                                    level, level.damageSources().cactus(), 1)),
                            new Cause(
                                    "Natural healing",
                                    false,
                                    patient -> {
                                        patient.setHealth(patient.getMaxHealth() / 2);
                                        for (int i = 0; i < SATURATED_HEALING_TICKS; i++) {
                                            patient.getFoodData().tick(patient);
                                        }
                                    }));
            for (Cause cause : causes) {
                context.assertTrue(
                        exhausts(player, cause.apply()) == (movementExhausts || !cause.movement()),
                        cause.name() + " has the wrong hunger cost in " + boots);
            }
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    /** Whether the cause adds any exhaustion, seen as the first point of saturation it spends. */
    private static boolean exhausts(final ServerPlayer player, final Consumer<ServerPlayer> cause) {
        final FoodData food = player.getFoodData();
        player.setHealth(player.getMaxHealth());
        food.setFoodLevel(20);
        food.setSaturation(1);
        // Exhaustion is capped at 40 and spends saturation above 4 (FoodData.java:35-41 and 101).
        food.addExhaustion(40);
        food.addExhaustion(-36);
        cause.accept(player);
        food.tick(player);
        return food.getSaturationLevel() < 1;
    }

    private static void resetPlayer(
            final GameTestHelper context, final Player player, final Block surface) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                context.setBlock(new BlockPos(x, 1, z), surface);
                context.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                context.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            }
        }
        player.setPos(context.absoluteVec(new Vec3(2.5, 2, 2.5)));
        player.setYRot(0);
        player.setOnGround(true);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static double coast(
            final GameTestHelper context, final ServerPlayer player, final Block surface) {
        resetPlayer(context, player, surface);
        player.setDeltaMovement(new Vec3(COAST_SPEED, 0, 0));
        player.travel(Vec3.ZERO);
        return player.getDeltaMovement().x;
    }

    private static void requireItem(final Item item, final String name) {
        if (item == null) {
            throw new AssertionError("Missing " + name);
        }
    }

    private static void verifyItemData(
            final GameTestHelper context, final Item item, final String path) {
        final ItemStack stack = new ItemStack(item);
        if (!stack.is(ItemTags.FOOT_ARMOR)
                || !stack.is(ItemTags.TRIMMABLE_ARMOR)
                || !stack.is(ItemTags.CAULDRON_CAN_REMOVE_DYE)) {
            throw new AssertionError(item + " is missing required armor tags");
        }
        final boolean loaded =
                context.getLevel().getServer().getRecipeManager().getRecipes().stream()
                        .anyMatch(
                                recipe ->
                                        recipe.id().identifier().equals(IceSkatesCommon.id(path)));
        if (!loaded) {
            throw new AssertionError("Missing dye recipe " + path);
        }
    }

    private static void verifySkatingMovement(final ServerPlayer player) {
        final double startingZ = player.getZ();
        player.setYRot(0.0F);
        player.setDeltaMovement(Vec3.ZERO);
        player.travel(new Vec3(0.0D, 0.0D, 1.0D));
        if (player.getZ() <= startingZ) {
            throw new AssertionError("Skates did not move the player forward");
        }
        player.setDeltaMovement(Vec3.ZERO);
    }
}
