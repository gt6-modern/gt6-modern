// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CustomGearboxDefinitionTest {
    @Test void thirteenPinnedIdentitiesHaveExactMaterialsAxlesAndRatings() {
        String[] materials = {"brass", "arsenic_copper", "arsenic_bronze", "wood_treated", "bronze", "steel",
            "titanium", "tungstensteel", "iridium", "titanium_iridium", "trinitanium", "trinaquadalloy", "adamantium"};
        long[] speeds = {64, 64, 64, 16, 64, 256, 1024, 4096, 16384, 65536, 262144, 1048576, 4194304};
        assertEquals(13, CustomGearboxDefinition.all().size());
        for (int i = 0; i < 13; i++) {
            int id = 24779 + 10 * i;
            var definition = CustomGearboxDefinition.byLegacyId(id).orElseThrow();
            assertEquals(id, definition.legacyId());
            assertEquals("gt6modern:machine/gear_box/" + id, definition.id());
            assertEquals("gt6modern:" + materials[i], definition.materialId());
            assertEquals(MaterialId.gt6Modern(materials[i]), definition.material());
            assertEquals(id - 8, definition.mediumAxleId());
            assertEquals(speeds[i], definition.maximumSpeed());
            assertEquals(speeds[i] * 16, definition.maximumUnits());
        }
    }

    @Test void catalogDispatchSelectsOnlyTrueBoxesAndNeverAxlesOrTransformers() {
        int handled = 0;
        for (var entry : MachineCatalog.loadDefault().entries()) {
            boolean expected = entry.legacyClass().equals("MultiTileEntityGearBox");
            assertEquals(expected, CustomGearboxDefinition.handles(entry), entry.id().toString());
            assertEquals(expected, CustomGearboxDefinition.forEntry(entry).isPresent());
            if (expected) {
                handled++;
                var definition = CustomGearboxDefinition.forEntry(entry).orElseThrow();
                assertEquals(entry.materialId(), definition.materialId());
                assertEquals(entry.input(), definition.maximumSpeed());
            }
        }
        assertEquals(13, handled);
        assertFalse(CustomGearboxDefinition.handles(null));
        assertTrue(CustomGearboxDefinition.byLegacyId(24801).isEmpty());
        assertTrue(CustomGearboxDefinition.byLegacyId(24808).isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> CustomGearboxDefinition.all().clear());
    }

    @Test void malformedDefinitionsCannotCreateInvalidLimits() {
        assertThrows(IllegalArgumentException.class, () -> new CustomGearboxDefinition(0, "x", "gt6modern:steel", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new CustomGearboxDefinition(1, "x", "gt6modern:steel", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new CustomGearboxDefinition(1, "x", "gt6modern:steel", 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new CustomGearboxDefinition(1, "x", "gt6modern:steel", 1, Long.MAX_VALUE));
    }
}
