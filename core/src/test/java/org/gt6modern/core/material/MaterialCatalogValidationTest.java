// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link MaterialCatalog}'s construction contract, which the existing
 * load-default smoke test does not exercise: ordering, index building, duplicate/ambiguity
 * rejection, the factory-profile cross-check and defensive immutability. */
class MaterialCatalogValidationTest {
    private static final String SHA = "0".repeat(63) + "1";

    private static MaterialCatalogEntry entry(String path, String symbol, String factory, String... aliases) {
        return new MaterialCatalogEntry(MaterialId.gt6Modern(path), symbol, "legacy_" + path,
                "Ore" + path, factory, MaterialCatalogFamily.GENERIC, MaterialCatalogOwnership.GT6_OWNED,
                "MIGRATED", "Loader.L1", List.of(aliases), List.of("1"), List.of(), SHA, 1);
    }

    private static MaterialFactoryProfile profile(String factory, int line) {
        return new MaterialFactoryProfile(factory, line, "new Material()", SHA);
    }

    @Test
    void entriesAreSortedAndIndexedForBothLookups() {
        var catalog = new MaterialCatalog(
                List.of(entry("beta", "MT.B", "f", "MT.Beta"), entry("alpha", "MT.A", "f")),
                List.of(profile("f", 1)));
        assertEquals(List.of(MaterialId.gt6Modern("alpha"), MaterialId.gt6Modern("beta")),
                catalog.entries().stream().map(MaterialCatalogEntry::id).toList());
        assertEquals("MT.A", catalog.get(MaterialId.gt6Modern("alpha")).orElseThrow().legacySymbol());
        assertEquals("MT.B", catalog.resolveLegacySymbol("MT.Beta").orElseThrow().legacySymbol(),
                "aliases are indexed too");
        assertTrue(catalog.get(MaterialId.gt6Modern("gamma")).isEmpty());
        assertTrue(catalog.resolveLegacySymbol("MT.Unknown").isEmpty());
    }

    @Test
    void duplicateIdIsRejected() {
        var duplicate = entry("alpha", "MT.Other", "f");
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> new MaterialCatalog(List.of(entry("alpha", "MT.A", "f"), duplicate),
                        List.of(profile("f", 1))));
        assertTrue(failure.getMessage().contains("Duplicate material catalog ID"));
    }

    @Test
    void ambiguousLegacySymbolAcrossEntriesIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> new MaterialCatalog(List.of(entry("alpha", "MT.Shared", "f"),
                        entry("beta", "MT.Beta", "f", "MT.Shared")), List.of(profile("f", 1))));
        assertTrue(failure.getMessage().contains("Ambiguous legacy material symbol"));
    }

    @Test
    void repeatedSymbolOfTheSameEntryIsAllowed() {
        var catalog = new MaterialCatalog(List.of(entry("alpha", "MT.A", "f", "MT.A")),
                List.of(profile("f", 1)));
        assertEquals("MT.A", catalog.resolveLegacySymbol("MT.A").orElseThrow().legacySymbol());
    }

    @Test
    void entryWithoutAFactoryProfileIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> new MaterialCatalog(List.of(entry("alpha", "MT.A", "orphan")),
                        List.of(profile("f", 1))));
        assertTrue(failure.getMessage().contains("no semantic profile"));
    }

    @Test
    void factoryProfilesAreSortedPerFactoryAndExposedImmutably() {
        var catalog = new MaterialCatalog(List.of(entry("alpha", "MT.A", "f")),
                List.of(profile("f", 5), profile("f", 2)));
        assertEquals(List.of(2, 5), catalog.factoryProfiles("f").stream()
                .map(MaterialFactoryProfile::sourceLine).toList());
        assertEquals(2, catalog.factoryProfileCount());
        assertTrue(catalog.factoryProfiles("unknown").isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> catalog.factoryProfiles("f").clear());
        assertThrows(UnsupportedOperationException.class, () -> catalog.entries().clear());
        assertThrows(NullPointerException.class, () -> catalog.get(null));
    }
}
