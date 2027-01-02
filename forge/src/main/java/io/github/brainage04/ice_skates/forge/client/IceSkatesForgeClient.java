package io.github.brainage04.ice_skates.forge.client;

import io.github.brainage04.ice_skates.IceSkatesCommon;
import io.github.brainage04.ice_skates.client.ServerSupport;
import io.github.brainage04.ice_skates.item.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        modid = IceSkatesCommon.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT)
public final class IceSkatesForgeClient {
    private IceSkatesForgeClient() {}

    @SubscribeEvent
    public static void addCreativeItems(final BuildCreativeModeTabContentsEvent event) {
        if (!ServerSupport.serverHasIceSkates()) {
            return;
        }
        if (event.getTabKey().equals(CreativeModeTabs.COMBAT)) {
            event.accept(ModItems.iceSkates());
            event.accept(ModItems.rollerSkates());
            event.accept(ModItems.iceSword());
            event.accept(ModItems.packedIceSword());
            event.accept(ModItems.blueIceSword());
        } else if (event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) {
            event.accept(ModItems.iceSkateBlades());
            event.accept(ModItems.rollerSkateWheels());
        }
    }
}
