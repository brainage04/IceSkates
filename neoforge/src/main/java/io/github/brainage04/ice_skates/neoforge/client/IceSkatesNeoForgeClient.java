package io.github.brainage04.ice_skates.neoforge.client;

import io.github.brainage04.ice_skates.IceSkatesCommon;
import io.github.brainage04.ice_skates.client.ServerSupport;
import io.github.brainage04.ice_skates.item.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(value = IceSkatesCommon.MOD_ID, dist = Dist.CLIENT)
public final class IceSkatesNeoForgeClient {
    public IceSkatesNeoForgeClient(final IEventBus modBus) {
        modBus.addListener(IceSkatesNeoForgeClient::addCreativeItems);
    }

    private static void addCreativeItems(final BuildCreativeModeTabContentsEvent event) {
        // The tabs are rebuilt for every connection, so on a server without Ice Skates neither
        // the tabs nor the search show its items (see ServerSupport).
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
