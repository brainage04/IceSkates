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
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

@Mod(IceSkatesCommon.MOD_ID)
public final class IceSkatesForge {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, IceSkatesCommon.MOD_ID);

    public IceSkatesForge(final FMLJavaModLoadingContext context) {
        ModItems.initialize(IceSkatesForge::registerItem);
        ITEMS.register(context.getModBusGroup());
        RegisterEvent.getBus(context.getModBusGroup()).addListener(IceSkatesForge::registerStats);
        LootTableLoadEvent.BUS.addListener(IceSkatesForge::onLootTableLoad);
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
        if (ModLoot.isTarget(ResourceKey.create(Registries.LOOT_TABLE, event.getName()))) {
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
