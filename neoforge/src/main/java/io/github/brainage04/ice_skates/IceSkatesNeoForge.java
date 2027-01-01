package io.github.brainage04.ice_skates;

import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.ice_skates.loot.ModLoot;
import io.github.brainage04.ice_skates.stats.ModStats;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(IceSkatesCommon.MOD_ID)
public final class IceSkatesNeoForge {
    private static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(IceSkatesCommon.MOD_ID);

    public IceSkatesNeoForge(final IEventBus modBus) {
        ModItems.initialize(IceSkatesNeoForge::registerItem);
        ITEMS.register(modBus);
        modBus.addListener(IceSkatesNeoForge::registerStats);
        NeoForge.EVENT_BUS.addListener(IceSkatesNeoForge::onLootTableLoad);
    }

    private static void registerStats(final RegisterEvent event) {
        event.register(
                Registries.CUSTOM_STAT,
                helper -> {
                    helper.register(ModStats.SKATE_ONE_CM, ModStats.SKATE_ONE_CM);
                    ModStats.skateOneCm();
                });
    }

    private static void onLootTableLoad(final LootTableLoadEvent event) {
        if (ModLoot.isTarget(event.getKey())) {
            event.getTable().addPool(ModLoot.skatesPool());
        }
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
