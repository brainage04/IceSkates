package io.github.brainage04.ice_skates;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class IceSkatesGameTest {
    @GameTest
    public void skatesAndSwordsAreRegisteredWithDyeRecipes(final GameTestHelper context) {
        IceSkatesGameTests.skatesAndSwordsAreRegisteredWithDyeRecipes(context);
    }

    @GameTest
    public void skatingControlsAndFriction(final GameTestHelper context) {
        IceSkatesGameTests.skatingControlsAndFriction(context);
    }

    @GameTest
    public void skatersKeepSkatingPhysicsInTheAir(final GameTestHelper context) {
        IceSkatesGameTests.skatersKeepSkatingPhysicsInTheAir(context);
    }

    @GameTest
    public void skatingYieldsToOtherMovementInTheAir(final GameTestHelper context) {
        IceSkatesGameTests.skatingYieldsToOtherMovementInTheAir(context);
    }

    @GameTest
    public void skatingYieldsToOtherMovementOnTheGround(final GameTestHelper context) {
        IceSkatesGameTests.skatingYieldsToOtherMovementOnTheGround(context);
    }

    @GameTest
    public void swordsAndRecipesJoinVanillaSystems(final GameTestHelper context) {
        IceSkatesGameTests.swordsAndRecipesJoinVanillaSystems(context);
    }

    @GameTest
    public void skatersFallAsVanillaDoes(final GameTestHelper context) {
        IceSkatesGameTests.skatersFallAsVanillaDoes(context);
    }

    @GameTest
    public void exhaustionFollowsSkatingState(final GameTestHelper context) {
        IceSkatesGameTests.exhaustionFollowsSkatingState(context);
    }

    @GameTest
    public void skatesCanBeDyedAndWashed(final GameTestHelper context) {
        IceSkatesGameTests.skatesCanBeDyedAndWashed(context);
    }

    @GameTest
    public void dyeingEitherSkatesEarnsSkateInStyle(final GameTestHelper context) {
        IceSkatesGameTests.dyeingEitherSkatesEarnsSkateInStyle(context);
    }

    @GameTest
    public void craftedPartsEarnTheirAdvancementOnTheCursor(final GameTestHelper context) {
        IceSkatesGameTests.craftedPartsEarnTheirAdvancementOnTheCursor(context);
    }

    @GameTest
    public void onlySkatingCountsAsDistanceSkated(final GameTestHelper context) {
        IceSkatesGameTests.onlySkatingCountsAsDistanceSkated(context);
    }

    @GameTest
    public void snowyChestsHoldSkateBlades(final GameTestHelper context) {
        IceSkatesGameTests.snowyChestsHoldSkateBlades(context);
    }

    @GameTest
    public void skatesFollowTheFrictionAttributes(final GameTestHelper context) {
        IceSkatesGameTests.skatesFollowTheFrictionAttributes(context);
    }

    @GameTest
    public void combatAdvancementsSeparateMeleeAndArrows(final GameTestHelper context) {
        IceSkatesGameTests.combatAdvancementsSeparateMeleeAndArrows(context);
    }
}
