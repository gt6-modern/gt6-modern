// SPDX-License-Identifier: AGPL-3.0-or-later

package org.gt6modern.neoforge.transport;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogFluidPipeCauldronEndpointTest {

    private static final long CAP_333 = 333L;
    private static final long CAP_334 = 334L;

    private static final long CAP_300 = catalogCapacity(26121);
    private static final long CAP_900 = catalogCapacity(26125);
    private static final long CAP_1800 = catalogCapacity(26123);

    private static long catalogCapacity(int legacyId) {
        return CompleteTransportCatalog.loadDefault().byLegacyId(legacyId).orElseThrow().capacity();
    }

    private static BlockState emptyCauldron() {
        return Blocks.CAULDRON.defaultBlockState();
    }

    private static BlockState waterCauldron(int level) {
        return Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(LayeredCauldronBlock.LEVEL, level);
    }

    private static BlockState stone() {
        return Blocks.STONE.defaultBlockState();
    }

    private static BlockState lavaCauldron() {
        return Blocks.LAVA_CAULDRON.defaultBlockState();
    }

    private static BlockState powderSnowCauldron() {
        return Blocks.POWDER_SNOW_CAULDRON.defaultBlockState();
    }

    @Test
    void emptyCauldronWithoutCapabilityNeeds334() {
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(emptyCauldron(), CAP_300, false));
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(emptyCauldron(), CAP_333, false));
        assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(emptyCauldron(), CAP_334, false));
        assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(emptyCauldron(), CAP_900, false));
        assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(emptyCauldron(), CAP_1800, false));
    }

    @Test
    void waterCauldronLevels1to3WithoutCapabilityNeed334() {
        for (int level = 1; level <= 3; level++) {
            BlockState state = waterCauldron(level);
            assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(state, CAP_300, false));
            assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(state, CAP_333, false));
            assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(state, CAP_334, false));
            assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(state, CAP_900, false));
            assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(state, CAP_1800, false));
        }
    }

    @Test
    void cauldronWithCapabilityStillRequires334() {
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(emptyCauldron(), CAP_333, true));
        assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(emptyCauldron(), CAP_334, true));
        assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(emptyCauldron(), CAP_900, true));
        assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(emptyCauldron(), CAP_1800, true));
        for (int level = 1; level <= 3; level++) {
            BlockState state = waterCauldron(level);
            assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(state, CAP_333, true));
            assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(state, CAP_334, true));
            assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(state, CAP_900, true));
            assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(state, CAP_1800, true));
        }
    }

    @Test
    void nonCauldronConnectedOnlyWithCapability() {
        assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(stone(), CAP_300, true));
        assertTrue(CatalogTransportBlock.fluidCauldronEndpoint(stone(), CAP_900, true));
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(stone(), CAP_300, false));
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(stone(), CAP_900, false));
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(stone(), CAP_334, false));

        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(lavaCauldron(), CAP_300, false));
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(lavaCauldron(), CAP_900, false));
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(lavaCauldron(), CAP_1800, false));

        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(powderSnowCauldron(), CAP_300, false));
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(powderSnowCauldron(), CAP_900, false));
        assertFalse(CatalogTransportBlock.fluidCauldronEndpoint(powderSnowCauldron(), CAP_1800, false));
    }
    @Test
    void exactCatalogFixtureCapacities() {
        org.junit.jupiter.api.Assertions.assertEquals(300L, CAP_300);
        org.junit.jupiter.api.Assertions.assertEquals(900L, CAP_900);
        org.junit.jupiter.api.Assertions.assertEquals(1800L, CAP_1800);
    }
}
