package io.github.brainage04.ice_skates.mixin;

import io.github.brainage04.ice_skates.util.PlayerUtils;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    /** The two methods in which vanilla charges hunger for moving. */
    @Redirect(
            method = {"checkMovementStatistics", "jumpFromGround"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;causeFoodExhaustion(F)V"))
    private void movement$costNoHungerOnSkates(
            final ServerPlayer player, final float exhaustion) {
        if (!PlayerUtils.standsOnSkates(player)) {
            player.causeFoodExhaustion(exhaustion);
        }
    }
}
