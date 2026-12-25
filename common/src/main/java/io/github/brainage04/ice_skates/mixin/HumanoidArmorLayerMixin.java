package io.github.brainage04.ice_skates.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.ice_skates.client.SkateRenderStateExtension;
import io.github.brainage04.ice_skates.client.SkateTrimModel;
import io.github.brainage04.ice_skates.item.ModItems;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.client.resources.palette.PalettedTextureManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin<S extends HumanoidRenderState> {
    @Unique private static final int ice_skates$LEG_HEIGHT = 12;
    @Unique private static final int ice_skates$ITEM_ORIGIN_HEIGHT = 8;
    @Unique private static final int ice_skates$BOOT_Z_OFFSET = -3;

    /** Dyed boots have no trim overrides in vanilla, so every material keeps its own palette. */
    @Unique
    private static final EquipmentClientInfo ice_skates$DYED =
            new EquipmentClientInfo(Map.of(), List.of());

    @Shadow @Final private EquipmentLayerRenderer equipmentRenderer;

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
                trim == null ? null : this.ice_skates$trimTexture(stack, trim);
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
                SkateTrimModel.LEFT,
                boot,
                soleTop,
                light,
                state.outlineColor,
                trimTexture,
                stack.hasFoil());
        this.ice_skates$submitBoot(
                poses,
                collector,
                model.rightLeg,
                SkateTrimModel.RIGHT,
                boot,
                soleTop,
                light,
                state.outlineColor,
                trimTexture,
                stack.hasFoil());
        poses.popPose();
        ci.cancel();
    }

    @Unique
    private void ice_skates$submitBoot(
            final PoseStack poses,
            final SubmitNodeCollector collector,
            final ModelPart leg,
            final Model<Unit> trimModel,
            final ItemStackRenderState boot,
            final float soleTop,
            final int light,
            final int outlineColor,
            final PalettedTextureManager.Handle trimTexture,
            final boolean foil) {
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
            collector
                    .order(1)
                    .submitModel(
                            trimModel,
                            Unit.INSTANCE,
                            poses,
                            trimModel.renderType(trimTexture.textureLocation()),
                            light,
                            OverlayTexture.NO_OVERLAY,
                            -1,
                            trimTexture,
                            outlineColor);
            if (foil) {
                collector
                        .order(2)
                        .submitModel(
                                trimModel,
                                Unit.INSTANCE,
                                poses,
                                RenderTypes.trimmedArmorGlint(),
                                light,
                                OverlayTexture.NO_OVERLAY,
                                -1,
                                null,
                                0);
            }
        }
        poses.popPose();
    }

    /** Vanilla's own lookup, so undyed skates darken iron as vanilla's iron boots do. */
    @Unique
    private PalettedTextureManager.Handle ice_skates$trimTexture(
            final ItemStack stack, final ArmorTrim trim) {
        final EquipmentClientInfo info =
                stack.has(DataComponents.DYED_COLOR)
                        ? ice_skates$DYED
                        : this.equipmentRenderer.equipmentAssets.get(
                                stack.get(DataComponents.EQUIPPABLE).assetId().orElseThrow());
        return this.equipmentRenderer.trimTextureLookup.apply(
                new EquipmentLayerRenderer.TrimTextureKey(
                        trim, EquipmentClientInfo.LayerType.HUMANOID, info));
    }
}
