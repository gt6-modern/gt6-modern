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
                    || entry.kind() == TransportKind.ELECTRIC_CABLE
                    || entry.kind() == TransportKind.LASER_WIRE,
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
            300, false, false, false, false
        )));
        assertTrue(wood.accepts(new TransportMediumProperties(
            341, false, false, false, false
        )));
        assertTrue(wood.accepts(new TransportMediumProperties(
            300, true, false, false, false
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
    @Test
    void gasAdmissionChangesOnlyCatalogPipesAndKeepsOtherHazardGuards() {
        int nonProof = 0;
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            var runtime = new NativeTransportRuntime(entry);
            if (entry.kind() != TransportKind.FLUID_PIPE) {
                assertFalse(runtime.accepts(new TransportMediumProperties(300, true, false, false, false)));
            } else if (!entry.hasFlag("GAS_PROOF")) {
                nonProof++;
                assertTrue(runtime.accepts(new TransportMediumProperties(329, true, false, false, false)));
                assertTrue(runtime.accepts(new TransportMediumProperties(341, true, false, false, false)));
                assertFalse(runtime.accepts(new TransportMediumProperties(329, true, true, false, false)));
                assertTrue(runtime.accepts(new TransportMediumProperties(329, true, false, true, false)));
                assertFalse(runtime.accepts(new TransportMediumProperties(329, true, false, false, true)));
            }
        }
        assertEquals(14, nonProof);
    }

    @Test
    void plasmaAdmissionAcrossCatalogRetainsKindAcidAndMagicGuards() {
        int pipes = 0;
        int proof = 0;
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            var runtime = new NativeTransportRuntime(entry);
            boolean pipe = entry.kind() == TransportKind.FLUID_PIPE;
            assertEquals(pipe, runtime.accepts(new TransportMediumProperties(10000, true, false, true, false)), entry.id().toString());
            assertEquals(pipe && entry.hasFlag("ACID_PROOF"), runtime.accepts(new TransportMediumProperties(10000, true, true, true, false)));
            assertEquals(pipe && entry.hasFlag("MAGIC_PROOF"), runtime.accepts(new TransportMediumProperties(10000, true, false, true, true)));
            if (pipe) { pipes++; if (entry.hasFlag("PLASMA_PROOF")) proof++; }
        }
        assertEquals(280, pipes);
        assertEquals(49, proof);
    }

    @Test
    void laserAdapterPreservesPacketWithoutLoss() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        NativeTransportRuntime runtime = new NativeTransportRuntime(
                catalog.byLegacyId(24_900).orElseThrow());

        assertEquals(java.util.Optional.of(StarterEnergyTypes.LIGHT),
                NativeTransportRuntime.energyFamily(TransportKind.LASER_WIRE));

        EnergyPacket offer = new EnergyPacket(StarterEnergyTypes.LIGHT, -16, 3);

        var sim = runtime.transferEnergy(offer, true);
        assertEquals(3, sim.transferredPackets());
        assertEquals(java.util.Optional.of(new EnergyPacket(StarterEnergyTypes.LIGHT, -16, 3)), sim.output());
        assertFalse(sim.overloaded());
        assertEquals(0, sim.packetsThisTick());

        var real = runtime.transferEnergy(offer, false);
        assertEquals(3, real.transferredPackets());
        assertEquals(3, real.packetsThisTick());

        var wrong = runtime.transferEnergy(
                new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 3, 3), false);
        assertEquals(0, wrong.transferredPackets());
        assertEquals(java.util.Optional.empty(), wrong.output());
        assertEquals(3, wrong.packetsThisTick());

        runtime.beginTick();
        assertEquals(0, runtime.transferEnergy(offer, true).packetsThisTick());
    }
}
