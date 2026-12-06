// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link StandaloneBlockCatalogEntry} (zero test references): the compact
 * constructor's required-text and positive-source-line contract for one CSV standalone-block row. */
class StandaloneBlockCatalogEntryTest {
    private static StandaloneBlockCatalogEntry entry(String registryPath, String enUs,
            String zhCn, String family, int sourceLine) {
        return new StandaloneBlockCatalogEntry(
            registryPath, "BlocksGT.XYZ", enUs, zhCn, family,
            "MIGRATED", "STATE_OWNED", "gt6modern:block", "Loader.L1", sourceLine, "evidence");
    }

    @Test
    void validEntryKeepsEveryField() {
        StandaloneBlockCatalogEntry entry = entry("asphalt", "Asphalt", "沥青", "stone", 42);
        assertEquals("asphalt", entry.registryPath());
        assertEquals("BlocksGT.XYZ", entry.legacyIdentity());
        assertEquals("Asphalt", entry.enUs());
        assertEquals("沥青", entry.zhCn());
        assertEquals("stone", entry.family());
        assertEquals("MIGRATED", entry.obtainability());
        assertEquals("STATE_OWNED", entry.stateOwnership());
        assertEquals("gt6modern:block", entry.commonTag());
        assertEquals("Loader.L1", entry.sourceEntryKey());
        assertEquals(42, entry.sourceLine());
        assertEquals("evidence", entry.evidence());
    }

    @Test
    void nullRequiredTextIsRejectedNamingTheField() {
        NullPointerException failure = assertThrows(NullPointerException.class,
                () -> entry("asphalt", null, "沥青", "stone", 1));
        assertTrue(failure.getMessage().contains("enUs"));
    }

    @Test
    void blankRequiredTextIsRejectedNamingTheField() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> entry("asphalt", "Asphalt", "   ", "stone", 1));
        assertTrue(failure.getMessage().contains("zhCn"));
        assertThrows(IllegalArgumentException.class,
                () -> entry("  ", "Asphalt", "沥青", "stone", 1));
    }

    @Test
    void nonPositiveSourceLineIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> entry("asphalt", "Asphalt", "沥青", "stone", 0));
        assertThrows(IllegalArgumentException.class,
                () -> entry("asphalt", "Asphalt", "沥青", "stone", -3));
    }

    @Test
    void everyOtherRequiredTextFieldRejectsBlank() {
        assertThrows(IllegalArgumentException.class,
                () -> entry("asphalt", "Asphalt", "沥青", " ", 1));
    }
}
