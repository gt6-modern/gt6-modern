// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class CatalogRecipeFormResolverTest {
    private static final MaterialId COPPER=MaterialId.gt6Modern("copper");

    @Test void copperWireUsesRegisteredNativeTargetWithoutCreatingAFormVariant() {
        // Loader_MultiTileEntities1918 + MultiTileEntityWireElectric72 setTarget_(wireGt01).
        assertFalse(CompleteContentCatalog.loadDefault().supports(COPPER,"wire_gt01"));
        var wire=CatalogRecipeFormResolver.resolve(COPPER,"wire_gt01",2).orElseThrow();
        assertEquals(NamespacedId.parse("gt6modern:transport/electric_wire/28350"),wire.itemId());
        assertEquals(2,wire.itemCount());
        assertTrue(wire.components().isEmpty());
        assertTrue(wire.materialForm().isEmpty());
        assertFalse(CompleteContentCatalog.loadDefault().supports(COPPER,"wire_gt01"));
    }

    @Test void ordinarySupportedFormUsesMaterialIdentityAndMissingFormsRemainMissing() {
        var ingot=CatalogRecipeFormResolver.resolve(COPPER,"ingot",1).orElseThrow();
        assertEquals(NamespacedId.parse("gt6modern:form_ingot"),ingot.itemId());
        assertEquals("\"gt6modern:copper\"",ingot.components().get(NamespacedId.parse("gt6modern:material_id")));
        assertEquals(ingot.components(),ingot.componentPatch().added());
        assertTrue(CatalogRecipeFormResolver.resolve(COPPER,"missing_form",1).isEmpty());
        assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("missing_material"),"wire_gt01",1).isEmpty());
    }
}
