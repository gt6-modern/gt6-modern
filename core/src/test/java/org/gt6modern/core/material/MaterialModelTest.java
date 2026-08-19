// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MaterialModelTest {
    private static final ThermalProperties COPPER_HEAT = new ThermalProperties(1357, 2835);
    private static final RgbaColor COPPER_COLOR = new RgbaColor(255, 130, 90, 255);

    @Test
    void elementPropertiesAreImmutableAndLanguageNeutral() {
        Material copper = Material.element(
            MaterialId.gt6Modern("copper"),
            new ElementStats("Cu", 29, 34),
            COPPER_HEAT,
            COPPER_COLOR,
            Set.of(MaterialTags.METAL, MaterialTags.DUST_FORMS)
        );

        assertEquals(MaterialKind.ELEMENT, copper.kind());
        assertEquals(new ElementStats("Cu", 29, 34), copper.elementStats().orElseThrow());
        assertEquals(1357, copper.thermalProperties().meltingPointKelvin());
        assertTrue(copper.hasTag(MaterialTags.DUST_FORMS));
        assertThrows(UnsupportedOperationException.class, () -> copper.tags().clear());
    }

    @Test
    void alloyRequiresPositiveUniqueComponents() {
        MaterialId bronzeId = MaterialId.gt6Modern("bronze");
        MaterialId copperId = MaterialId.gt6Modern("copper");
        MaterialId tinId = MaterialId.gt6Modern("tin");
        Material bronze = Material.alloy(
            bronzeId,
            COPPER_HEAT,
            new RgbaColor(210, 130, 60, 255),
            Set.of(MaterialTags.METAL, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(copperId, 3), new MaterialComponent(tinId, 1))
        );

        assertEquals(MaterialKind.ALLOY, bronze.kind());
        assertEquals(Optional.empty(), bronze.elementStats());
        assertEquals(4, bronze.components().stream().mapToLong(MaterialComponent::parts).sum());

        assertThrows(
            IllegalArgumentException.class,
            () -> Material.alloy(
                bronzeId,
                COPPER_HEAT,
                COPPER_COLOR,
                Set.of(),
                List.of(new MaterialComponent(copperId, 3), new MaterialComponent(copperId, 1))
            )
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new MaterialComponent(tinId, 0)
        );
    }

    @Test
    void invalidPhysicalMetadataFailsImmediately() {
        assertThrows(IllegalArgumentException.class, () -> new ElementStats("cu", 29, 34));
        assertThrows(IllegalArgumentException.class, () -> new ThermalProperties(1357, 1357));
        assertThrows(IllegalArgumentException.class, () -> new RgbaColor(256, 0, 0, 255));
    }
}
