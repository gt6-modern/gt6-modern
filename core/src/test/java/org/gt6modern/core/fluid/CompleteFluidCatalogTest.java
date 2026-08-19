// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class CompleteFluidCatalogTest {
    @Test
    void loadsCompleteOwnedCatalogAndExactSentinels() {
        CompleteFluidCatalog catalog = CompleteFluidCatalog.loadDefault();

        assertEquals(681, catalog.entries().size());
        assertEquals(152, catalog.fixedContainers().size());
        FluidCatalogEntry steam = catalog.resolveLegacyName("steam").orElseThrow();
        assertEquals(FluidId.gt6Modern("steam"), steam.id());
        assertEquals(FluidPhase.GAS, steam.phase());
        assertEquals(373, steam.temperatureKelvin());
        assertEquals(160_000, steam.amountPerMaterialUnitMb());
        assertEquals(-1_000, steam.density());

        FluidCatalogEntry plasma = catalog.resolveLegacyName("heliumplasma").orElseThrow();
        assertEquals(FluidPhase.PLASMA, plasma.phase());
        assertEquals(10_000, plasma.temperatureKelvin());
        assertEquals(15, plasma.luminosity());

        FluidCatalogEntry moltenCopper = catalog.resolveLegacyName("molten.copper")
            .orElseThrow();
        assertEquals(FluidId.gt6Modern("molten_copper"), moltenCopper.id());
        assertEquals(FluidPhase.LIQUID, moltenCopper.phase());
        assertTrue(moltenCopper.temperatureKelvin() > 1_000);
    }

    @Test
    void everyFixedContainerRoundTripsWithoutLossOrDuplication() {
        CompleteFluidCatalog catalog = CompleteFluidCatalog.loadDefault();
        for (FixedFluidContainerDefinition container : catalog.fixedContainers()) {
            long capacity = container.contents().amountMb();
            var fill = FixedFluidContainerTransfer.fill(
                container,
                container.emptyItemId(),
                new FluidVolume(container.contents().fluidId(), capacity + 17)
            ).orElseThrow();
            assertEquals(container.fullItemId(), fill.outputItem());
            assertEquals(capacity, fill.consumed().amountMb());
            assertEquals(17, fill.fluidRemainingMb());

            var drain = FixedFluidContainerTransfer.drain(
                container, fill.outputItem(), capacity + 23
            ).orElseThrow();
            assertEquals(container.emptyItemId(), drain.outputItem());
            assertEquals(fill.consumed(), drain.produced());
            assertEquals(23, drain.requestRemainderMb());
            assertEquals(capacity + 17, fill.consumed().amountMb() + fill.fluidRemainingMb());
        }
    }

    @Test
    void fixedContainersRejectPartialOrWrongFluidConversions() {
        FixedFluidContainerDefinition container = CompleteFluidCatalog.loadDefault()
            .fixedContainers().getFirst();
        long capacity = container.contents().amountMb();

        assertFalse(FixedFluidContainerTransfer.fill(
            container,
            container.emptyItemId(),
            new FluidVolume(FluidId.gt6Modern("steam"), capacity)
        ).isPresent());
        assertFalse(FixedFluidContainerTransfer.drain(
            container, container.fullItemId(), capacity - 1
        ).isPresent());
        assertFalse(FixedFluidContainerTransfer.drain(
            container, NamespacedId.parse("minecraft:glass_bottle"), capacity
        ).isPresent());
    }
}
