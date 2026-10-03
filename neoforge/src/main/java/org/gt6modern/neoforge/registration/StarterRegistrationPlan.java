// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.content.CatalogFormVocabulary;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;

/** Deterministic platform-registration plan for the deliberately small starter catalog. */
public final class StarterRegistrationPlan {
    private static final List<MaterialFormRegistration> MATERIAL_FORM_ITEMS = build();

    private StarterRegistrationPlan() {
    }

    public static List<MaterialFormRegistration> materialFormItems() {
        return MATERIAL_FORM_ITEMS;
    }

    private static List<MaterialFormRegistration> build() {
        return build(
            StarterMaterials.createRegistry(),
            StarterMaterialForms.createRegistry(),
            org.gt6modern.core.material.MaterialCatalog.loadDefault(),
            CompleteContentCatalog.loadDefault()
        );
    }

    static List<MaterialFormRegistration> build(
            MaterialRegistry materials,
            MaterialFormRegistry forms,
            MaterialCatalog materialCatalog,
            CompleteContentCatalog content) {
        java.util.Objects.requireNonNull(materials, "materials");
        java.util.Objects.requireNonNull(forms, "forms");
        java.util.Objects.requireNonNull(materialCatalog, "materialCatalog");
        java.util.Objects.requireNonNull(content, "content");
        CatalogFormVocabulary.requireCatalogCoversRegistryForms(forms, content);
        CatalogMaterialBindings.requireRegistrySupported(materials, materialCatalog, content);

        List<MaterialFormRegistration> registrations = new ArrayList<>();
        Map<ResourceLocation, MaterialFormVariant> ids = new HashMap<>();

        for (Material material : materials.values()) {
            for (MaterialForm form : forms.values()) {
                if (!form.supports(material)) {
                    continue;
                }
                MaterialFormVariant variant = new MaterialFormVariant(material, form);
                ResourceLocation itemId = RegistryNames.materialFormItem(variant);
                MaterialFormVariant duplicate = ids.putIfAbsent(itemId, variant);
                if (duplicate != null) {
                    throw new IllegalStateException(
                        "Duplicate starter registry ID " + itemId + " for "
                            + duplicate + " and " + variant
                    );
                }
                registrations.add(new MaterialFormRegistration(variant, itemId));
            }
        }

        registrations.sort(Comparator.comparing(entry -> entry.itemId().toString()));
        return List.copyOf(registrations);
    }
}
