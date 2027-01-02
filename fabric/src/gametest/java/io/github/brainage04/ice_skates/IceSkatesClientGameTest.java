package io.github.brainage04.ice_skates;

import io.github.brainage04.ice_skates.client.ServerSupport;
import io.github.brainage04.ice_skates.item.ModItems;
import io.github.brainage04.minecraftmodconventions.ClientGameTestServers;
import io.github.brainage04.minecraftmodconventions.GameTestRecorderEnvironment;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.player.inventory.Hotbar;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;

/**
 * Checks the skates' item models, the worn trim, the creative tabs and saved hotbar on a server
 * with Ice Skates, then films the showcase ({@link IceSkatesShowcase}), which checks what each
 * scene shows.
 */
@SuppressWarnings("UnstableApiUsage") // Fabric marks its client GameTest API experimental
public final class IceSkatesClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(final ClientGameTestContext context) {
        ClientGameTestServers.withDedicatedServer(
                context,
                IceSkatesShowcase.serverProperties(),
                "IceSkates item rendering GameTest",
                server -> server.runOnServer(IceSkatesShowcase::buildStage),
                server -> {
                    IceSkatesShowcase.wearTrimmedSkates(context, server);
                    verifySkatingSound(context);
                    verifyItemModels(context);
                    verifyTrimReachesClient(context);
                    verifyCreativeOnServerWithIceSkates(context);
                    IceSkatesShowcase.film(context, server);
                    if (!GameTestRecorderEnvironment.isFilm()) {
                        final Set<Identifier> heard =
                                soundsDuring(
                                        context,
                                        () -> IceSkatesShowcase.checkRunsFromRest(context, server));
                        if (!heard.contains(ModSounds.SKATE.location())
                                || heard.contains(SoundEvents.BOAT_PADDLE_LAND.location())) {
                            throw new AssertionError(
                                    "Skaters must be heard skating, not rowing: " + heard);
                        }
                        IceSkatesShowcase.checkSkatesMatchBoat(context, server);
                    }
                });
    }

    private static void verifyCreativeOnServerWithIceSkates(final ClientGameTestContext context) {
        context.runOnClient(
                client -> {
                    if (!ServerSupport.serverHasIceSkates()) {
                        throw new AssertionError("The test server has Ice Skates");
                    }
                    final List<Item> items =
                            List.of(
                                    ModItems.iceSkates(),
                                    ModItems.rollerSkates(),
                                    ModItems.iceSword(),
                                    ModItems.packedIceSword(),
                                    ModItems.blueIceSword(),
                                    ModItems.iceSkateBlades(),
                                    ModItems.rollerSkateWheels());
                    for (Item item : items) {
                        if (!ServerSupport.isIceSkatesItem(new ItemStack(item))) {
                            throw new AssertionError(item + " must count as an Ice Skates item");
                        }
                    }
                    if (ServerSupport.isIceSkatesItem(new ItemStack(Items.IRON_BOOTS))
                            || ServerSupport.isIceSkatesItem(ItemStack.EMPTY)) {
                        throw new AssertionError("Vanilla items are not Ice Skates items");
                    }

                    CreativeModeTabs.tryRebuildTabContents(
                            client.player.connection.enabledFeatures(),
                            true,
                            client.level.registryAccess());
                    final CreativeModeTab combat =
                            BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(
                                    CreativeModeTabs.COMBAT);
                    final CreativeModeTab ingredients =
                            BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(
                                    CreativeModeTabs.INGREDIENTS);
                    for (Item item : items) {
                        final ItemStack stack = new ItemStack(item);
                        if (!(combat.contains(stack) || ingredients.contains(stack))
                                || !CreativeModeTabs.searchTab().contains(stack)) {
                            throw new AssertionError(
                                    item + " must be in its creative tab and the search");
                        }
                    }

                    final Hotbar hotbar = new Hotbar();
                    hotbar.storeFrom(client.player.getInventory(), client.level.registryAccess());
                    final ItemStack restored =
                            hotbar.load(client.level.registryAccess()).getFirst();
                    if (!restored.is(ModItems.iceSkates())) {
                        throw new AssertionError(
                                "A saved hotbar must keep its skates, got " + restored);
                    }
                });
    }

    private static Set<Identifier> soundsDuring(
            final ClientGameTestContext context, final Runnable action) {
        final Set<Identifier> heard = ConcurrentHashMap.newKeySet();
        final SoundEventListener listener = (sound, _, _, _) -> heard.add(sound.getIdentifier());
        context.runOnClient(client -> client.getSoundManager().addListener(listener));
        try {
            action.run();
        } finally {
            context.runOnClient(client -> client.getSoundManager().removeListener(listener));
        }
        return heard;
    }

    private static void verifySkatingSound(final ClientGameTestContext context) {
        context.runOnClient(
                client -> {
                    final WeighedSoundEvents skating =
                            client.getSoundManager().getSoundEvent(ModSounds.SKATE.location());
                    if (skating == null || !skating.getSubtitle().getString().equals("Skating")) {
                        throw new AssertionError("Skating needs its own subtitle");
                    }
                    final String file =
                            skating.getSound(RandomSource.create(0)).getLocation().getPath();
                    if (!file.startsWith("entity/boat/paddle_land")) {
                        throw new AssertionError("Skating must sound like a paddle, got " + file);
                    }
                });
    }

    private static void verifyItemModels(final ClientGameTestContext context) {
        context.runOnClient(
                client -> {
                    final RandomSource random = RandomSource.create(0);
                    for (Item item : List.of(ModItems.iceSkates(), ModItems.rollerSkates())) {
                        for (ItemDisplayContext display :
                                List.of(
                                        ItemDisplayContext.GUI,
                                        ItemDisplayContext.GROUND,
                                        ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                                        ItemDisplayContext.NONE)) {
                            for (boolean dyed : List.of(false, true)) {
                                final ItemStack stack = new ItemStack(item);
                                if (dyed) {
                                    stack.set(
                                            DataComponents.DYED_COLOR, new DyedItemColor(0xCC2222));
                                }
                                final ItemStackRenderState state = new ItemStackRenderState();
                                client.getItemModelResolver()
                                        .updateForTopItem(
                                                state,
                                                stack,
                                                display,
                                                client.level,
                                                client.player,
                                                0);
                                if (state.isEmpty()
                                        || state.getModelBoundingBox().getSize() <= 0
                                        || state.pickParticleMaterial(random)
                                                .sprite()
                                                .contents()
                                                .name()
                                                .equals(MissingTextureAtlasSprite.getLocation())) {
                                    throw new AssertionError(
                                            "Missing skate model or texture: "
                                                    + item
                                                    + " in "
                                                    + display);
                                }
                            }
                        }
                    }
                });
    }

    private static void verifyTrimReachesClient(final ClientGameTestContext context) {
        context.runOnClient(
                client -> {
                    if (!client.player.getItemBySlot(EquipmentSlot.FEET).has(DataComponents.TRIM)) {
                        throw new AssertionError(
                                "The worn skates must reach the client with their trim");
                    }
                });
    }
}
