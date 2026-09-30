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
 * P12-F06 S1/S2: the fuel-value core model and the reviewed fuel rows. Locks
 * the legacy semantics of the fuel-map entries (pinned 3703e403): signed
 * generation rate (negative EUt = net power output), positive burn duration,
 * absolute per-input yield (Recipe.getAbsoluteTotalPower L723-725), map
 * membership, the registry lookup, and the reviewed batch-021 row ledger
 * (Loader_Fuels L45 glue row as the fluid reference and L39 coal dust as the
 * fluidized-bed reference).
 */
class FuelMapTest {
    private static final FluidId GLUE = FluidId.parse("gt6modern:glue");
    private static final FluidId CARBON_DIOXIDE = FluidId.parse("gt6modern:carbon_dioxide");
    private static final NamespacedId COAL = NamespacedId.parse("gt6modern:coal");
    private static final NamespacedId DARK_ASHES = NamespacedId.parse("gt6modern:dark_ashes");

    /** Loader_Fuels L45: one litre of glue burns 1 tick at 4 EU/t into CO2. */
    private static FuelEntry glueRow() {
        return new FuelEntry(FuelMapId.BURN, null, null, null,
            new FluidVolume(GLUE, 1), -4, 1,
            List.of(new FluidVolume(CARBON_DIOXIDE, 1)), List.of());
    }

    /** Loader_Fuels L39 shape: one coal dust plus calcite water in the fluid bed. */
    private static FuelEntry fluidBedRow() {
        return new FuelEntry(FuelMapId.FLUID_BED, null, COAL, "dust",
            new FluidVolume(FluidId.parse("gt6modern:molten_calcite"), 72), -1, 120_000,
            List.of(),
            List.of(new FuelEntry.ItemYield(DARK_ASHES, "dust_div72", 9)));
    }

    @Test
    void absoluteFuelValueFollowsLegacyGetAbsoluteTotalPower() {
        assertEquals(4, glueRow().absoluteFuelValue());
        assertEquals(120_000, fluidBedRow().absoluteFuelValue());
    }

