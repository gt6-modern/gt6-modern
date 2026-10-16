// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class MaterialHopperVariantTest {
    @Test void onlyTheTwoFiniteFamiliesAreRecognizedAndOldRepresentativesKeep64() {
        var all = MaterialHopperVariant.all();
        assertEquals(120, all.size());
        assertEquals(60, all.stream().filter(MaterialHopperVariant::ordinary).count());
        assertEquals(60, all.stream().filter(MaterialHopperVariant::queue).count());
        assertEquals(118, all.stream().filter(variant -> variant.maxItemStack() == 16).count());
        assertEquals(Set.of("gt6modern:machine/storage_item/8000190", "gt6modern:machine/storage_item/8200191"),
            all.stream().filter(variant -> variant.maxItemStack() == 64).map(variant -> variant.entry().id().toString())
                .collect(java.util.stream.Collectors.toSet()));
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (entry.sourceLine() != 145 && entry.sourceLine() != 146) {
                assertTrue(MaterialHopperVariant.forEntry(entry).isEmpty(), entry.id().toString());
            }
        }
        assertTrue(MaterialHopperVariant.forEntry(null).isEmpty());
    }

    @Test void lookalikesCannotChangeSourceFamilyOrMaterialUnderAnAcceptedId() throws Exception {
        for (var variant : MaterialHopperVariant.all()) {
            var entry = variant.entry();
            var changes = Map.<String, Object>of(
                "family", MachineFamily.FLUID_TANK,
                "legacyClass", "MultiTileEntityMassStorageLogistics",
                "sourcePath", "src/main/java/other/Loader_MultiTileEntities.java",
                "sourceLine", 142,
                "legacyId", variant.ordinary() ? 8060 : 8260,
                "id", NamespacedId.parse("gt6modern:machine/storage_item/" + (variant.ordinary() ? "8060" : "8260")),
                "materialId", "gt6modern:diamond",
                "materialExpression", "MT.Diamond");
            for (var change : changes.entrySet()) {
                assertTrue(MaterialHopperVariant.forEntry(copy(entry, change.getKey(), change.getValue())).isEmpty(),
                    entry.id() + "/" + change.getKey());
            }
            assertTrue(MaterialHopperVariant.forEntry(copy(entry, "materialId", null)).isEmpty());
            assertTrue(MaterialHopperVariant.forEntry(copy(entry, "materialExpression", null)).isEmpty());
        }
    }

    @Test void allPlateAndCurvedInputsExistIncludingBothIndependentAnyWMembers() {
        var materials = new java.util.HashSet<org.gt6modern.core.material.MaterialId>();
        MaterialHopperVariant.all().forEach(variant -> materials.add(variant.materialId()));
        assertEquals(60, materials.size());
        var tungsten = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.members("W").stream()
            .map(profile -> profile.materialId()).collect(java.util.stream.Collectors.toSet());
        assertEquals(Set.of(org.gt6modern.core.material.MaterialId.parse("gt6modern:tungsten"),
            org.gt6modern.core.material.MaterialId.parse("gt6modern:tungsten_sintered")), tungsten);
        materials.addAll(tungsten);
        for (var material : materials) for (String form : java.util.List.of("plate", "plate_curved")) {
            assertTrue(org.gt6modern.core.content.CompleteContentCatalog.loadDefault().supports(material, form), material + "/" + form);
        }
    }

    private static MachineCatalogEntry copy(MachineCatalogEntry entry, String field, Object value) throws Exception {
        var fields = MachineCatalogEntry.class.getRecordComponents();
        Object[] values = new Object[fields.length]; Class<?>[] types = new Class<?>[fields.length];
        for (int i = 0; i < fields.length; i++) {
            types[i] = fields[i].getType();
            values[i] = fields[i].getName().equals(field) ? value : fields[i].getAccessor().invoke(entry);
        }
        return MachineCatalogEntry.class.getDeclaredConstructor(types).newInstance(values);
    }
}
