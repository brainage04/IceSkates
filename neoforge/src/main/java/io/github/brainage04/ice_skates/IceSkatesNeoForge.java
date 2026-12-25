package io.github.brainage04.ice_skates;

import io.github.brainage04.ice_skates.item.ModItems;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(IceSkatesCommon.MOD_ID)
public final class IceSkatesNeoForge {
    private static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(IceSkatesCommon.MOD_ID);

    public IceSkatesNeoForge(final IEventBus modBus) {
        ModItems.initialize(IceSkatesNeoForge::registerItem);
        ITEMS.register(modBus);
    }

    private static Supplier<Item> registerItem(
            final String path, final Function<Item.Properties, Item> factory) {
        final ResourceKey<Item> key =
                ResourceKey.create(
                        Registries.ITEM,
                        Identifier.fromNamespaceAndPath(IceSkatesCommon.MOD_ID, path));
        return ITEMS.register(path, () -> factory.apply(new Item.Properties().setId(key)));
    }
}
