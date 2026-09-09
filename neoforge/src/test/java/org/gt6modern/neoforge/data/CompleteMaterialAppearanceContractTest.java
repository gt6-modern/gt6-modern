// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Independent characterization of the shared read-only appearance contract. */
class CompleteMaterialAppearanceContractTest {
    @Test
    void knownFactoryColorsAndFamiliesRemainDistinct() {
        assertAppearance("copper", "COPPER", 0xffff825a);
        assertAppearance("gold", "SHINY", 0xffffe650);
        assertAppearance("coal", "LIGNITE", 0xff464646);
        assertAppearance("acacia", "WOOD", 0xffba683b);
        assertAppearance("actinium", "RAD", 0xff7d7171);
    }

    @Test
    void registeredFormMaterialsResolveWithoutClientDependencies() {
        var content = CompleteContentCatalog.loadDefault();
        for (var material : MaterialCatalog.loadDefault().entries()) {
            if (content.activeForms().stream().anyMatch(form -> content.supports(material.id(), form.path()))) {
                assertNotNull(CompleteMaterialAppearance.require(material.id()), material.id().toString());
            }
        }
    }

    @Test
    void unknownDisplayIsVisibleButStrictLookupRejectsIt() {
        var unknown = MaterialId.gt6Modern("h02_unknown_material");
        var appearance = CompleteMaterialAppearance.display(unknown);
        assertEquals("NONE", appearance.textureSet());
        assertEquals(0xffff00ff, appearance.argb());
        assertThrows(IllegalArgumentException.class, () -> CompleteMaterialAppearance.require(unknown));
    }

    private static void assertAppearance(String material, String family, int color) {
        var appearance = CompleteMaterialAppearance.require(MaterialId.gt6Modern(material));
        assertEquals(family, appearance.textureSet(), material);
        assertEquals(color, appearance.argb(), material);
    }
}
