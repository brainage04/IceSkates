package io.github.brainage04.ice_skates.loot;

import io.github.brainage04.ice_skates.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public final class ModLoot {
    public static final ResourceKey<LootTable> IGLOO_CHEST =
            ResourceKey.create(
                    Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/igloo_chest"));
    public static final ResourceKey<LootTable> VILLAGE_SNOWY_HOUSE =
            ResourceKey.create(
                    Registries.LOOT_TABLE,
                    Identifier.withDefaultNamespace("chests/village/village_snowy_house"));

    private static final int SKATE_BLADE_WEIGHT = 1;
    private static final int EMPTY_WEIGHT = 9;

    private ModLoot() {}

    public static boolean isTarget(final ResourceKey<LootTable> key) {
        return IGLOO_CHEST.equals(key) || VILLAGE_SNOWY_HOUSE.equals(key);
    }

    public static LootPool skatesPool() {
        return LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .add(
                        LootItem.lootTableItem(ModItems.iceSkateBlades())
                                .setWeight(SKATE_BLADE_WEIGHT))
                .add(EmptyLootItem.emptyItem().setWeight(EMPTY_WEIGHT))
                .build();
    }
}
