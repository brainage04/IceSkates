package io.github.brainage04.ice_skates.mixin;

import io.github.brainage04.ice_skates.util.PlayerUtils;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends EntityMixin {
    @Unique private static final double ice_skates$PARTICLE_DELTA = 0.1;
    @Unique private static final int ice_skates$ROLLER_PARTICLE_COLOR = 0x0F0F0F;
    @Unique private static final float ice_skates$PARTICLE_HEIGHT = 0.1F;
    @Unique private static final float ice_skates$DEGREES_PER_HALF_TURN = 180F;

    @Shadow
    protected abstract double getEffectiveGravity();

    @Shadow
    protected abstract float getAirDrag();

    /**
     * The friction of the surface the skater last skated on. A skater that leaves the ground keeps
     * it through the air instead of taking vanilla's air friction. NaN when the skater did not
     * leave the ground skating.
     */
    @Unique private float ice_skates$takeOffFriction = Float.NaN;

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void travel$skatingMovement(final Vec3 inputVector, final CallbackInfo ci) {
        final LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof Player player)) {
            return;
        }

        final boolean grounded = PlayerUtils.canSkate(player);
        final boolean skatingInAir =
                !grounded
                        && PlayerUtils.canSkateInAir(player)
                        && !Float.isNaN(this.ice_skates$takeOffFriction);
        if (grounded || skatingInAir) {
            final double gravity = this.getEffectiveGravity();

            float friction = this.ice_skates$takeOffFriction;

            if (grounded) {
                final double particleDelta = ice_skates$PARTICLE_DELTA;

                if (PlayerUtils.isWearingIceSkates(player)) {
                    final BlockState state =
                            this.level()
                                    .getBlockState(this.getBlockPosBelowThatAffectsMyMovement());
                    final Block block = state.getBlock();
                    friction = block.getFriction();

                    if (block instanceof IceBlock
                            || block == Blocks.PACKED_ICE
                            || block == Blocks.BLUE_ICE) {
                        this.ice_skates$spawnFeetParticles(particleDelta, ParticleTypes.SNOWFLAKE);
                    }
                } else if (PlayerUtils.isWearingRollerSkates(player)) {
                    friction = PlayerUtils.ROLLER_SKATE_FRICTION;

                    this.ice_skates$spawnFeetParticles(
                            particleDelta,
                            new DustParticleOptions(ice_skates$ROLLER_PARTICLE_COLOR, 1.0F));
                }

                this.ice_skates$takeOffFriction = friction;
            }

            Vec3 velocity = this.getDeltaMovement();

            velocity =
                    new Vec3(
                            velocity.x * friction,
                            grounded ? velocity.y - gravity : velocity.y,
                            velocity.z * friction);

            float forwardAccel = 0.0F;
            if (inputVector.z > 0) {
                forwardAccel += PlayerUtils.SKATE_ACCELERATION;
            } else if (inputVector.z < 0) {
                forwardAccel -= PlayerUtils.SKATE_ACCELERATION;
            }

            float strafeAccel = 0.0F;
            if (inputVector.x > 0) {
                strafeAccel += PlayerUtils.SKATE_ACCELERATION;
            } else if (inputVector.x < 0) {
                strafeAccel -= PlayerUtils.SKATE_ACCELERATION;
            }

            final float accelerationLength =
                    Mth.sqrt(forwardAccel * forwardAccel + strafeAccel * strafeAccel);
            if (accelerationLength > PlayerUtils.SKATE_ACCELERATION) {
                final float scale = PlayerUtils.SKATE_ACCELERATION / accelerationLength;
                forwardAccel *= scale;
                strafeAccel *= scale;
            }

            if (forwardAccel != 0.0F || strafeAccel != 0.0F) {
                final float yRot = this.getYRot();
                final float rad = yRot * ((float) Math.PI / ice_skates$DEGREES_PER_HALF_TURN);

                final double xForward = Mth.sin(-rad) * forwardAccel;
                final double zForward = Mth.cos(rad) * forwardAccel;

                final double xStrafe = Mth.cos(rad) * strafeAccel;
                final double zStrafe = Mth.sin(rad) * strafeAccel;

                velocity = velocity.add(xForward + xStrafe, 0.0, zForward + zStrafe);
            }

            this.setDeltaMovement(velocity);
            this.move(MoverType.SELF, this.getDeltaMovement());

            if (!grounded) {
                // Vanilla moves first and only then applies gravity and the vertical air drag
                // (LivingEntity.travelInAir), so a jump or a fall keeps its vanilla trajectory.
                final Vec3 moved = this.getDeltaMovement();
                this.setDeltaMovement(
                        new Vec3(
                                moved.x,
                                (moved.y - this.getEffectiveGravity()) * this.getAirDrag(),
                                moved.z));
            }

            ci.cancel();
        } else {
            this.ice_skates$takeOffFriction = Float.NaN;
        }
    }

    @Unique
    private void ice_skates$spawnFeetParticles(
            final double particleDelta, final ParticleOptions particleOptions) {
        this.level()
                .addParticle(
                        particleOptions,
                        this.getX(),
                        this.getY() + ice_skates$PARTICLE_HEIGHT,
                        this.getZ(),
                        particleDelta,
                        particleDelta,
                        particleDelta);
    }

    @Unique private static final float ice_skates$WALK_ANIMATION_SPEED = 0.7F;

    @Inject(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/LivingEntity;tickHeadTurn(F)V"))
    private void tick$skatingWalkAnimation(final CallbackInfo ci) {
        final LivingEntity self = (LivingEntity) (Object) this;

        if (!(self instanceof Player player)) {
            return;
        }

        if (PlayerUtils.isWearingIceSkates(player) || PlayerUtils.isWearingRollerSkates(player)) {
            final WalkAnimationState walkAnim = player.walkAnimation;
            walkAnim.setSpeed(walkAnim.speed() * ice_skates$WALK_ANIMATION_SPEED);
        }
    }
}
