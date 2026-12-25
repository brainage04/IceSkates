package io.github.brainage04.ice_skates.item;

import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;

public final class ModItems {
    private static final float SWORD_ATTACK_DAMAGE = 3.0F;
    private static final float SWORD_ATTACK_SPEED = -2.4F;

    private static Supplier<Item> iceSkates;
    private static Supplier<Item> iceSkateBlades;
    private static Supplier<Item> rollerSkates;
    private static Supplier<Item> rollerSkateWheels;
    private static Supplier<Item> iceSword;
    private static Supplier<Item> packedIceSword;
    private static Supplier<Item> blueIceSword;

    private ModItems() {}

    public static void initialize(final IItemRegistrar registrar) {
        if (iceSkates != null) {
            return;
        }
        iceSkates =
                registrar.register(
                        "ice_skates",
                        properties ->
                                new Item(
                                        properties.humanoidArmor(
                                                ModArmorMaterials.ICE_SKATES, ArmorType.BOOTS)));
        iceSkateBlades = registrar.register("ice_skate_blades", Item::new);
        rollerSkates =
                registrar.register(
                        "roller_skates",
                        properties ->
                                new Item(
                                        properties.humanoidArmor(
                                                ModArmorMaterials.ROLLER_SKATES, ArmorType.BOOTS)));
        rollerSkateWheels = registrar.register("roller_skate_wheels", Item::new);
        iceSword =
                registrar.register(
                        "ice_sword",
                        properties ->
                                new Item(
                                        properties.sword(
                                                ModToolMaterials.ICE,
                                                SWORD_ATTACK_DAMAGE,
                                                SWORD_ATTACK_SPEED)));
        packedIceSword =
                registrar.register(
                        "packed_ice_sword",
                        properties ->
                                new Item(
                                        properties.sword(
                                                ModToolMaterials.PACKED_ICE,
                                                SWORD_ATTACK_DAMAGE,
                                                SWORD_ATTACK_SPEED)));
        blueIceSword =
                registrar.register(
                        "blue_ice_sword",
                        properties ->
                                new Item(
                                        properties.sword(
                                                ModToolMaterials.BLUE_ICE,
                                                SWORD_ATTACK_DAMAGE,
                                                SWORD_ATTACK_SPEED)));
    }

    public static Item iceSkates() {
        return get(iceSkates);
    }

    public static Item iceSkateBlades() {
        return get(iceSkateBlades);
    }

    public static Item rollerSkates() {
        return get(rollerSkates);
    }

    public static Item rollerSkateWheels() {
        return get(rollerSkateWheels);
    }

    public static Item iceSword() {
        return get(iceSword);
    }

    public static Item packedIceSword() {
        return get(packedIceSword);
    }

    public static Item blueIceSword() {
        return get(blueIceSword);
    }

    private static Item get(final Supplier<Item> item) {
        return Objects.requireNonNull(item, "Items have not been registered").get();
    }
}
