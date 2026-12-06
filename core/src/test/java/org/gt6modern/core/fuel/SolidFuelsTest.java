// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link SolidFuels} (zero test references): the eleven legacy burning
 * materials (+ peat_bituminous) of the 1102/1199 burning boxes, their burn ticks, ash pairing
 * and the M1-coal-anchored heat scaling. */
class SolidFuelsTest {
    private static NamespacedId id(String path) {
        return new NamespacedId("gt6modern", path);
    }

    @Test
    void rowsAreTheLegacyBurningMaterials() {
        List<SolidFuels.Row> rows = SolidFuels.rows();
        assertEquals(12, rows.size());
        SolidFuels.Row wood = SolidFuels.byMaterial(id("wood"));
        assertEquals(300, wood.burnTicks());
        assertTrue(wood.hasAsh());
        assertEquals(id("ashes"), wood.ashMaterial());
        assertEquals("tiny_dust", wood.ashForm());
        assertEquals(1, wood.ashCountPerItem());
    }

    @Test
    void peatBituminousBurnsToNothing() {
        SolidFuels.Row peat = SolidFuels.byMaterial(id("peat_bituminous"));
        assertEquals(2400, peat.burnTicks());
        assertFalse(peat.hasAsh());
        assertNull(peat.ashMaterial());
    }

    @Test
    void burnTicksScaleByTwoHundred() {
        assertEquals(1600, SolidFuels.byMaterial(id("coal")).burnTicks());
        assertEquals(1600, SolidFuels.byMaterial(id("charcoal")).burnTicks());
        assertEquals(4800, SolidFuels.byMaterial(id("anthracite")).burnTicks());
        assertEquals(800, SolidFuels.byMaterial(id("lignite")).burnTicks());
    }

    @Test
    void byMaterialReturnsNullForUnknownOrNull() {
        assertNull(SolidFuels.byMaterial(null));
        assertNull(SolidFuels.byMaterial(id("not_a_fuel")));
    }

    @Test
    void heatPerItemScalesFromTheCoalAnchor() {
        assertEquals(30_000, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("coal"))));
        assertEquals(5_625, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("wood"))));
        assertEquals(15_000, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("lignite"))));
        assertEquals(90_000, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("anthracite"))));
        assertEquals(45_000, SolidFuels.heatPerItem(SolidFuels.byMaterial(id("peat_bituminous"))));
        assertThrows(NullPointerException.class, () -> SolidFuels.heatPerItem(null));
    }

    @Test
    void rowsAreImmutable() {
        assertThrows(UnsupportedOperationException.class,
                () -> SolidFuels.rows().add(null));
    }

    @Test
    void rowValidationRejectsBadTicksAndLoneAshFields() {
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), 0, null, null, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), 200, id("ashes"), null, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), 200, null, "dust", 1));
        assertThrows(IllegalArgumentException.class,
                () -> new SolidFuels.Row(id("x"), 200, id("ashes"), "dust", 0));
    }
}
