// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.MaterialTags;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class CatalogRegistrationBootstrapTest {
    @Test
    void defaultPlanOverloadEqualsPublicMaterialFormItems() {
        List<MaterialFormRegistration> viaDefault = StarterRegistrationPlan.materialFormItems();
        List<MaterialFormRegistration> viaOverload = StarterRegistrationPlan.build(
            StarterMaterials.createRegistry(),
            StarterMaterialForms.createRegistry(),
            MaterialCatalog.loadDefault(),
            CompleteContentCatalog.loadDefault()
        );
        assertEquals(viaDefault, viaOverload);
    }

    @Test
    void unknownRegistryFormFailsBootstrapNamingGhostForm() {
        java.util.Set<org.gt6modern.core.material.MaterialTag> tags =
            java.util.Set.of(MaterialTags.DUST_FORMS);
        MaterialForm ghost = new MaterialForm(MaterialFormId.gt6Modern("ghost_form"), tags);
        MaterialFormRegistry forms = new MaterialFormRegistry();
        StarterMaterialForms.createRegistry().values().forEach(forms::register);
        forms.register(ghost);

        IllegalStateException failure = assertThrows(IllegalStateException.class, () ->
            StarterRegistrationPlan.build(
                StarterMaterials.createRegistry(),
                forms,
                MaterialCatalog.loadDefault(),
                CompleteContentCatalog.loadDefault()
            ));
        assertTrue(failure.getMessage().contains("ghost_form"));
    }

    @Test
    void fabricatedMaterialCloneFailsBootstrapNamingUnknownId() {
        MaterialRegistry materials = StarterMaterials.createRegistry();
        Material known = StarterMaterials.COPPER;
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> StarterRegistrationPlan.build(
                materials,
                StarterMaterialForms.createRegistry(),
                MaterialCatalog.loadDefault(),
                CompleteContentCatalog.loadDefault()
            ));

        MaterialRegistry fabricated = new MaterialRegistry();
        materials.values().forEach(fabricated::register);
        fabricated.register(new Material(
            MaterialId.gt6Modern("fabricated_unknown"),
            known.kind(),
            known.elementStats(),
            known.thermalProperties(),
            known.solidColor(),
            known.tags(),
            known.components()
        ));

        IllegalStateException failure = assertThrows(IllegalStateException.class, () ->
            StarterRegistrationPlan.build(
                fabricated,
                StarterMaterialForms.createRegistry(),
                MaterialCatalog.loadDefault(),
                CompleteContentCatalog.loadDefault()
            ));
        assertTrue(failure.getMessage().contains("fabricated_unknown"));
    }
}