    @Test
    void positiveRateAndNonPositiveDurationAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FuelEntry(FuelMapId.BURN,
            null, null, null, new FluidVolume(GLUE, 1), 16, 48, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new FuelEntry(FuelMapId.BURN,
            null, null, null, new FluidVolume(GLUE, 1), -16, 0, List.of(), List.of()));
    }

    @Test
    void entryWithoutAnyInputIsRejectedButInputsMayCoexist() {
        assertThrows(IllegalArgumentException.class, () -> new FuelEntry(FuelMapId.BURN,
            null, null, null, null, -16, 48, List.of(), List.of()));
        assertEquals(COAL, fluidBedRow().inputMaterial());
        assertEquals("dust", fluidBedRow().inputForm());
        assertEquals(1, fluidBedRow().itemOutputs().size());
    }

    @Test
    void materialFormInputMustComeInPairs() {
        assertThrows(IllegalArgumentException.class, () -> new FuelEntry(FuelMapId.FLUID_BED,
            null, COAL, null, null, -1, 120_000, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new FuelEntry(FuelMapId.FLUID_BED,
            null, null, "dust", null, -1, 120_000, List.of(), List.of()));
    }

    @Test
    void fuelMapLookupMatchesFluidAmountMaterialFormAndItem() {
        FuelMap burn = new FuelMap(FuelMapId.BURN, List.of(glueRow()));
        assertNotNull(burn.find(new FluidVolume(GLUE, 1)));
        assertNotNull(burn.find(new FluidVolume(GLUE, 1000)));
        assertNull(burn.find(new FluidVolume(CARBON_DIOXIDE, 1)));
        assertNull(burn.find(COAL, "dust"));

        FuelMap bed = new FuelMap(FuelMapId.FLUID_BED, List.of(fluidBedRow()));
        assertNotNull(bed.find(COAL, "dust"));
        assertNull(bed.find(COAL, "small_dust"));
        assertNull(bed.find(new NamespacedId("gt6modern", "charcoal"), "dust"));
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

    @Test
    void reviewedBatchFillsSixMapsWithTheReviewedLedgerCounts() {
        // batch-021-fuels: 120 rows over six maps; furnace/plasma/magic stay empty.
        assertEquals(0, StarterFuelMaps.FURNACE.entries().size());
        assertEquals(37, StarterFuelMaps.FLUID_BED.entries().size());
        assertEquals(45, StarterFuelMaps.BURN.entries().size());
        assertEquals(9, StarterFuelMaps.GAS.entries().size());
        assertEquals(11, StarterFuelMaps.HOT.entries().size());
        assertEquals(0, StarterFuelMaps.PLASMA.entries().size());
        assertEquals(17, StarterFuelMaps.ENGINE.entries().size());
        assertEquals(1, StarterFuelMaps.TURBINE.entries().size());
        assertEquals(0, StarterFuelMaps.MAGIC.entries().size());
    }

    @Test
    void reviewedReferenceRowsCarryTheLegacyValues() {
        // Loader_Fuels L45 glue row (via batch-021 burn/glue).
        FuelEntry glue = StarterFuelMaps.BURN.find(new FluidVolume(GLUE, 1));
        assertNotNull(glue);
        assertEquals(-4, glue.burnRatePerTick());
        assertEquals(1, glue.burnDurationTicks());
        assertEquals(4, glue.absoluteFuelValue());

        // Loader_Fuels L39 coal dust row (via batch-021 fluid_bed/coal_dust).
        FuelEntry coalDust = StarterFuelMaps.FLUID_BED.find(COAL, "dust");
        assertNotNull(coalDust);
        assertEquals(-1, coalDust.burnRatePerTick());
        assertEquals(120_000, coalDust.burnDurationTicks());
        assertEquals(72, coalDust.inputFluid().amountMb());
        assertEquals(new FuelEntry.ItemYield(DARK_ASHES, "dust_div72", 9),
            coalDust.itemOutputs().getFirst());

        // Loader_Fuels L192 lava row: the only native-namespace fuel input.
        FuelEntry lava = StarterFuelMaps.HOT.find(
            new FluidVolume(FluidId.parse("minecraft:lava"), 1));
        assertNotNull(lava);
        assertEquals(-16, lava.burnRatePerTick());
        assertEquals(EU_PER_LAVA_DIV_16, lava.burnDurationTicks());
    }

    @Test
    void aliasAndNoOutputDropRowsAreAbsentFromTheRegistry() {
        // naturalgas / gas.natural are FL aliases of gas_natural_gas (FL.java
        // L410): their duplicate rows are rejected by the legacy collision check
        // (Recipe.java L285), so gas_natural_gas must appear exactly once per map.
        FluidId gasNatural = FluidId.parse("gt6modern:gas_natural_gas");
        assertEquals(1, StarterFuelMaps.BURN.entries().stream()
            .filter(entry -> entry.inputFluid() != null
                && entry.inputFluid().fluidId().equals(gasNatural)).count());
        assertEquals(1, StarterFuelMaps.GAS.entries().stream()
            .filter(entry -> entry.inputFluid() != null
                && entry.inputFluid().fluidId().equals(gasNatural)).count());

        // Loader_Fuels L191 Blaze row has NF output and aNeedsOutputs rejects it;
        // peat_bituminous fluid-bed rows burn to nothing for the same reason.
        assertNull(StarterFuelMaps.HOT.find(
            new FluidVolume(FluidId.parse("gt6modern:blaze"), 1)));
        assertNull(StarterFuelMaps.FLUID_BED.find(
            NamespacedId.parse("gt6modern:peat_bituminous"), "dust"));
        // Loader_Fuels L42 (1/72nd dust) rows all fall below the ash granularity.
        for (String material : new String[] {"coal", "charcoal", "anthracite", "prismane"}) {
            assertNull(StarterFuelMaps.FLUID_BED.find(
                NamespacedId.parse("gt6modern:" + material), "dust_div72"));
        }
    }

    /** CS.java L216: EU_PER_LAVA = 80; the legacy row divides it by 16. */
    private static final int EU_PER_LAVA_DIV_16 = 5;
}
