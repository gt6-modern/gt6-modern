// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.MaterialTags;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

/** Canonical-first lookup preference with retained explicit runtime alias fallback. */
class CatalogMaterialBindingsLookupTest {
    private static final MaterialId PYROLUSITE = MaterialId.gt6Modern("pyrolusite");
    private static final MaterialId MANGANESE_DIOXIDE = MaterialId.gt6Modern("manganese_dioxide");
    private static final MaterialId CALCITE = MaterialId.gt6Modern("calcite");
    private static final MaterialId CALCIUM_CARBONATE = MaterialId.gt6Modern("calcium_carbonate");
    private static final MaterialId OSMIUM_ELEMENTAL = MaterialId.gt6Modern("osmium_elemental");
    private static final MaterialId OSMIUM = MaterialId.gt6Modern("osmium");

    @Test
    void registeredCanonicalMaterialIsPreferredOverRuntimeAlias() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        var canonical = registry.get(PYROLUSITE).orElseThrow();
        assertTrue(canonical.hasTag(MaterialTags.ORE_FORMS));
        assertTrue(canonical.hasTag(MaterialTags.ORE_PROCESSING));
        assertTrue(registry.get(MANGANESE_DIOXIDE).isPresent());
        assertTrue(!registry.get(MANGANESE_DIOXIDE).orElseThrow().hasTag(MaterialTags.ORE_FORMS));

        assertEquals(PYROLUSITE,
            CatalogMaterialBindings.registryLookupId(MANGANESE_DIOXIDE, registry));
        assertEquals(PYROLUSITE,
            CatalogMaterialBindings.registryLookupId(PYROLUSITE, registry));
    }

    @Test
    void unregisteredCanonicalMaterialRetainsRuntimeAliasFallback() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        assertTrue(registry.get(CALCITE).isEmpty());
        assertTrue(registry.get(OSMIUM_ELEMENTAL).isEmpty());
        assertTrue(registry.get(CALCIUM_CARBONATE).isPresent());
        assertTrue(registry.get(OSMIUM).isPresent());

        assertEquals(CALCIUM_CARBONATE,
            CatalogMaterialBindings.registryLookupId(CALCITE, registry));
        assertEquals(OSMIUM,
            CatalogMaterialBindings.registryLookupId(OSMIUM_ELEMENTAL, registry));
    }
}
