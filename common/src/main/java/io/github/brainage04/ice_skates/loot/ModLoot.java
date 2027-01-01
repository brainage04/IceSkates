package io.github.brainage04.ice_skates.loot;

import io.github.brainage04.ice_skates.item.ModItems;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public enum ModLoot {
    ;

    private static final float BLADE_CHANCE = 0.1F;

    public static boolean isTarget(final ResourceKey<LootTable> key) {
        return BuiltInLootTables.IGLOO_CHEST.equals(key)
                || BuiltInLootTables.VILLAGE_SNOWY_HOUSE.equals(key);
    }

    public static LootPool skatesPool() {
        return LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(BLADE_CHANCE))
                .add(
                        LootItem.lootTableItem(ModItems.iceSkateBlades())
                                .apply(
                                        SetItemCountFunction.setCount(
                                                ContextIntProviders.exactly(2))))
                .build();
    }
}
