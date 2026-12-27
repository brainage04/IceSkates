package io.github.brainage04.ice_skates;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Each function needs a matching {@code data/<mod_id>/test_instance/<name>.json} in this source
 * set's resources.
 */
@EventBusSubscriber(modid = IceSkatesCommon.MOD_ID)
public final class IceSkatesNeoForgeGameTest {
    private IceSkatesNeoForgeGameTest() {}

    @SubscribeEvent
    public static void registerTestFunctions(final RegisterEvent event) {
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                Identifier.fromNamespaceAndPath(
                        IceSkatesCommon.MOD_ID,
                        "skates_and_swords_are_registered_with_dye_recipes"),
                () -> IceSkatesGameTests::skatesAndSwordsAreRegisteredWithDyeRecipes);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("skating_controls_and_friction"),
                () -> IceSkatesGameTests::skatingControlsAndFriction);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("skaters_keep_skating_physics_in_the_air"),
                () -> IceSkatesGameTests::skatersKeepSkatingPhysicsInTheAir);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("skating_yields_to_other_movement_in_the_air"),
                () -> IceSkatesGameTests::skatingYieldsToOtherMovementInTheAir);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("skating_yields_to_other_movement_on_the_ground"),
                () -> IceSkatesGameTests::skatingYieldsToOtherMovementOnTheGround);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("swords_and_recipes_join_vanilla_systems"),
                () -> IceSkatesGameTests::swordsAndRecipesJoinVanillaSystems);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("skaters_fall_as_vanilla_does"),
                () -> IceSkatesGameTests::skatersFallAsVanillaDoes);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("exhaustion_follows_skating_state"),
                () -> IceSkatesGameTests::exhaustionFollowsSkatingState);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("skates_can_be_dyed_and_washed"),
                () -> IceSkatesGameTests::skatesCanBeDyedAndWashed);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("dyeing_either_skates_earns_skate_in_style"),
                () -> IceSkatesGameTests::dyeingEitherSkatesEarnsSkateInStyle);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("crafted_parts_earn_their_advancement_on_the_cursor"),
                () -> IceSkatesGameTests::craftedPartsEarnTheirAdvancementOnTheCursor);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("only_skating_counts_as_distance_skated"),
                () -> IceSkatesGameTests::onlySkatingCountsAsDistanceSkated);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("snowy_chests_hold_skate_blades"),
                () -> IceSkatesGameTests::snowyChestsHoldSkateBlades);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("skates_follow_the_friction_attributes"),
                () -> IceSkatesGameTests::skatesFollowTheFrictionAttributes);
        event.register(
                BuiltInRegistries.TEST_FUNCTION.key(),
                IceSkatesCommon.id("combat_advancements_separate_melee_and_arrows"),
                () -> IceSkatesGameTests::combatAdvancementsSeparateMeleeAndArrows);
    }
}
