package io.github.brainage04.ice_skates.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.ice_skates.client.SkateRenderStateExtension;
import io.github.brainage04.ice_skates.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.palette.PalettedTextureManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin<S extends HumanoidRenderState> {
    @Unique private static final int ice_skates$LEG_HEIGHT = 12;
    @Unique private static final int ice_skates$LEG_WIDTH = 4;
    @Unique private static final int ice_skates$ITEM_ORIGIN_HEIGHT = 8;
    @Unique private static final int ice_skates$BOOT_Z_OFFSET = -3;
    @Unique private static final float ice_skates$TRIM_Y_OFFSET = 3.6F;
    @Unique private static final float ice_skates$TRIM_WIDTH_SCALE = 1.255F;
    @Unique private static final float ice_skates$TRIM_HEIGHT_SCALE = .7F;
    @Unique private static final int ice_skates$TRIM_UV_Y = 16;
    @Unique private static final int ice_skates$TRIM_TEXTURE_WIDTH = 64;
    @Unique private static final int ice_skates$TRIM_TEXTURE_HEIGHT = 32;

    @Unique private static final ModelPart ice_skates$trimModel = ice_skates$createTrimModel();

    @Shadow
    protected abstract HumanoidModel<S> getArmorModel(S state, EquipmentSlot slot);

    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void renderArmorPiece$renderSkates(
            final PoseStack poses,
            final SubmitNodeCollector collector,
            final ItemStack stack,
            final EquipmentSlot slot,
            final int light,
            final S state,
            final CallbackInfo ci) {
        if (slot != EquipmentSlot.FEET
                || (!stack.is(ModItems.iceSkates()) && !stack.is(ModItems.rollerSkates()))
                || !HumanoidArmorLayer.shouldRender(stack, slot)) {
            return;
        }

        final SkateRenderStateExtension skateState = (SkateRenderStateExtension) state;
        final ItemStackRenderState boot = skateState.ice_skates$boot();
        // NONE selects one unposed boot; every normal item context still displays the approved
        // pair.
        Minecraft.getInstance()
                .getItemModelResolver()
                .updateForTopItem(boot, stack, ItemDisplayContext.NONE, null, null, 0);
        final ArmorTrim trim = stack.get(DataComponents.TRIM);
        final PalettedTextureManager.Handle trimTexture =
                trim == null ? null : skateState.ice_skates$trimTexture(trim);
        final boolean decal = trim != null && trim.pattern().value().decal();
        final HumanoidModel<S> model = this.getArmorModel(state, slot);
        model.setupAnim(state);
        poses.pushPose();
        model.root().translateAndRotate(poses);
        final float soleTop =
                stack.is(ModItems.rollerSkates())
                        ? SkateRenderStateExtension.ROLLER_SKATE_SOLE_TOP
                        : SkateRenderStateExtension.ICE_SKATE_SOLE_TOP;
        this.ice_skates$submitBoot(
                poses,
                collector,
                model.leftLeg,
                boot,
                soleTop,
                light,
                state.outlineColor,
                trimTexture,
                decal);
        this.ice_skates$submitBoot(
                poses,
                collector,
                model.rightLeg,
                boot,
                soleTop,
                light,
                state.outlineColor,
                trimTexture,
                decal);
        poses.popPose();
        ci.cancel();
    }

    @Unique
    private void ice_skates$submitBoot(
            final PoseStack poses,
            final SubmitNodeCollector collector,
            final ModelPart leg,
            final ItemStackRenderState boot,
            final float soleTop,
            final int light,
            final int outlineColor,
            final PalettedTextureManager.Handle trimTexture,
            final boolean decal) {
        poses.pushPose();
        leg.translateAndRotate(poses);
        poses.pushPose();
        poses.translate(
                0,
                (ice_skates$LEG_HEIGHT + soleTop - ice_skates$ITEM_ORIGIN_HEIGHT)
                        / ModelPart.Vertex.SCALE_FACTOR,
                ice_skates$BOOT_Z_OFFSET / ModelPart.Vertex.SCALE_FACTOR);
        poses.scale(-1, -1, 1);
        boot.submit(poses, collector, light, OverlayTexture.NO_OVERLAY, outlineColor);
        poses.popPose();
        if (trimTexture != null) {
            poses.translate(0, ice_skates$TRIM_Y_OFFSET / ModelPart.Vertex.SCALE_FACTOR, 0);
            poses.scale(
                    ice_skates$TRIM_WIDTH_SCALE,
                    ice_skates$TRIM_HEIGHT_SCALE,
                    ice_skates$TRIM_WIDTH_SCALE);
            collector.submitModelPart(
                    ice_skates$trimModel,
                    poses,
                    RenderTypes.armorTrim(trimTexture.textureLocation(), decal),
                    light,
                    OverlayTexture.NO_OVERLAY,
                    trimTexture,
                    -1,
                    outlineColor);
        }
        poses.popPose();
    }

    @Unique
    private static ModelPart ice_skates$createTrimModel() {
        final MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot()
                .addOrReplaceChild(
                        "trim",
                        CubeListBuilder.create()
                                .texOffs(0, ice_skates$TRIM_UV_Y)
                                .addBox(
                                        -ice_skates$LEG_WIDTH / 2,
                                        0,
                                        -ice_skates$LEG_WIDTH / 2,
                                        ice_skates$LEG_WIDTH,
                                        ice_skates$LEG_HEIGHT,
                                        ice_skates$LEG_WIDTH),
                        PartPose.ZERO);
        return LayerDefinition.create(
                        mesh, ice_skates$TRIM_TEXTURE_WIDTH, ice_skates$TRIM_TEXTURE_HEIGHT)
                .bakeRoot();
    }
}
