// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Verbatim locks for MT.KNO3 at pinned MT.java L1148. */
class PotassiumNitrateMaterialTest {
    @Test
    void runtimeDefinitionPreservesTheExpressibleLegacySemantics() {
        Material material = PotassiumNitrateMaterial.POTASSIUM_NITRATE;

        assertEquals(MaterialId.gt6Modern("potassium_nitrate"), material.id());
        assertEquals(MaterialKind.ALLOY, material.kind());
        assertEquals(new ThermalProperties(607, 1214), material.thermalProperties());
        assertEquals(new RgbaColor(230, 230, 230, 255), material.solidColor());
        assertEquals(List.of(
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("nitrogen"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        ), material.components());

        assertTrue(material.hasTag(MaterialTags.ORE_FORMS));
        assertTrue(material.hasTag(MaterialTags.DUST_FORMS));
        assertTrue(material.hasTag(MaterialTags.DECOMPOSABLE));
        assertTrue(material.hasTag(MaterialTags.MORTAR_GRINDABLE));

        // Keep this unlock narrow: oredustelec does not imply the unrelated
        // modern processed-ore or ingot families, and the core has no invented
        // flammable/brittle/electrolyser tags.
        assertFalse(material.hasTag(MaterialTags.ORE_PROCESSING));
        assertFalse(material.hasTag(MaterialTags.INGOT_FORMS));
        assertFalse(material.hasTag(MaterialTags.METAL));
    }

    @Test
    void batchCatalogContainsOnlyPotassiumNitrate() {
        assertEquals(
            List.of(PotassiumNitrateMaterial.POTASSIUM_NITRATE),
            PotassiumNitrateMaterial.values()
        );
    }
}
