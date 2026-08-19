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

        assertEquals(7, registry.size());
        assertEquals(
            List.of(
                StarterMaterialForms.CRUSHED,
                StarterMaterialForms.DUST,
                StarterMaterialForms.INGOT,
                StarterMaterialForms.NUGGET,
                StarterMaterialForms.ORE,
                StarterMaterialForms.SMALL_DUST,
                StarterMaterialForms.TINY_DUST
            ),
            registry.values()
        );
        assertTrue(StarterMaterialForms.ORE.requiredMaterialTags().contains(MaterialTags.ORE_FORMS));
        assertThrows(
            UnsupportedOperationException.class,
            () -> StarterMaterialForms.ORE.requiredMaterialTags().clear()
        );
    }
}
