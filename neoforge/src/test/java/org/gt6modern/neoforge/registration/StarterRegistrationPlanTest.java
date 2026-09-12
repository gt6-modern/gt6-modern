// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class StarterRegistrationPlanTest {
    @Test
    void starterPlanContainsOnlySupportedUniqueVariantsInStableOrder() {
        List<MaterialFormRegistration> entries = StarterRegistrationPlan.materialFormItems();

        // Eleven new site materials each expose the seven approved ore/dust forms.
        assertEquals(1535 + 11 * 7 + 8 /* P12-F03: sluice_sand + stone dust-form variants (dust, small_dust, tiny_dust, block_dust each) */ + 10 * 4 /* P12-F03 salt-family dust variants */, entries.size());
        assertEquals(1535 + 11 * 7 + 8 /* P12-F03: sluice_sand + stone dust-form variants (dust, small_dust, tiny_dust, block_dust each) */ + 10 * 4 /* P12-F03 salt-family dust variants */, new HashSet<>(entries.stream().map(MaterialFormRegistration::itemId).toList()).size());
        assertEquals(
            entries.stream().map(entry -> entry.itemId().toString()).sorted().toList(),
            entries.stream().map(entry -> entry.itemId().toString()).toList()
        );
        assertTrue(hasId(entries, "gt6modern:iron_dust"));
        assertTrue(hasId(entries, "gt6modern:gold_crushed"));
        assertTrue(hasId(entries, "gt6modern:bronze_ingot"));
        assertTrue(hasId(entries, "gt6modern:tungsten_ingot"));
        assertTrue(hasId(entries, "gt6modern:aluminium_tiny_dust"));
        assertTrue(hasId(entries, "gt6modern:efrine_ore"));
        assertTrue(hasId(entries, "gt6modern:efrine_dust"));
        assertTrue(hasId(entries, "gt6modern:balas_ruby_ore"));
        assertTrue(hasId(entries, "gt6modern:spinel_dust"));
        assertTrue(hasId(entries, "gt6modern:potassium_nitrate_ore"));
        assertTrue(hasId(entries, "gt6modern:potassium_nitrate_dust"));
        assertFalse(hasId(entries, "gt6modern:potassium_nitrate_ingot"));
        assertFalse(hasId(entries, "gt6modern:efrine_ingot"));
        assertTrue(hasId(entries, "gt6modern:brown_aventurine_ore"));
        assertTrue(hasId(entries, "gt6modern:green_aventurine_tiny_dust"));
        assertFalse(hasId(entries, "gt6modern:yellow_aventurine_ingot"));
        assertFalse(hasId(entries, "gt6modern:yellow_aventurine_crushed_purified"));
        assertTrue(hasId(entries, "gt6modern:red_jasper_ore"));
        assertTrue(hasId(entries, "gt6modern:ocean_jasper_dust"));
        assertTrue(hasId(entries, "gt6modern:rainforest_jasper_tiny_dust"));
        assertFalse(hasId(entries, "gt6modern:red_jasper_ingot"));
        assertFalse(hasId(entries, "gt6modern:red_jasper_crushed_purified"));
        assertTrue(hasId(entries, "gt6modern:hawk_s_eye_ore"));
        assertTrue(hasId(entries, "gt6modern:black_eye_crushed_tiny"));
        assertTrue(hasId(entries, "gt6modern:tiger_iron_dust"));
        assertTrue(hasId(entries, "gt6modern:tiger_eye_ore"));
        assertTrue(hasId(entries, "gt6modern:cat_s_eye_dust"));
        assertTrue(hasId(entries, "gt6modern:dragon_eye_crushed_tiny"));
        assertTrue(hasId(entries, "gt6modern:opal_ore"));
        assertTrue(hasId(entries, "gt6modern:amazonite_dust"));
        assertFalse(hasId(entries, "gt6modern:hawk_s_eye_ingot"));
        assertTrue(hasId(entries, "gt6modern:bromargyrite_ore"));
        assertTrue(hasId(entries, "gt6modern:dioptase_crushed_tiny"));
        assertTrue(hasId(entries, "gt6modern:dolomite_dust"));
        assertTrue(hasId(entries, "gt6modern:phosphorite_small_dust"));
        assertTrue(hasId(entries, "gt6modern:red_phosphorus_tiny_dust"));
        assertTrue(hasId(entries, "gt6modern:alexandrite_crushed"));
        assertFalse(hasId(entries, "gt6modern:alexandrite_ingot"));
        assertTrue(hasId(entries, "gt6modern:white_fluorite_ore"));
        assertTrue(hasId(entries, "gt6modern:cinnabar_gem"));
        assertFalse(hasId(entries, "gt6modern:bronze_ore"));
        assertFalse(hasId(entries, "gt6modern:bronze_crushed"));
        assertThrows(UnsupportedOperationException.class, entries::clear);
    }

    @Test
    void namingAdapterRejectsForeignOrHierarchicalDomainIds() {
        Material foreignMaterial = new Material(
            new MaterialId("other", "iron"),
            StarterMaterials.IRON.kind(),
            StarterMaterials.IRON.elementStats(),
            StarterMaterials.IRON.thermalProperties(),
            StarterMaterials.IRON.solidColor(),
            StarterMaterials.IRON.tags(),
            StarterMaterials.IRON.components()
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> RegistryNames.materialFormItem(
                new MaterialFormVariant(foreignMaterial, StarterMaterialForms.DUST)
            )
        );

        MaterialForm hierarchicalForm = new MaterialForm(
            new MaterialFormId("gt6modern", "dust/fine"),
            StarterMaterialForms.DUST.requiredMaterialTags(),
            StarterMaterialForms.DUST.materialPerItem()
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> RegistryNames.materialFormItem(
                new MaterialFormVariant(StarterMaterials.IRON, hierarchicalForm)
            )
        );
    }

    @Test
    void registrationRecordCannotCarryAnAdHocRegistryId() {
        MaterialFormVariant variant = new MaterialFormVariant(
            StarterMaterials.IRON,
            StarterMaterialForms.DUST
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new MaterialFormRegistration(
                variant,
                ResourceLocation.fromNamespaceAndPath("gt6modern", "dust_iron")
            )
        );
    }

    private static boolean hasId(List<MaterialFormRegistration> entries, String id) {
        return entries.stream().anyMatch(entry -> entry.itemId().toString().equals(id));
    }
}
