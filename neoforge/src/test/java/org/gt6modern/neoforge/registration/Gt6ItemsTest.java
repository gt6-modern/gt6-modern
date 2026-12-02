// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class Gt6ItemsTest {
    @Test void mercuryBottleReturnsOneGlassBottleAndKeepsSourceStackLimit() {
        var bottle=new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_multi_item_bottles_32765")),2);
        assertFalse(bottle.isEmpty());assertEquals(64,bottle.getMaxStackSize());
        var empty=bottle.getCraftingRemainingItem();
        assertTrue(empty.is(net.minecraft.world.item.Items.GLASS_BOTTLE));assertEquals(1,empty.getCount());
        assertEquals(2,bottle.getCount());
    }

    @Test
    void deferredItemsExactlyMatchTheApprovedStarterPlan() {
        Set<ResourceLocation> planned = StarterRegistrationPlan.materialFormItems().stream()
            .map(MaterialFormRegistration::itemId)
            .collect(Collectors.toUnmodifiableSet());

        assertEquals(planned, Gt6Items.materialFormItems().keySet());
        // P12-F03: +8 sluice/stone, +40 salt-family dust forms, +12 calcium/silica
        assertEquals(1535 + 11 * 7 + 8 + 40 + 12, Gt6Items.materialFormItems().size());
        // T127G task 9 (D096): +5 stone-host ore items (122 families x 2
        // hosts + 114 small = 358); task 11 (D098): nikolite family + 5 gem
        // small-ore hosts (123 families x 2 + 126 small = 372); D099 adds
        // the Efrine normal pair and three exact-Netherrack small carriers;
        // D100 (W-I2) adds 84 more carriers (377 + 84 = 461).
        // D122 (W-END) adds 10 family hosts + 9 endstone small
        // + 14 endstone normal carriers (461 + 33 = 494).
        // The merged reviewed slices produce 122 alternate-host families and
        // 872 total host-aware ore BlockItems. P12-F02 adds eight carriers
        // for its four newly reviewed ORE_FORMS byproducts.
        assertEquals(Gt6Blocks.oreBlocks().keySet(), Gt6Items.oreBlockItems().keySet());
        // T127G task 7 (D093): 8 rock materials x stone/deepslate hosts.
        assertEquals(15 * 4 + 5160, Gt6Items.stoneLayerBlockItems().size());

        // T127G W-I3a (D101): 32 decoration BlockItems (red clay joins;
        // prismarine 2,
        // sands 3, peat 1, red clay 1, ground logs 4, tree logs+leaves 18,
        // plants 3); the surface-water fluid blocks have no BlockItems.
        assertEquals(50, Gt6Items.decorBlockItems().size());
        assertEquals(4, Gt6Items.coloredClayPitBlockItems().size());
        assertEquals(
            Gt6Blocks.coloredClayPitBlocks().keySet(),
            Gt6Items.coloredClayPitBlockItems().keySet()
        );
        assertEquals(
            java.util.stream.Stream.concat(
                Gt6Blocks.stoneLayerBlocks().keySet().stream(),
                Gt6Blocks.stoneLayerOreBlocks().keySet().stream()
            ).collect(Collectors.toUnmodifiableSet()),
            Gt6Items.stoneLayerBlockItems().keySet()
        );
        assertEquals(326, Gt6Items.catalogFormItems().size());
        assertEquals(1_397, Gt6Items.catalogStandaloneItems().size());
        // F05 adds four wood slabs; the reviewed world-material family adds
        // asphalt, CFoam, reinforced-concrete, concrete and two glass slabs.
        assertEquals(101 + 4 + 6, Gt6Items.catalogBlockItems().size());
        assertEquals(1_096, Gt6Items.catalogTransportItems().size());
        // D188: the 40 legacy external-mod compatibility rows are not registered.
        assertEquals(2_082 - 40 - 63, Gt6Items.catalogMachineBlockItems().size());
        assertEquals(681, Gt6Items.fluidBuckets().size());
        assertEquals(
            Gt6Blocks.oreBlocks().keySet(),
            Gt6Items.oreBlockItems().keySet()
        );
        assertEquals(
            Gt6Blocks.machineBlocks().keySet(),
            Gt6Items.catalogMachineBlockItems().keySet()
        );
        assertFalse(Gt6Items.materialFormItems().containsKey(id("bronze_ore")));
        assertFalse(Gt6Items.materialFormItems().containsKey(id("bronze_crushed")));
        assertTrue(Gt6Items.materialFormItems().containsKey(id("red_jasper_dust")));
        assertTrue(Gt6Items.materialFormItems().containsKey(id("ocean_jasper_ore")));
        assertTrue(Gt6Items.materialFormItems().containsKey(id("cinnabar_gem")));
        assertTrue(Gt6Items.oreBlockItems().containsKey(id("sand_small_rainforest_jasper_ore")));
        assertEquals("steam_bucket", Gt6Items.STEAM_BUCKET_ID.getPath());
        assertEquals("distilled_water_bucket", Gt6Items.DISTILLED_WATER_BUCKET_ID.getPath());
        assertEquals("molten_copper_bucket", Gt6Items.MOLTEN_COPPER_BUCKET_ID.getPath());
        assertEquals("molten_tin_bucket", Gt6Items.MOLTEN_TIN_BUCKET_ID.getPath());
        assertEquals("molten_bronze_bucket", Gt6Items.MOLTEN_BRONZE_BUCKET_ID.getPath());
        assertEquals(
            "redstone_emitter_cover",
            Gt6Items.REDSTONE_EMITTER_COVER_ID.getPath()
        );
        assertEquals("item_filter_cover", Gt6Items.ITEM_FILTER_COVER_ID.getPath());
        assertEquals("fluid_filter_cover", Gt6Items.FLUID_FILTER_COVER_ID.getPath());
        assertEquals("cover_controller", Gt6Items.COVER_CONTROLLER_ID.getPath());
        assertEquals("shutter_cover", Gt6Items.SHUTTER_COVER_ID.getPath());
        assertEquals(
            Gt6Blocks.BRONZE_FLUID_PIPE_ID,
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                Gt6Items.BRONZE_FLUID_PIPE.get()
            )
        );
        assertEquals(
            Gt6Blocks.BRASS_ITEM_PIPE_ID,
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                Gt6Items.BRASS_ITEM_PIPE.get()
            )
        );
        assertEquals(
            Gt6Items.REDSTONE_EMITTER_COVER_ID,
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                Gt6Items.REDSTONE_EMITTER_COVER.get()
            )
        );
        assertEquals(
            Gt6Items.ITEM_FILTER_COVER_ID,
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                Gt6Items.ITEM_FILTER_COVER.get()
            )
        );
        assertEquals(
            Gt6Items.FLUID_FILTER_COVER_ID,
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                Gt6Items.FLUID_FILTER_COVER.get()
            )
        );
        assertEquals(
            Gt6Items.COVER_CONTROLLER_ID,
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                Gt6Items.COVER_CONTROLLER.get()
            )
        );
        assertEquals(
            Gt6Items.SHUTTER_COVER_ID,
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                Gt6Items.SHUTTER_COVER.get()
            )
        );
        assertThrows(
            UnsupportedOperationException.class,
            () -> Gt6Items.materialFormItems().clear()
        );
        assertThrows(
            UnsupportedOperationException.class,
            () -> Gt6Items.oreBlockItems().clear()
        );
        assertThrows(
            UnsupportedOperationException.class,
            () -> Gt6Items.fluidBuckets().clear()
        );
        assertThrows(
            UnsupportedOperationException.class,
            () -> Gt6Items.catalogTransportItems().clear()
        );
    }

    @Test
    void allChestLockerItemsKeepExactIdentityStackLimitsAndTranslatedHints() {
        var variants = org.gt6modern.core.machine.MaterialChestLockerVariant.all();
        assertEquals(180, variants.size());
        for (var variant : variants) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            var stack = new net.minecraft.world.item.ItemStack(Gt6Items.catalogMachineBlockItems().get(id).get());
            assertEquals(variant.maxItemStack(), stack.getMaxStackSize(), id.toString());
            var item = (org.gt6modern.neoforge.machine.MachineBlockItem) stack.getItem();
            assertEquals(variant.entry(), item.entry());
            var tooltip = new java.util.ArrayList<net.minecraft.network.chat.Component>();
            item.appendHoverText(stack, net.minecraft.world.item.Item.TooltipContext.EMPTY, tooltip,
                net.minecraft.world.item.TooltipFlag.NORMAL);
            var keys = tooltip.stream().map(net.minecraft.network.chat.Component::getContents)
                .filter(net.minecraft.network.chat.contents.TranslatableContents.class::isInstance)
                .map(net.minecraft.network.chat.contents.TranslatableContents.class::cast)
                .map(net.minecraft.network.chat.contents.TranslatableContents::getKey)
                .collect(Collectors.toSet());
            assertTrue(keys.containsAll(variant.chest()
                ? Set.of("tooltip.gt6modern.material_chest.pincers", "tooltip.gt6modern.material_chest.wrench")
                : Set.of("tooltip.gt6modern.material_locker.interact")), id.toString());
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", path);
    }
    @Test void nativeWoodIdentityAndAllDefaultStackLimitsPreserveDeadAndForeignBeech() {
        for (var wood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) for (boolean shelf : new boolean[]{true, false}) {
            var id = ResourceLocation.parse(wood.id(shelf).toString());
            var stack = new net.minecraft.world.item.ItemStack(Gt6Items.catalogMachineBlockItems().get(id).get());
            assertEquals(wood.maxItemStack(shelf), stack.getMaxStackSize(), id.toString());
            assertEquals(wood.id(shelf), ((org.gt6modern.neoforge.machine.MachineBlockItem) stack.getItem()).entry().id());
        }
        for (String tail : new String[]{"7900227", "7800228"}) {
            assertEquals(64, Gt6Items.catalogMachineBlockItems().get(id("machine/storage_item/" + tail)).get().getDefaultInstance().getMaxStackSize());
        }
        assertFalse(Gt6Items.catalogMachineBlockItems().containsKey(id("machine/storage_item/7900")));
    }

    @Test void all120HopperItemsKeepOld64AndNew16StackLimits() {
        var variants = org.gt6modern.core.machine.MaterialHopperVariant.all();
        assertEquals(120, variants.size());
        for (var variant : variants) {
            var item = Gt6Items.catalogMachineBlockItems().get(ResourceLocation.parse(variant.entry().id().toString())).get();
            int expected = variant.entry().legacyId() == 8000 || variant.entry().legacyId() == 8200 ? 64 : 16;
            assertEquals(expected, item.getDefaultInstance().getMaxStackSize(), variant.entry().id().toString());
        }
    }
}
