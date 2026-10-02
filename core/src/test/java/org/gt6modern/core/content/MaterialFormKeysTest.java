// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Pins the form item-key protocol byte-for-byte (issue #287). */
class MaterialFormKeysTest {
    @Test
    void formItemIdMatchesEstablishedKeyFormat() {
        assertEquals(NamespacedId.parse("gt6modern:form_dust"), MaterialFormKeys.formItemId("dust"));
        assertEquals(NamespacedId.parse("gt6modern:form_plate_double"), MaterialFormKeys.formItemId("plate_double"));
        assertEquals("gt6modern:form_" + "ingot", MaterialFormKeys.formItemId("ingot").toString());
    }

    @Test
    void materialIdComponentAndQuotingMatchEstablishedFormat() {
        assertEquals(NamespacedId.parse("gt6modern:material_id"), MaterialFormKeys.materialIdComponent());
        MaterialId iron = MaterialId.gt6Modern("iron");
        assertEquals("\"" + iron + "\"", MaterialFormKeys.quotedMaterialId(iron));
        assertEquals("\"gt6modern:iron\"", MaterialFormKeys.quotedMaterialId(iron));
        assertEquals("\"iron\"", MaterialFormKeys.quotedMaterialId("iron"));
    }

    @Test
    void registryPathKeepsFormPrefix() {
        assertEquals("form_dust", MaterialFormKeys.FORM_PATH_PREFIX + "dust");
    }

    @Test
    void isFormPathAcceptsOnlyThePrefixAtTheStart() {
        assertTrue(MaterialFormKeys.isFormPath("form_dust"));
        assertTrue(MaterialFormKeys.isFormPath("form_plate_double"));
        assertTrue(MaterialFormKeys.isFormPath(MaterialFormKeys.FORM_PATH_PREFIX),
            "the bare prefix still carries the prefix");
        assertFalse(MaterialFormKeys.isFormPath("dust"));
        assertFalse(MaterialFormKeys.isFormPath(""));
        assertFalse(MaterialFormKeys.isFormPath("form"));
        assertFalse(MaterialFormKeys.isFormPath("reform_dust"), "prefix must be a prefix, not a substring");
        assertFalse(MaterialFormKeys.isFormPath("gt6modern:form_dust"), "a full id is not a registry path");
        assertThrows(NullPointerException.class, () -> MaterialFormKeys.isFormPath(null));
    }

    @Test
    void formPathOfDecodesFormPaths() {
        assertEquals("dust", MaterialFormKeys.formPathOf("form_dust"));
        assertEquals("plate_double", MaterialFormKeys.formPathOf("form_plate_double"));
        assertEquals("small_dust", MaterialFormKeys.formPathOf("form_small_dust"));
        // The bare prefix decodes to the empty form path, exactly as the previous hand-written
        // substring did; callers treat that as "not a form".
        assertEquals("", MaterialFormKeys.formPathOf(MaterialFormKeys.FORM_PATH_PREFIX));
    }

    @Test
    void formPathOfFailsClosedOnAnythingElse() {
        for (String notAFormPath : new String[]{
                "dust", "", "form", "reform_dust", "gt6modern:form_dust", "formdust"}) {
            assertThrows(IllegalArgumentException.class,
                () -> MaterialFormKeys.formPathOf(notAFormPath),
                "expected a rejection for " + notAFormPath);
        }
        assertThrows(NullPointerException.class, () -> MaterialFormKeys.formPathOf(null));
    }

    @Test
    void formPathOfInvertsFormItemId() {
        for (String formPath : new String[]{"dust", "plate_double", "small_dust", "ore_raw"}) {
            assertEquals(formPath, MaterialFormKeys.formPathOf(
                MaterialFormKeys.formItemId(formPath).path()));
        }
    }
}
