// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * P12-F06 S1: the fuel-value core model. Locks the legacy semantics of the
 * fuel-map entries (pinned 3703e403): signed generation rate (negative EUt =
 * net power output), positive burn duration, absolute per-input yield
 * (Recipe.getAbsoluteTotalPower L723-725), the glue row of Loader_Fuels L60 as
 * the reference entry, map membership, and the registry lookup.
 */
class FuelMapTest {
    private static final FluidId GLUE = FluidId.parse("gt6modern:glue");
    private static final FluidId CARBON_DIOXIDE = FluidId.parse("gt6modern:carbon_dioxide");
    private static final NamespacedId COAL_DUST = NamespacedId.parse("gt6modern:item/dust/coal");

    /** Loader_Fuels L60: one litre of glue burns 48 ticks at 16 EU/t into CO2. */
    private static FuelEntry glueRow() {
        return new FuelEntry(FuelMapId.BURN, null, new FluidVolume(GLUE, 1),
            -16, 48, List.of(new FluidVolume(CARBON_DIOXIDE, 1)), List.of());
    }

    /** Loader_Fuels L65-69 shape: a fluidized-bed row takes an item plus calcite water. */
    private static FuelEntry fluidBedRow() {
        return new FuelEntry(FuelMapId.FLUID_BED, COAL_DUST, new FluidVolume(GLUE, 72),
            -1, 768, List.of(), List.of(new FuelEntry.ItemYield(COAL_DUST, 1)));
    }

    @Test
    void absoluteFuelValueFollowsLegacyGetAbsoluteTotalPower() {
        assertEquals(768, glueRow().absoluteFuelValue());
        assertEquals(768, fluidBedRow().absoluteFuelValue());
    }

    @Test
    void positiveRateAndNonPositiveDurationAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FuelEntry(FuelMapId.BURN,
            null, new FluidVolume(GLUE, 1), 16, 48, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new FuelEntry(FuelMapId.BURN,
            null, new FluidVolume(GLUE, 1), -16, 0, List.of(), List.of()));
    }

    @Test
    void entryWithoutAnyInputIsRejectedButItemAndFluidInputsCoexist() {
        assertThrows(IllegalArgumentException.class, () -> new FuelEntry(FuelMapId.BURN,
            null, null, -16, 48, List.of(), List.of()));
        assertEquals(COAL_DUST, fluidBedRow().inputItemId());
        assertEquals(1, fluidBedRow().itemOutputs().size());
    }

    @Test
    void fuelMapLookupMatchesFluidAmountAndItem() {
        FuelMap burn = new FuelMap(FuelMapId.BURN, List.of(glueRow()));
        assertNotNull(burn.find(new FluidVolume(GLUE, 1)));
        assertNotNull(burn.find(new FluidVolume(GLUE, 1000)));
        assertNull(burn.find(new FluidVolume(CARBON_DIOXIDE, 1)));
        assertNull(burn.find(COAL_DUST));

        FuelMap bed = new FuelMap(FuelMapId.FLUID_BED, List.of(fluidBedRow()));
        assertNotNull(bed.find(COAL_DUST));
        assertNull(bed.find(new FluidVolume(GLUE, 1)));
    }

    @Test
    void mapMembershipIsEnforced() {
        assertThrows(IllegalArgumentException.class, () -> new FuelMap(FuelMapId.GAS, List.of(glueRow())));
    }

    @Test
    void registryExposesAllNineLegacyMaps() {
        List<FuelMapId> ids = List.of(FuelMapId.FURNACE, FuelMapId.FLUID_BED, FuelMapId.BURN,
            FuelMapId.GAS, FuelMapId.HOT, FuelMapId.PLASMA, FuelMapId.ENGINE, FuelMapId.TURBINE,
            FuelMapId.MAGIC);
        assertEquals(9, ids.size());
        assertEquals(9, ids.stream().distinct().count());
        for (FuelMapId id : ids) {
            assertNotNull(StarterFuelMaps.byId(id), id.id().path());
            assertEquals(id, StarterFuelMaps.byId(id).id());
        }
        assertNull(StarterFuelMaps.byId(null));
    }
}
