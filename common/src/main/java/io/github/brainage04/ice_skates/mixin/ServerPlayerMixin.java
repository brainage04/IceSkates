package io.github.brainage04.ice_skates.mixin;

import io.github.brainage04.ice_skates.stats.ModStats;
import io.github.brainage04.ice_skates.util.PlayerUtils;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Unique private static final double ice_skates$CENTIMETERS_PER_BLOCK = 100.0;

    @Inject(method = "checkMovementStatistics", at = @At("HEAD"))
    private void checkMovementStatistics$awardSkatingDistance(
            final double dx, final double dy, final double dz, final CallbackInfo ci) {
        final ServerPlayer player = (ServerPlayer) (Object) this;
        if (!PlayerUtils.canSkate(player) || !PlayerUtils.isWearingIceSkates(player)) {
            return;
        }
        final int centimeters =
                (int) Math.round(Math.hypot(dx, dz) * ice_skates$CENTIMETERS_PER_BLOCK);
        if (centimeters > 0) {
            player.awardStat(ModStats.skateOneCm(), centimeters);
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
