// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class NativeTransportRuntimeTest {
    @Test
    void everyDefinitionConstructsAnExactRuntimeWithoutFamilyCollapse() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        catalog.entries().forEach(entry -> {
            NativeTransportRuntime runtime = new NativeTransportRuntime(entry);
            assertEquals(entry, runtime.definition());
            assertEquals(
                entry.kind() == TransportKind.ROTATIONAL_AXLE
                    || entry.kind() == TransportKind.ELECTRIC_WIRE
                    || entry.kind() == TransportKind.ELECTRIC_CABLE,
                NativeTransportRuntime.energyFamily(entry.kind()).isPresent()
            );
        });
    }

    @Test
    void itemAndFluidBudgetsAreTransactionalAndResetPerTick() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        NativeTransportRuntime item = new NativeTransportRuntime(
            catalog.byLegacyId(25_002).orElseThrow()
        );
        assertEquals(1, item.reserve(4, true).acceptedUnits());
        assertEquals(0, item.usedUnitsThisTick());
        assertEquals(1, item.reserve(4, false).acceptedUnits());
        assertEquals(0, item.reserve(1, false).acceptedUnits());
        item.beginTick();
        assertEquals(1, item.reserve(1, false).acceptedUnits());

        NativeTransportRuntime fluid = new NativeTransportRuntime(
            catalog.byLegacyId(26_000).orElseThrow()
        );
        assertEquals(50, fluid.reserve(80, false).acceptedUnits());
        assertEquals(0, fluid.reserve(1, false).acceptedUnits());
    }

    @Test
    void fluidProofsAndEnergyLossUseCatalogLimits() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        NativeTransportRuntime wood = new NativeTransportRuntime(
            catalog.byLegacyId(26_000).orElseThrow()
        );
        assertTrue(wood.accepts(new TransportMediumProperties(
            300, false, false, false, false, false
        )));
        assertFalse(wood.accepts(new TransportMediumProperties(
            341, false, false, false, false, false
        )));
        assertFalse(wood.accepts(new TransportMediumProperties(
            300, true, false, false, false, false
        )));

        NativeTransportRuntime cable = new NativeTransportRuntime(
            catalog.byLegacyId(28_066).orElseThrow()
        );
        assertEquals(31, cable.transferEnergy(new EnergyPacket(
            StarterEnergyTypes.ELECTRICITY, 32, 1
        ), false).output().orElseThrow().signedSize());
        assertThrows(IllegalStateException.class, () -> wood.transferEnergy(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false
        ));
    }
}
