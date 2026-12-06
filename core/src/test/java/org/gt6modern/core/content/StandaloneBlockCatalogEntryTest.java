// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link StandaloneBlockCatalogEntry} (zero test references): the compact
 * constructor's required-text and positive-source-line contract for one CSV standalone-block row. */
class StandaloneBlockCatalogEntryTest {
    private static final String[] FIELD_NAMES = {
        "registryPath", "legacyIdentity", "enUs", "zhCn", "family",
        "obtainability", "stateOwnership", "commonTag", "sourceEntryKey", "evidence" };

    private static String[] validTexts() {
        return new String[] { "asphalt", "BlocksGT.XYZ", "Asphalt", "沥青", "stone",
            "MIGRATED", "STATE_OWNED", "gt6modern:block", "Loader.L1", "evidence" };
    }

    private static StandaloneBlockCatalogEntry entry(String[] texts, int sourceLine) {
        return new StandaloneBlockCatalogEntry(texts[0], texts[1], texts[2], texts[3], texts[4],
                texts[5], texts[6], texts[7], texts[8], sourceLine, texts[9]);
    }

    @Test
    void validEntryKeepsEveryField() {
        StandaloneBlockCatalogEntry entry = entry(validTexts(), 42);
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
    void everyRequiredTextFieldRejectsNullNamingTheField() {
        for (int index = 0; index < FIELD_NAMES.length; index++) {
            String[] texts = validTexts();
            texts[index] = null;
            NullPointerException failure = assertThrows(NullPointerException.class,
                    () -> entry(texts, 1), FIELD_NAMES[index]);
            assertTrue(failure.getMessage().contains(FIELD_NAMES[index]),
                    "NPE message should name " + FIELD_NAMES[index] + " but was " + failure.getMessage());
        }
    }

    @Test
    void everyRequiredTextFieldRejectsBlankNamingTheField() {
        for (int index = 0; index < FIELD_NAMES.length; index++) {
            String[] texts = validTexts();
            texts[index] = "   ";
            IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                    () -> entry(texts, 1), FIELD_NAMES[index]);
            assertTrue(failure.getMessage().contains(FIELD_NAMES[index]),
                    "IAE message should name " + FIELD_NAMES[index] + " but was " + failure.getMessage());
        }
    }

    @Test
    void nonPositiveSourceLineIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> entry(validTexts(), 0));
        assertThrows(IllegalArgumentException.class, () -> entry(validTexts(), -3));
    }
}