// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

class BronzeDrumDefinitionTest {
    @Test void locksExactIdentityCapacityAndStrictTemperatureBoundary() {
        assertEquals(32102, BronzeDrumDefinition.LEGACY_ID);
        assertEquals(64_000, BronzeDrumDefinition.CAPACITY_MB);
        assertTrue(BronzeDrumDefinition.allows(new BronzeDrumDefinition.FluidProperties(false, false, false, false, 1695)));
        assertFalse(BronzeDrumDefinition.allows(new BronzeDrumDefinition.FluidProperties(false, false, false, false, 1696)));
    }
    @Test void rejectsEveryUnproofedHazardAndPreservesOneTankIdentity() {
        assertFalse(BronzeDrumDefinition.allows(new BronzeDrumDefinition.FluidProperties(true, false, false, false, 300)));
        assertFalse(BronzeDrumDefinition.allows(new BronzeDrumDefinition.FluidProperties(false, true, false, false, 300)));
        assertFalse(BronzeDrumDefinition.allows(new BronzeDrumDefinition.FluidProperties(false, false, true, false, 300)));
        assertFalse(BronzeDrumDefinition.allows(new BronzeDrumDefinition.FluidProperties(false, false, false, true, 300)));
        BronzeDrumState state = new BronzeDrumState();
        CeramicJugFluid water = fluid("water", 64_000), lava = fluid("lava", 1);
        assertEquals(64_000, state.insert(water, false));
        assertEquals(0, state.insert(lava, false));
        assertEquals(64_000, state.contents().orElseThrow().amountMb());
    }
    @Test void metalDrumFamilyLocksExactIdsStrictBoundsAndAcidDifference() {
        assertEquals(32064, BronzeDrumDefinition.INVAR.legacyId());
        assertEquals(32716, BronzeDrumDefinition.STAINLESS_STEEL.legacyId());
        assertTrue(BronzeDrumDefinition.INVAR.allows(new BronzeDrumDefinition.FluidProperties(false, false, false, false, 2394)));
        assertFalse(BronzeDrumDefinition.INVAR.allows(new BronzeDrumDefinition.FluidProperties(false, false, false, false, 2395)));
        assertTrue(BronzeDrumDefinition.STAINLESS_STEEL.allows(new BronzeDrumDefinition.FluidProperties(false, false, false, false, 2427)));
        assertFalse(BronzeDrumDefinition.STAINLESS_STEEL.allows(new BronzeDrumDefinition.FluidProperties(false, false, false, false, 2428)));
        var acid = new BronzeDrumDefinition.FluidProperties(false, false, true, false, 300);
        assertFalse(BronzeDrumDefinition.INVAR.allows(acid));
        assertTrue(BronzeDrumDefinition.STAINLESS_STEEL.allows(acid));
        for (var definition : java.util.List.of(BronzeDrumDefinition.INVAR, BronzeDrumDefinition.STAINLESS_STEEL)) {
            assertFalse(definition.allows(new BronzeDrumDefinition.FluidProperties(true, false, false, false, 300)));
            assertFalse(definition.allows(new BronzeDrumDefinition.FluidProperties(false, true, false, false, 300)));
            assertFalse(definition.allows(new BronzeDrumDefinition.FluidProperties(false, false, false, true, 300)));
        }
    }
    @Test void ownsAnIndependentVersionedSnapshotBoundary() {
        BronzeDrumState state = new BronzeDrumState();
        assertEquals(1_000, state.insert(fluid("nitrogen", 1_000), false));
        BronzeDrumSnapshot snapshot = state.snapshot();
        assertEquals(BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION, snapshot.schemaVersion());
        assertThrows(IllegalArgumentException.class, () -> state.restore(
            new BronzeDrumSnapshot(2, snapshot.contents())
        ));
    }
    private static CeramicJugFluid fluid(String id, long amount) {
        return new CeramicJugFluid(FluidId.parse("gt6modern:" + id), amount, CeramicJugFluid.Phase.LIQUID, false, false, false, false, 300, "none");
    }
}
