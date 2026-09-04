// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.form;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialTags;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class MaterialFormModelTest {
    @Test
    void starterMetalsAcceptTheirGt6FormFamilies() {
        for (MaterialForm form : StarterMaterialForms.createRegistry().values()) {
            if (form.equals(StarterMaterialForms.GEM)) {
                continue;
            }
            MaterialFormVariant variant = new MaterialFormVariant(StarterMaterials.IRON, form);
            assertEquals(StarterMaterials.IRON_ID, variant.materialId());
            assertEquals(form.id(), variant.formId());
        }
    }

    @Test
    void bronzeAcceptsProcessedFormsButRejectsOreForms() {
        new MaterialFormVariant(StarterMaterials.BRONZE, StarterMaterialForms.DUST);
        new MaterialFormVariant(StarterMaterials.BRONZE, StarterMaterialForms.INGOT);
        new MaterialFormVariant(StarterMaterials.BRONZE, StarterMaterialForms.NUGGET);

        IllegalArgumentException oreFailure = assertThrows(
            IllegalArgumentException.class,
            () -> new MaterialFormVariant(StarterMaterials.BRONZE, StarterMaterialForms.ORE)
        );
        assertEquals(
            "Material gt6modern:bronze does not support form gt6modern:ore",
            oreFailure.getMessage()
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new MaterialFormVariant(StarterMaterials.BRONZE, StarterMaterialForms.CRUSHED)
        );
    }

    @Test
    void formRegistryOrderAndCapabilityRulesAreDeterministic() {
        MaterialFormRegistry registry = StarterMaterialForms.createRegistry();

        assertEquals(14, registry.size());
        assertEquals(
            List.of(
                StarterMaterialForms.CRUSHED,
                StarterMaterialForms.CRUSHED_CENTRIFUGED,
                StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY,
                StarterMaterialForms.CRUSHED_PURIFIED,
                StarterMaterialForms.CRUSHED_PURIFIED_TINY,
                StarterMaterialForms.CRUSHED_TINY,
                StarterMaterialForms.DUST,
                StarterMaterialForms.DUST_DIV72,
                StarterMaterialForms.GEM,
                StarterMaterialForms.INGOT,
                StarterMaterialForms.NUGGET,
                StarterMaterialForms.ORE,
                StarterMaterialForms.SMALL_DUST,
                StarterMaterialForms.TINY_DUST
            ),
            registry.values()
        );
        // T127F batch D2 extension: legacy OP.java L137-140 material stats (10*U8, 10*U72,
        // 11*U8, 11*U72) as exact per-item material amounts of the purified/refined prefixes.
        assertEquals(
            org.gt6modern.core.material.MaterialAmount.ofWholeFraction(10, 8),
            StarterMaterialForms.CRUSHED_PURIFIED.materialPerItem().orElseThrow()
        );
        assertEquals(
            org.gt6modern.core.material.MaterialAmount.ofWholeFraction(10, 72),
            StarterMaterialForms.CRUSHED_PURIFIED_TINY.materialPerItem().orElseThrow()
        );
        assertEquals(
            org.gt6modern.core.material.MaterialAmount.ofWholeFraction(11, 8),
            StarterMaterialForms.CRUSHED_CENTRIFUGED.materialPerItem().orElseThrow()
        );
        assertEquals(
            org.gt6modern.core.material.MaterialAmount.ofWholeFraction(11, 72),
            StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY.materialPerItem().orElseThrow()
        );
        // T127G coal-family extension: legacy OP.java L136 crushedTiny = 9*U72 (the tiny
        // split of the plain crushed prefix 9*U8, so nine tiny items equal one crushed).
        assertEquals(
            org.gt6modern.core.material.MaterialAmount.ofWholeFraction(9, 72),
            StarterMaterialForms.CRUSHED_TINY.materialPerItem().orElseThrow()
        );
        assertEquals(
            org.gt6modern.core.material.MaterialAmount.ofWholeFraction(1, 72),
            StarterMaterialForms.DUST_DIV72.materialPerItem().orElseThrow()
        );
        assertTrue(
            StarterMaterialForms.DUST_DIV72.requiredMaterialTags()
                .contains(MaterialTags.DUST_FORMS)
        );
        assertTrue(StarterMaterialForms.GEM.requiredMaterialTags().contains(MaterialTags.GEM_FORMS));
        assertThrows(
            IllegalArgumentException.class,
            () -> new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.GEM)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new MaterialFormVariant(StarterMaterials.BRONZE, StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY)
        );
        assertTrue(StarterMaterialForms.ORE.requiredMaterialTags().contains(MaterialTags.ORE_FORMS));
        assertThrows(
            UnsupportedOperationException.class,
            () -> StarterMaterialForms.ORE.requiredMaterialTags().clear()
        );
    }
}
