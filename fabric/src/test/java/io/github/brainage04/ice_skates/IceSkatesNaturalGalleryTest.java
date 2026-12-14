package io.github.brainage04.ice_skates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.brainage04.ice_skates.IceSkatesNaturalGallery.EnumGalleryShot;
import io.github.brainage04.ice_skates.item.ModItems;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.ClockState;
import net.minecraft.world.clock.ServerClockManager.ServerClockInstance;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.timeline.AttributeTrackSampler;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class IceSkatesNaturalGalleryTest {
    private static Timeline day;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        new IceSkates().onInitialize();
        final HolderLookup.Provider registries = VanillaRegistries.createWorldLookup();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS
                .build(registries)
                .forEach(DataComponentInitializers.PendingComponents::apply);
        day = registries.getOrThrow(Timelines.OVERWORLD_DAY).value();
    }

    @Test
    void everyShotHasFullOverworldDaylight() {
        final ServerClockInstance clock = new ServerClockInstance();
        final AttributeTrackSampler<Float, ?> light =
                day.createTrackSampler(EnvironmentAttributes.SKY_LIGHT_FACTOR, ignored -> clock);
        for (final EnumGalleryShot shot : EnumGalleryShot.values()) {
            clock.loadFrom(new ClockState(shot.ticks, 0.0F, 1.0F, true));
            assertEquals(1.0F, light.applyTimeBased(1.0F, shot.ticks), shot.filename);
        }
    }

    @Test
    void neitherCloseupSkaterEquipsAShield() {
        for (final boolean viewer : List.of(true, false)) {
            final SimpleContainer inventory = new SimpleContainer(Inventory.INVENTORY_SIZE);
            final EntityEquipment kit = new EntityEquipment();
            kit.set(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            IceSkatesNaturalGallery.equipCloseup(
                    inventory, kit::set, viewer, new ItemStack(ModItems.iceSkates()));
            assertTrue(kit.get(EquipmentSlot.FEET).is(ModItems.iceSkates()));
            if (viewer) {
                assertTrue(inventory.getItem(0).is(ModItems.blueIceSword()));
            } else {
                assertTrue(kit.get(EquipmentSlot.MAINHAND).is(ModItems.packedIceSword()));
            }
            assertFalse(inventory.hasAnyMatching(stack -> stack.is(Items.SHIELD)));
            for (final EquipmentSlot slot : EquipmentSlot.values()) {
                assertFalse(kit.get(slot).is(Items.SHIELD), slot.toString());
            }
        }
    }
}
