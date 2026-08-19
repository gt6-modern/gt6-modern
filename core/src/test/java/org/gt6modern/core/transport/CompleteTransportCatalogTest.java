// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CompleteTransportCatalogTest {
    @Test
    void loadsEveryExpandedLegacyTransportDefinition() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();

        assertEquals(1_096, catalog.entries().size());
        assertEquals(52, catalog.entries(TransportKind.ROTATIONAL_AXLE).size());
        assertEquals(480, catalog.entries(TransportKind.ELECTRIC_WIRE).size());
        assertEquals(150, catalog.entries(TransportKind.ELECTRIC_CABLE).size());
        assertEquals(126, catalog.entries(TransportKind.ITEM_PIPE).size());
        assertEquals(280, catalog.entries(TransportKind.FLUID_PIPE).size());
        assertEquals(6, catalog.entries(TransportKind.REDSTONE_WIRE).size());
        assertEquals(1, catalog.entries(TransportKind.LASER_WIRE).size());
        assertEquals(1, catalog.entries(TransportKind.LOGISTICS_WIRE).size());
    }

    @Test
    void preservesExactElectricalAndPipeSentinels() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        TransportCatalogEntry tinCable = catalog.byLegacyId(28_066).orElseThrow();
        assertEquals(TransportKind.ELECTRIC_CABLE, tinCable.kind());
        assertEquals(32, tinCable.maximumPacketSize());
        assertEquals(1, tinCable.bandwidth());
        assertEquals(1, tinCable.perSegmentLoss());
        assertTrue(tinCable.hasFlag("INSULATED"));

        TransportCatalogEntry brassPipe = catalog.byLegacyId(25_002).orElseThrow();
        assertEquals(TransportKind.ITEM_PIPE, brassPipe.kind());
        assertEquals(1, brassPipe.capacity());
        assertEquals(32_768, brassPipe.routingCost());

        TransportCatalogEntry woodPipe = catalog.byLegacyId(26_000).orElseThrow();
        assertEquals(50, woodPipe.capacity());
        assertEquals(340, woodPipe.maximumTemperature());
    }
}
