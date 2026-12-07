// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link SolidFuels} (zero test references): the burning-box solid-fuel
 * table, its row ash invariant, the legacy furnace burn times and the M1-coal heat scaling. */
class SolidFuelsTest {
    private static NamespacedId id(String path) {
        return new NamespacedId("gt6modern", path);
    }

    /** material|burnTicks|ash material|ash form|ash count, transcribed from the pinned MT burning table. */
    private static final String[] EXPECTED = {
        "wood|300|ashes|tiny_dust|1",
        "charcoal|1600|ashes|dust_small|1",
        "coal|1600|dark_ashes|dust_small|1",
        "coal_coke|3200|dark_ashes|tiny_dust|1",
        "anthracite|4800|dark_ashes|dust_small|2",
        "prismane|9600|dark_ashes|dust|1",
        "lonsdaleite|19200|dark_ashes|dust|2",
        "lignite|800|dark_ashes|dust_small|1",
        "lignite_coke|1600|dark_ashes|tiny_dust|1",
        "pet_coke|6400|dark_ashes|tiny_dust|1",
        "peat|2000|ashes|dust_small|2",
        "peat_bituminous|2400|-|-|0",
    };

    @Test
    void everyRowMatchesTheLegacyBurningTable() {
        assertEquals(EXPECTED.length, SolidFuels.rows().size());
        for (String spec : EXPECTED) {
            String[] cells = spec.split("\\|", -1);
            SolidFuels.Row row = SolidFuels.byMaterial(id(cells[0]));
            assertTrue(row != null, "missing row " + cells[0]);
            assertEquals(Long.parseLong(cells[1]), row.burnTicks(), "burn ticks for " + cells[0]);
            if (cells[2].equals("-")) {
                assertFalse(row.hasAsh(), cells[0]);
                assertNull(row.ashMaterial(), cells[0]);
                assertNull(row.ashForm(), cells[0]);
                assertEquals(0, row.ashCountPerItem(), cells[0]);
            } else {
                assertEquals(id(cells[2]), row.ashMaterial(), "ash material for " + cells[0]);
                assertEquals(cells[3], row.ashForm(), "ash form for " + cells[0]);
                assertEquals(Integer.parseInt(cells[4]), row.ashCountPerItem(), "ash count for " + cells[0]);
            }
            assertEquals(row.burnTicks() * 30_000L / 1_600L, SolidFuels.heatPerItem(row),
                "heat scales from the M1 coal anchor for " + cells[0]);
        }
    }

    @Test
    void tableHoldsTheLegacyBurningRows() {
        assertEquals(12, SolidFuels.rows().size());
        assertEquals(300L, SolidFuels.byMaterial(id("wood")).burnTicks());
        assertEquals(1_600L, SolidFuels.byMaterial(id("coal")).burnTicks(), "8 x 200 ticks");
        assertEquals(2_400L, SolidFuels.byMaterial(id("peat_bituminous")).burnTicks());
    }

    @Test
    void byMaterialResolvesRowsAndAsh() {
        SolidFuels.Row coal = SolidFuels.byMaterial(id("coal"));
        assertTrue(coal.hasAsh());
        assertEquals(id("dark_ashes"), coal.ashMaterial());
        assertEquals("dust_small", coal.ashForm());
        assertEquals(1, coal.ashCountPerItem());
        assertEquals(id("ashes"), SolidFuels.byMaterial(id("wood")).ashMaterial());
        assertEquals("tiny_dust", SolidFuels.byMaterial(id("wood")).ashForm());
    }

    @Test
    void peatBituminousBurnsToNothing() {
        SolidFuels.Row row = SolidFuels.byMaterial(id("peat_bituminous"));
        assertFalse(row.hasAsh());
        assertNull(row.ashMaterial());
    }

    @Test
    void unknownOrNullMaterialHasNoRow() {
        assertNull(SolidFuels.byMaterial(null));
        assertNull(SolidFuels.byMaterial(id("not_a_fuel")));
    }

    @Test
    void heatScalesFromTheM1CoalAnchor() {
        assertEquals(30_000L, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("coal"))));
        assertEquals(30_000L, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("charcoal"))));
        assertEquals(5_625L, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("wood"))));
        assertEquals(37_500L, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("peat"))));
        assertEquals(45_000L, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("peat_bituminous"))));
    }

    @Test
    void rowEnforcesPositiveBurnTimeAndAshPairs() {
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), 0L, null, null, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), -1L, null, null, 0));
        // ash material present but form/count missing
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), 1L, id("ashes"), null, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), 1L, id("ashes"), "dust", 0));
        // form present but no ash material
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), 1L, null, "dust", 1));
        // a positive ash count without a material/form is a malformed partial tuple
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), 1L, null, null, 2));
        SolidFuels.Row noAsh = new SolidFuels.Row(id("x"), 1L, null, null, 0);
        assertFalse(noAsh.hasAsh());
    }

    @Test
    void heatRejectsNullRow() {
        assertThrows(NullPointerException.class, () -> SolidFuels.heatPerItem(null));
    }
}
