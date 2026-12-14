package io.github.brainage04.ice_skates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.brainage04.ice_skates.IceSkatesNaturalGallery.EnumGalleryShot;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.ClockState;
import net.minecraft.world.clock.ServerClockManager.ServerClockInstance;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.timeline.AttributeTrackSampler;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class IceSkatesNaturalGalleryTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void everyShotHasFullOverworldDaylight() {
        final Timeline day = VanillaRegistries.createWorldLookup().getOrThrow(Timelines.OVERWORLD_DAY).value();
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
        for (final Item chest : List.of(Items.DIAMOND_CHESTPLATE, Items.IRON_CHESTPLATE)) {
            final EntityEquipment kit = new EntityEquipment();
            IceSkatesNaturalGallery.equipCloseupArmor(kit::set, chest, ItemStack.EMPTY);
            for (final EquipmentSlot slot : EquipmentSlot.values()) {
                assertFalse(kit.get(slot).is(Items.SHIELD), chest + " " + slot);
            }
        }
    }
}
