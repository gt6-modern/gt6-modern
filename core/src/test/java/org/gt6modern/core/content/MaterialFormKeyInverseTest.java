// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MaterialFormKeyInverseTest {

    @Test
    void isFormPathRejectsNull() {
        assertThrows(NullPointerException.class, () -> MaterialFormKeys.isFormPath(null));
    }

    @Test
    void isFormPathRejectsNonPrefix() {
        assertFalse(MaterialFormKeys.isFormPath(""));
        assertFalse(MaterialFormKeys.isFormPath("form"));
        assertFalse(MaterialFormKeys.isFormPath("dust"));
        assertFalse(MaterialFormKeys.isFormPath("reform_x"));
        assertFalse(MaterialFormKeys.isFormPath("gt6modern:form_dust"));
    }

    @Test
    void formPathOfRejectsNonPrefix() {
        assertThrows(IllegalArgumentException.class, () -> MaterialFormKeys.formPathOf(""));
        assertThrows(IllegalArgumentException.class, () -> MaterialFormKeys.formPathOf("form"));
        assertThrows(IllegalArgumentException.class, () -> MaterialFormKeys.formPathOf("dust"));
        assertThrows(IllegalArgumentException.class, () -> MaterialFormKeys.formPathOf("reform_x"));
    }

    @Test
    void formPathOfRejectsFullNamespacedId() {
        assertThrows(IllegalArgumentException.class,
            () -> MaterialFormKeys.formPathOf("gt6modern:form_dust"));
    }

    @Test
    void formPathOfRejectsReformX() {
        assertThrows(IllegalArgumentException.class, () -> MaterialFormKeys.formPathOf("reform_x"));
    }

    @Test
    void formPathOfRejectsNull() {
        assertThrows(NullPointerException.class, () -> MaterialFormKeys.formPathOf(null));
    }

    @Test
    void barePrefixDecodesToEmptyString() {
        assertEquals("", MaterialFormKeys.formPathOf(MaterialFormKeys.FORM_PATH_PREFIX));
    }

    @Test
    void validRoundTripRawKeyWithoutDialectNormalization() {
        assertEquals("small_dust", MaterialFormKeys.formPathOf("form_small_dust"));
        assertEquals("dust", MaterialFormKeys.formPathOf(MaterialFormKeys.formItemId("dust").path()));
        assertEquals("plate_double",
            MaterialFormKeys.formPathOf(MaterialFormKeys.formItemId("plate_double").path()));
        assertTrue(MaterialFormKeys.isFormPath(MaterialFormKeys.formItemId("dust").path()));
    }
}
