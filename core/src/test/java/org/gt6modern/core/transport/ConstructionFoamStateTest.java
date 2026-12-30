// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ConstructionFoamStateTest {
    private static final UUID OWNER = new UUID(1, 2), OTHER = new UUID(3, 4);

    @Test void allColorsAndSupportedDiametersPreserveWetDryAndRemovalContract() {
        for (int color = 0; color < 16; color++) for (int diameter : new int[]{4, 6, 8, 12}) {
            var wet = ConstructionFoamState.BARE.apply(diameter, color, true, OWNER);
            assertTrue(wet.foamed()); assertFalse(wet.dried()); assertTrue(wet.owned());
            assertEquals(color, wet.color()); assertEquals(OWNER, wet.owner());
            assertTrue(wet.allows(OTHER)); assertSame(wet, wet.remove(OWNER));
            assertSame(wet, wet.apply(diameter, 0, false, OTHER));
            var dry = wet.dry();
            assertTrue(dry.dried()); assertFalse(dry.allows(OTHER)); assertFalse(dry.allows(null));
            assertSame(dry, dry.remove(OTHER)); assertSame(dry, dry.dry());
            assertEquals(ConstructionFoamState.BARE, dry.remove(OWNER));
        }
        assertSame(ConstructionFoamState.BARE, ConstructionFoamState.BARE.apply(16, 0, false, OWNER));
        assertSame(ConstructionFoamState.BARE, ConstructionFoamState.BARE.apply(0, 0, false, OWNER));
    }

    @Test void naturalDryingUsesLoadedHostAgeAndPlacementRebindsOwnership() {
        var wet = ConstructionFoamState.BARE.apply(8, 15, true, OWNER);
        assertSame(wet, wet.tick(99, 0)); assertSame(wet, wet.tick(100, 1));
        var dry = wet.tick(100, 0);
        assertTrue(dry.dried()); assertTrue(dry.allows(OWNER));
        var placed = dry.placedBy(OTHER);
        assertEquals(OTHER, placed.owner()); assertFalse(placed.allows(OWNER));
        assertTrue(placed.allows(OTHER)); assertTrue(placed.placedBy(null).allows(OWNER));
        var ordinary = ConstructionFoamState.BARE.apply(4, 2, false, OWNER).dry();
        assertTrue(ordinary.allows(OTHER)); assertNull(ordinary.owner());
        assertSame(ordinary, ordinary.placedBy(OTHER));
        assertSame(ConstructionFoamState.BARE, ConstructionFoamState.BARE.tick(100, 0));
    }

    @Test void onlyZeroOfThe5900DrawsHardensEligibleWetFoam() {
        var wet = ConstructionFoamState.BARE.apply(8, 7, true, OWNER);
        for (int draw = 1; draw < 5900; draw++) {
            assertSame(wet, wet.tick(100, draw));
        }
        assertSame(wet, wet.tick(99, 0));
        assertEquals(wet.dry(), wet.tick(100, 0));
        assertEquals(wet.dry(), wet.tick(Long.MAX_VALUE, 0));
        var dry = wet.dry();
        assertSame(dry, dry.tick(100, 0));
    }

    @Test void invalidSnapshotsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ConstructionFoamState(false, true, false, 0, null));
        assertThrows(IllegalArgumentException.class, () -> new ConstructionFoamState(false, false, true, 0, null));
        assertThrows(IllegalArgumentException.class, () -> new ConstructionFoamState(false, false, false, 1, null));
        assertThrows(IllegalArgumentException.class, () -> new ConstructionFoamState(true, false, false, 1, OWNER));
        assertThrows(IllegalArgumentException.class, () -> new ConstructionFoamState(true, false, false, -1, null));
        assertThrows(IllegalArgumentException.class, () -> new ConstructionFoamState(true, false, false, 16, null));
    }
}
