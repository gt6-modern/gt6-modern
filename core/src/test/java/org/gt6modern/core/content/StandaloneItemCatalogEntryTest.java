// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link StandaloneItemCatalogEntry} (zero test references): the compact-
 * constructor contract for one stable standalone-item identity — every required text field, the
 * 1..64 stack-size bound and the positive source line. */
class StandaloneItemCatalogEntryTest {
    private static final String[] VALID_TEXT = {
        "registry_path", "legacy_identity", "en us", "zh cn", "family",
        "obtainability", "state_ownership", "common_tag", "source_entry_key", "evidence"
    };

    private static StandaloneItemCatalogEntry from(String[] text, int stackSize, int sourceLine) {
        return new StandaloneItemCatalogEntry(
            text[0], text[1], text[2], text[3], text[4], text[5], text[6],
            stackSize, text[7], text[8], sourceLine, text[9]);
    }

    private static StandaloneItemCatalogEntry valid() {
        return from(VALID_TEXT.clone(), 64, 7);
    }

    @Test
    void validEntryKeepsFields() {
        StandaloneItemCatalogEntry entry = valid();
        assertEquals("registry_path", entry.registryPath());
        assertEquals("legacy_identity", entry.legacyIdentity());
        assertEquals("source_entry_key", entry.sourceEntryKey());
        assertEquals(64, entry.stackSize());
        assertEquals(7, entry.sourceLine());
        assertEquals("evidence", entry.evidence());
    }

    @Test
    void everyRequiredTextFieldRejectsNull() {
        for (int index = 0; index < VALID_TEXT.length; index++) {
            String[] text = VALID_TEXT.clone();
            text[index] = null;
            int field = index;
            assertThrows(NullPointerException.class,
                    () -> from(text, 1, 1), "null text field index " + field);
        }
    }

    @Test
    void everyRequiredTextFieldRejectsBlank() {
        for (int index = 0; index < VALID_TEXT.length; index++) {
            String[] text = VALID_TEXT.clone();
            text[index] = "   ";
            int field = index;
            assertThrows(IllegalArgumentException.class,
                    () -> from(text, 1, 1), "blank text field index " + field);
        }
    }

    @Test
    void stackSizeIsBoundedToOneToSixtyFour() {
        assertEquals(1, from(VALID_TEXT.clone(), 1, 1).stackSize());
        assertEquals(64, from(VALID_TEXT.clone(), 64, 1).stackSize());
        assertThrows(IllegalArgumentException.class, () -> from(VALID_TEXT.clone(), 0, 1));
        assertThrows(IllegalArgumentException.class, () -> from(VALID_TEXT.clone(), 65, 1));
    }

    @Test
    void sourceLineMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> from(VALID_TEXT.clone(), 1, 0));
        assertThrows(IllegalArgumentException.class, () -> from(VALID_TEXT.clone(), 1, -1));
    }
}
