package io.github.brainage04.ice_skates.mixin;

import io.github.brainage04.ice_skates.client.SkateRenderStateExtension;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HumanoidRenderState.class)
public class HumanoidRenderStateMixin implements SkateRenderStateExtension {
    @Unique private final ItemStackRenderState ice_skates$boot = new ItemStackRenderState();

    @Override
    public ItemStackRenderState ice_skates$boot() {
        return this.ice_skates$boot;
    }
}
