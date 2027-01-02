package io.github.brainage04.ice_skates.util;

import io.github.brainage04.ice_skates.item.ModItems;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public class PlayerUtils {
    public static final float ROLLER_SKATE_FRICTION = 0.925F;

    public static final float SKATE_ACCELERATION = 0.04F;

    public static boolean isWearingIceSkates(final Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.iceSkates());
    }

    public static boolean isWearingRollerSkates(final Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.rollerSkates());
    }

    public static boolean standsOnSkates(final Player player) {
        return (isWearingIceSkates(player) || isWearingRollerSkates(player))
                && player.onGround()
                && !player.getAbilities().flying
                && !player.isInLiquid()
                && !player.isInPowderSnow;
    }

    public static boolean canSkate(final Player player) {
        return standsOnSkates(player)
                && !player.onClimbable()
                && !player.hasEffect(MobEffects.LEVITATION);
    }

    /**
     * Whether a skater off the ground is still skating: it left the ground wearing skates and
     * nothing else moves it, so liquid, powder snow, gliding, flight, a ladder, a mount and
     * levitation take over as in vanilla.
     */
    public static boolean canSkateInAir(final Player player) {
        return (isWearingIceSkates(player) || isWearingRollerSkates(player))
                && !player.onGround()
                && !player.isInLiquid()
                && !player.isInPowderSnow
                && !player.isFallFlying()
                && !player.getAbilities().flying
                && !player.onClimbable()
                && !player.isPassenger()
                && !player.hasEffect(MobEffects.LEVITATION);
    }
}
