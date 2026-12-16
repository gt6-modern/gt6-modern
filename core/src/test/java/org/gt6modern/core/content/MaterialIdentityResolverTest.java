// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** The three normalizations promised by #392, each proven by a raw-catalog miss. */
class MaterialIdentityResolverTest {
    private static final MaterialId CALCITE = MaterialId.gt6Modern("calcite");
    private static final MaterialId CALCIUM_CARBONATE = MaterialId.gt6Modern("calcium_carbonate");
    private static final MaterialId ABYSSAL_OAT = MaterialId.gt6Modern("abyssal_oat");
    private static final MaterialId IRON = MaterialId.gt6Modern("iron");

    @Test
    void runtimeAliasResolvesToTheCatalogMaterial() {
        assertEquals(CALCITE, CatalogMaterialBindings.catalogId(CALCIUM_CARBONATE));
        assertFalse(CompleteContentCatalog.loadDefault().supports(CALCIUM_CARBONATE, "dust"),
            "precondition: the raw catalog lookup misses the runtime alias");
        assertTrue(MaterialIdentityResolver.supportsForm(CALCIUM_CARBONATE, "dust"));
    }

    @Test
    void registryDustDialectResolvesToTheCatalogSpelling() {
        assertFalse(CompleteContentCatalog.loadDefault().supports(ABYSSAL_OAT, "small_dust"),
            "precondition: the raw catalog lookup misses the registry dialect");
        assertTrue(CompleteContentCatalog.loadDefault().supports(ABYSSAL_OAT, "dust_small"));
        assertTrue(MaterialIdentityResolver.supportsForm(ABYSSAL_OAT, "small_dust"));
    }

    @Test
    void vanillaProviderIsTheFallbackWhenTheCatalogHasNoSuchForm() {
        assertFalse(CompleteContentCatalog.loadDefault().supports(IRON, "ingot"),
            "precondition: the catalog really lacks iron ingots");
        assertTrue(CatalogMaterialBindings.vanillaItem(IRON, "ingot").isPresent());
        assertTrue(MaterialIdentityResolver.supportsForm(IRON, "ingot"));
    }

    @Test
    void unsupportedFormOrMaterialIsRejected() {
        assertFalse(MaterialIdentityResolver.supportsForm(IRON, "not_a_form"));
        assertFalse(MaterialIdentityResolver.supportsForm(
            MaterialId.gt6Modern("no_such_material"), "dust"));
        assertThrows(NullPointerException.class,
            () -> MaterialIdentityResolver.supportsForm(null, "dust"));
        assertThrows(NullPointerException.class,
            () -> MaterialIdentityResolver.supportsForm(IRON, null));
    }
}
