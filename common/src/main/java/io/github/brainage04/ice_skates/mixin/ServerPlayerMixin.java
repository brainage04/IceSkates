package io.github.brainage04.ice_skates.mixin;

import io.github.brainage04.ice_skates.stats.ModStats;
import io.github.brainage04.ice_skates.util.PlayerUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Redirect(
            method = "checkMovementStatistics",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;awardStat(Lnet/minecraft/resources/Identifier;I)V"))
    private void checkMovementStatistics$awardSkatingDistance(
            final ServerPlayer player, final Identifier stat, final int distance) {
        player.awardStat(stat, distance);
        if ((stat == Stats.WALK_ONE_CM
                        || stat == Stats.SPRINT_ONE_CM
                        || stat == Stats.CROUCH_ONE_CM)
                && PlayerUtils.isWearingIceSkates(player)
                && PlayerUtils.canSkate(player)) {
            player.awardStat(ModStats.skateOneCm(), distance);
        }
    }

    /** The two methods in which vanilla charges hunger for moving. */
    @Redirect(
            method = {"checkMovementStatistics", "jumpFromGround"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;causeFoodExhaustion(F)V"))
    private void movement$costNoHungerOnSkates(final ServerPlayer player, final float exhaustion) {
        if (!PlayerUtils.standsOnSkates(player)) {
            player.causeFoodExhaustion(exhaustion);
        }
    }
}
