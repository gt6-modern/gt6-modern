// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
