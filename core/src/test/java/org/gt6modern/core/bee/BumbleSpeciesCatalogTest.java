// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BumbleSpeciesCatalogTest {
    @Test
    void catalogsTheEightyLegacySpecies() {
        assertEquals(80, BumbleSpeciesCatalog.size());
        assertEquals(20, BumbleSpeciesCatalog.all().stream()
            .map(BumbleSpecies::family).distinct().count());
    }

    @Test
    void speciesIdsAndPathsAreUnique() {
        Set<Integer> ids = new HashSet<>();
        Set<String> paths = new HashSet<>();
        for (BumbleSpecies species : BumbleSpeciesCatalog.all()) {
            assertTrue(ids.add(species.id()), "duplicate id " + species.id());
            assertTrue(paths.add(species.path()), "duplicate path " + species.path());
            assertFalse(species.path().isEmpty());
            assertTrue(species.path().matches("[a-z0-9_]+"), species.path());
            assertEquals(species.id() / 100, species.family());
        }
    }

    @Test
    void looksUpKnownAndUnknownSpecies() {
        assertEquals("Wild Bumblebee", BumbleSpeciesCatalog.byId(0).orElseThrow().name());
        assertEquals("General Bumblemond", BumbleSpeciesCatalog.byId(10530).orElseThrow().name());
        assertEquals("Tera Bumble", BumbleSpeciesCatalog.byId(20330).orElseThrow().name());
        assertTrue(BumbleSpeciesCatalog.byId(1).isEmpty());
        assertTrue(BumbleSpeciesCatalog.byId(40).isEmpty());
        assertFalse(BumbleSpeciesCatalog.exists(9990));
    }

    @Test
    void legacySpeciesOrderAndFamiliesArePreserved() {
        assertEquals(0, BumbleSpeciesCatalog.all().get(0).id());
        assertEquals(930, BumbleSpeciesCatalog.all().get(39).id());
        assertEquals(10000, BumbleSpeciesCatalog.all().get(40).id());
        assertEquals(10530, BumbleSpeciesCatalog.all().get(63).id());
        assertEquals(20000, BumbleSpeciesCatalog.all().get(64).id());
        assertEquals(20330, BumbleSpeciesCatalog.all().get(79).id());
        assertEquals(105, BumbleSpeciesCatalog.byId(10500).orElseThrow().family());
        assertEquals(203, BumbleSpeciesCatalog.byId(20330).orElseThrow().family());
    }
}
