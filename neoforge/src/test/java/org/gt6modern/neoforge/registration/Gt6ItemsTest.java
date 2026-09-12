// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.junit.jupiter.api.Test;

class Gt6ItemsTest {
    @Test
    void deferredItemsExactlyMatchTheApprovedStarterPlan() {
        Set<ResourceLocation> planned = StarterRegistrationPlan.materialFormItems().stream()
            .map(MaterialFormRegistration::itemId)
            .collect(Collectors.toUnmodifiableSet());

        assertEquals(planned, Gt6Items.materialFormItems().keySet());
        // ISSUE-184: the expected size derives from the approved starter plan
        // itself (T127G task 9 D096, task 11 D098, D099, D100 W-I2, D122
        // W-END, P12-F02 carriers) instead of a hand-maintained total.
        assertEquals(StarterRegistrationPlan.materialFormItems().size(),
            Gt6Items.materialFormItems().size());
        assertEquals(Gt6Blocks.oreBlocks().keySet(), Gt6Items.oreBlockItems().keySet());
    }

    @Test
    void stoneLayerBlockItemsMirrorTheStoneLayerBlocks() {
        // T127G task 7 (D093): every stone-layer block (15 layers x 4
        // variants) plus every stone-layer ore carrier gets a BlockItem —
        // derived from the live block registrations, not a literal count.
        assertEquals(
            Gt6Blocks.stoneLayerBlocks().size() + Gt6Blocks.stoneLayerOreBlocks().size(),
            Gt6Items.stoneLayerBlockItems().size()
        );
        assertEquals(15 * 4, Gt6Blocks.stoneLayerBlocks().size());
        assertEquals(5160, Gt6Blocks.stoneLayerOreBlocks().size());
        assertEquals(
            java.util.stream.Stream.concat(
                Gt6Blocks.stoneLayerBlocks().keySet().stream(),
                Gt6Blocks.stoneLayerOreBlocks().keySet().stream()
            ).collect(Collectors.toUnmodifiableSet()),
            Gt6Items.stoneLayerBlockItems().keySet()
        );
    }

    @Test
    void decorBlockItemsMirrorTheDecorBlocks() {
        // T127G W-I3a (D101): the surface-water fluid blocks have no BlockItems.
        assertEquals(Gt6Blocks.decorBlocks().size(), Gt6Items.decorBlockItems().size());
        assertEquals(Gt6Blocks.coloredClayPitBlocks().size(),
            Gt6Items.coloredClayPitBlockItems().size());
        assertEquals(
            Gt6Blocks.coloredClayPitBlocks().keySet(),
            Gt6Items.coloredClayPitBlockItems().keySet()
        );
    }

    @Test
    void catalogItemCountsDeriveFromTheGeneratedCatalogs() {
        // ISSUE-184: every catalog-item count derives from the generated
        // catalog it mirrors instead of a hand-maintained literal.
        CompleteContentCatalog content = CompleteContentCatalog.loadDefault();
        assertEquals(content.activeForms().size(), Gt6Items.catalogFormItems().size());
        assertEquals(content.standaloneItems().size(),
            Gt6Items.catalogStandaloneItems().size());
        assertEquals(content.standaloneBlocks().size(),
            Gt6Items.catalogBlockItems().size());
        assertEquals(CompleteTransportCatalog.loadDefault().entries().size(),
            Gt6Items.catalogTransportItems().size());
        assertEquals(MachineCatalog.loadDefault().size(),
            Gt6Items.catalogMachineBlockItems().size());
        // Fluid buckets: one per fluid family in the fluid catalog.
        assertEquals(CompleteFluidCatalog.loadDefault().entries().size(),
            Gt6Items.fluidBuckets().size());
    }

    @Test
    void oreBlockItemsMirrorTheOreBlocks() {
        assertEquals(
            Gt6Blocks.oreBlocks().keySet(),
            Gt6Items.oreBlockItems().keySet()
        );
        assertEquals(
            Gt6Blocks.machineBlocks().keySet(),
            Gt6Items.catalogMachineBlockItems().keySet()
        );
    }

    @Test
    void sentinelMaterialFormItemsMatchTheReviewedBatches() {
        assertFalse(Gt6Items.materialFormItems().containsKey(id("bronze_ore")));
        assertFalse(Gt6Items.materialFormItems().containsKey(id("bronze_crushed")));
        assertTrue(Gt6Items.materialFormItems().containsKey(id("red_jasper_dust")));
        assertTrue(Gt6Items.materialFormItems().containsKey(id("ocean_jasper_ore")));
        assertTrue(Gt6Items.materialFormItems().containsKey(id("cinnabar_gem")));
        assertTrue(Gt6Items.oreBlockItems().containsKey(id("sand_small_rainforest_jasper_ore")));
    }

    @Test
    void sentinelItemIdsKeepTheirStablePaths() {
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
    }

    @Test
    void theSharedItemMapsAreImmutable() {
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

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", path);
    }
}
