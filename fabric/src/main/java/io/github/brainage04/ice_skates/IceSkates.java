package io.github.brainage04.ice_skates;

import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.ice_skates.stats.ModStats;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class IceSkates implements ModInitializer {
    @Override
    public void onInitialize() {
        ModItems.initialize(IceSkates::registerItem);
        ModStats.initialize(IceSkates::registerStat);
        ModStats.registerFormatter();
    }

    private static void registerStat(final Identifier id) {
        Registry.register(BuiltInRegistries.CUSTOM_STAT, id, id);
    }

    private static Supplier<Item> registerItem(
            final String path, final Function<Item.Properties, Item> factory) {
        final ResourceKey<Item> key =
                ResourceKey.create(
                        Registries.ITEM,
                        Identifier.fromNamespaceAndPath(IceSkatesCommon.MOD_ID, path));
        final Item.Properties properties = new Item.Properties().setId(key);
        final Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties));
        return () -> item;
    }
}
