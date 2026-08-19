// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MaterialCatalogTest {
    @Test
    void generatedCatalogLoadsEveryIdentityAndResolvesLegacyAliases() {
        MaterialCatalog catalog = MaterialCatalog.loadDefault();

        assertEquals(1497, catalog.entries().size());
        MaterialCatalogEntry copper = catalog.get(MaterialId.gt6Modern("copper")).orElseThrow();
        assertEquals("MT.Cu", copper.legacySymbol());
        assertEquals("Copper", copper.oreDictionaryName());
        assertTrue(copper.factoryArgumentExpressions().contains("290"));
        assertEquals(copper, catalog.resolveLegacySymbol("MT.Copper").orElseThrow());
        assertEquals(382, catalog.factoryProfileCount());
        assertTrue(catalog.entries().stream().allMatch(entry ->
            !catalog.factoryProfiles(entry.factory()).isEmpty()
        ));
    }
}
